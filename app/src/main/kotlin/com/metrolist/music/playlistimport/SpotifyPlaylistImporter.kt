/**
 * 7xTune Project (C) 2026
 * Licensed under GPL-3.0.
 *
 * The public Spotify embed parsing and anonymous playlist pagination approach is adapted
 * from MetroListGroup/Metrolist's SpotifyUrlPlaylistImporter.
 *
 * Spotify's embed page and partner pagination endpoint are undocumented integration
 * surfaces. Keep the import metadata-only and fail rather than silently importing a
 * truncated playlist when the source cannot be read completely.
 */
package com.metrolist.music.playlistimport

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.TimeUnit

internal data class ExternalPlaylistTrack(
    val title: String,
    val artists: List<String>,
)

internal data class ExternalPlaylistData(
    val title: String,
    val source: String,
    val coverUrl: String?,
    val tracks: List<ExternalPlaylistTrack>,
)

internal object SpotifyPlaylistImporter {
    private const val USER_AGENT =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
    private const val EMBED_URL = "https://open.spotify.com/embed/playlist/"
    private const val CLIENT_TOKEN_URL = "https://clienttoken.spotify.com/v1/clienttoken"
    private const val PATHFINDER_URL = "https://api-partner.spotify.com/pathfinder/v2/query"
    private const val WEB_CLIENT_ID = "d8a5ed958d274c2e8ee717e6a4b0971d"
    private const val APP_VERSION = "1.2.96.390.gd46a85db"
    private const val PLAYLIST_CONTENTS_HASH = "e4b2953f160e58e38ac025d79b5a9b3aceee5c4c716598e9830bfceb69faff5f"
    private const val PAGE_SIZE = 50
    private const val MAX_EMBED_HTML_BYTES = 4 * 1024 * 1024
    private const val MAX_JSON_RESPONSE_BYTES = 4 * 1024 * 1024

    // Track matching is performed by the existing playlist-import UI. Keep this cap
    // conservative so one pasted URL cannot enqueue an unbounded number of searches.
    internal const val MAX_PLAYLIST_TRACKS = 5_000

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val tokenMutex = Mutex()
    private var cachedClientToken: String? = null
    private var clientTokenExpiresAtMs = 0L

    internal data class EmbedPage(
        val title: String,
        val coverUrl: String?,
        val accessToken: String?,
        val tracks: List<ExternalPlaylistTrack>,
        val rawTrackCount: Int,
    )

    /**
     * Only accept Spotify-owned HTTPS playlist links or Spotify playlist URIs.
     * This intentionally does not accept arbitrary URLs or album/track links.
     */
    internal fun parsePlaylistId(input: String): String? {
        val trimmed = input.trim()
        Regex("""^spotify:playlist:([A-Za-z0-9]{22})$""", RegexOption.IGNORE_CASE)
            .find(trimmed)
            ?.let { return it.groupValues[1] }

        if (trimmed.matches(Regex("""^[A-Za-z0-9]{22}$"""))) return trimmed

        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = uri.host?.lowercase() ?: return null
        if (host !in setOf("open.spotify.com", "www.spotify.com", "spotify.com")) return null
        if (uri.rawUserInfo != null || (uri.port != -1 && uri.port != 443)) return null

        val segments = uri.path.orEmpty().split('/').filter(String::isNotBlank)
        val playlistIndex = segments.indexOfLast { it.equals("playlist", ignoreCase = true) }
        val id = segments.getOrNull(playlistIndex + 1) ?: return null
        return id.takeIf { it.matches(Regex("""^[A-Za-z0-9]{22}$""")) }
    }

    suspend fun loadPlaylist(
        input: String,
        onProgress: (loaded: Int, total: Int?) -> Unit = { _, _ -> },
    ): Result<ExternalPlaylistData> = withContext(Dispatchers.IO) {
        try {
            val playlistId = parsePlaylistId(input)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Paste a valid Spotify playlist link."),
                )

            val html = fetchEmbedHtml(playlistId)
            val embed = parseEmbedHtml(html)
            if (embed.tracks.isEmpty()) {
                throw SpotifyImportException("No tracks were found in this Spotify playlist.")
            }

            val tracks = embed.tracks.toMutableList()
            onProgress(tracks.size, null)

            // Spotify embeds expose at most the first 100 entries. Use the web
            // player's anonymous token to continue paging, as the upstream project
            // does, and reject incomplete pagination rather than silently truncating.
            if (embed.rawTrackCount >= 100) {
                val accessToken = embed.accessToken
                    ?: throw SpotifyImportException(
                        "Spotify only exposed the first 100 tracks. Its playlist paging token was unavailable; try again later.",
                    )
                paginatePlaylistTracks(
                    playlistId = playlistId,
                    accessToken = accessToken,
                    initialOffset = embed.rawTrackCount,
                    tracks = tracks,
                    onProgress = onProgress,
                )
            }

            if (tracks.isEmpty()) {
                throw SpotifyImportException("No importable tracks were found in this Spotify playlist.")
            }

            Result.success(
                ExternalPlaylistData(
                    title = embed.title,
                    source = "Spotify",
                    coverUrl = embed.coverUrl,
                    tracks = tracks,
                ),
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    internal fun parseEmbedHtml(html: String): EmbedPage {
        val script = Regex(
            """<script id="__NEXT_DATA__"[^>]*>(.*?)</script>""",
            RegexOption.DOT_MATCHES_ALL,
        ).find(html)?.groupValues?.getOrNull(1)
            ?: throw SpotifyImportException("Spotify changed its playlist page format. Please try again later.")

        val root = runCatching { json.parseToJsonElement(script).jsonObject }
            .getOrElse { throw SpotifyImportException("Spotify returned an unreadable playlist response.", it) }

        val pageProps = root["props"]?.jsonObject?.get("pageProps")?.jsonObject
            ?: throw SpotifyImportException("Spotify playlist details were not available.")
        val state = pageProps["state"]?.jsonObject
            ?: throw SpotifyImportException("Spotify playlist details were not available.")
        val entity = state["data"]?.jsonObject?.get("entity")?.jsonObject
            ?: throw SpotifyImportException("Spotify playlist details were not available.")

        val title = entity.string("name")
            ?: entity.string("title")
            ?: "Imported Spotify playlist"

        val coverUrl = entity["coverArt"]?.jsonObject
            ?.get("sources")?.jsonArray
            ?.firstOrNull()?.jsonObject
            ?.string("url")

        val trackList = entity["trackList"]?.jsonArray ?: JsonArray(emptyList())
        val tracks = trackList.mapNotNull { item ->
            val track = item as? JsonObject ?: return@mapNotNull null
            val trackTitle = track.string("title")?.trim()?.takeIf(String::isNotBlank)
                ?: return@mapNotNull null
            val artistText = track.string("subtitle").orEmpty()
                .replace('\u00A0', ' ')
                .trim()
            val artists = artistText.split(',')
                .map(String::trim)
                .filter(String::isNotBlank)
            ExternalPlaylistTrack(trackTitle, artists)
        }

        val accessToken = state["settings"]?.jsonObject
            ?.get("session")?.jsonObject
            ?.string("accessToken")

        return EmbedPage(
            title = title,
            coverUrl = coverUrl,
            accessToken = accessToken,
            tracks = tracks,
            rawTrackCount = trackList.size,
        )
    }

    private fun fetchEmbedHtml(playlistId: String): String {
        val request = Request.Builder()
            .url("$EMBED_URL$playlistId")
            .header("User-Agent", USER_AGENT)
            .header("Accept", "text/html")
            .build()

        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw SpotifyImportException(
                    "Spotify could not open this playlist (HTTP ${response.code}). Make sure the playlist is public.",
                )
            }
            response.readBodyLimited(MAX_EMBED_HTML_BYTES)
        }
    }

    private suspend fun getClientToken(): String? = tokenMutex.withLock {
        val now = System.currentTimeMillis()
        cachedClientToken?.takeIf { now < clientTokenExpiresAtMs }?.let { return it }

        val payload = buildJsonObject {
            put(
                "client_data",
                buildJsonObject {
                    put("client_version", APP_VERSION)
                    put("client_id", WEB_CLIENT_ID)
                    put(
                        "js_sdk_data",
                        buildJsonObject {
                            put("device_brand", "unknown")
                            put("device_model", "unknown")
                            put("os", "android")
                            put("os_version", "unknown")
                            put("device_id", UUID.randomUUID().toString())
                            put("device_type", "computer")
                        },
                    )
                },
            )
        }

        val request = Request.Builder()
            .url(CLIENT_TOKEN_URL)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .header("Origin", "https://open.spotify.com")
            .header("Referer", "https://open.spotify.com/")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val token = runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val body = json.parseToJsonElement(response.readBodyLimited(MAX_JSON_RESPONSE_BYTES)).jsonObject
                val grantedToken = body["granted_token"]?.jsonObject ?: return@use null
                val value = grantedToken.string("token") ?: return@use null
                val expiresAfter = grantedToken.string("expires_after_seconds")?.toLongOrNull() ?: 1_209_600L
                cachedClientToken = value
                clientTokenExpiresAtMs = now + (expiresAfter * 1_000L) - 60_000L
                value
            }
        }.getOrNull()

        token
    }

    private suspend fun paginatePlaylistTracks(
        playlistId: String,
        accessToken: String,
        initialOffset: Int,
        tracks: MutableList<ExternalPlaylistTrack>,
        onProgress: (loaded: Int, total: Int?) -> Unit,
    ) {
        if (tracks.size > MAX_PLAYLIST_TRACKS) {
            throw SpotifyImportException("This playlist is too large to import (maximum $MAX_PLAYLIST_TRACKS tracks).")
        }

        val clientToken = getClientToken()
            ?: throw SpotifyImportException("Spotify's playlist service is temporarily unavailable. Try again later.")

        var offset = initialOffset
        var rateLimitRetries = 0

        while (tracks.size < MAX_PLAYLIST_TRACKS) {
            val requestBody = buildJsonObject {
                put("operationName", "fetchPlaylistContents")
                put(
                    "variables",
                    buildJsonObject {
                        put("uri", "spotify:playlist:$playlistId")
                        put("offset", offset)
                        put("limit", PAGE_SIZE)
                        put("includeEpisodeContentRatingsV2", true)
                    },
                )
                put(
                    "extensions",
                    buildJsonObject {
                        put(
                            "persistedQuery",
                            buildJsonObject {
                                put("version", 1)
                                put("sha256Hash", PLAYLIST_CONTENTS_HASH)
                            },
                        )
                    },
                )
            }

            val request = Request.Builder()
                .url(PATHFINDER_URL)
                .header("Authorization", "Bearer $accessToken")
                .header("client-token", clientToken)
                .header("Accept", "application/json")
                .header("Origin", "https://open.spotify.com")
                .header("Referer", "https://open.spotify.com/")
                .header("app-platform", "WebPlayer")
                .header("spotify-app-version", APP_VERSION)
                .header("User-Agent", USER_AGENT)
                .post(requestBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            if (response.code == 429) {
                val retryAfter = response.header("Retry-After")?.toLongOrNull() ?: 2L
                response.close()
                if (retryAfter in 1..5 && rateLimitRetries++ < 2) {
                    kotlinx.coroutines.delay(retryAfter * 1_000L)
                    continue
                }
                throw SpotifyImportException("Spotify is rate-limiting playlist imports. Please wait and try again.")
            }

            val responseBody = response.use {
                if (!it.isSuccessful) {
                    throw SpotifyImportException("Spotify could not load the rest of this playlist (HTTP ${it.code}).")
                }
                it.readBodyLimited(MAX_JSON_RESPONSE_BYTES)
            }

            val root = runCatching { json.parseToJsonElement(responseBody).jsonObject }
                .getOrElse { throw SpotifyImportException("Spotify returned an unreadable playlist page.", it) }
            val content = root["data"]?.jsonObject
                ?.get("playlistV2")?.jsonObject
                ?.get("content")?.jsonObject
                ?: throw SpotifyImportException("Spotify did not return the remaining playlist tracks.")

            val items = content["items"]?.jsonArray
                ?: throw SpotifyImportException("Spotify did not return the remaining playlist tracks.")
            val totalCount = content.string("totalCount")?.toIntOrNull()
                ?: throw SpotifyImportException("Spotify did not return the playlist track count.")

            if (totalCount > MAX_PLAYLIST_TRACKS) {
                throw SpotifyImportException("This playlist has more than $MAX_PLAYLIST_TRACKS tracks and is too large to import.")
            }
            if (offset >= totalCount) return
            if (items.isEmpty()) {
                throw SpotifyImportException("Spotify returned an incomplete playlist. Please try again.")
            }

            for (item in items) {
                val entry = item as? JsonObject ?: continue
                val wrapper = (entry["itemV2"] as? JsonObject)
                    ?: (entry["track"] as? JsonObject)
                    ?: entry
                val track = (wrapper["data"] as? JsonObject) ?: wrapper
                val title = track.string("name")?.trim().orEmpty()
                val uri = track.string("uri")
                    ?: wrapper.string("_uri")
                    ?: wrapper.string("uri").orEmpty()

                if (uri.startsWith("spotify:local:") || title.isBlank()) continue

                val artists = track["artists"]?.jsonObject
                    ?.get("items")?.jsonArray
                    .orEmpty()
                    .mapNotNull { artist ->
                        (artist as? JsonObject)
                            ?.get("profile")?.jsonObject
                            ?.string("name")
                            ?.trim()
                            ?.takeIf(String::isNotBlank)
                    }

                tracks += ExternalPlaylistTrack(title, artists)
                if (tracks.size > MAX_PLAYLIST_TRACKS) {
                    throw SpotifyImportException("This playlist is too large to import (maximum $MAX_PLAYLIST_TRACKS tracks).")
                }
            }

            rateLimitRetries = 0
            offset += items.size
            onProgress(tracks.size, totalCount)
            if (offset >= totalCount) return
        }

        throw SpotifyImportException("This playlist is too large to import (maximum $MAX_PLAYLIST_TRACKS tracks).")
    }

    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun Response.readBodyLimited(maxBytes: Int): String {
        val responseBody = body ?: throw SpotifyImportException("Spotify returned an empty response.")
        val contentLength = responseBody.contentLength()
        if (contentLength > maxBytes) {
            throw SpotifyImportException("Spotify's response was too large to import safely.")
        }

        responseBody.byteStream().use { input ->
            ByteArrayOutputStream().use { output ->
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > maxBytes) {
                        throw SpotifyImportException("Spotify's response was too large to import safely.")
                    }
                    output.write(buffer, 0, count)
                }
                return output.toString(StandardCharsets.UTF_8.name())
            }
        }
    }
}

internal class SpotifyImportException(
    message: String,
    cause: Throwable? = null,
) : IOException(message, cause)

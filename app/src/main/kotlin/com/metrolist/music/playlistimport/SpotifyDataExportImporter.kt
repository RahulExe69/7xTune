/**
 * 7xTune Project (C) 2026
 * Licensed under GPL-3.0.
 *
 * Imports the user's own Spotify Account Data export. This parser only reads files
 * explicitly selected by the user; it never connects to or scrapes Spotify services.
 */
package com.metrolist.music.playlistimport

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipInputStream

internal data class SpotifyExportTrack(
    val title: String,
    val artists: List<String>,
    val album: String? = null,
)

internal data class SpotifyExportPlaylist(
    val name: String,
    val tracks: List<SpotifyExportTrack>,
    val lastModifiedDate: String? = null,
)

internal object SpotifyDataExportImporter {
    private const val MAX_JSON_ENTRY_BYTES = 8 * 1024 * 1024
    private const val MAX_TOTAL_JSON_BYTES = 64 * 1024 * 1024
    private const val MAX_TOTAL_ARCHIVE_BYTES = 128L * 1024 * 1024
    private const val MAX_PLAYLIST_FILES = 200
    private const val MAX_PLAYLISTS = 1_000
    private const val MAX_TRACKS_PER_PLAYLIST = 10_000

    private val playlistFileName = Regex("""Playlist\d+\.json""", RegexOption.IGNORE_CASE)

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /**
     * Accepts either Spotify's account-data ZIP archive or an individual
     * PlaylistN.json / YourLibrary.json file.
     *
     * The caller owns [input] and should close it after this method returns.
     */
    @Throws(IOException::class)
    fun parse(input: InputStream, fileName: String): List<SpotifyExportPlaylist> {
        val buffered = if (input is BufferedInputStream) input else BufferedInputStream(input)
        buffered.mark(4)
        val signature = ByteArray(4)
        val bytesRead = buffered.read(signature)
        buffered.reset()

        val lowerName = fileName.lowercase(Locale.ROOT)
        val isZip = lowerName.endsWith(".zip") ||
            (bytesRead >= 2 && signature[0] == 'P'.code.toByte() && signature[1] == 'K'.code.toByte())

        return if (isZip) {
            parseArchive(buffered)
        } else {
            val content = readLimited(buffered, MAX_JSON_ENTRY_BYTES)
            parseJsonDocument(
                text = String(content, StandardCharsets.UTF_8),
                fileName = fileName,
            )
        }
    }

    private fun parseArchive(input: InputStream): List<SpotifyExportPlaylist> {
        val playlists = mutableListOf<SpotifyExportPlaylist>()
        var playlistFilesRead = 0
        var totalJsonBytes = 0L
        var totalArchiveBytes = 0L
        var foundSupportedFile = false

        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory) {
                    zip.closeEntry()
                    continue
                }

                val baseName = entry.name.substringAfterLast('/').substringAfterLast('\\')
                val isPlaylistFile = playlistFileName.matches(baseName)
                val isLibraryFile = baseName.equals("YourLibrary.json", ignoreCase = true)

                if (!isPlaylistFile && !isLibraryFile) {
                    totalArchiveBytes += discardEntry(zip, MAX_TOTAL_ARCHIVE_BYTES - totalArchiveBytes)
                    if (totalArchiveBytes > MAX_TOTAL_ARCHIVE_BYTES) {
                        throw IOException("The selected ZIP expands beyond the safe import limit.")
                    }
                    zip.closeEntry()
                    continue
                }

                foundSupportedFile = true
                if (isPlaylistFile) {
                    playlistFilesRead++
                    if (playlistFilesRead > MAX_PLAYLIST_FILES) {
                        throw IOException("The Spotify export contains too many playlist files to import safely.")
                    }
                }

                val bytes = readLimited(zip, MAX_JSON_ENTRY_BYTES)
                totalJsonBytes += bytes.size
                totalArchiveBytes += bytes.size
                if (totalJsonBytes > MAX_TOTAL_JSON_BYTES) {
                    throw IOException("The Spotify playlist data is too large to import in one pass.")
                }
                if (totalArchiveBytes > MAX_TOTAL_ARCHIVE_BYTES) {
                    throw IOException("The selected ZIP expands beyond the safe import limit.")
                }

                val parsed = parseJsonDocument(
                    text = String(bytes, StandardCharsets.UTF_8),
                    fileName = baseName,
                )
                playlists += parsed
                if (playlists.size > MAX_PLAYLISTS) {
                    throw IOException("The Spotify export contains too many playlists to import safely.")
                }
                zip.closeEntry()
            }
        }

        if (!foundSupportedFile) {
            throw IOException(
                "No Playlist*.json or YourLibrary.json files were found. Choose Spotify's Account Data ZIP, not the Extended Streaming History export.",
            )
        }

        return playlists.filter { it.tracks.isNotEmpty() }
    }

    private fun parseJsonDocument(
        text: String,
        fileName: String,
    ): List<SpotifyExportPlaylist> {
        val root = runCatching { json.parseToJsonElement(text) }
            .getOrElse { throw IOException("The selected Spotify JSON file is invalid.", it) }

        val baseName = fileName.substringAfterLast('/').substringAfterLast('\\')
        val rootObject = root as? JsonObject
            ?: throw IOException("The selected Spotify JSON file has an unsupported structure.")

        if (baseName.equals("YourLibrary.json", ignoreCase = true)) {
            return parseLibrary(rootObject)
        }

        val playlists = rootObject["playlists"] as? JsonArray
        if (playlists != null) {
            if (playlists.size > MAX_PLAYLISTS) {
                throw IOException("The Spotify export contains too many playlists to import safely.")
            }
            return playlists.mapIndexedNotNull { index, element ->
                val playlist = element as? JsonObject ?: return@mapIndexedNotNull null
                parsePlaylist(playlist, fallbackName = "Spotify playlist ${index + 1}")
            }
        }

        // Some exports and third-party Spotify data tools provide one playlist
        // object per JSON file instead of wrapping it in a "playlists" array.
        if (rootObject["items"] is JsonArray && rootObject["name"] != null) {
            return listOfNotNull(parsePlaylist(rootObject, fallbackName = baseName.removeSuffix(".json")))
        }

        // A standalone YourLibrary-like JSON file can be renamed by the file
        // provider, so recognize its tracks-only signature as a final fallback.
        if (rootObject["tracks"] is JsonArray) {
            return parseLibrary(rootObject)
        }

        throw IOException("No Spotify playlists or saved tracks were found in this JSON file.")
    }

    private fun parsePlaylist(
        playlist: JsonObject,
        fallbackName: String,
    ): SpotifyExportPlaylist? {
        val name = playlist.string("name")
            ?.trim()
            ?.takeIf(String::isNotBlank)
            ?: fallbackName.takeIf(String::isNotBlank)
            ?: "Imported Spotify playlist"

        val items = playlist["items"] as? JsonArray ?: return null
        val tracks = items.mapNotNull(::parsePlaylistItem)
        if (tracks.isEmpty()) return null
        if (tracks.size > MAX_TRACKS_PER_PLAYLIST) {
            throw IOException("'$name' contains more than $MAX_TRACKS_PER_PLAYLIST tracks and is too large to import safely.")
        }

        return SpotifyExportPlaylist(
            name = name,
            tracks = tracks,
            lastModifiedDate = playlist.string("lastModifiedDate"),
        )
    }

    private fun parsePlaylistItem(element: JsonElement): SpotifyExportTrack? {
        val item = element as? JsonObject ?: return null
        // Podcast episodes and audiobooks are intentionally ignored here; this
        // first importer is for music playlists and routes tracks through song search.
        val track = item["track"] as? JsonObject ?: return null
        return parseTrackObject(track)
    }

    private fun parseLibrary(root: JsonObject): List<SpotifyExportPlaylist> {
        val tracksArray = root["tracks"] as? JsonArray ?: return emptyList()
        val tracks = tracksArray.mapNotNull { element ->
            val track = element as? JsonObject ?: return@mapNotNull null
            val title = track.string("track")?.trim()?.takeIf(String::isNotBlank)
                ?: track.string("trackName")?.trim()?.takeIf(String::isNotBlank)
                ?: return@mapNotNull null
            val artistNames = track.stringList("artist")
                .ifEmpty { track.stringList("artistName") }
            SpotifyExportTrack(
                title = title,
                artists = artistNames,
                album = track.string("album") ?: track.string("albumName"),
            )
        }

        if (tracks.isEmpty()) return emptyList()
        if (tracks.size > MAX_TRACKS_PER_PLAYLIST) {
            throw IOException("Spotify's saved tracks list exceeds the $MAX_TRACKS_PER_PLAYLIST track import limit.")
        }

        return listOf(
            SpotifyExportPlaylist(
                name = "Liked Songs",
                tracks = tracks,
            ),
        )
    }

    private fun parseTrackObject(track: JsonObject): SpotifyExportTrack? {
        val title = track.string("trackName")?.trim()?.takeIf(String::isNotBlank)
            ?: track.string("name")?.trim()?.takeIf(String::isNotBlank)
            ?: return null
        val artists = track.stringList("artistName")
            .ifEmpty { track.stringList("artist") }
            .ifEmpty { track.objectNameList("artists") }

        return SpotifyExportTrack(
            title = title,
            artists = artists,
            album = track.string("albumName") ?: track.string("album"),
        )
    }

    private fun JsonObject.string(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.stringList(key: String): List<String> {
        val value = this[key] ?: return emptyList()
        val names = when (value) {
            is JsonPrimitive -> value.contentOrNull
                ?.split(", ")
                .orEmpty()
            is JsonArray -> value.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            else -> emptyList()
        }
        return names.map(String::trim).filter(String::isNotBlank)
    }

    private fun JsonObject.objectNameList(key: String): List<String> =
        (this[key] as? JsonArray)
            ?.mapNotNull { (it as? JsonObject)?.string("name")?.trim()?.takeIf(String::isNotBlank) }
            .orEmpty()

    private fun discardEntry(input: InputStream, maxBytes: Long): Long {
        val buffer = ByteArray(8 * 1024)
        var total = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            if (total > maxBytes) {
                throw IOException("The selected ZIP expands beyond the safe import limit.")
            }
        }
        return total
    }

    private fun readLimited(input: InputStream, maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0

        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            if (total > maxBytes) {
                throw IOException("A Spotify export JSON file is larger than the safe import limit.")
            }
            output.write(buffer, 0, count)
        }

        return output.toByteArray()
    }
}

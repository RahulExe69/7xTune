/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.playback

import android.content.Context
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import android.net.ConnectivityManager
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.media3.database.DatabaseProvider
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertubex.extraction.ContentHints
import com.metrolist.music.constants.AudioQuality
import com.metrolist.music.constants.AudioQualityKey
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.db.entities.AlbumEntity
import com.metrolist.music.db.entities.FormatEntity
import com.metrolist.music.db.entities.Song
import com.metrolist.music.db.entities.SongEntity
import com.metrolist.music.di.DownloadCache
import com.metrolist.music.di.PlayerCache
import com.metrolist.music.R
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.utils.InnerTubeXPlayer
import com.metrolist.music.utils.enumPreference
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import timber.log.Timber
import java.io.IOException
import java.time.LocalDateTime
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Singleton
import com.metrolist.music.extensions.isUserLoggedIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Singleton
class DownloadUtil
@Inject
constructor(
    @ApplicationContext private val context: Context,
    val database: MusicDatabase,
    val databaseProvider: DatabaseProvider,
    @DownloadCache val downloadCache: Cache,
    @PlayerCache val playerCache: Cache,
) {
    private val TAG = "DownloadUtil"
    private val connectivityManager = context.getSystemService<ConnectivityManager>()!!
    private val audioQuality by enumPreference(context, AudioQualityKey, AudioQuality.AUTO)
    private val songUrlCache = StreamUrlCache()
    private val streamHttpClient =
        OkHttpClient.Builder()
            .proxy(YouTube.proxy)
            .proxyAuthenticator { _, response ->
                YouTube.proxyAuth?.let { auth ->
                    response.request.newBuilder()
                        .header("Proxy-Authorization", auth)
                        .build()
                } ?: response.request
            }
            .build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val downloadPreparations = Semaphore(3)
    private val audioFileExportPreparations = Semaphore(1)

    val downloads = MutableStateFlow<Map<String, Download>>(emptyMap())

    private val dataSourceFactory =
        ResolvingDataSource.Factory(
            CacheDataSource
                .Factory()
                .setCache(playerCache)
                .setCacheWriteDataSinkFactory(null)
                .setUpstreamDataSourceFactory(
                    OkHttpDataSource.Factory(streamHttpClient),
                ),
        ) { dataSpec ->
            val mediaId = dataSpec.key ?: error("No media id")
            val length = if (dataSpec.length >= 0) dataSpec.length else 1

            if (playerCache.isCached(mediaId, dataSpec.position, length)) {
                return@Factory dataSpec
            }

            songUrlCache[mediaId]?.let { cachedStream ->
                return@Factory dataSpec.withResolvedStream(cachedStream)
            }
            val cacheGeneration = songUrlCache.generation(mediaId)

            val playbackData = runBlocking(Dispatchers.IO) {
                val song = database.songEntity(mediaId)
                InnerTubeXPlayer.playerResponseForPlayback(
                    mediaId,
                    audioQuality = audioQuality,
                    connectivityManager = connectivityManager,
                    contentHints = ContentHints(
                        isExplicit = song?.explicit,
                        isUploaded = song?.isUploaded,
                    ),
                    allowBoundedRange = false,
                )
            }.getOrThrow()
            val format = playbackData.format

            val actualContentLength =
                format.contentLength?.takeIf { it > 0L } ?: run {
                    val request = okhttp3.Request.Builder()
                        .get()
                        .url(playbackData.streamUrl)
                        .apply {
                            playbackData.streamHeaders.forEach { (name, value) ->
                                header(name, value)
                            }
                        }
                        .header("Range", "bytes=0-0")
                        .build()
                    try {
                        streamHttpClient.newCall(request).execute().use { response ->
                            downloadContentLength(
                                statusCode = response.code,
                                contentRange = response.header("Content-Range"),
                                contentLength = response.header("Content-Length"),
                            )
                        }
                    } catch (_: IOException) {
                        null
                    }
                }

            database.query {
                if (actualContentLength != null) {
                    upsert(
                        FormatEntity(
                            id = mediaId,
                            itag = format.itag,
                            mimeType = format.mimeType.substringBefore(";"),
                            codecs =
                                format.mimeType
                                    .substringAfter("codecs=", missingDelimiterValue = "")
                                    .substringBefore(";")
                                    .trim()
                                    .removeSurrounding("\""),
                            bitrate = format.bitrate,
                            sampleRate = format.audioSampleRate,
                            contentLength = actualContentLength,
                            loudnessDb = playbackData.audioConfig?.loudnessDb,
                            perceptualLoudnessDb = playbackData.audioConfig?.perceptualLoudnessDb,
                            playbackUrl = playbackData.playbackTracking?.videostatsPlaybackUrl?.baseUrl
                        ),
                    )
                } else {
                    deleteFormat(mediaId)
                }

                // Metadata registration only — dateDownload is intentionally NOT set here.
                // It belongs solely to onDownloadChanged()'s STATE_COMPLETED branch below,
                // which only fires once the download has actually finished. Setting it here
                // (at URL-resolve time, i.e. the moment the download merely *starts*) would
                // mark the song as "cached" before a single byte is written.
                val existing = getSongByIdBlocking(mediaId)?.song
                val updatedSong = existing ?: SongEntity(
                    id = mediaId,
                    title = playbackData.videoDetails?.title ?: "Unknown",
                    duration = playbackData.videoDetails?.lengthSeconds?.toIntOrNull() ?: 0,
                    thumbnailUrl = playbackData.videoDetails?.thumbnail?.thumbnails?.lastOrNull()?.url,
                    dateDownload = null,
                    isDownloaded = false
                )

                upsert(updatedSong)
            }

            // googlevideo throttles unbounded requests to roughly playback speed; a range param covering
            // the whole file lets the download run at full speed.
            val streamUrl =
                if (actualContentLength != null && "&range=" !in playbackData.streamUrl) {
                    "${playbackData.streamUrl}&range=0-${actualContentLength - 1}"
                } else {
                    playbackData.streamUrl
                }

            songUrlCache.put(
                mediaId = mediaId,
                url = streamUrl,
                requestHeaders = playbackData.streamHeaders,
                clientName = playbackData.streamClient,
                expiresInSeconds = playbackData.streamExpiresInSeconds,
                requireBoundedRange = playbackData.requireBoundedRange,
                rangeChunkSizeBytes = playbackData.rangeChunkSizeBytes,
                useRangeChunks = playbackData.useRangeChunks,
                expectedGeneration = cacheGeneration,
            )
            dataSpec.withResolvedStream(
                CachedStreamUrl(
                    url = streamUrl,
                    requestHeaders = playbackData.streamHeaders,
                    clientName = playbackData.streamClient,
                    requireBoundedRange = playbackData.requireBoundedRange,
                    rangeChunkSizeBytes = playbackData.rangeChunkSizeBytes,
                    useRangeChunks = playbackData.useRangeChunks,
                ),
            )
        }

    val downloadNotificationHelper =
        DownloadNotificationHelper(context, ExoDownloadService.CHANNEL_ID)

    @OptIn(DelicateCoroutinesApi::class)
    val downloadManager: DownloadManager =
        DownloadManager(
            context,
            databaseProvider,
            downloadCache,
            dataSourceFactory,
            Executor(Runnable::run)
        ).apply {
            maxParallelDownloads = 3
            addListener(
                object : DownloadManager.Listener {
                    override fun onDownloadChanged(
                        downloadManager: DownloadManager,
                        download: Download,
                        finalException: Exception?,
                    ) {
                        if (download.state == Download.STATE_FAILED && finalException.isExpiredStreamError()) {
                            songUrlCache.invalidate(download.request.id)
                        }

                        downloads.update { map ->
                            map.toMutableMap().apply {
                                set(download.request.id, download)
                            }
                        }

                        scope.launch {
                            when (download.state) {
                                Download.STATE_COMPLETED -> {
                                    removeFromPlayerCache(download.request.id)
                                    database.updateDownloadedInfo(download.request.id, true, LocalDateTime.now())
                                }
                                Download.STATE_FAILED,
                                Download.STATE_STOPPED,
                                Download.STATE_REMOVING -> {
                                    database.updateDownloadedInfo(download.request.id, false, null)
                                }
                                else -> {
                                }
                            }
                        }
                    }

                    override fun onDownloadRemoved(
                        downloadManager: DownloadManager,
                        download: Download,
                    ) {
                        val downloadId = download.request.id
                        songUrlCache.invalidate(downloadId)

                        runCatching {
                            database.updateDownloadedInfo(downloadId, false, null)
                        }.onSuccess {
                            downloads.update { map ->
                                map.toMutableMap().apply {
                                    remove(downloadId)
                                }
                            }
                            Timber.tag(TAG).d("Successfully removed download $downloadId from in-memory map")
                        }.onFailure { error ->
                            Timber.tag(TAG).e(error, "Failed to update database for removed download $downloadId, keeping in-memory entry")
                        }
                    }
                }
            )
        }

    init {
        val result = mutableMapOf<String, Download>()
        downloadManager.downloadIndex.getDownloads().use { cursor ->
            while (cursor.moveToNext()) {
                result[cursor.download.request.id] = cursor.download
            }
        }
        downloads.value = result
        scope.launch {
            result.values
                .filter { it.state == Download.STATE_COMPLETED }
                .forEach { removeFromPlayerCache(it.request.id) }
        }
    }

    fun getDownload(songId: String): Flow<Download?> = downloads.map { it[songId] }

    fun download(song: Song) = download(song.toMediaMetadata())

    fun download(song: SongItem) = download(song.toMediaMetadata())

    fun download(mediaMetadata: MediaMetadata) {
        scope.launch {
            downloadPreparations.withPermit {
                if (!shouldPrepareDownload(downloads.value[mediaMetadata.id]?.state)) return@withPermit

                mediaMetadata.album?.let { album ->
                    if (database.albumEntity(album.id) == null) {
                        database.insert(
                            AlbumEntity(
                                id = album.id,
                                title = album.title,
                                thumbnailUrl = mediaMetadata.thumbnailUrl,
                                songCount = 0,
                                duration = 0,
                            ),
                        )
                    }
                }

                val existing = database.getSongByIdBlocking(mediaMetadata.id)
                if (existing == null) {
                    database.insert(mediaMetadata)
                } else {
                    database.update(
                        existing,
                        mediaMetadata,
                        overwriteTitle = false,
                        overwriteArtists = false,
                    )
                }

                if (!shouldPrepareDownload(downloadManager.downloadIndex.getDownload(mediaMetadata.id)?.state)) {
                    return@withPermit
                }

                val request =
                    DownloadRequest
                        .Builder(mediaMetadata.id, mediaMetadata.id.toUri())
                        .setCustomCacheKey(mediaMetadata.id)
                        .setData(mediaMetadata.title.toByteArray())
                        .build()
                DownloadService.sendAddDownload(
                    context,
                    ExoDownloadService::class.java,
                    request,
                    false,
                )

                val albumArtwork = database.getSongByIdBlocking(mediaMetadata.id)?.album?.thumbnailUrl
                downloadArtworkUrls(mediaMetadata.thumbnailUrl, albumArtwork).forEach { artworkUrl ->
                    runCatching {
                        context.imageLoader.execute(
                            ImageRequest
                                .Builder(context)
                                .data(artworkUrl)
                                .memoryCachePolicy(CachePolicy.DISABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .networkCachePolicy(CachePolicy.ENABLED)
                                .build(),
                        )
                    }
                }
            }
        }
    }

    /**
     * Exports a real audio file to the user's Downloads folder. This is deliberately
     * separate from [download], which stores media for in-app offline playback.
     */
    fun downloadAudioFile(mediaMetadata: MediaMetadata) {
        scope.launch {
            if (!context.isUserLoggedIn()) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, R.string.download_file_sign_in_required, Toast.LENGTH_LONG).show()
                }
                return@launch
            }

            withContext(Dispatchers.Main) {
                Toast.makeText(context, R.string.audio_file_downloading, Toast.LENGTH_SHORT).show()
            }

            try {
                val savedToPublicDownloads = audioFileExportPreparations.withPermit { saveAudioFile(mediaMetadata) }
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        if (savedToPublicDownloads) R.string.audio_file_saved else R.string.audio_file_saved_legacy,
                        Toast.LENGTH_LONG,
                    ).show()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Timber.tag(TAG).e(error, "Could not export audio file for ${mediaMetadata.id}")
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, R.string.audio_file_failed, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private suspend fun saveAudioFile(mediaMetadata: MediaMetadata): Boolean = withContext(Dispatchers.IO) {
        // Re-check the Account Center session at the point the export actually starts.
        check(context.isUserLoggedIn()) { "Sign in through Account Center to download audio files" }

        val song = database.songEntity(mediaMetadata.id)
        val playbackData = InnerTubeXPlayer.playerResponseForPlayback(
            videoId = mediaMetadata.id,
            audioQuality = audioQuality,
            connectivityManager = connectivityManager,
            contentHints = ContentHints(
                isExplicit = song?.explicit,
                isUploaded = song?.isUploaded,
            ),
            allowBoundedRange = false,
        ).getOrThrow()

        val mimeType = playbackData.format.mimeType.substringBefore(';').trim().ifBlank { "audio/mp4" }
        val extension = android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
            ?: when (mimeType.lowercase(Locale.ROOT)) {
                "audio/webm" -> "webm"
                "audio/ogg", "application/ogg" -> "ogg"
                "audio/mpeg" -> "mp3"
                else -> "m4a"
            }
        val safeBaseName = audioFileBaseName(mediaMetadata)
        val contentLength = playbackData.format.contentLength?.takeIf { it > 0L } ?: run {
            val request = okhttp3.Request.Builder()
                .get()
                .url(playbackData.streamUrl)
                .apply {
                    playbackData.streamHeaders.forEach { (name, value) -> header(name, value) }
                }
                .header("Range", "bytes=0-0")
                .build()
            try {
                streamHttpClient.newCall(request).execute().use { response ->
                    downloadContentLength(
                        statusCode = response.code,
                        contentRange = response.header("Content-Range"),
                        contentLength = response.header("Content-Length"),
                    )
                }
            } catch (_: IOException) {
                null
            }
        }

        val streamUrl = if (contentLength != null && "&range=" !in playbackData.streamUrl) {
            "${playbackData.streamUrl}&range=0-${contentLength - 1}"
        } else {
            playbackData.streamUrl
        }
        val request = okhttp3.Request.Builder()
            .get()
            .url(streamUrl)
            .apply {
                playbackData.streamHeaders.forEach { (name, value) -> header(name, value) }
            }
            .build()

        val publicDownloads = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/7x/7xTune"
        val legacyDirectory = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?.let { File(it, "7x/7xTune") }
        if (!publicDownloads) {
            val directory = requireNotNull(legacyDirectory) { "App-specific downloads storage is unavailable" }
            if (!directory.exists() && !directory.mkdirs() && !directory.isDirectory) {
                throw IOException("Could not create the app's download folder")
            }
        }

        val displayName = if (publicDownloads) {
            uniquePublicAudioFileName("$safeBaseName.$extension", relativePath)
        } else {
            uniqueLegacyAudioFileName(
                "$safeBaseName.$extension",
                requireNotNull(legacyDirectory) { "App-specific downloads storage is unavailable" },
            )
        }

        var insertedUri: android.net.Uri? = null
        var legacyFile: File? = null
        val notificationId = (mediaMetadata.id.hashCode() and 0x7fffffff).coerceAtLeast(1)
        try {
            streamHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Audio stream request failed with HTTP ${response.code}")
                }
                val body = response.body ?: throw IOException("Audio stream returned an empty response")
                val expectedLength = contentLength ?: body.contentLength().takeIf { it > 0L }

                val output = if (publicDownloads) {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                        put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                        put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                    insertedUri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: throw IOException("MediaStore refused to create the output file")
                    context.contentResolver.openOutputStream(insertedUri!!, "w")
                        ?: throw IOException("Could not open the output file")
                } else {
                    legacyFile = File(
                        requireNotNull(legacyDirectory) { "App-specific downloads storage is unavailable" },
                        displayName,
                    )
                    legacyFile!!.outputStream()
                }

                updateAudioFileNotification(notificationId, mediaMetadata.title, 0, expectedLength == null)
                output.use { destination ->
                    body.byteStream().use { source ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var totalBytes = 0L
                        var lastNotificationAt = 0L
                        while (true) {
                            val count = source.read(buffer)
                            if (count < 0) break
                            destination.write(buffer, 0, count)
                            totalBytes += count
                            val now = System.currentTimeMillis()
                            if (now - lastNotificationAt >= 500L) {
                                val progress = expectedLength?.takeIf { it > 0L }
                                    ?.let { ((totalBytes * 100L) / it).toInt().coerceIn(0, 99) }
                                updateAudioFileNotification(
                                    notificationId,
                                    mediaMetadata.title,
                                    progress,
                                    expectedLength == null,
                                )
                                lastNotificationAt = now
                            }
                        }
                        if (totalBytes == 0L) throw IOException("Audio stream returned no data")
                        destination.flush()
                    }
                }
            }

            insertedUri?.let { uri ->
                val values = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                context.contentResolver.update(uri, values, null, null)
            }
            updateAudioFileNotification(notificationId, mediaMetadata.title, 100, false, completed = true)
            publicDownloads
        } catch (error: Exception) {
            insertedUri?.let { uri -> runCatching { context.contentResolver.delete(uri, null, null) } }
            legacyFile?.let { runCatching { it.delete() } }
            updateAudioFileNotification(notificationId, mediaMetadata.title, null, true, failed = true)
            throw error
        }
    }

    private fun audioFileBaseName(mediaMetadata: MediaMetadata): String {
        val artistNames = mediaMetadata.artists.map { it.name.trim() }.filter { it.isNotEmpty() }
        val rawName = if (artistNames.isEmpty()) mediaMetadata.title else "${artistNames.joinToString(", ")} - ${mediaMetadata.title}"
        return rawName
            .replace(Regex("[\\u0000-\\u001F<>:\"/\\\\|?*]"), "_")
            .trim()
            .trim('.')
            .take(140)
            .ifBlank { "7xTune audio" }
    }

    private fun uniquePublicAudioFileName(fileName: String, relativePath: String): String {
        val dot = fileName.lastIndexOf('.')
        val base = if (dot > 0) fileName.substring(0, dot) else fileName
        val extension = if (dot > 0) fileName.substring(dot) else ""
        var candidate = fileName
        var index = 2
        while (true) {
            val exists = runCatching {
                context.contentResolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
                    "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?",
                    arrayOf(candidate, relativePath),
                    null,
                )?.use { it.moveToFirst() } ?: false
            }.getOrDefault(false)
            if (!exists) return candidate
            candidate = "$base ($index)$extension"
            index++
        }
    }

    private fun uniqueLegacyAudioFileName(fileName: String, directory: File): String {
        val dot = fileName.lastIndexOf('.')
        val base = if (dot > 0) fileName.substring(0, dot) else fileName
        val extension = if (dot > 0) fileName.substring(dot) else ""
        var candidate = fileName
        var index = 2
        while (File(directory, candidate).exists()) {
            candidate = "$base ($index)$extension"
            index++
        }
        return candidate
    }

    private fun updateAudioFileNotification(
        notificationId: Int,
        title: String,
        progress: Int?,
        indeterminate: Boolean,
        completed: Boolean = false,
        failed: Boolean = false,
    ) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val channelId = "sevenx_audio_file_downloads"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.createNotificationChannel(
                android.app.NotificationChannel(
                    channelId,
                    context.getString(R.string.audio_downloads_notification_channel),
                    android.app.NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.Notification.Builder(context, channelId)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(context)
        }
        builder
            .setSmallIcon(R.drawable.download)
            .setContentTitle(title)
            .setContentText(
                when {
                    completed -> context.getString(R.string.audio_file_saved)
                    failed -> context.getString(R.string.audio_file_failed)
                    progress != null -> context.getString(R.string.audio_file_progress, progress)
                    else -> context.getString(R.string.audio_file_downloading)
                },
            )
            .setOngoing(!completed && !failed)
            .setOnlyAlertOnce(true)
            .setAutoCancel(completed || failed)
        if (completed || failed) {
            builder.setProgress(0, 0, false)
        } else {
            builder.setProgress(100, progress ?: 0, indeterminate)
        }
        runCatching { notificationManager.notify(notificationId, builder.build()) }
    }

    fun download(songId: String) {
        scope.launch {
            database.getSongByIdBlocking(songId)?.let { song ->
                download(song)
            }
        }
    }

    fun release() {
        scope.cancel()
    }

    private fun removeFromPlayerCache(songId: String) {
        runCatching { playerCache.removeResource(songId) }
            .onFailure { Timber.tag(TAG).w(it, "Failed to remove downloaded song $songId from player cache") }
    }

    private fun Throwable?.isExpiredStreamError(): Boolean {
        var current = this
        while (current != null) {
            if (current is HttpDataSource.InvalidResponseCodeException &&
                (current.responseCode == 403 || current.responseCode == 410 || current.responseCode == 416)
            ) {
                return true
            }
            current = current.cause
        }
        return false
    }
}

internal fun shouldPrepareDownload(downloadState: Int?): Boolean = downloadState != Download.STATE_COMPLETED

internal fun downloadArtworkUrls(
    songArtwork: String?,
    albumArtwork: String?,
): List<String> = listOfNotNull(songArtwork, albumArtwork).filter(String::isNotBlank).distinct()

internal fun downloadContentLength(
    statusCode: Int,
    contentRange: String?,
    contentLength: String?,
): Long? {
    val rangePattern =
        when (statusCode) {
            206 -> PARTIAL_CONTENT_RANGE
            416 -> UNSATISFIED_CONTENT_RANGE
            else -> null
        }
    if (rangePattern != null) {
        return contentRange
            ?.trim()
            ?.let(rangePattern::matchEntire)
            ?.groupValues
            ?.get(1)
            ?.toLongOrNull()
            ?.takeIf { it > 0L }
    }
    return if (statusCode == 200) contentLength?.toLongOrNull()?.takeIf { it > 0L } else null
}

private val PARTIAL_CONTENT_RANGE = Regex("""bytes\s+0-0/(\d+)""", RegexOption.IGNORE_CASE)
private val UNSATISFIED_CONTENT_RANGE = Regex("""bytes\s+\*/(\d+)""", RegexOption.IGNORE_CASE)

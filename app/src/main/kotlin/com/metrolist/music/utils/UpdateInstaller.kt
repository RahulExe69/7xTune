package com.metrolist.music.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest

object UpdateInstaller {
    private const val UPDATE_FILE_NAME = "7xtune-update.apk"

    internal fun verifySha256(expectedSha256: String, actualSha256: String) {
        check(expectedSha256.matches(Regex("(?i)[0-9a-f]{64}"))) {
            "Update SHA-256 digest is missing or invalid"
        }
        check(actualSha256.equals(expectedSha256, ignoreCase = true)) {
            "Downloaded APK SHA-256 verification failed"
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        downloadUrl: String,
        expectedSha256: String,
        onProgress: (Int) -> Unit = {},
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                check(expectedSha256.matches(Regex("(?i)[0-9a-f]{64}"))) {
                    "Update SHA-256 digest is missing or invalid"
                }

                val uri = URI(downloadUrl)
                check(uri.scheme.equals("https", ignoreCase = true)) {
                    "Update URL must use HTTPS"
                }

                val host = uri.host?.lowercase()
                check(
                    host == "github.com" ||
                        host == "objects.githubusercontent.com",
                ) {
                    "Update URL is not a trusted GitHub download"
                }

                val target = File(context.cacheDir, UPDATE_FILE_NAME)
                if (target.exists()) target.delete()
                val digest = MessageDigest.getInstance("SHA-256")

                val connection = (uri.toURL().openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15_000
                    readTimeout = 60_000
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/vnd.android.package-archive")
                    setRequestProperty("User-Agent", "7xTune-Updater")
                }

                try {
                    check(connection.responseCode in 200..299) {
                        "Update download failed with HTTP ${connection.responseCode}"
                    }

                    val total = connection.contentLengthLong
                    var downloaded = 0L
                    var lastReported = -1

                    connection.inputStream.use { input ->
                        target.outputStream().use { output ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            while (true) {
                                val count = input.read(buffer)
                                if (count == -1) break
                                digest.update(buffer, 0, count)
                                output.write(buffer, 0, count)
                                downloaded += count

                                if (total > 0L) {
                                    val percent = ((downloaded * 100L) / total)
                                        .toInt()
                                        .coerceIn(0, 100)
                                    if (percent != lastReported) {
                                        lastReported = percent
                                        withContext(Dispatchers.Main) {
                                            onProgress(percent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } finally {
                    connection.disconnect()
                }

                check(target.isFile && target.length() > 0L) {
                    "Downloaded APK is empty"
                }

                val actualSha256 = digest.digest().joinToString("") {
                    it.toUByte().toString(16).padStart(2, '0')
                }
                verifySha256(expectedSha256, actualSha256)

                val apkUri: Uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.FileProvider",
                    target,
                )

                withContext(Dispatchers.Main) {
                    val installIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(
                            apkUri,
                            "application/vnd.android.package-archive",
                        )
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(installIntent)
                }
            }
        }
}

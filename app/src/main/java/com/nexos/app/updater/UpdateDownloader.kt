package com.nexos.app.updater

import android.content.Context
import com.nexos.app.updater.model.DownloadOutcome
import com.nexos.app.updater.model.DownloadProgress
import com.nexos.app.updater.model.DownloadResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class UpdateDownloader private constructor(private val context: Context) {
    @Volatile private var activeConnection: HttpURLConnection? = null

    suspend fun download(
        updateUrl: String,
        expectedSha256: String,
        onProgress: (DownloadProgress) -> Unit = {}
    ): DownloadOutcome = withContext(Dispatchers.IO) {
        if (!updateUrl.startsWith("https://")) {
            return@withContext DownloadOutcome(DownloadResult.FAILED, error = "APK URL must use HTTPS.")
        }
        if (!expectedSha256.matches(Regex("(?i)^[a-f0-9]{64}$"))) {
            return@withContext DownloadOutcome(DownloadResult.INTEGRITY_ERROR, error = "Invalid SHA-256 checksum in update manifest.")
        }

        val outputFile = File(context.cacheDir, "Nexos-update.apk")
        var connection: HttpURLConnection? = null
        try {
            val url = URL(updateUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                doInput = true
            }
            activeConnection = connection

            val responseCode = connection.responseCode
            if (!connection.url.protocol.equals("https", ignoreCase = true)) {
                return@withContext DownloadOutcome(DownloadResult.FAILED, error = "APK download redirected to an insecure URL.")
            }
            if (responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext DownloadOutcome(
                    DownloadResult.FAILED,
                    error = "Download failed: HTTP $responseCode"
                )
            }

            val totalBytes = connection.contentLengthLong
            if (totalBytes > MAX_DOWNLOAD_BYTES) {
                return@withContext DownloadOutcome(DownloadResult.FAILED, error = "APK exceeds the 1 GB safety limit.")
            }

            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            connection.inputStream.use { input ->
                outputFile.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        downloaded += count
                        if (downloaded > MAX_DOWNLOAD_BYTES) {
                            throw IllegalStateException("APK exceeds the 1 GB safety limit.")
                        }
                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                        onProgress(
                            DownloadProgress(
                                totalBytes = totalBytes,
                                downloadedBytes = downloaded,
                                percent = if (totalBytes > 0) (downloaded.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
                            )
                        )
                    }
                }
            }

            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (!actual.equals(expectedSha256, ignoreCase = true)) {
                outputFile.delete()
                DownloadOutcome(
                    DownloadResult.INTEGRITY_ERROR,
                    error = "Checksum mismatch: downloaded APK failed SHA-256 verification."
                )
            } else {
                DownloadOutcome(DownloadResult.SUCCESS, filePath = outputFile.absolutePath)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            outputFile.delete()
            throw e
        } catch (e: Exception) {
            outputFile.delete()
            DownloadOutcome(DownloadResult.FAILED, error = e.message ?: "Download error")
        } finally {
            activeConnection = null
            connection?.disconnect()
        }
    }

    fun cancel() {
        activeConnection?.disconnect()
    }

    companion object {
        private const val MAX_DOWNLOAD_BYTES = 1024L * 1024L * 1024L
        @Volatile private var instance: UpdateDownloader? = null

        fun get(context: Context): UpdateDownloader =
            instance ?: synchronized(this) {
                instance ?: UpdateDownloader(context.applicationContext).also { instance = it }
            }
    }
}

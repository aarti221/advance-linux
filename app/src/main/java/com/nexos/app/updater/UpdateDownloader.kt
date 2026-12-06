package com.nexos.app.updater

import android.content.Context
import android.os.Environment
import com.nexos.app.updater.model.DownloadOutcome
import com.nexos.app.updater.model.DownloadProgress
import com.nexos.app.updater.model.DownloadResult
import com.nexos.app.updater.model.UpdateManifest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class UpdateDownloader private constructor(
    private val context: Context
) {

    private var activeConnection: HttpURLConnection? = null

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
                doInput = true
            }
            activeConnection = connection

            val responseCode = connection.responseCode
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
            val buffer = ByteArray(8192)
            connection.inputStream.use { input ->
                outputFile.outputStream().use { out ->
                    var read: Int
                    while (true) {
                        read = input.read(buffer)
                        if (read == -1) break
                        out.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        out.flush()
                        onProgress(DownloadProgress(
                            totalBytes = totalBytes,
                            downloadedBytes = downloaded,
                            percent = if (totalBytes > 0) downloaded.toFloat() / totalBytes else 0f
                        ))
                    }
                }
            }

            val digestHex = digest.digest().joinToString("") { "%02x".format(it) }
            if (digestHex != expectedSha256) {
                outputFile.delete()
                return@withContext DownloadOutcome(DownloadResult.INTEGRITY_ERROR, error = "Checksum verification failed: download may be corrupted or tampered.")
            }

            DownloadOutcome(DownloadResult.SUCCESS, filePath = outputFile.absolutePath)
        } catch (e: Exception) {
            outputFile.delete()
            return@withContext DownloadOutcome(DownloadResult.FAILED, error = e.message ?: "Download error")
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

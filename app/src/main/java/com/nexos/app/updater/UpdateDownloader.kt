package com.nexos.app.updater

import android.content.Context
import android.os.Environment
import com.nexos.app.updater.model.DownloadOutcome
import com.nexos.app.updater.model.DownloadProgress
import com.nexos.app.updater.model.DownloadResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * UpdateDownloader — downloads an APK update and verifies its SHA-256 checksum.
 *
 * Downloads to the app's external cache directory (no special storage permission
 * needed on modern Android). Verifies SHA-256 against the manifest before
 * reporting success. The user then confirms installation via Android's
 * package installer (Intent.ACTION_VIEW with the APK file URI).
 *
 * Nexos never silently installs updates.
 */
class UpdateDownloader private constructor(
    private val context: Context,
    private val scope: CoroutineScope
) {

    private var currentJob: Job? = null

    /**
     * Download an update from the given URL.
     * Returns a DownloadOutcome with the result and file path.
     */
    suspend fun download(updateUrl: String, expectedSha256: String): DownloadOutcome {
        return withContext(Dispatchers.Default) {
            val cacheDir = context.getExternalCacheDir() ?: context.cacheDir
            val outputFile = File(cacheDir, "Nexos-update.apk")

            try {
                val url = URL(updateUrl)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 15000
                connection.readTimeout = 30000
                connection.doInput = true

                val responseCode = connection.responseCode
                if (responseCode != 200) {
                    connection.disconnect()
                    DownloadOutcome(
                        result = DownloadResult.FAILED,
                        error = "Download failed: HTTP $responseCode",
                    )
                } else {
                    val contentLength = connection.contentLength.toLong()
                    val inputStream = connection.inputStream
                    val downloaded = copyAndHash(inputStream, outputFile, contentLength)
                    connection.disconnect()

                    // Verify SHA-256
                    val actualSha256 = sha256File(outputFile)
                    if (actualSha256 != expectedSha256) {
                        outputFile.delete()
                        DownloadOutcome(
                            result = DownloadResult.INTEGRITY_ERROR,
                            error = "Checksum mismatch: download may be corrupted or tampered",
                        )
                    } else {
                        DownloadOutcome(
                            result = DownloadResult.SUCCESS,
                            filePath = outputFile.absolutePath,
                        )
                    }
                }
            } catch (e: Exception) {
                DownloadOutcome(
                    result = DownloadResult.FAILED,
                    error = e.message ?: "Download error",
                )
            }
        }
    }

    /**
     * Cancel any in-progress download.
     */
    fun cancel() {
        currentJob?.cancel()
    }

    // ── Private helpers ──
    private suspend fun copyAndHash(
        input: InputStream,
        output: File,
        totalBytes: Long
    ): DownloadProgress {
        var downloaded = 0L
        val buffer = ByteArray(8192)
        val digest = MessageDigest.getInstance("SHA-256")
        output.outputStream().use { out ->
            var read: Int
            while (read = input.read(buffer), read != -1) {
                out.write(buffer, 0, read)
                digest.update(buffer, 0, read)
                downloaded += read
            }
        }
        return DownloadProgress(
            totalBytes = totalBytes,
            downloadedBytes = downloaded,
            percent = if (totalBytes > 0) downloaded.toFloat() / totalBytes else 0f,
        )
    }

    private fun sha256File(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var read: Int
            while (read = input.read(buffer), read != -1) {
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        @Volatile private var instance: UpdateDownloader? = null
        fun get(context: Context): UpdateDownloader {
            return instance ?: synchronized(this) {
                instance ?: UpdateDownloader(
                    context.applicationContext,
                    CoroutineScope(Dispatchers.Main.immediate)
                ).also { instance = it }
            }
        }
    }
}

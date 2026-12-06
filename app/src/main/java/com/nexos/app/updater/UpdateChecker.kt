package com.nexos.app.updater

import android.content.Context
import com.nexos.app.updater.model.UpdateCheckResult
import com.nexos.app.updater.model.UpdateManifest
import com.nexos.app.updater.model.UpdateStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class UpdateChecker private constructor(
    private val updateBaseUrl: String,
    private val channel: String = "stable"
) {

    suspend fun checkForUpdates(currentVersionCode: Int): UpdateCheckResult =
        withContext(Dispatchers.IO) {
            if (updateBaseUrl.isBlank()) {
                return@withContext UpdateCheckResult(
                    status = UpdateStatus.ERROR,
                    manifest = null,
                    error = "Update source is not configured yet."
                )
            }

            var connection: HttpURLConnection? = null
            try {
                val manifestUrl = "${updateBaseUrl.trimEnd('/')}/${channel}.json"
                val url = URL(manifestUrl)
                require(url.protocol == "https") { "Update manifest must use HTTPS." }
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    doInput = true
                    setRequestProperty("Accept", "application/json")
                }

                val code = connection.responseCode
                if (code != HttpURLConnection.HTTP_OK) {
                    return@withContext UpdateCheckResult(
                        status = UpdateStatus.ERROR,
                        manifest = null,
                        error = "Manifest fetch failed: HTTP $code"
                    )
                }

                val json = connection.inputStream.bufferedReader().use { it.readText() }
                val manifest = parseManifest(json)
                    ?: return@withContext UpdateCheckResult(
                        status = UpdateStatus.ERROR,
                        manifest = null,
                        error = "The update manifest is invalid or incomplete."
                    )

                if (manifest.versionCode <= 0 || manifest.versionName.isBlank() ||
                    manifest.downloadUrl.isBlank() || !manifest.downloadUrl.startsWith("https://") ||
                    !manifest.sha256.matches(Regex("(?i)^[a-f0-9]{64}$"))
                ) {
                    return@withContext UpdateCheckResult(
                        status = UpdateStatus.ERROR,
                        manifest = null,
                        error = "The update manifest is missing a valid version, HTTPS APK URL, or SHA-256 checksum."
                    )
                }

                UpdateCheckResult(
                    status = if (manifest.versionCode > currentVersionCode) {
                        UpdateStatus.UPDATE_AVAILABLE
                    } else {
                        UpdateStatus.UP_TO_DATE
                    },
                    manifest = manifest,
                    error = null
                )
            } catch (e: Exception) {
                return@withContext UpdateCheckResult(
                    status = UpdateStatus.ERROR,
                    manifest = null,
                    error = "Update check failed: ${e.message}"
                )
            } finally {
                connection?.disconnect()
            }
        }

    private fun parseManifest(json: String): UpdateManifest? {
        return try {
            val versionCode = extractInt(json, "versionCode") ?: 0
            val versionName = extractString(json, "versionName") ?: "0.0.0"
            val downloadUrl = extractString(json, "downloadUrl") ?: ""
            val sha256 = extractString(json, "sha256") ?: ""
            val releaseNotes = extractString(json, "releaseNotes") ?: ""
            val channel = extractString(json, "channel") ?: "stable"

            UpdateManifest(
                versionCode = versionCode,
                versionName = versionName,
                downloadUrl = downloadUrl,
                sha256 = sha256,
                releaseNotes = releaseNotes,
                channel = channel,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun extractInt(json: String, key: String): Int? {
        val pattern = "\"$key\"\\s*:\\s*(\\d+)".toRegex()
        val match = pattern.find(json)
        return match?.groupValues?.get(1)?.toIntOrNull()
    }

    private fun extractString(json: String, key: String): String? {
        val pattern = "\"$key\"\\s*:\\s*\"([^\"]*)\"".toRegex()
        val match = pattern.find(json)
        return match?.groupValues?.get(1)
    }

    companion object {
        @Volatile private var instance: UpdateChecker? = null

        fun get(context: Context, updateBaseUrl: String, channel: String = "stable"): UpdateChecker =
            instance ?: synchronized(this) {
                instance ?: UpdateChecker(updateBaseUrl, channel).also { instance = it }
            }
    }
}

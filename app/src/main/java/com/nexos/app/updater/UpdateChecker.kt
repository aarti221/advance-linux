package com.nexos.app.updater

import android.content.Context
import com.nexos.app.updater.model.UpdateCheckResult
import com.nexos.app.updater.model.UpdateManifest
import com.nexos.app.updater.model.UpdateStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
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
                if (!connection.url.protocol.equals("https", ignoreCase = true)) {
                    return@withContext UpdateCheckResult(
                        status = UpdateStatus.ERROR,
                        manifest = null,
                        error = "Manifest request redirected to an insecure URL."
                    )
                }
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
                    manifest = manifest
                )
            } catch (e: Exception) {
                UpdateCheckResult(
                    status = UpdateStatus.ERROR,
                    manifest = null,
                    error = e.message ?: "Unknown update-check error"
                )
            } finally {
                connection?.disconnect()
            }
        }

    private fun parseManifest(json: String): UpdateManifest? = try {
        val obj = JSONObject(json)
        UpdateManifest(
            versionCode = obj.optInt("versionCode", 0),
            versionName = obj.optString("versionName", ""),
            downloadUrl = obj.optString("downloadUrl", ""),
            sha256 = obj.optString("sha256", ""),
            releaseNotes = obj.optString("releaseNotes", ""),
            minSupportedVersionCode = obj.optInt("minSupportedVersionCode", 1),
            publishedAt = obj.optString("publishedAt", ""),
            channel = obj.optString("channel", "stable")
        )
    } catch (_: Exception) {
        null
    }

    companion object {
        @Volatile private var instance: UpdateChecker? = null

        fun get(context: Context, updateBaseUrl: String, channel: String = "stable"): UpdateChecker {
            // Do not retain an Activity context; this class currently needs no Context.
            context.applicationContext
            return synchronized(this) {
                val existing = instance
                if (existing != null && existing.updateBaseUrl == updateBaseUrl &&
                    existing.channel == channel
                ) existing else UpdateChecker(updateBaseUrl, channel).also { instance = it }
            }
        }
    }
}

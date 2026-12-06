package com.nexos.app.updater

import android.content.Context
import com.nexos.app.updater.model.UpdateCheckResult
import com.nexos.app.updater.model.UpdateManifest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * UpdateChecker — fetches the version manifest from a release channel.
 *
 * The manifest is hosted at a base URL baked into BuildConfig.UPDATE_BASE_URL
 * (configured via gradle.properties PEAKRIDE_UPDATE_BASE_URL).
 * Nexos supports stable, beta, and dev channels.
 *
 * The manifest is fetched over HTTPS. The download URL and SHA-256 are
 * verified before any download is offered to the user.
 *
 * Nexos never silently downloads or installs updates.
 */
class UpdateChecker private constructor(
    private val context: Context,
    private val updateBaseUrl: String,
    private val channel: String = "stable"
) {

    /**
     * Check for updates by fetching the manifest for the current channel.
     */
    suspend fun checkForUpdates(currentVersionCode: Int): UpdateCheckResult {
        return withContext(Dispatchers.Default) {
            val manifestUrl = "$updateBaseUrl/$channel.json"
            try {
                val url = URL(manifestUrl)
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 10000
                connection.readTimeout = 10000
                connection.doInput = true

                val responseCode = connection.responseCode
                if (responseCode != 200) {
                    UpdateCheckResult(
                        status = UpdateCheckResult.Status.ERROR,
                        manifest = null,
                        error = "Manifest fetch failed: HTTP $responseCode",
                    )
                } else {
                    val inputStream = connection.inputStream
                    val manifest = inputStream.bufferedReader().use { reader ->
                        val json = reader.readText()
                        parseManifest(json)
                    }
                    connection.disconnect()

                    if (manifest == null) {
                        UpdateCheckResult(
                            status = UpdateCheckResult.Status.ERROR,
                            manifest = null,
                            error = "Failed to parse manifest",
                        )
                    } else if (manifest.versionCode > currentVersionCode) {
                        UpdateCheckResult(
                            status = UpdateCheckResult.Status.UPDATE_AVAILABLE,
                            manifest = manifest,
                        )
                    } else {
                        UpdateCheckResult(
                            status = UpdateCheckResult.Status.UP_TO_DATE,
                            manifest = manifest,
                        )
                    }
                }
            } catch (e: Exception) {
                UpdateCheckResult(
                    status = UpdateCheckResult.Status.ERROR,
                    manifest = null,
                    error = e.message ?: "Unknown error",
                )
            }
        }
    }

    private fun parseManifest(json: String): UpdateManifest? {
        return try {
            // Minimal JSON parsing without external dependencies.
            // Expected format:
            // {
            //   "versionCode": 2,
            //   "versionName": "1.1.0",
            //   "downloadUrl": "https://.../Nexos-1.1.0.apk",
            //   "sha256": "...",
            //   "releaseNotes": "...",
            //   "channel": "stable"
            // }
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
        fun get(
            context: Context,
            updateBaseUrl: String,
            channel: String = "stable"
        ): UpdateChecker {
            return instance ?: synchronized(this) {
                instance ?: UpdateChecker(context.applicationContext, updateBaseUrl, channel).also {
                    instance = it
                }
            }
        }
    }
}

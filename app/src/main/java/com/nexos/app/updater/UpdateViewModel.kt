package com.nexos.app.updater

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexos.app.BuildConfig
import com.nexos.app.updater.model.DownloadOutcome
import com.nexos.app.updater.model.DownloadResult
import com.nexos.app.updater.model.UpdateCheckResult
import com.nexos.app.updater.model.UpdateManifest
import com.nexos.app.updater.model.UpdateStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/**
 * UpdateViewModel — manages update checking and download.
 *
 * Flow:
 *  1. User taps "Check for Updates" (or auto-check runs)
 *   2. UpdateChecker fetches manifest from GitHub Releases
 *   3. If update available, show release notes + download button
 *  4. User taps Download → UpdateDownloader downloads APK + verifies SHA-256
 *  5. On success, prompt user to install via Android package installer
 *
 * Nexos never silently downloads or installs updates.
 */
class UpdateViewModel private constructor(
    private val context: Context,
    private val checker: UpdateChecker,
    private val downloader: UpdateDownloader
) : ViewModel() {

    private val _status = MutableStateFlow(UpdateStatus.UNCHECKED)
    val status: StateFlow<UpdateStatus> = _status.asStateFlow()

    private val _manifest = MutableStateFlow<UpdateManifest?>(null)
    val manifest: StateFlow<UpdateManifest?> = _manifest.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _isChecking = MutableStateFlow(false)
    val isChecking: StateFlow<Boolean> = _isChecking.asStateFlow()

    private val _isDownloading = MutableStateFlow(false)
    val isDownloading: StateFlow<Boolean> = _isDownloading.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Float>(0f)
    val downloadProgress: StateFlow<Float> = _downloadProgress.asStateFlow()

    private var downloadJob: Job? = null

    init {
        // Check for updates on init if auto-check enabled
        // (Auto-check preference is read in the screen)
    }

    /**
     * Check for updates against the manifest.
     */
    fun checkForUpdates(currentVersionCode: Int) {
        viewModelScope.launch {
            _isChecking.value = true
            _error.value = null
            try {
                val result = checker.checkForUpdates(currentVersionCode)
                _status.value = result.status
                _manifest.value = result.manifest
                _error.value = result.error
            } catch (e: Exception) {
                _status.value = UpdateStatus.ERROR
                _error.value = e.message ?: "Update check failed"
            } finally {
                _isChecking.value = false
            }
        }
    }

    /**
     * Download the update APK.
     */
    fun downloadUpdate(manifest: UpdateManifest) {
        viewModelScope.launch {
            _isDownloading.value = true
            _error.value = null
            try {
                val outcome = downloader.download(manifest.downloadUrl, manifest.sha256) { progress ->
                    _downloadProgress.value = progress.percent
                }
                when (outcome.result) {
                    DownloadResult.SUCCESS -> {
                        val apkPath = outcome.filePath
                        val apkFile = apkPath?.let { File(it) }
                        if (apkFile != null && apkFile.isFile) {
                            // Prompt installation via Android package installer.
                            promptInstall(apkFile, manifest)
                        } else {
                            _error.value = "Download completed but the APK file could not be found."
                        }
                    }
                    DownloadResult.INTEGRITY_ERROR -> {
                        _error.value = outcome.error ?: "Checksum verification failed"
                    }
                    else -> {
                        _error.value = outcome.error ?: "Download failed"
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.message ?: "Download error"
            } finally {
                _isDownloading.value = false
                downloadJob = null
            }
        }
    }

    /**
     * Prompt the user to install the APK via Android's package installer.
     * This uses Intent.ACTION_VIEW with FileProvider — the user must confirm
     * installation in the system dialog.
     */
    private fun promptInstall(apkFile: java.io.File, manifest: UpdateManifest) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                apkFile
            )
            setDataAndType(uri, "application/vnd.android.package-archive")
        }

        // The calling Activity must start this intent for result.
        // Expose via a callback so the screen can launch it.
        onInstallReady?.invoke(intent, manifest)
    }

    /**
     * Callback set by the screen to launch the install intent.
     */
    var onInstallReady: ((Intent, UpdateManifest) -> Unit)? = null

    /**
     * Cancel any in-progress download.
     */
    fun cancelDownload() {
        downloader.cancel()
        downloadJob?.cancel()
        _isDownloading.value = false
    }

    companion object {
        fun create(
            context: Context,
            updateBaseUrl: String,
            channel: String = "stable"
        ): UpdateViewModel {
            val checker = UpdateChecker.get(context, updateBaseUrl, channel)
            val downloader = UpdateDownloader.get(context)
            return UpdateViewModel(context.applicationContext, checker, downloader)
        }
    }
}

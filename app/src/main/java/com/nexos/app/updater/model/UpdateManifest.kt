package com.nexos.app.updater.model

/**
 * UpdateManifest — version manifest hosted on a release channel (e.g. GitHub Releases).
 *
 * Nexos reads this manifest to check for updates. The manifest contains:
 *  - versionCode / versionName of the latest release
 *  - download URL for the APK asset
 *  - SHA-256 checksum for integrity verification
 *  - release notes
 *  - minimum supported version (for compatibility checks)
 *
 * The manifest is fetched over HTTPS and verified before any download.
 * Nexos never silently installs updates; the user always confirms via
 * Android's package installer flow.
 */
data class UpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val sha256: String,
    val releaseNotes: String,
    val minSupportedVersionCode: Int = 1,
    val publishedAt: String = "",
    val channel: String = "stable",
)

/**
 * Result of an update check.
 */
enum class UpdateStatus {
    UP_TO_DATE,
    UPDATE_AVAILABLE,
    UNCHECKED,
    ERROR,
}

/**
 * Update check result.
 */
data class UpdateCheckResult(
    val status: UpdateStatus,
    val manifest: UpdateManifest?,
    val error: String? = null,
)

/**
 * Download progress.
 */
data class DownloadProgress(
    val totalBytes: Long,
    val downloadedBytes: Long,
    val percent: Float,
)

/**
 * Download result.
 */
enum class DownloadResult {
    SUCCESS,
    FAILED,
    CANCELLED,
    INTEGRITY_ERROR,
}

data class DownloadOutcome(
    val result: DownloadResult,
    val filePath: String? = null,
    val error: String? = null,
)

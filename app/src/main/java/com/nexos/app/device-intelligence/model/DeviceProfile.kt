package com.nexos.app.deviceintelligence.model

/**
 * Provenance of a metric value.
 * Never display estimated as measured, never invent data.
 */
enum class DataProvenance {
    MEASURED,        // Directly measured by the app
    SYSTEM_REPORTED, // Reported by Android framework API
    ESTIMATED,       // Derived/approximated, labeled as such
    UNAVAILABLE      // Cannot be accessed on this device
}

/**
 * A single telemetry metric with its provenance and availability.
 */
data class TelemetryMetric<out T>(
    val value: T?,
    val provenance: DataProvenance,
    val available: Boolean = true,
    val reason: String? = null,
) {
    companion object {
        fun <T> measured(value: T) = TelemetryMetric(value, DataProvenance.MEASURED, true)
        fun <T> systemReported(value: T) = TelemetryMetric(value, DataProvenance.SYSTEM_REPORTED, true)
        fun <T> estimated(value: T) = TelemetryMetric(value, DataProvenance.ESTIMATED, true)

        /**
         * No value exists, so this is typed as TelemetryMetric<Nothing>, which is a
         * subtype of every TelemetryMetric<T> because the class is covariant.
         */
        fun unavailable(reason: String): TelemetryMetric<Nothing> =
            TelemetryMetric(null, DataProvenance.UNAVAILABLE, false, reason)
    }
}

/**
 * Thermal state as reported by Android.
 */
enum class ThermalState {
    NORMAL, WARM, HOT, CRITICAL, UNAVAILABLE
}

/**
 * Shizuku identity / access level.
 */
enum class ShizukuIdentity {
    NONE, SHELL, ROOT, UNAVAILABLE
}

/**
 * Complete device capability profile produced by the initial scan.
 * Saved locally; refreshed lightly on later launches.
 */
data class DeviceProfile(
    // System identification
    val manufacturer: TelemetryMetric<String>,
    val model: TelemetryMetric<String>,
    val androidVersion: TelemetryMetric<String>,
    val apiLevel: TelemetryMetric<Int>,
    val kernelVersion: TelemetryMetric<String>,

    // CPU
    val cpuCores: TelemetryMetric<Int>,
    val cpuArchitecture: TelemetryMetric<String>,
    val cpuMaxFrequencyMHz: TelemetryMetric<Long>,
    val cpuUsagePercent: TelemetryMetric<Float>,

    // GPU / graphics
    val gpuModel: TelemetryMetric<String>,
    val gpuVendor: TelemetryMetric<String>,
    val gpuUsagePercent: TelemetryMetric<Float>,
    val gpuMaxFrequencyMHz: TelemetryMetric<Long>,

    // RAM
    val ramTotalBytes: TelemetryMetric<Long>,
    val ramAvailableBytes: TelemetryMetric<Long>,
    val ramUsagePercent: TelemetryMetric<Float>,

    // Storage
    val storageTotalBytes: TelemetryMetric<Long>,
    val storageFreeBytes: TelemetryMetric<Long>,

    // Battery
    val batteryLevelPercent: TelemetryMetric<Int>,
    val batteryTemperatureCelsius: TelemetryMetric<Float>,
    val batteryCharging: TelemetryMetric<Boolean>,

    // Thermal
    val thermalState: TelemetryMetric<ThermalState>,
    val deviceTemperatureCelsius: TelemetryMetric<Float>,

    // Display
    val refreshRateHz: TelemetryMetric<Float>,
    val screenWidthPx: TelemetryMetric<Int>,
    val screenHeightPx: TelemetryMetric<Int>,
    val screenDensity: TelemetryMetric<Float>,

    // Background / process environment
    val backgroundProcessLimit: TelemetryMetric<Int>,
    val isLowRamDevice: TelemetryMetric<Boolean>,

    // Shizuku / privileged access
    val shizukuAvailable: TelemetryMetric<Boolean>,
    val shizukuConnected: TelemetryMetric<Boolean>,
    val shizukuIdentity: TelemetryMetric<ShizukuIdentity>,

    // Optimization capabilities
    val gameModeSupported: TelemetryMetric<Boolean>,
    val performanceHintSupported: TelemetryMetric<Boolean>,
    val refreshRateOverrideSupported: TelemetryMetric<Boolean>,

    // Metadata
    val scannedAtMillis: Long,
    val scanVersion: Int = 1,
)

/**
 * Recommended performance profile based on device capabilities.
 */
enum class RecommendedProfile {
    STANDARD, BALANCED, PERFORMANCE
}

fun DeviceProfile.recommendedProfile(): RecommendedProfile {
    return when {
        thermalState.value == ThermalState.CRITICAL ||
            deviceTemperatureCelsius.value != null && deviceTemperatureCelsius.value!! >= 45f ->
            RecommendedProfile.STANDARD
        ramAvailableBytes.value != null && ramAvailableBytes.value!! < 1_000_000_000L -> // < 1 GB free
            RecommendedProfile.STANDARD
        gameModeSupported.value == true || performanceHintSupported.value == true ->
            RecommendedProfile.BALANCED
        else -> RecommendedProfile.STANDARD
    }
}

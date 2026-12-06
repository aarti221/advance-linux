package com.nexos.app.monitoring.model

import com.nexos.app.deviceintelligence.model.DataProvenance

/**
 * A single live monitoring sample.
 * Every sample carries its provenance so the UI never mislabels estimated as measured.
 */
data class MonitoringMetric<out T>(
    val name: String,
    val value: T?,
    val unit: String?,
    val provenance: DataProvenance,
    val available: Boolean,
    val timestampMillis: Long,
    val reason: String? = null,
) {
    companion object {
        fun <T> measured(name: String, value: T, unit: String? = null) =
            MonitoringMetric(name, value, unit, DataProvenance.MEASURED, true, System.currentTimeMillis())

        fun <T> systemReported(name: String, value: T, unit: String? = null) =
            MonitoringMetric(name, value, unit, DataProvenance.SYSTEM_REPORTED, true, System.currentTimeMillis())

        fun <T> estimated(name: String, value: T, unit: String? = null) =
            MonitoringMetric(name, value, unit, DataProvenance.ESTIMATED, true, System.currentTimeMillis())

        /**
         * No value exists, so this is typed as MonitoringMetric<Nothing>, which is a
         * subtype of every MonitoringMetric<T> because the class is covariant.
         */
        fun unavailable(name: String, reason: String, unit: String? = null): MonitoringMetric<Nothing> =
            MonitoringMetric(name, null, unit, DataProvenance.UNAVAILABLE, false, System.currentTimeMillis(), reason)
    }
}

/**
 * A snapshot of all monitored metrics at one point in time.
 */
data class MonitoringSnapshot(
    val timestampMillis: Long,
    val cpuUsagePercent: MonitoringMetric<Float>,
    val perCoreCpu: List<MonitoringMetric<Float>>,
    val cpuFrequencyMHz: MonitoringMetric<Long>,
    val gpuUsagePercent: MonitoringMetric<Float>,
    val gpuFrequencyMHz: MonitoringMetric<Long>,
    val ramUsagePercent: MonitoringMetric<Float>,
    val ramUsedBytes: MonitoringMetric<Long>,
    val ramTotalBytes: MonitoringMetric<Long>,
    val batteryLevelPercent: MonitoringMetric<Int>,
    val batteryTemperatureCelsius: MonitoringMetric<Float>,
    val batteryCharging: MonitoringMetric<Boolean>,
    val thermalState: MonitoringMetric<String>,
    val deviceTemperatureCelsius: MonitoringMetric<Float>,
    val refreshRateHz: MonitoringMetric<Float>,
    val fps: MonitoringMetric<Float>,
    val frameTimeMs: MonitoringMetric<Float>,
)

/**
 * Sampling frequency modes for adaptive monitoring.
 */
enum class SamplingMode {
    IDLE,        // slow sampling when nothing is being monitored
    ACTIVE,      // normal sampling during an active gaming session
    INTENSIVE    // fast sampling when the dashboard/overlay is open
}

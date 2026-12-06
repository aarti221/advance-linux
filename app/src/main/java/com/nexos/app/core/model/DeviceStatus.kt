package com.nexos.app.core.model

/**
 * DeviceStatus — current device telemetry snapshot.
 * Every metric is nullable: unavailable metrics are reported as null, never invented.
 */
data class DeviceStatus(
    val cpuUsagePercent: Float? = null,
    val gpuUsagePercent: Float? = null,
    val ramUsedPercent: Float? = null,
    val temperatureCelsius: Float? = null,
    val refreshRateHz: Float? = null,
    val batteryPercent: Int? = null,
    val shizukuConnected: Boolean = false,
    val performanceMode: PerformanceMode = PerformanceMode.Standard,
    val lastUpdatedMillis: Long = System.currentTimeMillis(),
) {
    fun copyWith(
        cpuUsagePercent: Float? = this.cpuUsagePercent,
        gpuUsagePercent: Float? = this.gpuUsagePercent,
        ramUsedPercent: Float? = this.ramUsedPercent,
        temperatureCelsius: Float? = this.temperatureCelsius,
        refreshRateHz: Float? = this.refreshRateHz,
        batteryPercent: Int? = this.batteryPercent,
        shizukuConnected: Boolean = this.shizukuConnected,
        performanceMode: PerformanceMode = this.performanceMode,
    ): DeviceStatus = copy(
        cpuUsagePercent = cpuUsagePercent,
        gpuUsagePercent = gpuUsagePercent,
        ramUsedPercent = ramUsedPercent,
        temperatureCelsius = temperatureCelsius,
        refreshRateHz = refreshRateHz,
        batteryPercent = batteryPercent,
        shizukuConnected = shizukuConnected,
        performanceMode = performanceMode,
        lastUpdatedMillis = System.currentTimeMillis(),
    )

    companion object {
        fun initial() = DeviceStatus()
    }
}

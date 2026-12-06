package com.nexos.app.monitoring.samplers

import com.nexos.app.monitoring.model.MonitoringMetric
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * GpuSampler — attempts to read GPU utilization and frequency.
 *
 * Android does NOT provide a public API for GPU utilization of third-party apps.
 * GPU metrics require vendor-specific sysfs paths (e.g., Qualcomm kgsl, ARM Mali)
 * which may not be accessible due to SELinux or OEM restrictions.
 *
 * This sampler attempts common vendor paths but reports UNAVAILABLE if none
 * are accessible. GPU metrics are labeled as estimated when read from vendor
 * sysfs, and unavailable when no path works.
 *
 * Never display estimated GPU usage as measured.
 */
class GpuSampler private constructor() {

    private val gpuSysfsPaths = listOf(
        // Qualcomm kgsl
        "/sys/class/kgsl/kgsl-3d0/gpu_busy_percent",
        "/sys/class/kgsl/kgsl-3d0/gpu_util_percent",
        // ARM Mali (some devices)
        "/sys/class/mali0/device/gpu_busy",
        "/sys/class/mali0/device/utilization",
        // Generic
        "/sys/devices/platform/gpu.0/load",
    )

    private val gpuFreqPaths = listOf(
        "/sys/class/kgsl/kgsl-3d0/clock",
        "/sys/class/kgsl/kgsl-3d0/gpuclk",
        "/sys/class/devfreq/soc:qcom,kgsl-3d0/cur_freq",
        "/sys/class/devfreq/soc:qcom,kgsl-3d0/cur_freq",
    )

    /**
     * Sample GPU usage percent.
     * Returns estimated (vendor sysfs) or unavailable.
     * NEVER labeled as measured unless a verified public API is used.
     */
    suspend fun sampleGpuUsage(): MonitoringMetric<Float> {
        return withContext(Dispatchers.Default) {
            val value = tryGpuSysfs(gpuSysfsPaths)

            value?.let {
                // Vendor sysfs readings are estimates — not a standard Android API
                MonitoringMetric.estimated("gpu_usage_percent", it, "%")
            } ?: MonitoringMetric.unavailable(
                "gpu_usage_percent",
                "No public Android API; vendor sysfs not accessible",
                "%"
            )
        }
    }

    /**
     * Sample GPU frequency in MHz.
     * Returns estimated (vendor sysfs) or unavailable.
     */
    suspend fun sampleGpuFrequencyMHz(): MonitoringMetric<Long> {
        return withContext(Dispatchers.Default) {
            val value = tryGpuFreqSysfs(gpuFreqPaths)

            value?.let {
                MonitoringMetric.estimated("gpu_frequency_mhz", it, "MHz")
            } ?: MonitoringMetric.unavailable(
                "gpu_frequency_mhz",
                "No public Android API; vendor sysfs not accessible",
                "MHz"
            )
        }
    }

    // ── Private helpers ──
    private fun tryGpuSysfs(paths: List<String>): Float? {
        for (path in paths) {
            try {
                val content = java.io.File(path).bufferedReader().use { it.readText() }
                val trimmed = content.trim()
                // Some files contain multiple values; take the first number
                val firstNumber = trimmed.split(Regex("\\s+")).firstOrNull()?.toFloatOrNull()
                if (firstNumber != null) return firstNumber
            } catch (_: Exception) {
                // try next path
            }
        }
        return null
    }

    private fun tryGpuFreqSysfs(paths: List<String>): Long? {
        for (path in paths) {
            try {
                val content = java.io.File(path).bufferedReader().use { it.readText() }
                val trimmed = content.trim()
                val freqKhz = trimmed.split(Regex("\\s+")).firstOrNull()?.toLongOrNull()
                if (freqKhz != null) return freqKhz / 1000 // kHz to MHz
            } catch (_: Exception) {
                // try next path
            }
        }
        return null
    }

    companion object {
        @Volatile private var instance: GpuSampler? = null
        fun get(): GpuSampler {
            return instance ?: synchronized(this) {
                instance ?: GpuSampler().also { instance = it }
            }
        }
    }
}

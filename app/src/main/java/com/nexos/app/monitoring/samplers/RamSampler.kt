package com.nexos.app.monitoring.samplers

import android.app.ActivityManager
import android.content.Context
import com.nexos.app.monitoring.model.MonitoringMetric
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

/**
 * RamSampler — reads RAM usage from ActivityManager.MemoryInfo.
 * System-reported (Android framework), not directly measured from /proc.
 */
class RamSampler private constructor(
    private val activityManager: ActivityManager
) {

    /**
     * Sample RAM usage percent, used bytes, and total bytes.
     */
    suspend fun sampleRam(): MonitoringMetric<Float> {
        return withContext(Dispatchers.Default) {
            val memInfo = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memInfo)

            val total = memInfo.totalMem
            val available = memInfo.availMem
            val used = total - available
            val percent = if (total > 0) (used.toFloat() / total.toFloat()) * 100f else 0f

            MonitoringMetric.systemReported("ram_usage_percent", percent, "%")
        }
    }

    suspend fun sampleRamUsedBytes(): MonitoringMetric<Long> {
        return withContext(Dispatchers.Default) {
            val memInfo = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memInfo)
            val total = memInfo.totalMem
            val available = memInfo.availMem
            val used = total - available
            MonitoringMetric.systemReported("ram_used_bytes", used, "bytes")
        }
    }

    suspend fun sampleRamTotalBytes(): MonitoringMetric<Long> {
        return withContext(Dispatchers.Default) {
            val memInfo = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memInfo)
            MonitoringMetric.systemReported("ram_total_bytes", memInfo.totalMem, "bytes")
        }
    }

    companion object {
        @Volatile private var instance: RamSampler? = null
        fun get(context: android.content.Context): RamSampler {
            return instance ?: synchronized(this) {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                instance ?: RamSampler(am).also { instance = it }
            }
        }
    }
}

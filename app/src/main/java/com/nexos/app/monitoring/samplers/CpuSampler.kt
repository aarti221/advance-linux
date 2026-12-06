package com.nexos.app.monitoring.samplers

import com.nexos.app.monitoring.model.MonitoringMetric
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.FileReader

/**
 * CpuSampler — reads CPU utilization from /proc/stat.
 *
 * Reads /proc/stat twice with a short interval and computes utilization
 * from the difference in user/nice/system/idle/iowait/irq/softirq/steal/guest times.
 * All values are measured directly; nothing is estimated.
 *
 * /proc/stat is world-readable on Android, but some OEMs/SELinux policies
 * may restrict it — in that case the metric is reported as unavailable.
 */
class CpuSampler private constructor() {

    private var previousTotal: Long = 0
    private var previousIdle: Long = 0
    private var firstSample: Boolean = true

    /**
     * Sample overall CPU usage percent.
     * Returns measured value, or unavailable if /proc/stat cannot be read.
     */
    suspend fun sampleCpuUsage(): MonitoringMetric<Float> {
        return withContext(Dispatchers.Default) {
            val (total, idle) = readCpuTimes()
            val usage = if (firstSample) {
                // First sample: no previous to diff against; report unavailable until second sample
                firstSample = false
                previousTotal = total
                previousIdle = idle
                null
            } else {
                val totalDelta = total - previousTotal
                val idleDelta = idle - previousIdle
                previousTotal = total
                previousIdle = idle
                if (totalDelta <= 0) null
                else (1.0f - (idleDelta.toFloat() / totalDelta.toFloat())) * 100f
            }

            usage?.let {
                MonitoringMetric.measured("cpu_usage_percent", it, "%")
            } ?: MonitoringMetric.unavailable("cpu_usage_percent", "first sample or /proc/stat unreadable", "%")
        }
    }

    /**
     * Sample per-core CPU usage percent.
     * Returns one metric per core, or empty list if unavailable.
     */
    suspend fun samplePerCoreCpu(): List<MonitoringMetric<Float>> {
        return withContext(Dispatchers.Default) {
            val lines = readProcStatLines() ?: return@withContext emptyList()
            val results = mutableListOf<MonitoringMetric<Float>>()

            // Parse "cpu0", "cpu1", ... lines (skip the aggregate "cpu" line)
            for (line in lines) {
                if (!line.startsWith("cpu")) continue
                val parts = line.trim().split(Regex("\\s+"))
                if (parts.size < 5) continue
                val coreName = parts[0]
                if (coreName == "cpu") continue // aggregate line

                try {
                    val user = parts[1].toLong()
                    val nice = parts[2].toLong()
                    val system = parts[3].toLong()
                    val idle = parts[4].toLong()
                    val iowait = if (parts.size > 5) parts[5].toLong() else 0
                    val irq = if (parts.size > 6) parts[6].toLong() else 0
                    val softirq = if (parts.size > 7) parts[7].toLong() else 0
                    val steal = if (parts.size > 8) parts[8].toLong() else 0

                    val total = user + nice + system + idle + iowait + irq + softirq + steal
                    val totalIdle = idle + iowait

                    // Store previous per-core
                    val prev = previousPerCore[coreName]
                    val usage = if (prev == null) {
                        previousPerCore[coreName] = Pair(total, totalIdle)
                        null
                    } else {
                        val totalDelta = total - prev.first
                        val idleDelta = totalIdle - prev.second
                        previousPerCore[coreName] = Pair(total, totalIdle)
                        if (totalDelta <= 0) null
                        else (1.0f - (idleDelta.toFloat() / totalDelta.toFloat())) * 100f
                    }

                    usage?.let {
                        results.add(MonitoringMetric.measured("cpu_${coreName}_percent", it, "%"))
                    } ?: results.add(
                        MonitoringMetric.unavailable("cpu_${coreName}_percent", "insufficient samples", "%")
                    )
                } catch (_: NumberFormatException) {
                    // skip malformed lines
                }
            }
            results
        }
    }

    /**
     * Sample CPU frequency in MHz from sysfs.
     * May be unavailable on some OEMs/SELinux.
     */
    suspend fun sampleCpuFrequencyMHz(): MonitoringMetric<Long> {
        return withContext(Dispatchers.Default) {
            val freq = try {
                java.io.File("/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq")
                    .bufferedReader()
                    .use { it.readText() }
                    .trim()
                    .toLong() / 1000 // convert kHz to MHz
            } catch (_: Exception) {
                null
            }

            freq?.let {
                MonitoringMetric.measured("cpu_frequency_mhz", it, "MHz")
            } ?: MonitoringMetric.unavailable("cpu_frequency_mhz", "sysfs cpufreq not accessible", "MHz")
        }
    }

    // ── Private helpers ──
    private data class CpuTimes(val total: Long, val idle: Long)

    private fun readCpuTimes(): CpuTimes {
        val lines = readProcStatLines() ?: return CpuTimes(0, 0)
        val aggregate = lines.firstOrNull { it.startsWith("cpu ") } ?: return CpuTimes(0, 0)
        val parts = aggregate.trim().split(Regex("\\s+"))
        if (parts.size < 5) return CpuTimes(0, 0)

        val user = parts[1].toLongOrNull() ?: 0
        val nice = parts[2].toLongOrNull() ?: 0
        val system = parts[3].toLongOrNull() ?: 0
        val idle = parts[4].toLongOrNull() ?: 0
        val iowait = parts.getOrNull(5)?.toLongOrNull() ?: 0
        val irq = parts.getOrNull(6)?.toLongOrNull() ?: 0
        val softirq = parts.getOrNull(7)?.toLongOrNull() ?: 0
        val steal = parts.getOrNull(8)?.toLongOrNull() ?: 0
        val guest = parts.getOrNull(9)?.toLongOrNull() ?: 0
        val guestNice = parts.getOrNull(10)?.toLongOrNull() ?: 0

        val total = user + nice + system + idle + iowait + irq + softirq + steal + guest + guestNice
        val totalIdle = idle + iowait
        return CpuTimes(total, totalIdle)
    }

    private fun readProcStatLines(): List<String>? {
        return try {
            java.io.File("/proc/stat").bufferedReader().use { it.readLines() }
        } catch (_: Exception) {
            null
        }
    }

    private val previousPerCore = mutableMapOf<String, Pair<Long, Long>>()

    companion object {
        @Volatile private var instance: CpuSampler? = null
        fun get(): CpuSampler {
            return instance ?: synchronized(this) {
                instance ?: CpuSampler().also { instance = it }
            }
        }
    }
}

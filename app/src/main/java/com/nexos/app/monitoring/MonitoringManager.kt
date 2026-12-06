package com.nexos.app.monitoring

import android.content.Context
import com.nexos.app.monitoring.model.*
import com.nexos.app.monitoring.samplers.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay

/**
 * MonitoringManager — central orchestrator for live performance monitoring.
 *
 * Uses adaptive sampling:
 *  - IDLE mode: slow sampling (every 2 seconds) when nothing is being monitored
 *  - ACTIVE mode: normal sampling (every 1 second) during an active gaming session
 *  - INTENSIVE mode: fast sampling (every 500ms) when the dashboard/overlay is open
 *
 * All metrics carry DataProvenance labels. Metrics that cannot be accessed are
 * reported as UNAVAILABLE — never estimated or fabricated.
 */
class MonitoringManager private constructor(
    private val context: Context,
    private val scope: CoroutineScope
) {

    private val cpuSampler = CpuSampler.get()
    private val gpuSampler = GpuSampler.get()
    private val ramSampler = RamSampler.get(context)
    private val thermalSampler = ThermalSampler.get(context)
    private val batterySampler = BatterySampler.get(context)
    private val refreshRateSampler = RefreshRateSampler.get(context)
    private val fpsSampler = FpsSampler.get(context)

    private val _snapshot = MutableStateFlow<MonitoringSnapshot?>(null)
    val snapshot: StateFlow<MonitoringSnapshot?> = _snapshot.asStateFlow()

    private val _isMonitoring = MutableStateFlow(false)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    private var monitoringJob: Job? = null
    private var currentMode: SamplingMode = SamplingMode.IDLE

    /**
     * Start monitoring with the given mode.
     */
    fun startMonitoring(mode: SamplingMode = SamplingMode.ACTIVE) {
        stopMonitoring()
        currentMode = mode
        _isMonitoring.value = true

        monitoringJob = scope.launch {
            while (isActive) {
                try {
                    val snap = withContext(Dispatchers.Default) {
                        takeSnapshot()
                    }
                    _snapshot.value = snap
                } catch (e: Exception) {
                    // monitoring continues; individual metrics may be unavailable
                }
                delay(samplingIntervalMillis())
            }
        }
    }

    /**
     * Stop monitoring.
     */
    fun stopMonitoring() {
        monitoringJob?.cancel()
        monitoringJob = null
        _isMonitoring.value = false
    }

    /**
     * Change sampling mode at runtime (adaptive).
     */
    fun setMode(mode: SamplingMode) {
        currentMode = mode
        // The running loop will pick up the new interval on next iteration
    }

    /**
     * Take one snapshot of all metrics.
     */
    private suspend fun takeSnapshot(): MonitoringSnapshot {
        val timestamp = System.currentTimeMillis()

        val cpu = cpuSampler.sampleCpuUsage()
        val perCore = cpuSampler.samplePerCoreCpu()
        val cpuFreq = cpuSampler.sampleCpuFrequencyMHz()
        val gpu = gpuSampler.sampleGpuUsage()
        val gpuFreq = gpuSampler.sampleGpuFrequencyMHz()
        val ramPct = ramSampler.sampleRam()
        val ramUsed = ramSampler.sampleRamUsedBytes()
        val ramTotal = ramSampler.sampleRamTotalBytes()
        val battery = batterySampler.sampleBatteryLevel()
        val batteryTemp = thermalSampler.sampleTemperatureCelsius()
        val batteryCharging = batterySampler.sampleBatteryCharging()
        val thermal = thermalSampler.sampleThermalState()
        val deviceTemp = thermalSampler.sampleTemperatureCelsius() // same source as battery temp
        val refresh = refreshRateSampler.sampleRefreshRateHz()
        val gameFps = fpsSampler.sampleGameFps()
        val nexosUiFps = fpsSampler.sampleNexosUiFps()

        return MonitoringSnapshot(
            timestampMillis = timestamp,
            cpuUsagePercent = cpu,
            perCoreCpu = perCore,
            cpuFrequencyMHz = cpuFreq,
            gpuUsagePercent = gpu,
            gpuFrequencyMHz = gpuFreq,
            ramUsagePercent = ramPct,
            ramUsedBytes = ramUsed,
            ramTotalBytes = ramTotal,
            batteryLevelPercent = battery,
            batteryTemperatureCelsius = batteryTemp,
            batteryCharging = batteryCharging,
            thermalState = thermal,
            deviceTemperatureCelsius = deviceTemp,
            refreshRateHz = refresh,
            fps = gameFps,
            frameTimeMs = MonitoringMetric.unavailable(
                "frame_time_ms",
                "Frame timing not available via public API",
                "ms"
            ),
        )
    }

    private fun samplingIntervalMillis(): Long {
        return when (currentMode) {
            SamplingMode.IDLE -> 2000
            SamplingMode.ACTIVE -> 1000
            SamplingMode.INTENSIVE -> 500
        }
    }

    /**
     * Get the latest CPU metric or unavailable.
     */
    val latestCpu: MonitoringMetric<Float>
        get() = _snapshot.value?.cpuUsagePercent
            ?: MonitoringMetric.unavailable("cpu_usage_percent", "monitoring not started", "%")

    /**
     * Get the latest RAM metric or unavailable.
     */
    val latestRam: MonitoringMetric<Float>
        get() = _snapshot.value?.ramUsagePercent
            ?: MonitoringMetric.unavailable("ram_usage_percent", "monitoring not started", "%")

    companion object {
        @Volatile private var instance: MonitoringManager? = null
        fun get(context: Context): MonitoringManager {
            return instance ?: synchronized(this) {
                instance ?: MonitoringManager(
                    context.applicationContext,
                    CoroutineScope(Dispatchers.Main.immediate)
                ).also { instance = it }
            }
        }
    }
}

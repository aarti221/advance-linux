package com.nexos.app.dashboard

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexos.app.core.model.PerformanceMode
import com.nexos.app.dashboard.model.SessionStats
import com.nexos.app.monitoring.MonitoringManager
import com.nexos.app.monitoring.model.MonitoringSnapshot
import com.nexos.app.monitoring.model.SamplingMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * LandscapeDashboardViewModel — owns the landscape dashboard state.
 *
 * Connects monitoring snapshots to the cockpit UI.
 * Session tracking starts when the dashboard opens and stops when it closes.
 */
class LandscapeDashboardViewModel private constructor(
    private val context: Context
) : ViewModel() {

    private val manager = MonitoringManager.get(context)

    private val _snapshot = MutableStateFlow<MonitoringSnapshot?>(null)
    val snapshot: StateFlow<MonitoringSnapshot?> = _snapshot.asStateFlow()

    private val _isMonitoring = MutableStateFlow(false)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    private val _sessionStats = MutableStateFlow<SessionStats?>(null)
    val sessionStats: StateFlow<SessionStats?> = _sessionStats.asStateFlow()

    private val _currentMode = MutableStateFlow(PerformanceMode.Standard)
    val currentMode: StateFlow<PerformanceMode> = _currentMode.asStateFlow()

    private var sessionStartMillis: Long = 0
    private var samples = mutableListOf<SessionSample>()

    init {
        manager.snapshot.collect { snap ->
            _snapshot.value = snap
            if (isMonitoring) {
                recordSample(snap)
            }
        }
    }

    /**
     * Start a new gaming session.
     */
    fun startSession(gameName: String, packageName: String, mode: PerformanceMode) {
        sessionStartMillis = System.currentTimeMillis()
        samples.clear()
        _currentMode.value = mode
        _sessionStats.value = SessionStats(
            gameName = gameName,
            packageName = packageName,
            startTimeMillis = sessionStartMillis,
            activeProfile = mode,
        )
        manager.startMonitoring(SamplingMode.INTENSIVE)
        _isMonitoring.value = true
    }

    /**
     * End the current session and save stats.
     */
    fun endSession(): SessionStats? {
        val endMillis = System.currentTimeMillis()
        manager.stopMonitoring()
        _isMonitoring.value = false

        val stats = _sessionStats.value ?: return null
        val durationSeconds = (endMillis - sessionStartMillis) / 1000

        val avgCpu = if (samples.isNotEmpty()) {
            samples.map { it.cpuUsagePercent }.filterNotNull().averageOrNull()
        } else null
        val avgGpu = if (samples.isNotEmpty()) {
            samples.map { it.gpuUsagePercent }.filterNotNull().averageOrNull()
        } else null
        val avgRam = if (samples.isNotEmpty()) {
            samples.map { it.ramUsagePercent }.filterNotNull().averageOrNull()
        } else null
        val maxTemp = samples.mapNotNull { it.temperatureCelsius }.maxOrNull()
        val avgFps = if (samples.isNotEmpty()) {
            samples.map { it.fps }.filterNotNull().averageOrNull()
        } else null

        val finalStats = stats.copy(
            endTimeMillis = endMillis,
            durationSeconds = durationSeconds,
            avgCpuPercent = avgCpu,
            avgGpuPercent = avgGpu,
            avgRamPercent = avgRam,
            maxTemperatureCelsius = maxTemp,
            avgFps = avgFps,
            activeProfile = _currentMode.value,
        )
        _sessionStats.value = finalStats
        return finalStats
    }

    /**
     * Set the active performance mode.
     */
    fun setMode(mode: PerformanceMode) {
        _currentMode.value = mode
        _sessionStats.value?.let {
            _sessionStats.value = it.copy(activeProfile = mode)
        }
    }

    private fun recordSample(snap: MonitoringSnapshot) {
        val sample = SessionSample(
            timestampMillis = snap.timestampMillis,
            cpuUsagePercent = snap.cpuUsagePercent.value,
            gpuUsagePercent = snap.gpuUsagePercent.value,
            ramUsagePercent = snap.ramUsagePercent.value,
            temperatureCelsius = snap.deviceTemperatureCelsius.value,
            fps = snap.fps.value,
        )
        samples += sample

        // Keep only the last 300 samples (5 minutes at 1 sample/sec)
        if (samples.size > 300) {
            samples = samples.drop(samples.size - 300).toMutableList()
        }

        // Update running stats
        _sessionStats.value?.let { current ->
            _sessionStats.value = current.copy(
                durationSeconds = (System.currentTimeMillis() - sessionStartMillis) / 1000
            )
        }
    }

    /**
     * Get graph series for the last N samples of a given metric.
     */
    fun graphSeries(metric: GraphMetric, maxPoints: Int = 60): com.nexos.app.dashboard.model.GraphSeries {
        val recent = samples.takeLast(maxPoints)
        val points = recent.map { sample ->
            com.nexos.app.dashboard.model.GraphPoint(
                timestampMillis = sample.timestampMillis,
                value = when (metric) {
                    GraphMetric.CPU -> sample.cpuUsagePercent
                    GraphMetric.GPU -> sample.gpuUsagePercent
                    GraphMetric.RAM -> sample.ramUsagePercent
                    GraphMetric.TEMP -> sample.temperatureCelsius
                    GraphMetric.FPS -> sample.fps
                },
            )
        }
        return com.nexos.app.dashboard.model.GraphSeries(
            name = metric.displayName,
            color = metric.color,
            points = points,
            unit = metric.unit,
        )
    }

    companion object {
        fun create(context: Context): LandscapeDashboardViewModel {
            return LandscapeDashboardViewModel(context.applicationContext)
        }
    }
}

/**
 * Available graph metrics with their display properties.
 */
enum class GraphMetric(
    val displayName: String,
    val color: Long,
    val unit: String
) {
    CPU("CPU", 0xFF00D4FF.toInt().toLong(), "%"),
    GPU("GPU", 0xFF00B4E8.toInt().toLong(), "%"),
    RAM("RAM", 0xFFA8B2C8.toInt().toLong(), "%"),
    TEMP("Temp", 0xFFFF4444.toInt().toLong(), "°C"),
    FPS("FPS", 0xFF00E5A0.toInt().toLong(), "fps");
}

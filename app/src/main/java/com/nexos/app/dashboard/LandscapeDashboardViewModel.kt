package com.nexos.app.dashboard

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexos.app.core.model.PerformanceMode
import com.nexos.app.dashboard.model.GraphMetric
import com.nexos.app.dashboard.model.GraphPoint
import com.nexos.app.dashboard.model.GraphSeries
import com.nexos.app.dashboard.model.SessionSample
import com.nexos.app.dashboard.model.SessionStats
import com.nexos.app.monitoring.MonitoringManager
import com.nexos.app.monitoring.model.MonitoringSnapshot
import com.nexos.app.monitoring.model.SamplingMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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

    private val samples = mutableListOf<SessionSample>()

    init {
        viewModelScope.launch {
            manager.snapshot.collect { snap ->
                _snapshot.value = snap
                if (snap != null && _isMonitoring.value) {
                    recordSample(snap)
                }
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

        val avgCpu = samples.mapNotNull { it.cpuUsagePercent }.averageOrNull()
        val avgGpu = samples.mapNotNull { it.gpuUsagePercent }.averageOrNull()
        val avgRam = samples.mapNotNull { it.ramUsagePercent }.averageOrNull()
        val maxTemp = samples.mapNotNull { it.temperatureCelsius }.maxOrNull()
        val avgFps = samples.mapNotNull { it.fps }.averageOrNull()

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

    /**
     * Get graph series for the last N samples of a given metric.
     */
    fun graphSeries(metric: GraphMetric, maxPoints: Int = 60): GraphSeries {
        val recent = samples.takeLast(maxPoints)
        val points = recent.map { sample ->
            GraphPoint(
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
        return GraphSeries(
            name = metric.displayName,
            color = metric.color,
            points = points,
            unit = metric.unit,
        )
    }

    private fun recordSample(snapshot: MonitoringSnapshot) {
        samples.add(
            SessionSample(
                timestampMillis = snapshot.timestampMillis,
                cpuUsagePercent = snapshot.cpuUsagePercent.value,
                gpuUsagePercent = snapshot.gpuUsagePercent.value,
                ramUsagePercent = snapshot.ramUsagePercent.value,
                temperatureCelsius = snapshot.deviceTemperatureCelsius.value,
                fps = snapshot.fps.value,
            )
        )
        while (samples.size > MAX_SAMPLES) {
            samples.removeAt(0)
        }
    }

    companion object {
        private const val MAX_SAMPLES = 600

        fun create(context: Context): LandscapeDashboardViewModel {
            return LandscapeDashboardViewModel(context.applicationContext)
        }
    }
}

/** Mean of a list, or null when the list is empty (never a fake zero). */
private fun List<Float>.averageOrNull(): Float? =
    if (isEmpty()) null else sum() / size

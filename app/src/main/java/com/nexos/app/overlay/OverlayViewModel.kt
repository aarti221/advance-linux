package com.nexos.app.overlay

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexos.app.core.model.PerformanceMode
import com.nexos.app.monitoring.MonitoringManager
import com.nexos.app.monitoring.model.MonitoringSnapshot
import com.nexos.app.monitoring.model.SamplingMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * OverlayViewModel — manages floating overlay state.
 *
 * State includes:
 *  - Expanded/collapsed
 *  - Position (X, Y)
 *  - Transparency (alpha)
 *  - Size (small/medium/large)
 *  - Auto-hide behavior
 *  - Current metrics
 *  - Active performance mode
 */
class OverlayViewModel private constructor(
    private val context: Context
) : ViewModel() {

    private val manager = MonitoringManager.get(context)

    private val _isExpanded = MutableStateFlow(false)
    val isExpanded: StateFlow<Boolean> = _isExpanded.asStateFlow()

    private val _overlayX = MutableStateFlow(100f)
    val overlayX: StateFlow<Float> = _overlayX.asStateFlow()

    private val _overlayY = MutableStateFlow(100f)
    val overlayY: StateFlow<Float> = _overlayY.asStateFlow()

    private val _alpha = MutableStateFlow(0.9f)
    val alpha: StateFlow<Float> = _alpha.asStateFlow()

    private val _size = MutableStateFlow(OverlaySize.MEDIUM)
    val size: StateFlow<OverlaySize> = _size.asStateFlow()

    private val _autoHide = MutableStateFlow(true)
    val autoHide: StateFlow<Boolean> = _autoHide.asStateFlow()

    private val _snapshot = MutableStateFlow<MonitoringSnapshot?>(null)
    val snapshot: StateFlow<MonitoringSnapshot?> = _snapshot.asStateFlow()

    private val _currentMode = MutableStateFlow(PerformanceMode.Standard)
    val currentMode: StateFlow<PerformanceMode> = _currentMode.asStateFlow()

    private val _isMonitoring = MutableStateFlow(false)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    init {
        viewModelScope.launch {
            manager.snapshot.collect { snap ->
                _snapshot.value = snap
            }
        }
        _isMonitoring.value = manager.isMonitoring.value
        viewModelScope.launch {
            manager.isMonitoring.collect { active ->
                _isMonitoring.value = active
            }
        }
    }

    fun toggleExpanded() {
        _isExpanded.value = !_isExpanded.value
    }

    fun collapse() {
        _isExpanded.value = false
    }

    fun expand() {
        _isExpanded.value = true
    }

    fun updatePosition(x: Float, y: Float) {
        _overlayX.value = x
        _overlayY.value = y
    }

    fun updateAlpha(alpha: Float) {
        _alpha.value = alpha.coerceIn(0.3f, 1.0f)
    }

    fun updateSize(size: OverlaySize) {
        _size.value = size
    }

    fun toggleAutoHide() {
        _autoHide.value = !_autoHide.value
    }

    fun startMonitoring() {
        manager.startMonitoring(SamplingMode.INTENSIVE)
        _isMonitoring.value = true
    }

    fun stopMonitoring() {
        manager.stopMonitoring()
        _isMonitoring.value = false
    }

    fun setMode(mode: PerformanceMode) {
        _currentMode.value = mode
    }

    override fun onCleared() {
        manager.stopMonitoring()
        super.onCleared()
    }

    companion object {
        fun create(context: Context): OverlayViewModel {
            return OverlayViewModel(context.applicationContext)
        }
    }
}

/**
 * OverlaySize — available overlay sizes.
 */
enum class OverlaySize(val widthDp: Int, val heightDp: Int) {
    SMALL(240, 320),
    MEDIUM(320, 440),
    LARGE(400, 560);
}

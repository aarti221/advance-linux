package com.nexos.app.ui.performance

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexos.app.monitoring.MonitoringManager
import com.nexos.app.monitoring.model.SamplingMode
import com.nexos.app.monitoring.model.MonitoringSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * PerformanceViewModel — owns live monitoring state for the performance screen.
 */
class PerformanceViewModel private constructor(
    private val context: Context
) : ViewModel() {

    private val manager = MonitoringManager.get(context)

    private val _snapshot = MutableStateFlow<MonitoringSnapshot?>(null)
    val snapshot: StateFlow<MonitoringSnapshot?> = _snapshot.asStateFlow()

    private val _isMonitoring = MutableStateFlow(false)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    private val _mode = MutableStateFlow(SamplingMode.ACTIVE)
    val mode: StateFlow<SamplingMode> = _mode.asStateFlow()

    init {
        _isMonitoring.value = manager.isMonitoring.value
        viewModelScope.launch {
            manager.snapshot.collect { snap ->
                _snapshot.value = snap
            }
        }
        viewModelScope.launch {
            manager.isMonitoring.collect { active ->
                _isMonitoring.value = active
            }
        }
    }

    fun startMonitoring(mode: SamplingMode = SamplingMode.ACTIVE) {
        _mode.value = mode
        manager.startMonitoring(mode)
        _isMonitoring.value = true
    }

    fun stopMonitoring() {
        manager.stopMonitoring()
        _isMonitoring.value = false
    }

    fun setMode(mode: SamplingMode) {
        _mode.value = mode
        manager.setMode(mode)
    }

    companion object {
        fun create(context: Context): PerformanceViewModel {
            return PerformanceViewModel(context.applicationContext)
        }
    }
}

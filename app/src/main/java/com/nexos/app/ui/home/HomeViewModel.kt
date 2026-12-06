package com.nexos.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.nexos.app.core.model.DeviceStatus
import com.nexos.app.core.model.PerformanceMode

/**
 * HomeViewModel — Milestone 1 skeleton.
 * Holds device status, current performance mode, and Shizuku connection state.
 */
class HomeViewModel : ViewModel() {

    private val _deviceStatus = MutableStateFlow(DeviceStatus.initial())
    val deviceStatus: StateFlow<DeviceStatus> = _deviceStatus.asStateFlow()

    private val _performanceMode = MutableStateFlow(PerformanceMode.Standard)
    val performanceMode: StateFlow<PerformanceMode> = _performanceMode.asStateFlow()

    private val _shizukuConnected = MutableStateFlow(false)
    val shizukuConnected: StateFlow<Boolean> = _shizukuConnected.asStateFlow()

    init {
        viewModelScope.launch {
            loadInitialState()
        }
    }

    private suspend fun loadInitialState() {
        // Placeholder: real device detection lands in Milestone 3 (Device Intelligence)
        _deviceStatus.value = _deviceStatus.value.copy(
            cpuUsagePercent = null,
            gpuUsagePercent = null,
            ramUsedPercent = null,
            temperatureCelsius = null,
            refreshRateHz = null,
        )
    }

    fun setPerformanceMode(mode: PerformanceMode) {
        _performanceMode.value = mode
    }

    fun setShizukuConnected(connected: Boolean) {
        _shizukuConnected.value = connected
    }
}

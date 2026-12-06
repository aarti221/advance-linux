package com.nexos.app.ui.device.scan

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexos.app.deviceintelligence.DeviceScanner
import com.nexos.app.deviceintelligence.model.DeviceProfile
import com.nexos.app.deviceintelligence.ScanManager
import com.nexos.app.deviceintelligence.ScanStage
import com.nexos.app.deviceintelligence.model.RecommendedProfile
import com.nexos.app.deviceintelligence.model.TelemetryMetric
import com.nexos.app.deviceintelligence.model.ThermalState
import com.nexos.app.deviceintelligence.model.recommendedProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * DeviceScanViewModel — owns the initial device intelligence scan state.
 */
class DeviceScanViewModel private constructor(
    private val context: Context
) : ViewModel() {

    private val scanManager = ScanManager.get(context)

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _currentStage = MutableStateFlow<ScanStage?>(null)
    val currentStage: StateFlow<ScanStage?> = _currentStage.asStateFlow()

    private val _stageFindings = MutableStateFlow<Map<String, String>>(emptyMap())
    val stageFindings: StateFlow<Map<String, String>> = _stageFindings.asStateFlow()

    private val _profile = MutableStateFlow<DeviceProfile?>(null)
    val profile: StateFlow<DeviceProfile?> = _profile.asStateFlow()

    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError.asStateFlow()

    init {
        scanManager.addStageListener { result ->
            _currentStage.value = result.stage
            _stageFindings.value = result.findings
        }
        scanManager.addCompletionListener { profile ->
            _profile.value = profile
            _isScanning.value = false
        }
    }

    /**
     * Start the 10-stage device intelligence scan.
     */
    fun startScan() {
        viewModelScope.launch {
            _isScanning.value = true
            _scanError.value = null
            try {
                val result = scanManager.startScanSuspend()
                _profile.value = result
            } catch (e: Exception) {
                _scanError.value = e.message ?: "Scan failed"
            } finally {
                _isScanning.value = false
            }
        }
    }

    /**
     * Whether the device can safely run Performance or Extreme profiles.
     */
    fun canRunPerformanceProfile(): Boolean {
        val p = _profile.value ?: return false
        return when {
            p.thermalState.value == ThermalState.CRITICAL -> false
            p.deviceTemperatureCelsius.value != null && p.deviceTemperatureCelsius.value!! >= 45f -> false
            p.ramAvailableBytes.value != null && p.ramAvailableBytes.value!! < 1_000_000_000L -> false
            else -> true
        }
    }

    fun recommendedProfileLabel(): String {
        return _profile.value?.recommendedProfile()?.let { rec ->
            when (rec) {
                RecommendedProfile.STANDARD -> "Standard"
                RecommendedProfile.BALANCED -> "Balanced"
                RecommendedProfile.PERFORMANCE -> "Performance"
            }
        } ?: "Standard"
    }

    companion object {
        fun create(context: Context): DeviceScanViewModel {
            return DeviceScanViewModel(context.applicationContext)
        }
    }
}

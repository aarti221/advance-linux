package com.nexos.app.ui.optimizer

import android.content.Context
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexos.app.deviceintelligence.model.DeviceProfile
import com.nexos.app.deviceintelligence.model.ThermalState
import com.nexos.app.optimization.*
import com.nexos.app.shizuku.ShizukuManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import com.nexos.app.shizuku.ConnectionState
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * OptimizationViewModel — manages the NEXOS GAME OPTIMIZER UI state.
 *
 * Lists allowlisted operations, applies them with verification,
 * and reports honest results (applied / skipped / unsupported / permission-required).
 */
class OptimizationViewModel private constructor(
    private val context: Context,
    private val engine: OptimizationEngine,
    private val shizuku: ShizukuManager
) : ViewModel() {

    private val _operations = MutableStateFlow<List<OptimizationOperation>>(emptyList())
    val operations: StateFlow<List<OptimizationOperation>> = _operations.asStateFlow()

    private val _results = MutableStateFlow<List<OptimizationResult>>(emptyList())
    val results: StateFlow<List<OptimizationResult>> = _results.asStateFlow()

    private val _isApplying = MutableStateFlow(false)
    val isApplying: StateFlow<Boolean> = _isApplying.asStateFlow()

    private val _statusMessage = MutableStateFlow("Ready")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private var currentProfile: DeviceProfile? = null

    init {
        viewModelScope.launch {
            val ops = OperationRegistry.getAllOperations()
            _operations.value = ops
        }
    }

    /**
     * Update the device profile and re-evaluate which operations are supported.
     */
    fun setProfile(profile: DeviceProfile) {
        currentProfile = profile
        val ops = engine.evaluateOperations(profile)
        _operations.value = ops
    }

    /**
     * Apply a single operation. Returns the result.
     */
    fun applyOperation(operationId: String, args: List<String> = emptyList(), confirmHighRisk: Boolean = false) {
        val op = OperationRegistry.getOperation(operationId)
        if (op == null) {
            _statusMessage.value = "Unknown operation: $operationId"
            return
        }

        // Check high-risk confirmation
        if (op.risk == RiskClassification.HIGH && !confirmHighRisk) {
            _statusMessage.value = "${op.friendlyName} requires confirmation"
            return
        }

        viewModelScope.launch {
            _isApplying.value = true
            _statusMessage.value = "Applying ${op.friendlyName}..."
            try {
                val result = engine.applyOperation(op, args, userConfirmedHighRisk = confirmHighRisk)
                val results = _results.value + result
                _results.value = results
                _statusMessage.value = if (result.applied) "Applied: ${op.friendlyName}" else "Not applied: ${result.reason ?: "unknown"}"
            } catch (e: Exception) {
                _statusMessage.value = "Error: ${e.message}"
            } finally {
                _isApplying.value = false
            }
        }
    }

    /**
     * Apply all supported operations at once (one-tap optimize).
     */
    fun applyAllSupported(confirmHighRisk: Boolean = false) {
        val ops = _operations.value
        if (ops.isEmpty()) {
            _statusMessage.value = "No operations available"
            return
        }

        viewModelScope.launch {
            _isApplying.value = true
            _statusMessage.value = "Applying optimizations..."
            try {
                val results = engine.applyBatch(ops, userConfirmedHighRisk = confirmHighRisk)
                _results.value = results
                val applied = results.count { it.applied }
                _statusMessage.value = "Applied $applied / ${results.size} optimizations"
            } catch (e: Exception) {
                _statusMessage.value = "Batch error: ${e.message}"
            } finally {
                _isApplying.value = false
            }
        }
    }

    /**
     * Rollback a previously applied operation.
     */
    fun rollbackOperation(operationId: String, originalArgs: List<String> = emptyList()) {
        val op = OperationRegistry.getOperation(operationId)
        if (op == null) return

        viewModelScope.launch {
            _isApplying.value = true
            try {
                val result = engine.rollbackOperation(op, originalArgs)
                _statusMessage.value = if (result.applied) "Rolled back: ${op.friendlyName}" else "Rollback failed: ${result.reason ?: "unknown"}"
            } catch (e: Exception) {
                _statusMessage.value = "Rollback error: ${e.message}"
            } finally {
                _isApplying.value = false
            }
        }
    }

    /**
     * Check whether a permission is granted for a modifying operation.
     */
    fun checkPermission(permission: String): Boolean {
        return context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Whether Shizuku is connected (needed for modifying operations).
     */
    val isShizukuConnected: StateFlow<Boolean> = shizuku.connectionState
        .map { state -> state == ConnectionState.CONNECTED }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /**
     * Whether the device can safely run Performance/Extreme profiles (thermal guard).
     */
    fun canRunPerformanceProfile(): Boolean {
        val p = currentProfile ?: return false
        return when {
            p.thermalState.value == ThermalState.CRITICAL -> false
            p.deviceTemperatureCelsius.value != null && p.deviceTemperatureCelsius.value!! >= 45f -> false
            p.ramAvailableBytes.value != null && p.ramAvailableBytes.value!! < 1_000_000_000L -> false
            else -> true
        }
    }

    companion object {
        fun create(context: Context): OptimizationViewModel {
            val shizuku = ShizukuManager.get(context)
            val engine = OptimizationEngine.get(context, shizuku)
            return OptimizationViewModel(context.applicationContext, engine, shizuku)
        }
    }
}

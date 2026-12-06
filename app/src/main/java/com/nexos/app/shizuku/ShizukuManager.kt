package com.nexos.app.shizuku

import android.content.Context
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.nexos.app.optimization.SafeShellExecutor
import com.nexos.app.optimization.PrivilegedShellResult

class ShizukuManager private constructor(
    private val context: Context,
    private val scope: CoroutineScope
) {

    private val _isInstalled = MutableStateFlow(false)
    val isInstalled: StateFlow<Boolean> = _isInstalled.asStateFlow()

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    private val _isPermissionGranted = MutableStateFlow(false)
    val isPermissionGranted: StateFlow<Boolean> = _isPermissionGranted.asStateFlow()

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private var binder: IBinder? = null

    private init {
        refreshStatus()
    }

    fun refreshStatus() {
        _isInstalled.value = false
        _connectionState.value = if (binder != null) ConnectionState.CONNECTED else ConnectionState.DISCONNECTED
    }

    suspend fun connect(): Boolean {
        return withContext(Dispatchers.Default) {
            _connectionState.value = ConnectionState.DISCONNECTED
            false
        }
    }

    fun disconnect() {
        binder = null
        _connectionState.value = ConnectionState.DISCONNECTED
        _isServiceRunning.value = false
        _isPermissionGranted.value = false
    }

    suspend fun executePrivileged(operationId: String, args: List<String>): PrivilegedShellResult {
        if (binder == null || !_isPermissionGranted.value) {
            return PrivilegedShellResult.failure("Shizuku not connected or permission not granted")
        }
        return withContext(Dispatchers.Default) {
            try {
                SafeShellExecutor.executeViaShizuku(binder!!, operationId, args)
            } catch (e: Exception) {
                PrivilegedShellResult.failure("Execution error: ${e.message}")
            }
        }
    }

    fun probeServiceRunning(): Boolean {
        return false
    }

    companion object {
        @Volatile private var instance: ShizukuManager? = null
        fun get(context: Context): ShizukuManager {
            return instance ?: synchronized(this) {
                instance ?: ShizukuManager(context.applicationContext, CoroutineScope(Dispatchers.Main.immediate)).also {
                    instance = it
                }
            }
        }
    }
}

enum class ConnectionState {
    DISCONNECTED, CONNECTING, CONNECTED, PERMISSION_REQUIRED
}

data class PrivilegedShellResult(
    val success: Boolean,
    val output: String? = null,
    val error: String? = null,
    val exitCode: Int? = null
) {
    companion object {
        fun failure(error: String? = null, exitCode: Int? = null): PrivilegedShellResult =
            PrivilegedShellResult(false, null, error, exitCode)
    }
}
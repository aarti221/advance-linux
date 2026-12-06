package com.nexos.app.shizuku

import android.content.Context
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.Log
import moe.shizuku.legacy.Shizuku
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ShizukuManager — wraps the official Shizuku API for Nexos Enhanced mode.
 *
 * Shizuku is OPTIONAL. Standard mode works without it.
 * This manager only provides a controlled bridge to Shizuku's UserService;
 * it never exposes an unrestricted shell.
 */
class ShizukuManager private constructor(
    private val context: Context,
    private val scope: CoroutineScope
) {

    private val logger = Log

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

    /**
     * Refresh all Shizuku status flags from the system.
     */
    fun refreshStatus() {
        _isInstalled.value = Shizuku.isShizukuInstalled(context)
        // Permission grant and service running are checked when we attempt to bind.
        _connectionState.value = if (binder != null) ConnectionState.CONNECTED else ConnectionState.DISCONNECTED
    }

    /**
     * Attempt to bind to the Shizuku UserService.
     * Returns true if the binder was obtained. Permission must already be granted
     * by the user via the Shizuku app before binding will succeed.
     */
    suspend fun connect(): Boolean {
        return withContext(Dispatchers.Default) {
            try {
                _connectionState.value = ConnectionState.CONNECTING
                val ipc = Shizuku.bindAsUserService(context) { _, service ->
                    binder = service
                    _connectionState.value = ConnectionState.CONNECTED
                    _isServiceRunning.value = true
                    _isPermissionGranted.value = true
                }
                if (ipc != null) {
                    binder = ipc
                    _connectionState.value = ConnectionState.CONNECTED
                    _isServiceRunning.value = true
                    _isPermissionGranted.value = true
                    true
                } else {
                    _connectionState.value = ConnectionState.DISCONNECTED
                    false
                }
            } catch (e: Exception) {
                logger.w("NexosShizuku", "Shizuku connection failed", e)
                _connectionState.value = ConnectionState.DISCONNECTED
                false
            }
        }
    }

    /**
     * Disconnect from Shizuku.
     */
    fun disconnect() {
        binder = null
        _connectionState.value = ConnectionState.DISCONNECTED
        _isServiceRunning.value = false
        _isPermissionGranted.value = false
    }

    /**
     * Execute a privileged operation through Shizuku, if connected.
     * The operation must be pre-approved in the OperationRegistry.
     */
    suspend fun executePrivileged(operationId: String, args: List<String>): PrivilegedResult {
        if (binder == null || !_isPermissionGranted.value) {
            return PrivilegedResult.failure("Shizuku not connected or permission not granted")
        }
        return withContext(Dispatchers.Default) {
            try {
                // Delegate to the SafeShellExecutor with the Shizuku binder
                SafeShellExecutor.executeViaShizuku(binder!!, operationId, args)
            } catch (e: Exception) {
                PrivilegedResult.failure("Execution error: ${e.message}")
            }
        }
    }

    /**
     * Check whether the Shizuku service appears to be running (best-effort).
     */
    fun probeServiceRunning(): Boolean {
        return Shizuku.isShizukuInstalled(context) && binder != null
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

/**
 * Shizuku connection states.
 */
enum class ConnectionState {
    DISCONNECTED, CONNECTING, CONNECTED, PERMISSION_REQUIRED
}

/**
 * Result of a privileged Shizuku operation.
 */
data class PrivilegedResult(
    val success: Boolean,
    val output: String? = null,
    val error: String? = null,
    val exitCode: Int? = null,
) {
    companion object {
        fun success(output: String? = null, exitCode: Int? = null) =
            PrivilegedResult(true, output, null, exitCode)
        fun failure(error: String, exitCode: Int? = null) =
            PrivilegedResult(false, null, error, exitCode)
    }
}

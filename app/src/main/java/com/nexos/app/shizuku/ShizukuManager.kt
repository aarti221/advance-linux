package com.nexos.app.shizuku

import android.content.Context
import android.os.IBinder
import android.util.Log
import com.nexos.app.optimization.SafeShellExecutor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ShizukuManager — wraps Shizuku for Nexos Enhanced mode.
 *
 * Shizuku is OPTIONAL. Standard mode works without it.
 * The Shizuku-API library is NOT bundled in this build; this manager keeps the
 * same public surface and reports Shizuku availability honestly. When the library
 * is added, only the connect()/refreshStatus() bodies need to change.
 *
 * It never exposes an unrestricted shell: every privileged operation goes through
 * the allowlist in OperationRegistry via SafeShellExecutor.
 */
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

    init {
        refreshStatus()
    }

    /**
     * Refresh all Shizuku status flags from the system.
     * Installation is detected by package presence — no library required.
     */
    fun refreshStatus() {
        _isInstalled.value = isShizukuPackageInstalled()
        _connectionState.value = if (binder != null) ConnectionState.CONNECTED else ConnectionState.DISCONNECTED
    }

    private fun isShizukuPackageInstalled(): Boolean {
        return try {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Attempt to bind to the Shizuku UserService.
     * Returns true only if a binder was obtained. Permission must already be
     * granted by the user via the Shizuku app before binding will succeed.
     *
     * The Shizuku-API library is not bundled in this build, so this returns false
     * and Enhanced mode stays unavailable — Standard mode continues to work.
     */
    suspend fun connect(): Boolean {
        return withContext(Dispatchers.Default) {
            if (!_isInstalled.value) {
                _connectionState.value = ConnectionState.DISCONNECTED
                return@withContext false
            }
            // Library not bundled: cannot bind. Report honestly.
            _connectionState.value = ConnectionState.PERMISSION_REQUIRED
            false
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
    suspend fun executePrivileged(operationId: String, args: List<String>): PrivilegedShellResult {
        val currentBinder = binder
        if (currentBinder == null || !_isPermissionGranted.value) {
            return PrivilegedShellResult.failure(
                "Shizuku not connected or permission not granted",
                operationId = operationId
            )
        }
        return withContext(Dispatchers.Default) {
            try {
                SafeShellExecutor.executeViaShizuku(currentBinder, operationId, args)
            } catch (e: Exception) {
                PrivilegedShellResult.failure(
                    "Execution error: ${e.message}",
                    operationId = operationId
                )
            }
        }
    }

    /**
     * Best-effort check whether the Shizuku service appears to be running.
     */
    fun probeServiceRunning(): Boolean {
        return _isInstalled.value && binder != null
    }

    companion object {
        private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

        @Volatile private var instance: ShizukuManager? = null
        fun get(context: Context): ShizukuManager {
            return instance ?: synchronized(this) {
                instance ?: ShizukuManager(
                    context.applicationContext,
                    CoroutineScope(Dispatchers.Main.immediate)
                ).also { instance = it }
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
 * Alias so callers in this package (and OptimizationEngine's fully-qualified
 * reference) share the single result type defined by SafeShellExecutor.
 */
typealias PrivilegedShellResult = com.nexos.app.optimization.PrivilegedShellResult
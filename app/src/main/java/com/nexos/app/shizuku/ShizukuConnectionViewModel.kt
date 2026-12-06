package com.nexos.app.shizuku

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ShizukuConnectionViewModel — manages Shizuku connection state and setup UI logic.
 *
 * Shizuku is OPTIONAL. Standard mode works without it.
 * This viewmodel only reports status and guides the user through setup.
 * It never secretly grants permissions or bypasses Shizuku's own authorization.
 */
class ShizukuConnectionViewModel private constructor(
    private val context: Context
) : ViewModel() {

    private val shizuku = ShizukuManager.get(context)

    private val _isInstalled = MutableStateFlow(false)
    val isInstalled: StateFlow<Boolean> = _isInstalled.asStateFlow()

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    private val _isPermissionGranted = MutableStateFlow(false)
    val isPermissionGranted: StateFlow<Boolean> = _isPermissionGranted.asStateFlow()

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _statusMessage = MutableStateFlow("Checking Shizuku status...")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    init {
        refresh()
        // Observe ShizukuManager state
        viewModelScope.launch {
            shizuku.isInstalled.collect { _isInstalled.value = it }
            shizuku.connectionState.collect { _connectionState.value = it }
        }
    }

    fun refresh() {
        shizuku.refreshStatus()
        _isInstalled.value = shizuku.isInstalled.value
        _isServiceRunning.value = shizuku.isServiceRunning.value
        _isPermissionGranted.value = shizuku.isPermissionGranted.value
        _connectionState.value = shizuku.connectionState.value
        updateStatusMessage()
    }

    private fun updateStatusMessage() {
        _statusMessage.value = when {
            !_isInstalled.value -> "Shizuku is not installed"
            !_isServiceRunning.value -> "Shizuku service is not running"
            !_isPermissionGranted.value -> "Shizuku permission not granted"
            _connectionState.value == ConnectionState.CONNECTED -> "Shizuku connected"
            else -> "Shizuku status unknown"
        }
    }

    /**
     * Attempt to connect to Shizuku.
     */
    fun connect() {
        viewModelScope.launch {
            val success = shizuku.connect()
            if (!success) {
                _statusMessage.value = "Connection failed. See troubleshooting below."
            } else {
                _statusMessage.value = "Shizuku connected"
            }
        }
    }

    /**
     * Disconnect from Shizuku.
     */
    fun disconnect() {
        shizuku.disconnect()
        _statusMessage.value = "Shizuku disconnected"
    }

    /**
     * Open Shizuku app settings (if installed) so the user can grant permission.
     */
    fun openShizukuSettings() {
        val intent = context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
        if (intent != null) {
            context.startActivity(intent)
        } else {
            // Fallback: open app details page
            val detailIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            detailIntent.data = android.net.Uri.parse("package:moe.shizuku.privileged.api")
            context.startActivity(detailIntent)
        }
    }

    /**
     * Return human-readable troubleshooting guidance.
     */
    fun troubleshootingSteps(): List<String> {
        return when {
            !_isInstalled.value -> listOf(
                "Install Shizuku from https://shizuku.rikka.app/ or GitHub Releases.",
                "After installation, open Shizuku and follow the on-screen setup.",
                "On non-rooted devices, start the service via ADB: adb shell shizuku --start"
            )
            !_isServiceRunning.value -> listOf(
                "Start the Shizuku service from the Shizuku app.",
                "On non-rooted devices, the service must be restarted after each reboot.",
                "Use ADB: adb shell shizuku --start"
            )
            !_isPermissionGranted.value -> listOf(
                "Grant Nexos permission in the Shizuku app.",
                "Open Shizuku, find 'Nexos', and tap to allow access.",
                "Without this grant, Enhanced mode features remain unavailable."
            )
            else -> listOf("Shizuku appears to be set up correctly.")
        }
    }

    companion object {
        fun create(context: Context): ShizukuConnectionViewModel {
            return ShizukuConnectionViewModel(context.applicationContext)
        }
    }
}

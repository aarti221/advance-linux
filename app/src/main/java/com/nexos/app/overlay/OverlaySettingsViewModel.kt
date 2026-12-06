package com.nexos.app.overlay

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * OverlaySettingsViewModel — manages overlay settings (position, transparency, size, auto-hide).
 */
class OverlaySettingsViewModel private constructor(
    private val context: Context
) : ViewModel() {

    private val permissionManager = OverlayPermissionManager.get(context)

    private val _isPermissionGranted = MutableStateFlow(false)
    val isPermissionGranted: StateFlow<Boolean> = _isPermissionGranted.asStateFlow()

    private val _alpha = MutableStateFlow(0.9f)
    val alpha: StateFlow<Float> = _alpha.asStateFlow()

    private val _size = MutableStateFlow(OverlaySize.MEDIUM)
    val size: StateFlow<OverlaySize> = _size.asStateFlow()

    private val _autoHide = MutableStateFlow(true)
    val autoHide: StateFlow<Boolean> = _autoHide.asStateFlow()

    init {
        _isPermissionGranted.value = permissionManager.isOverlayPermissionGranted()
    }

    fun refreshPermission() {
        _isPermissionGranted.value = permissionManager.isOverlayPermissionGranted()
    }

    fun openOverlaySettings() {
        permissionManager.openOverlaySettings()
    }

    fun startOverlay() {
        if (permissionManager.isOverlayPermissionGranted()) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, OverlayService::class.java)
            )
        }
    }

    fun stopOverlay() {
        context.stopService(Intent(context, OverlayService::class.java))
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

    fun explanationText(): String {
        return permissionManager.explanationText()
    }

    companion object {
        fun create(context: Context): OverlaySettingsViewModel {
            return OverlaySettingsViewModel(context.applicationContext)
        }
    }
}

package com.nexos.app.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * SettingsViewModel — manages all settings categories.
 *
 * Provides typed getters/setters backed by DataStore via SettingsStore.
 * Each setting maps to a screen section (General, Library, Performance,
 * Shizuku, Overlay, Monitoring, Dashboard, Notifications, Updates, About).
 */
class SettingsViewModel private constructor(
    private val context: Context,
    private val store: SettingsStore
) : ViewModel() {

    private val flows = SettingsFlows(store)

    // ── Exposed flows ──
    private val _theme = MutableStateFlow<String>("")
    val theme: StateFlow<String> = _theme
    private val _hapticsEnabled = MutableStateFlow<Boolean>(true)
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled
    private val _reducedMotion = MutableStateFlow<Boolean>(false)
    val reducedMotion: StateFlow<Boolean> = _reducedMotion
    private val _defaultProfile = MutableStateFlow<String>("Standard")
    val defaultProfile: StateFlow<String> = _defaultProfile
    private val _autoOptimize = MutableStateFlow<Boolean>(false)
    val autoOptimize: StateFlow<Boolean> = _autoOptimize
    private val _enhancedMode = MutableStateFlow<Boolean>(false)
    val enhancedMode: StateFlow<Boolean> = _enhancedMode
    private val _overlayEnabled = MutableStateFlow<Boolean>(false)
    val overlayEnabled: StateFlow<Boolean> = _overlayEnabled
    private val _overlayAlpha = MutableStateFlow<Float>(0.9f)
    val overlayAlpha: StateFlow<Float> = _overlayAlpha
    private val _gamingNotifications = MutableStateFlow<Boolean>(true)
    val gamingNotifications: StateFlow<Boolean> = _gamingNotifications
    private val _thermalAlerts = MutableStateFlow<Boolean>(true)
    val thermalAlerts: StateFlow<Boolean> = _thermalAlerts
    private val _autoCheckUpdates = MutableStateFlow<Boolean>(true)
    val autoCheckUpdates: StateFlow<Boolean> = _autoCheckUpdates

    init {
        viewModelScope.launch {
            flows.theme.collect { _theme.value = it }
        }
        viewModelScope.launch {
            flows.hapticsEnabled.collect { _hapticsEnabled.value = it }
        }
        viewModelScope.launch {
            flows.reducedMotion.collect { _reducedMotion.value = it }
        }
        viewModelScope.launch {
            flows.defaultProfile.collect { _defaultProfile.value = it }
        }
        viewModelScope.launch {
            flows.autoOptimize.collect { _autoOptimize.value = it }
        }
        viewModelScope.launch {
            flows.enhancedMode.collect { _enhancedMode.value = it }
        }
        viewModelScope.launch {
            flows.overlayEnabled.collect { _overlayEnabled.value = it }
        }
        viewModelScope.launch {
            flows.overlayAlpha.collect { _overlayAlpha.value = it }
        }
        viewModelScope.launch {
            flows.gamingNotifications.collect { _gamingNotifications.value = it }
        }
        viewModelScope.launch {
            flows.thermalAlerts.collect { _thermalAlerts.value = it }
        }
        viewModelScope.launch {
            flows.autoCheckUpdates.collect { _autoCheckUpdates.value = it }
        }
    }

    // ── General ──
    fun setTheme(value: String) {
        viewModelScope.launch { store.setTheme(value) }
        _theme.value = value
    }

    fun setHapticsEnabled(value: Boolean) {
        viewModelScope.launch { store.setHapticsEnabled(value) }
        _hapticsEnabled.value = value
    }

    fun setReducedMotion(value: Boolean) {
        viewModelScope.launch { store.setReducedMotion(value) }
        _reducedMotion.value = value
    }

    // ── Performance ──
    fun setDefaultProfile(value: String) {
        viewModelScope.launch { store.setDefaultProfile(value) }
        _defaultProfile.value = value
    }

    fun setAutoOptimize(value: Boolean) {
        viewModelScope.launch { store.setAutoOptimize(value) }
        _autoOptimize.value = value
    }

    // ── Shizuku ──
    fun setEnhancedMode(value: Boolean) {
        viewModelScope.launch { store.setEnhancedMode(value) }
        _enhancedMode.value = value
    }

    // ── Overlay ──
    fun setOverlayEnabled(value: Boolean) {
        viewModelScope.launch { store.setOverlayEnabled(value) }
        _overlayEnabled.value = value
    }

    fun setOverlayAlpha(value: Float) {
        viewModelScope.launch { store.setOverlayAlpha(value) }
        _overlayAlpha.value = value
    }

    // ── Notifications ──
    fun setGamingNotifications(value: Boolean) {
        viewModelScope.launch { store.setGamingNotifications(value) }
        _gamingNotifications.value = value
    }

    fun setThermalAlerts(value: Boolean) {
        viewModelScope.launch { store.setThermalAlerts(value) }
        _thermalAlerts.value = value
    }

    // ── Updates ──
    fun setAutoCheckUpdates(value: Boolean) {
        viewModelScope.launch { store.setAutoCheckUpdates(value) }
        _autoCheckUpdates.value = value
    }

    companion object {
        fun create(context: Context): SettingsViewModel {
            val store = SettingsStore.get(context.applicationContext)
            return SettingsViewModel(context.applicationContext, store)
        }
    }
}

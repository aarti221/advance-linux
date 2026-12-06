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
    val theme: StateFlow<String> = MutableStateFlow("")
    val hapticsEnabled: StateFlow<Boolean> = MutableStateFlow(true)
    val reducedMotion: StateFlow<Boolean> = MutableStateFlow(false)
    val defaultProfile: StateFlow<String> = MutableStateFlow("Standard")
    val autoOptimize: StateFlow<Boolean> = MutableStateFlow(false)
    val enhancedMode: StateFlow<Boolean> = MutableStateFlow(false)
    val overlayEnabled: StateFlow<Boolean> = MutableStateFlow(false)
    val overlayAlpha: StateFlow<Float> = MutableStateFlow(0.9f)
    val gamingNotifications: StateFlow<Boolean> = MutableStateFlow(true)
    val thermalAlerts: StateFlow<Boolean> = MutableStateFlow(true)
    val autoCheckUpdates: StateFlow<Boolean> = MutableStateFlow(true)

    init {
        viewModelScope.launch {
            flows.theme.collect { theme.value = it }
        }
        viewModelScope.launch {
            flows.hapticsEnabled.collect { hapticsEnabled.value = it }
        }
        viewModelScope.launch {
            flows.reducedMotion.collect { reducedMotion.value = it }
        }
        viewModelScope.launch {
            flows.defaultProfile.collect { defaultProfile.value = it }
        }
        viewModelScope.launch {
            flows.autoOptimize.collect { autoOptimize.value = it }
        }
        viewModelScope.launch {
            flows.enhancedMode.collect { enhancedMode.value = it }
        }
        viewModelScope.launch {
            flows.overlayEnabled.collect { overlayEnabled.value = it }
        }
        viewModelScope.launch {
            flows.overlayAlpha.collect { overlayAlpha.value = it }
        }
        viewModelScope.launch {
            flows.gamingNotifications.collect { gamingNotifications.value = it }
        }
        viewModelScope.launch {
            flows.thermalAlerts.collect { thermalAlerts.value = it }
        }
        viewModelScope.launch {
            flows.autoCheckUpdates.collect { autoCheckUpdates.value = it }
        }
    }

    // ── General ──
    fun setTheme(value: String) {
        viewModelScope.launch { store.setTheme(value) }
        theme.value = value
    }

    fun setHapticsEnabled(value: Boolean) {
        viewModelScope.launch { store.setHapticsEnabled(value) }
        hapticsEnabled.value = value
    }

    fun setReducedMotion(value: Boolean) {
        viewModelScope.launch { store.setReducedMotion(value) }
        reducedMotion.value = value
    }

    // ── Performance ──
    fun setDefaultProfile(value: String) {
        viewModelScope.launch { store.setDefaultProfile(value) }
        defaultProfile.value = value
    }

    fun setAutoOptimize(value: Boolean) {
        viewModelScope.launch { store.setAutoOptimize(value) }
        autoOptimize.value = value
    }

    // ── Shizuku ──
    fun setEnhancedMode(value: Boolean) {
        viewModelScope.launch { store.setEnhancedMode(value) }
        enhancedMode.value = value
    }

    // ── Overlay ──
    fun setOverlayEnabled(value: Boolean) {
        viewModelScope.launch { store.setOverlayEnabled(value) }
        overlayEnabled.value = value
    }

    fun setOverlayAlpha(value: Float) {
        viewModelScope.launch { store.setOverlayAlpha(value) }
        overlayAlpha.value = value
    }

    // ── Notifications ──
    fun setGamingNotifications(value: Boolean) {
        viewModelScope.launch { store.setGamingNotifications(value) }
        gamingNotifications.value = value
    }

    fun setThermalAlerts(value: Boolean) {
        viewModelScope.launch { store.setThermalAlerts(value) }
        thermalAlerts.value = value
    }

    // ── Updates ──
    fun setAutoCheckUpdates(value: Boolean) {
        viewModelScope.launch { store.setAutoCheckUpdates(value) }
        autoCheckUpdates.value = value
    }

    companion object {
        fun create(context: Context): SettingsViewModel {
            val store = SettingsStore.get(context.applicationContext)
            return SettingsViewModel(context.applicationContext, store)
        }
    }
}

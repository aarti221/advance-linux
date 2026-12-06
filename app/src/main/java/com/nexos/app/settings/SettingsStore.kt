package com.nexos.app.settings

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

/**
 * SettingsStore — persistent settings using DataStore Preferences.
 *
 * All settings are stored locally on the device. Nothing is transmitted
 * without user consent (NEXOS §21 Privacy & Security).
 */
private val Context.nexosDataStore by preferencesDataStore(name = "nexos_settings")

class SettingsStore private constructor(
    private val context: Context,
    private val scope: CoroutineScope
) {

    internal val dataStore = context.nexosDataStore

    // ── General ──
    internal val themeKey = stringPreferencesKey("theme")
    private val languageKey = stringPreferencesKey("language")
    internal val hapticsKey = booleanPreferencesKey("haptics_enabled")
    private val animationIntensityKey = floatPreferencesKey("animation_intensity")
    internal val reducedMotionKey = booleanPreferencesKey("reduced_motion")
    private val startupBehaviorKey = stringPreferencesKey("startup_behavior")

    // ── Game Library ──
    private val autoDetectGamesKey = booleanPreferencesKey("auto_detect_games")
    private val sortByKey = stringPreferencesKey("library_sort_by")
    private val showFavoritesFirstKey = booleanPreferencesKey("show_favorites_first")

    // ── Performance ──
    internal val defaultProfileKey = stringPreferencesKey("default_performance_profile")
    internal val autoOptimizeKey = booleanPreferencesKey("auto_optimize")
    private val restoreAfterGamingKey = booleanPreferencesKey("restore_after_gaming")
    private val thermalWarningsKey = booleanPreferencesKey("thermal_warnings")
    private val batteryWarningsKey = booleanPreferencesKey("battery_warnings")

    // ── Shizuku ──
    internal val enhancedModeKey = booleanPreferencesKey("enhanced_mode")

    // ── Overlay ──
    internal val overlayEnabledKey = booleanPreferencesKey("overlay_enabled")
    internal val overlayAlphaKey = floatPreferencesKey("overlay_alpha")
    private val overlaySizeKey = stringPreferencesKey("overlay_size")
    private val overlayAutoHideKey = booleanPreferencesKey("overlay_auto_hide")

    // ── Monitoring ──
    private val samplingModeKey = stringPreferencesKey("monitoring_sampling_mode")
    private val graphHistoryMinutesKey = stringPreferencesKey("monitoring_graph_history_minutes")

    // ── Dashboard ──
    private val autoEnterLandscapeKey = booleanPreferencesKey("auto_enter_landscape")
    private val dashboardLayoutKey = stringPreferencesKey("dashboard_layout")

    // ── Notifications ──
    internal val gamingNotificationsKey = booleanPreferencesKey("gaming_notifications")
    private val sessionSummariesKey = booleanPreferencesKey("session_summaries")
    internal val thermalAlertsKey = booleanPreferencesKey("thermal_alerts")
    private val optimizationResultsKey = booleanPreferencesKey("optimization_results")

    // ── Updates ──
    internal val autoCheckUpdatesKey = booleanPreferencesKey("auto_check_updates")
    private val updateCheckFrequencyKey = stringPreferencesKey("update_check_frequency")

    init {
        // Set defaults if not present
        scope.launch {
            dataStore.edit { preferences ->
                preferences[themeKey] = preferences[themeKey] ?: "dark"
                preferences[languageKey] = preferences[languageKey] ?: "en"
                preferences[hapticsKey] = preferences[hapticsKey] ?: true
                preferences[animationIntensityKey] = preferences[animationIntensityKey] ?: 1.0f
                preferences[reducedMotionKey] = preferences[reducedMotionKey] ?: false
                preferences[startupBehaviorKey] = preferences[startupBehaviorKey] ?: "home"

                preferences[autoDetectGamesKey] = preferences[autoDetectGamesKey] ?: true
                preferences[sortByKey] = preferences[sortByKey] ?: "name"
                preferences[showFavoritesFirstKey] = preferences[showFavoritesFirstKey] ?: false

                preferences[defaultProfileKey] = preferences[defaultProfileKey] ?: "Standard"
                preferences[autoOptimizeKey] = preferences[autoOptimizeKey] ?: false
                preferences[restoreAfterGamingKey] = preferences[restoreAfterGamingKey] ?: true
                preferences[thermalWarningsKey] = preferences[thermalWarningsKey] ?: true
                preferences[batteryWarningsKey] = preferences[batteryWarningsKey] ?: true

                preferences[enhancedModeKey] = preferences[enhancedModeKey] ?: false

                preferences[overlayEnabledKey] = preferences[overlayEnabledKey] ?: false
                preferences[overlayAlphaKey] = preferences[overlayAlphaKey] ?: 0.9f
                preferences[overlaySizeKey] = preferences[overlaySizeKey] ?: "medium"
                preferences[overlayAutoHideKey] = preferences[overlayAutoHideKey] ?: true

                preferences[samplingModeKey] = preferences[samplingModeKey] ?: "active"
                preferences[graphHistoryMinutesKey] = preferences[graphHistoryMinutesKey] ?: "5"

                preferences[autoEnterLandscapeKey] = preferences[autoEnterLandscapeKey] ?: false
                preferences[dashboardLayoutKey] = preferences[dashboardLayoutKey] ?: "three_zone"

                preferences[gamingNotificationsKey] = preferences[gamingNotificationsKey] ?: true
                preferences[sessionSummariesKey] = preferences[sessionSummariesKey] ?: true
                preferences[thermalAlertsKey] = preferences[thermalAlertsKey] ?: true
                preferences[optimizationResultsKey] = preferences[optimizationResultsKey] ?: true

                preferences[autoCheckUpdatesKey] = preferences[autoCheckUpdatesKey] ?: true
                preferences[updateCheckFrequencyKey] = preferences[updateCheckFrequencyKey] ?: "daily"
            }
        }
    }

    // ── General ──
    suspend fun getTheme(): String = dataStore.data.map { it[themeKey] ?: "dark" }.first()
    suspend fun setTheme(value: String) = dataStore.edit { it[themeKey] = value }

    suspend fun getHapticsEnabled(): Boolean = dataStore.data.map { it[hapticsKey] ?: true }.first()
    suspend fun setHapticsEnabled(value: Boolean) = dataStore.edit { it[hapticsKey] = value }

    suspend fun getReducedMotion(): Boolean = dataStore.data.map { it[reducedMotionKey] ?: false }.first()
    suspend fun setReducedMotion(value: Boolean) = dataStore.edit { it[reducedMotionKey] = value }

    // ── Performance ──
    suspend fun getDefaultProfile(): String = dataStore.data.map { it[defaultProfileKey] ?: "Standard" }.first()
    suspend fun setDefaultProfile(value: String) = dataStore.edit { it[defaultProfileKey] = value }

    suspend fun getAutoOptimize(): Boolean = dataStore.data.map { it[autoOptimizeKey] ?: false }.first()
    suspend fun setAutoOptimize(value: Boolean) = dataStore.edit { it[autoOptimizeKey] = value }

    suspend fun getRestoreAfterGaming(): Boolean = dataStore.data.map { it[restoreAfterGamingKey] ?: true }.first()
    suspend fun setRestoreAfterGaming(value: Boolean) = dataStore.edit { it[restoreAfterGamingKey] = value }

    suspend fun getThermalWarnings(): Boolean = dataStore.data.map { it[thermalWarningsKey] ?: true }.first()
    suspend fun setThermalWarnings(value: Boolean) = dataStore.edit { it[thermalWarningsKey] = value }

    // ── Shizuku ──
    suspend fun getEnhancedMode(): Boolean = dataStore.data.map { it[enhancedModeKey] ?: false }.first()
    suspend fun setEnhancedMode(value: Boolean) = dataStore.edit { it[enhancedModeKey] = value }

    // ── Overlay ──
    suspend fun getOverlayEnabled(): Boolean = dataStore.data.map { it[overlayEnabledKey] ?: false }.first()
    suspend fun setOverlayEnabled(value: Boolean) = dataStore.edit { it[overlayEnabledKey] = value }

    suspend fun getOverlayAlpha(): Float = dataStore.data.map { it[overlayAlphaKey] ?: 0.9f }.first()
    suspend fun setOverlayAlpha(value: Float) = dataStore.edit { it[overlayAlphaKey] = value }

    suspend fun getOverlaySize(): String = dataStore.data.map { it[overlaySizeKey] ?: "medium" }.first()
    suspend fun setOverlaySize(value: String) = dataStore.edit { it[overlaySizeKey] = value }

    suspend fun getOverlayAutoHide(): Boolean = dataStore.data.map { it[overlayAutoHideKey] ?: true }.first()
    suspend fun setOverlayAutoHide(value: Boolean) = dataStore.edit { it[overlayAutoHideKey] = value }

    // ── Monitoring ──
    suspend fun getSamplingMode(): String = dataStore.data.map { it[samplingModeKey] ?: "active" }.first()
    suspend fun setSamplingMode(value: String) = dataStore.edit { it[samplingModeKey] = value }

    // ── Dashboard ──
    suspend fun getAutoEnterLandscape(): Boolean = dataStore.data.map { it[autoEnterLandscapeKey] ?: false }.first()
    suspend fun setAutoEnterLandscape(value: Boolean) = dataStore.edit { it[autoEnterLandscapeKey] = value }

    // ── Notifications ──
    suspend fun getGamingNotifications(): Boolean = dataStore.data.map { it[gamingNotificationsKey] ?: true }.first()
    suspend fun setGamingNotifications(value: Boolean) = dataStore.edit { it[gamingNotificationsKey] = value }

    suspend fun getSessionSummaries(): Boolean = dataStore.data.map { it[sessionSummariesKey] ?: true }.first()
    suspend fun setSessionSummaries(value: Boolean) = dataStore.edit { it[sessionSummariesKey] = value }

    suspend fun getThermalAlerts(): Boolean = dataStore.data.map { it[thermalAlertsKey] ?: true }.first()
    suspend fun setThermalAlerts(value: Boolean) = dataStore.edit { it[thermalAlertsKey] = value }

    // ── Updates ──
    suspend fun getAutoCheckUpdates(): Boolean = dataStore.data.map { it[autoCheckUpdatesKey] ?: true }.first()
    suspend fun setAutoCheckUpdates(value: Boolean) = dataStore.edit { it[autoCheckUpdatesKey] = value }

    companion object {
        @Volatile private var instance: SettingsStore? = null
        fun get(context: Context): SettingsStore {
            return instance ?: synchronized(this) {
                instance ?: SettingsStore(context.applicationContext, CoroutineScope(Dispatchers.Main.immediate)).also {
                    instance = it
                }
            }
        }
    }
}

/**
 * Observable settings flows for UI.
 */
class SettingsFlows(private val store: SettingsStore) {

    val theme: Flow<String> = store.dataStore.data.map { it[store.themeKey] ?: "dark" }
    val hapticsEnabled: Flow<Boolean> = store.dataStore.data.map { it[store.hapticsKey] ?: true }
    val reducedMotion: Flow<Boolean> = store.dataStore.data.map { it[store.reducedMotionKey] ?: false }
    val defaultProfile: Flow<String> = store.dataStore.data.map { it[store.defaultProfileKey] ?: "Standard" }
    val autoOptimize: Flow<Boolean> = store.dataStore.data.map { it[store.autoOptimizeKey] ?: false }
    val enhancedMode: Flow<Boolean> = store.dataStore.data.map { it[store.enhancedModeKey] ?: false }
    val overlayEnabled: Flow<Boolean> = store.dataStore.data.map { it[store.overlayEnabledKey] ?: false }
    val overlayAlpha: Flow<Float> = store.dataStore.data.map { it[store.overlayAlphaKey] ?: 0.9f }
    val gamingNotifications: Flow<Boolean> = store.dataStore.data.map { it[store.gamingNotificationsKey] ?: true }
    val thermalAlerts: Flow<Boolean> = store.dataStore.data.map { it[store.thermalAlertsKey] ?: true }
    val autoCheckUpdates: Flow<Boolean> = store.dataStore.data.map { it[store.autoCheckUpdatesKey] ?: true }
}

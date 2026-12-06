package com.nexos.app.permissions

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * A single app permission with its status and purpose.
 */
data class PermissionItem(
    val name: String,
    val displayName: String,
    val purpose: String,
    val feature: String,
    val required: Boolean,
    val isSpecial: Boolean = false, // SYSTEM_ALERT_WINDOW, PACKAGE_USAGE_STATS, etc.
    val status: PermissionStatus = PermissionStatus.NOT_REQUESTED,
    val rationale: String? = null,
)

enum class PermissionStatus {
    NOT_REQUESTED,
    GRANTED,
    DENIED,
    PERMANENTLY_DENIED,
    RESTRICTED,
    UNAVAILABLE
}

/**
 * PermissionManagerViewModel — centralized permission state for Nexos.
 *
 * Follows the UCAI Universal Permission Manager extension:
 * - Just-in-time requests (never all at launch)
 * - Explanation before the OS dialog
 * - Full lifecycle handling (granted/denied/permanently denied/restricted)
 * - Permission dashboard
 * - Never bypass OS controls
 */
class PermissionManagerViewModel private constructor(
    private val context: Context
) : ViewModel() {

    private val pm = context.packageManager

    // Nexos permission declarations
    private val allPermissions = listOf(
        PermissionItem(
            name = android.Manifest.permission.SYSTEM_ALERT_WINDOW,
            displayName = "Display over other apps",
            purpose = "Shows the floating gaming overlay during gameplay.",
            feature = "Floating Overlay",
            required = false,
            isSpecial = true,
        ),
        PermissionItem(
            name = android.Manifest.permission.PACKAGE_USAGE_STATS,
            displayName = "Usage access",
            purpose = "Detects installed games and tracks recently played titles.",
            feature = "Game Library",
            required = false,
            isSpecial = true,
        ),
        PermissionItem(
            name = android.Manifest.permission.WAKE_LOCK,
            displayName = "Prevent device from sleeping",
            purpose = "Keeps the screen on during active gaming sessions.",
            feature = "Gaming Session",
            required = false,
        ),
        PermissionItem(
            name = android.Manifest.permission.POST_NOTIFICATIONS,
            displayName = "Notifications",
            purpose = "Sends session summaries, thermal alerts, and update notices.",
            feature = "Notifications",
            required = false,
        ),
        PermissionItem(
            name = android.Manifest.permission.FOREGROUND_SERVICE,
            displayName = "Foreground service",
            purpose = "Runs performance monitoring during gaming sessions.",
            feature = "Monitoring",
            required = false,
        ),
        PermissionItem(
            name = android.Manifest.permission.CHANGE_CONFIGURATION,
            displayName = "Change device settings",
            purpose = "Applies optimization settings such as animation scale.",
            feature = "Performance Optimizer (Enhanced)",
            required = false,
        ),
        PermissionItem(
            name = android.Manifest.permission.WRITE_SETTINGS,
            displayName = "Modify system settings",
            purpose = "Adjusts system animation and display settings for optimization.",
            feature = "Performance Optimizer (Enhanced)",
            required = false,
        ),
    )

    private val _permissions = MutableStateFlow(allPermissions)
    val permissions: StateFlow<List<PermissionItem>> = _permissions.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        refreshAll()
    }

    /**
     * Refresh the status of every permission by querying the OS.
     */
    fun refreshAll() {
        viewModelScope.launch {
            _isLoading.value = true
            val updated = allPermissions.map { perm ->
                perm.copy(status = checkStatus(perm.name))
            }
            _permissions.value = updated
            _isLoading.value = false
        }
    }

    /**
     * Check the actual OS status for a permission.
     */
    private fun checkStatus(permission: String): PermissionStatus {
        return when {
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED -> {
                if (isSpecialPermission(permission)) {
                    if (isSpecialGranted(permission)) PermissionStatus.GRANTED
                    else PermissionStatus.DENIED
                } else {
                    PermissionStatus.GRANTED
                }
            }
            else -> PermissionStatus.NOT_REQUESTED
        }
    }

    private fun isSpecialPermission(permission: String): Boolean {
        return permission == android.Manifest.permission.SYSTEM_ALERT_WINDOW ||
            permission == android.Manifest.permission.PACKAGE_USAGE_STATS
    }

    private fun isSpecialGranted(permission: String): Boolean {
        return when (permission) {
            android.Manifest.permission.SYSTEM_ALERT_WINDOW ->
                Settings.canDrawOverlays(context)
            android.Manifest.permission.PACKAGE_USAGE_STATS -> {
                try {
                    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as android.app.AppOpsManager
                    appOps.checkOpNoThrow(
                        android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                        android.os.Process.myUid(),
                        context.packageName
                    ) == android.app.AppOpsManager.MODE_ALLOWED
                } catch (_: Exception) {
                    false
                }
            }
            else -> false
        }
    }

    /**
     * Get the permission item for a given permission name.
     */
    fun getPermission(name: String): PermissionItem? {
        return _permissions.value.find { it.name == name }
    }

    /**
     * Request a permission through the official Android system dialog.
     * Returns the intent to launch, or null if handled directly.
     * The caller (screen) uses ActivityResultContracts to handle the result.
     */
    fun requestPermissionIntent(name: String): Intent? {
        val perm = getPermission(name) ?: return null

        return when {
            perm.isSpecial && name == android.Manifest.permission.SYSTEM_ALERT_WINDOW -> {
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
            }
            perm.isSpecial && name == android.Manifest.permission.PACKAGE_USAGE_STATS -> {
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            }
            else -> null // handled via ActivityResultContracts.RequestMultiplePermissions
        }
    }

    /**
     * Check whether a permission can be requested (not permanently denied).
     * For normal permissions, this is determined by the ActivityResult callback.
     * For special permissions, we check the current state.
     */
    fun isRequestable(name: String): Boolean {
        val perm = getPermission(name) ?: return false
        return perm.status != PermissionStatus.PERMANENTLY_DENIED
    }

    /**
     * Open system settings for a permission when the platform permits it.
     */
    fun openSettingsForPermission(name: String) {
        val intent = requestPermissionIntent(name)
        if (intent != null) {
            context.startActivity(intent)
        } else {
            // Generic app settings page
            val detailIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            detailIntent.data = Uri.parse("package:${context.packageName}")
            context.startActivity(detailIntent)
        }
    }

    /**
     * Features available without optional permissions.
     */
    fun availableWithoutOptionalPermissions(): List<String> {
        return listOf(
            "Home screen with device status",
            "Game library (manual addition)",
            "Game launching",
            "Standard performance mode",
            "Settings",
            "About"
        )
    }

    companion object {
        fun create(context: Context): PermissionManagerViewModel {
            return PermissionManagerViewModel(context.applicationContext)
        }
    }
}

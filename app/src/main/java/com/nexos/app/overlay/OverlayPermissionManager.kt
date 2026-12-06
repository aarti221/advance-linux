package com.nexos.app.overlay

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker

/**
 * OverlayPermissionManager — manages SYSTEM_ALERT_WINDOW permission.
 *
 * This is a special app access permission, not a runtime permission.
 * It must be requested through the system settings page, not via
 * ActivityResultContracts.
 *
 * Nexos never assumes the permission is granted; it checks before
 * showing the overlay and explains why it's needed.
 */
class OverlayPermissionManager private constructor(
    private val context: Context
) {

    /**
     * Check whether the overlay permission is currently granted.
     */
    fun isOverlayPermissionGranted(): Boolean {
        return Settings.canDrawOverlays(context)
    }

    /**
     * Open the system settings page to grant overlay permission.
     */
    fun openOverlaySettings() {
        val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /**
     * Returns a human-readable explanation of why the permission is needed.
     */
    fun explanationText(): String {
        return "Nexos needs \"Display over other apps\" permission to show the floating gaming " +
            "overlay during gameplay. The overlay appears only when you open it and can be " +
            "dismissed at any time. It does not appear over secure screens or protected apps."
    }

    companion object {
        @Volatile private var instance: OverlayPermissionManager? = null
        fun get(context: Context): OverlayPermissionManager {
            return instance ?: synchronized(this) {
                instance ?: OverlayPermissionManager(context.applicationContext).also { instance = it }
            }
        }
    }
}

package com.nexos.app.overlay

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.ServiceCompat
import com.nexos.app.design.NexosTheme

/** Foreground service that hosts the optional floating gaming overlay. */
class OverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private lateinit var overlayWindow: OverlayWindow
    private var isWindowAttached = false

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        overlayWindow = OverlayWindow.create(this)
        overlayWindow.setContent {
            NexosTheme {
                OverlayUi(onClose = { stopSelf() })
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!OverlayPermissionManager.get(this).isOverlayPermissionGranted()) {
            Log.w(TAG, "Overlay permission is not granted; stopping overlay service.")
            stopSelf(startId)
            return START_NOT_STICKY
        }

        try {
            val foregroundType = if (Build.VERSION.SDK_INT >= 34) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                OVERLAY_SERVICE_NOTIFICATION_ID,
                OverlayNotification.create(this),
                foregroundType
            )
            showOverlay()
        } catch (e: Exception) {
            Log.e(TAG, "Unable to start the overlay service", e)
            stopSelf(startId)
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        removeOverlayWindow()
        overlayWindow.dispose()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun showOverlay() {
        if (isWindowAttached) return
        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 100
            packageName = this@OverlayService.packageName
        }
        windowManager.addView(overlayWindow, params)
        isWindowAttached = true
    }

    private fun removeOverlayWindow() {
        if (!isWindowAttached) return
        try {
            windowManager.removeView(overlayWindow)
        } catch (e: Exception) {
            Log.w(TAG, "Overlay view was already detached", e)
        } finally {
            isWindowAttached = false
        }
    }

    companion object {
        private const val TAG = "NexosOverlayService"
        private const val OVERLAY_SERVICE_NOTIFICATION_ID = 1001
    }
}

object OverlayNotification {
    fun create(context: android.content.Context): android.app.Notification {
        val channelId = "nexos_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                channelId,
                "Nexos Overlay",
                android.app.NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Nexos floating gaming overlay service"
            }
            val manager = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE)
                as android.app.NotificationManager
            manager.createNotificationChannel(channel)
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.Notification.Builder(context, channelId)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(context)
        }.setContentTitle("Nexos Overlay Active")
            .setContentText("Floating gaming overlay is running")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .build()
    }
}

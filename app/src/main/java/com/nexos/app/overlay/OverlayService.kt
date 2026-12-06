package com.nexos.app.overlay

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.ServiceCompat
import androidx.core.app.ServiceStartNotSupportedException
import androidx.core.content.ContextCompat
import com.nexos.app.monitoring.MonitoringManager
import com.nexos.app.monitoring.model.SamplingMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.DelayKt

/**
 * OverlayService — foreground service that hosts the Nexos floating overlay window.
 *
 * The overlay is displayed via WindowManager with TYPE_APPLICATION_OVERLAY.
 * It runs as a foreground service so the system doesn't kill it during gaming.
 */
class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var overlayWindow: OverlayWindow
    private var isWindowAttached = false

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        overlayWindow = OverlayWindow(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Start as foreground service
        try {
            ServiceCompat.startForeground(
                this,
                OVERLAY_SERVICE_NOTIFICATION_ID,
                OverlayNotification.create(this),
                ServiceCompat.FOREGROUND_SERVICE_SPECIAL_USE
            )
        } catch (e: Exception) {
            // Foreground service not supported on this version; continue anyway
        }

        // Start monitoring at intensive sampling for the overlay
        CoroutineScope(Dispatchers.Main.immediate).launch {
            MonitoringManager.get(applicationContext).startMonitoring(SamplingMode.INTENSIVE)
        }

        return START_STICKY
    }

    override fun onDestroy() {
        MonitoringManager.get(applicationContext).stopMonitoring()
        removeOverlayWindow()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * Show the overlay window.
     */
    fun showOverlay() {
        if (isWindowAttached) return
        try {
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                android.graphics.PixelFormat.TRANSLUCENT
            )
            params.gravity = Gravity.TOP or Gravity.START
            params.x = 100
            params.y = 100
            params.packageName = packageName

            windowManager.addView(overlayWindow.view, params)
            isWindowAttached = true
        } catch (e: Exception) {
            // Window may not be addable (permission denied, etc.)
        }
    }

    /**
     * Hide the overlay window.
     */
    fun hideOverlay() {
        removeOverlayWindow()
    }

    private fun removeOverlayWindow() {
        if (isWindowAttached) {
            try {
                windowManager.removeView(overlayWindow.view)
            } catch (_: Exception) {
                // view may already be removed
            }
            isWindowAttached = false
        }
    }

    companion object {
        private const val OVERLAY_SERVICE_NOTIFICATION_ID = 1001
    }
}

/**
 * Notification for the overlay foreground service.
 */
object OverlayNotification {
    fun create(context: Context): android.app.Notification {
        val channelId = "nexos_overlay_channel"
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                channelId,
                "Nexos Overlay",
                android.app.NotificationManager.IMPORTANCE_LOW
            )
            channel.description = "Nexos floating overlay service"
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            nm.createNotificationChannel(channel)
        }

        return android.app.Notification.Builder(context, channelId)
            .setContentTitle("Nexos Overlay Active")
            .setContentText("Floating gaming overlay is running")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .build()
    }
}

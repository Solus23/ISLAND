package com.example.dynamicisland.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.dynamicisland.core.AppContainer
import com.example.dynamicisland.core.DynamicIslandApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * Standard overlay service using TYPE_APPLICATION_OVERLAY.
 * Also hosts the foreground notification when the elevated Accessibility layer is not active.
 */
class IslandOverlayService : Service() {

    private lateinit var container: AppContainer
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var overlayHost: IslandOverlayHost? = null

    override fun onCreate() {
        super.onCreate()
        container = (applicationContext as DynamicIslandApplication).container
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // If elevated Accessibility overlay is already handling rendering, yield cleanly to avoid duplicate pills
        if (IslandAccessibilityService.isRunning.value && container.currentPreferences.preferAccessibilityOverlay) {
            overlayHost?.detachSafely()
            stopSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            container.setOverlayServiceStatus(false, "Stopped", "Overlay permission is not granted")
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundSafely()
        container.startCoreIntegrations()
        val host = overlayHost ?: IslandOverlayHost(
            serviceContext = this,
            container = container,
            scope = serviceScope,
            windowType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            layerLabel = "Standard Overlay",
            onStatusChanged = { running, layer, error ->
                if (!IslandAccessibilityService.isOverlayAttached.value) {
                    container.setOverlayServiceStatus(running, layer, error)
                }
            }
        ).also { overlayHost = it }

        host.attachIfNeeded()
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        overlayHost?.onConfigurationChanged(newConfig)
    }

    override fun onDestroy() {
        overlayHost?.detachSafely()
        overlayHost = null
        if (!container.currentPreferences.islandEnabled) {
            container.restoreSystemHeadsUpIfModified()
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundSafely() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            FGS_CHANNEL_ID,
            getString(R.string.fgs_channel_name),
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = getString(R.string.fgs_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)

        val tapIntent = PendingIntent.getActivity(
            this,
            1001,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, FGS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tile_island)
            .setContentTitle(getString(R.string.fgs_notification_title))
            .setContentText(getString(R.string.fgs_notification_text))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(tapIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                FGS_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(FGS_NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val FGS_CHANNEL_ID = "dynamic_island_overlay_channel"
        private const val FGS_NOTIFICATION_ID = 1042
    }
}

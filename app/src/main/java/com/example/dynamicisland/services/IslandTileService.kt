package com.example.dynamicisland.services

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.dynamicisland.core.DynamicIslandApplication
import kotlinx.coroutines.launch

/**
 * Quick Settings tile letting the user toggle Dynamic Island directly from the notification shade.
 */
class IslandTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        val container = (applicationContext as? DynamicIslandApplication)?.container ?: return
        val perms = container.permissionManager.readSnapshot()
        if (!perms.coreOverlayReady) {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pending = PendingIntent.getActivity(
                    this,
                    2001,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                startActivityAndCollapse(pending)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
            return
        }

        val nextEnabled = !container.currentPreferences.islandEnabled
        container.applicationScope.launch {
            container.preferencesRepository.updatePreferences { it.copy(islandEnabled = nextEnabled) }
        }
        applyTileVisual(active = nextEnabled, subtitleText = if (nextEnabled) "Active" else "Off")
    }

    private fun updateTileState() {
        val container = (applicationContext as? DynamicIslandApplication)?.container ?: return
        val enabled = container.currentPreferences.islandEnabled
        val perms = container.permissionManager.readSnapshot()
        val subtitle = when {
            !perms.coreOverlayReady -> "Setup needed"
            enabled -> container.overlayLayerLabel.value.takeIf { it != "Stopped" } ?: "Active"
            else -> "Off"
        }
        applyTileVisual(active = enabled && perms.coreOverlayReady, subtitleText = subtitle)
    }

    private fun applyTileVisual(active: Boolean, subtitleText: String) {
        val tile = qsTile ?: return
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = subtitleText
        }
        tile.updateTile()
    }
}

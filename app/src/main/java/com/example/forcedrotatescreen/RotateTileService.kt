package com.example.forcedrotatescreen

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class RotateTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        if (!RotationController.canWrite(this)) {
            // 권한이 없으면 앱을 열어 권한 허용을 안내한다
            openApp()
            return
        }
        RotationController.next(this)
        updateTile()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val mode = if (RotationController.canWrite(this)) {
            RotationController.currentMode(this)
        } else {
            null
        }
        val landscape = mode == RotationController.Mode.LANDSCAPE ||
                mode == RotationController.Mode.REVERSE_LANDSCAPE

        tile.label = getString(R.string.tile_label)
        tile.state = if (landscape) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.icon = Icon.createWithResource(
            this, if (landscape) R.drawable.ic_tile_landscape else R.drawable.ic_tile_portrait
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(mode?.labelRes ?: R.string.tile_needs_permission)
        }
        tile.updateTile()
    }

    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}

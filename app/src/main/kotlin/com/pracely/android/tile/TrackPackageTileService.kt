package com.pracely.android.tile

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.pracely.android.MainActivity

/** Quick Settings tile that opens the Add screen. It shows and sends no package details. */
class TrackPackageTileService : TileService() {

    override fun onStartListening() {
        // It opens a screen rather than switching something, so it is never "on".
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            updateTile()
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated") // The replacement needs Android 14.
    override fun onClick() {
        val intent = trackPackageIntent(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Android asks for the unlock itself. Don't wrap this in unlockAndRun: on Android 15
            // Add then never opened after the phone was unlocked.
            startActivityAndCollapse(
                PendingIntent.getActivity(
                    this,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
        } else {
            unlockAndRun {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        }
    }

    companion object {
        const val ACTION_TRACK_PACKAGE = "com.pracely.android.action.TRACK_PACKAGE"

        fun trackPackageIntent(context: Context): Intent =
            Intent(context, MainActivity::class.java)
                .setAction(ACTION_TRACK_PACKAGE)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP,
                )
    }
}

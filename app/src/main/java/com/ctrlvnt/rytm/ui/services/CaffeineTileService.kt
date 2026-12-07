package com.ctrlvnt.rytm.ui.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat

class CaffeineTileService : TileService() {

    private var wakeLock: PowerManager.WakeLock? = null
    private var isCaffeineActive = false

    private val CHANNEL_ID = "caffeine_channel"

    override fun onClick() {
        super.onClick()
        // Inverte lo stato ad ogni tocco
        isCaffeineActive = !isCaffeineActive

        updateTileUI()
        toggleScreenWake()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun createNotification(): Notification {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Crea il canale invisibile/silenzioso
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Caffeine Attivo",
            NotificationManager.IMPORTANCE_LOW // Low evita che suoni o vibri
        )
        notificationManager.createNotificationChannel(channel)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Schermo sempre acceso")
            .setContentText("Caffeine è attivo in background")
            .setSmallIcon(android.R.drawable.ic_menu_view) // Cambia con la tua icona
            .setOngoing(true)
            .build()
    }

    private fun updateTileUI() {
        val tile = qsTile ?: return

        // Cambia l'aspetto dell'icona (illuminata o spenta)
        tile.state = if (isCaffeineActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE

        tile.updateTile()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    @Suppress("DEPRECATION")
    private fun toggleScreenWake() {
        val powerManager = getSystemService(POWER_SERVICE) as PowerManager

        if (isCaffeineActive) {
            startForeground(101, createNotification())

            wakeLock = powerManager.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ON_AFTER_RELEASE,
                "MyApp::CaffeineWakeLock"
            )
            wakeLock?.acquire(10 * 60 * 1000L) // 10 minuti
        } else {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Rilascia sempre il blocco quando il servizio viene distrutto per evitare battery drain
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
    }
}
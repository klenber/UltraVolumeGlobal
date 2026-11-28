package com.ultravolume.global

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class DspPlaybackService : Service() {
    inner class LocalBinder : Binder() { val service: DspPlaybackService get() = this@DspPlaybackService }
    private val binder = LocalBinder()
    lateinit var engine: DspEngine
        private set

    override fun onCreate() {
        super.onCreate()
        engine = DspEngine(this)
        engine.onPlaybackChanged = { playing ->
            if (playing) showForegroundNotification()
            else stopForeground(STOP_FOREGROUND_REMOVE)
        }
        createNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                showForegroundNotification()
                if (!engine.play()) stopForeground(STOP_FOREGROUND_REMOVE)
            }
            ACTION_PAUSE -> engine.pause()
        }
        return START_NOT_STICKY
    }

    private fun showForegroundNotification() {
        try { startForeground(NOTIFICATION_ID, buildNotification()) } catch (_: Exception) {}
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Reproducción UltraVolume", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(this, 1, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val action = if (engine.isPlaying()) ACTION_PAUSE else ACTION_PLAY
        val icon = if (engine.isPlaying()) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val label = if (engine.isPlaying()) "Pausar" else "Reanudar"
        val control = PendingIntent.getService(this, 2, Intent(this, DspPlaybackService::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("UltraVolume Global")
            .setContentText("Reproducción con DSP del reproductor interno")
            .setContentIntent(openIntent)
            .setOngoing(engine.isPlaying())
            .addAction(icon, label, control)
            .build()
    }

    override fun onDestroy() {
        if (::engine.isInitialized) engine.releasePlayer()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY = "com.ultravolume.global.action.PLAY"
        const val ACTION_PAUSE = "com.ultravolume.global.action.PAUSE"
        private const val CHANNEL_ID = "ultravolume_playback"
        private const val NOTIFICATION_ID = 2401
    }
}

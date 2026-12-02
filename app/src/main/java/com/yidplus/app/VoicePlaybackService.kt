package com.yidplus.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.yidplus.app.ui.ChatVoicePlayer

/**
 * Foreground service that keeps a voice note playing when the chat is left
 * or the screen goes off, like WhatsApp: the voice note plays on until it
 * finishes or is stopped. The audio itself stays in ChatVoicePlayer (one
 * shared MediaPlayer); this service only holds the foreground-service slot
 * (and the player holds a partial wake lock) so Android does not stop the
 * audio when the app goes to the background. The notification has a Stop
 * action and tapping it opens the app.
 */
class VoicePlaybackService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            // Stop the audio first; that also stops this service.
            ChatVoicePlayer.stop()
            return START_NOT_STICKY
        }
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            @Suppress("DEPRECATION")
            startForeground(NOTIFICATION_ID, notification)
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(): Notification {
        val channelId = "voice_playback"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            if (manager?.getNotificationChannel(channelId) == null) {
                manager?.createNotificationChannel(
                    NotificationChannel(channelId, "Voice messages", NotificationManager.IMPORTANCE_LOW)
                )
            }
        }
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        val openApp = launch?.let {
            PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
        val stop = PendingIntent.getService(
            this, 1, Intent(this, VoicePlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_stat_logo)
            .setContentTitle("Voice message")
            .setContentText("Playing \u2014 tap to go back to YidPlus")
            .setContentIntent(openApp)
            .addAction(0, "Stop", stop)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_STOP = "stop"
        const val NOTIFICATION_ID = 1001

        /** Start the foreground slot. Safe to call while already playing. */
        fun start(context: Context) {
            try {
                context.startForegroundService(Intent(context, VoicePlaybackService::class.java))
            } catch (e: Exception) {
                // Starting a foreground service from the background is
                // restricted on newer Android versions; the audio still
                // plays in the app process, just without the slot.
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, VoicePlaybackService::class.java))
        }
    }
}

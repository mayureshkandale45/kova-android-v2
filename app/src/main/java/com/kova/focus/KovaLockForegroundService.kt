package com.kova.focus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/** Visible countdown service for a session explicitly started by the user. */
class KovaLockForegroundService : Service() {
    companion object {
        private const val CHANNEL_ID = "kova_focus_session"
        private const val NOTIFICATION_ID = 7021
        private const val ACTION_END_SESSION = "com.kova.focus.action.END_SESSION"
    }

    private val handler = Handler(Looper.getMainLooper())
    private val updateNotification = object : Runnable {
        override fun run() {
            if (!Prefs.isSessionActive(this@KovaLockForegroundService)) {
                stopForCompletedSession()
                return
            }
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification())
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_END_SESSION) {
            Prefs.finishSession(this)
            stopForCompletedSession()
            return START_NOT_STICKY
        }

        if (!Prefs.isSessionActive(this)) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        if (Prefs.isInternetPauseEnabled(this)) {
            runCatching {
                ContextCompat.startForegroundService(
                    this,
                    Intent(this, KovaVpnService::class.java).setAction(KovaVpnService.ACTION_START)
                )
            }
        }
        handler.removeCallbacks(updateNotification)
        handler.post(updateNotification)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacks(updateNotification)
        if (!Prefs.isSessionActive(this)) KovaVpnService.requestStop(this)
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val remaining = (Prefs.lockEndTimeMillis(this) - System.currentTimeMillis()).coerceAtLeast(0L)
        val totalSeconds = remaining / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        val timeText = String.format(java.util.Locale.US, "%02d:%02d:%02d remaining", hours, minutes, seconds)

        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, LockScreenActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val endIntent = PendingIntent.getForegroundService(
            this,
            1,
            Intent(this, KovaLockForegroundService::class.java).setAction(ACTION_END_SESSION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_kova)
            .setContentTitle("Kova focus session")
            .setContentText(timeText)
            .setStyle(NotificationCompat.BigTextStyle().bigText("Your focus timer is active. $timeText"))
            .setContentIntent(openIntent)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(R.drawable.ic_kova, "End session", endIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun stopForCompletedSession() {
        handler.removeCallbacks(updateNotification)
        KovaVpnService.requestStop(this)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }
}

package com.kova.focus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.core.app.NotificationCompat
import java.io.FileInputStream
import java.io.IOException

/**
 * Optional, user-approved Internet Pause.
 * Packets routed to this local TUN interface are discarded; they are not inspected,
 * persisted, forwarded, or transmitted by Kova. The user can stop this service at any time.
 */
class KovaVpnService : VpnService() {
    companion object {
        const val ACTION_START = "com.kova.focus.action.START_INTERNET_PAUSE"
        const val ACTION_STOP = "com.kova.focus.action.STOP_INTERNET_PAUSE"

        private const val CHANNEL_ID = "kova_internet_pause"
        private const val NOTIFICATION_ID = 7022

        fun requestStop(context: Context) {
            Prefs.setInternetPauseEnabled(context, false)
            val intent = Intent(context, KovaVpnService::class.java).setAction(ACTION_STOP)
            runCatching { context.startService(intent) }
                .onFailure { context.stopService(Intent(context, KovaVpnService::class.java)) }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var tunnel: ParcelFileDescriptor? = null
    @Volatile private var tunnelActive = false
    private var packetDiscardThread: Thread? = null

    private val sessionMonitor = object : Runnable {
        override fun run() {
            if (!Prefs.isSessionActive(this@KovaVpnService) ||
                !Prefs.isInternetPauseEnabled(this@KovaVpnService)
            ) {
                stopTunnel()
                stopSelf()
                return
            }
            getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_ID, buildNotification())
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                Prefs.setInternetPauseEnabled(this, false)
                stopTunnel()
                stopSelf(startId)
                return START_NOT_STICKY
            }
            ACTION_START -> Unit
            else -> {
                stopSelf(startId)
                return START_NOT_STICKY
            }
        }

        if (!Prefs.isSessionActive(this) || !Prefs.isInternetPauseEnabled(this)) {
            stopTunnel()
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

        if (tunnel == null) establishTunnel()
        if (tunnel != null) {
            handler.removeCallbacks(sessionMonitor)
            handler.post(sessionMonitor)
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = super.onBind(intent)

    override fun onRevoke() {
        Prefs.setInternetPauseEnabled(this, false)
        stopTunnel()
        stopSelf()
        super.onRevoke()
    }

    override fun onDestroy() {
        handler.removeCallbacks(sessionMonitor)
        Prefs.setInternetPauseEnabled(this, false)
        stopTunnel()
        super.onDestroy()
    }

    private fun establishTunnel() {
        val descriptor = try {
            VpnService.Builder()
                .setSession("Kova Internet Pause")
                .setMtu(1500)
                .addAddress("10.0.0.2", 32)
                .addRoute("0.0.0.0", 0)
                .addAddress("fd00:1:fd00:1::2", 128)
                .addRoute("::", 0)
                .establish()
        } catch (_: Exception) {
            null
        }

        if (descriptor == null) {
            Prefs.setInternetPauseEnabled(this, false)
            stopForeground(STOP_FOREGROUND_REMOVE)
            Toast.makeText(
                applicationContext,
                "Kova could not start Internet Pause. Your focus timer is still available.",
                Toast.LENGTH_LONG
            ).show()
            stopSelf()
            return
        }

        tunnel = descriptor
        tunnelActive = true
        val fd = descriptor.fileDescriptor
        packetDiscardThread = Thread({
            val buffer = ByteArray(32 * 1024)
            try {
                val input = FileInputStream(fd)
                while (tunnelActive) {
                    val count = input.read(buffer)
                    if (count < 0) break
                }
            } catch (_: IOException) {
                // Closing the TUN descriptor during a user stop is expected.
            } catch (_: Exception) {
                // A revoked or closed VPN descriptor ends the discard loop safely.
            }
        }, "KovaInternetPauseDiscarder").apply {
            isDaemon = true
            start()
        }
    }

    private fun stopTunnel() {
        handler.removeCallbacks(sessionMonitor)
        tunnelActive = false
        runCatching { tunnel?.close() }
        tunnel = null
        packetDiscardThread = null
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, LockScreenActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getForegroundService(
            this,
            1,
            Intent(this, KovaVpnService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_kova)
            .setContentTitle("Kova Internet Pause")
            .setContentText("Internet traffic is paused. Tap Resume Internet to restore it.")
            .setContentIntent(openIntent)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(R.drawable.ic_kova, "Resume Internet", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Internet Pause",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows when Kova's optional Internet Pause is active."
            setShowBadge(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}

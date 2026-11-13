package com.alexchavarin.motus

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.content.ContextCompat

/** Beta 2.1: persistent workout notification; no drawing over other apps. */
class MotusFloatingWorkoutService : Service() {
    companion object {
        const val OPEN = "com.alexchavarin.motus.OPEN_ACTIVE_WORKOUT"
        private const val CHANNEL = "motus_floating_workout_1"
        private const val NOTIFICATION_ID = 7219

        fun start(context: Context): Boolean {
            if (MotusStore.getActiveSession(context) == null) return false
            return runCatching {
                ContextCompat.startForegroundService(context,
                    Intent(context, MotusFloatingWorkoutService::class.java))
                true
            }.getOrDefault(false)
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, MotusFloatingWorkoutService::class.java))
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private val refresh = object : Runnable {
        override fun run() {
            val active = MotusStore.getActiveSession(this@MotusFloatingWorkoutService)
            if (active == null) {
                stopSelf()
                return
            }
            getSystemService(NotificationManager::class.java)
                .notify(NOTIFICATION_ID, notification(active))
            handler.postDelayed(this, 15_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL,
                "MOTUS · Entrenamiento en curso", NotificationManager.IMPORTANCE_LOW))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val active = MotusStore.getActiveSession(this) ?: run {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIFICATION_ID, notification(active),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIFICATION_ID, notification(active))
            }
        } catch (_: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        handler.removeCallbacks(refresh)
        handler.postDelayed(refresh, 15_000L)
        return START_STICKY
    }

    private fun notification(active: ActiveWorkoutState): Notification {
        val seconds = if (active.running) {
            ((active.deadlineEpochMs - System.currentTimeMillis() + 999L) / 1000L)
                .coerceAtLeast(0L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        } else active.remainingSec.coerceAtLeast(0)
        val timer = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
        val label = if (active.segment == "rest") "Descanso" else "Ejercicio"
        val status = if (active.running) "$label · $timer restantes"
                     else "$label en pausa · $timer"
        val open = PendingIntent.getActivity(this, 53,
            Intent(this, MainActivity::class.java).apply {
                action = OPEN
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_motus_notification)
            .setContentTitle("MOTUS · Entrenamiento activo")
            .setContentText(status)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setCategory(Notification.CATEGORY_SERVICE)
            .build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(refresh)
        super.onDestroy()
    }
}

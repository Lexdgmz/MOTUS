package com.alexchavarin.motus

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/** Short foreground service keeps an active rest countdown alive when MOTUS is backgrounded.
 * Rest periods are capped at <= 90 sec in the UI, within Android's shortService limit.
 * Android can still defer delivery when the device is aggressively power-restricted.
 */
class WorkoutRestService : Service() {
    companion object {
        private const val CHANNEL_ACTIVE = "motus_rest_active"
        private const val CHANNEL_DONE = "motus_rest_finished"
        private const val ACTIVE_ID = 7101
        private const val DONE_ID = 7102
        private const val EXTRA_SECONDS = "seconds"
        private const val EXTRA_NEXT = "next"
        private const val ACTION_STOP = "com.alexchavarin.motus.REST_STOP"
        private val ICON = android.R.drawable.ic_popup_reminder

        fun allowed(c: Context): Boolean = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        fun start(c: Context, seconds: Int, next: String) {
            if (!MotusStore.notificationsEnabled(c) || !allowed(c)) return
            val intent = Intent(c, WorkoutRestService::class.java)
                .putExtra(EXTRA_SECONDS, seconds.coerceIn(1, 90)).putExtra(EXTRA_NEXT, next)
            runCatching { ContextCompat.startForegroundService(c, intent) }
        }

        fun cancel(c: Context) {
            c.stopService(Intent(c, WorkoutRestService::class.java))
        }

        fun finishInForeground(c: Context, next: String) {
            cancel(c)
            if (MotusStore.notificationsEnabled(c) && allowed(c)) {
                notifyEnd(c, next)
            }
        }

        private fun channels(c: Context) {
            val manager = c.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ACTIVE,
                "Cuenta regresiva del descanso", NotificationManager.IMPORTANCE_LOW))
            manager.createNotificationChannel(NotificationChannel(CHANNEL_DONE,
                "Descanso terminado", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Aviso cuando es momento de volver a entrenar"
                enableVibration(MotusStore.vibrateEnabled(c))
            })
        }

        private fun openApp(c: Context): PendingIntent {
            val intent = Intent(c, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(c, 0, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }

        private fun notifyEnd(c: Context, next: String) {
            channels(c)
            val notification = NotificationCompat.Builder(c, CHANNEL_DONE)
                .setSmallIcon(ICON)
                .setContentTitle("¡Descanso terminado!")
                .setContentText("Continúa con: $next")
                .setStyle(NotificationCompat.BigTextStyle().bigText("Ya puedes continuar con: $next"))
                .setContentIntent(openApp(c))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            runCatching { c.getSystemService(NotificationManager::class.java).notify(DONE_ID, notification) }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var finish: Runnable? = null
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        finish?.let { handler.removeCallbacks(it) }
        val seconds = (intent?.getIntExtra(EXTRA_SECONDS, 60) ?: 60).coerceIn(1, 90)
        val next = intent?.getStringExtra(EXTRA_NEXT).orEmpty().ifBlank { "tu siguiente serie" }
        channels(this)
        val notification = NotificationCompat.Builder(this, CHANNEL_ACTIVE)
            .setSmallIcon(ICON)
            .setContentTitle("MOTUS · Descansando")
            .setContentText("${seconds}s · Sigue: $next")
            .setContentIntent(openApp(this))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(ACTIVE_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE)
        } else startForeground(ACTIVE_ID, notification)
        finish = Runnable {
            if (MotusStore.notificationsEnabled(this) && allowed(this)) notifyEnd(this, next)
            stopSelf()
        }
        handler.postDelayed(finish!!, seconds * 1000L)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        finish?.let { handler.removeCallbacks(it) }
        finish = null
        super.onDestroy()
    }
}

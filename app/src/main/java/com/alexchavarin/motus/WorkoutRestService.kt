package com.alexchavarin.motus

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/**
 * Alarm-based rest completion for 60–300 seconds. No shortService 3-minute limitation.
 * Inexact fallback may be delayed by Doze; foreground UI always uses elapsedRealtime.
 */
object WorkoutRestService {
    private const val CHANNEL_VIBRATE = "motus_rest_v03_vibration"
    private const val CHANNEL_SILENT = "motus_rest_v03_without_vibration"
    private const val ALARM_REQUEST = 7104
    private const val DONE_ID = 7102
    private const val ACTION_REST = "com.alexchavarin.motus.REST_FINISHED"
    private const val EXTRA_NEXT = "next"

    fun allowed(c: Context): Boolean = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun alarm(c: Context, next: String = ""): PendingIntent = PendingIntent.getBroadcast(
        c, ALARM_REQUEST, Intent(c, WorkoutRestReceiver::class.java)
            .setAction(ACTION_REST).putExtra(EXTRA_NEXT, next),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun start(c: Context, seconds: Int, next: String) {
        cancel(c)
        if (!MotusStore.notificationsEnabled(c) || !allowed(c)) return
        val manager = c.getSystemService(AlarmManager::class.java)
        val trigger = System.currentTimeMillis() + seconds.coerceIn(1, 300) * 1000L
        runCatching {
            if (Build.VERSION.SDK_INT >= 31 && manager.canScheduleExactAlarms()) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, alarm(c, next))
            } else if (Build.VERSION.SDK_INT in 23..30) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, alarm(c, next))
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, alarm(c, next))
            }
        }
    }
    fun cancel(c: Context) {
        val manager = c.getSystemService(AlarmManager::class.java)
        manager.cancel(alarm(c))
        alarm(c).cancel()
    }
    fun finishInForeground(c: Context, next: String) {
        cancel(c)
        if (MotusStore.notificationsEnabled(c) && allowed(c)) showFinished(c, next)
    }
    fun showFinished(c: Context, next: String) {
        if (!MotusStore.notificationsEnabled(c) || !allowed(c)) return
        val nm = c.getSystemService(NotificationManager::class.java)
        val channel = if (MotusStore.vibrateEnabled(c)) CHANNEL_VIBRATE else CHANNEL_SILENT
        nm.createNotificationChannel(NotificationChannel(channel,
            if (MotusStore.vibrateEnabled(c)) "Descansos (vibración)" else "Descansos (sin vibración)",
            NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Avisa cuando puedes continuar el ejercicio"
            enableVibration(MotusStore.vibrateEnabled(c))
        })
        val intent = Intent(c, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val open = PendingIntent.getActivity(c, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        nm.notify(DONE_ID, NotificationCompat.Builder(c, channel)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("¡Descanso terminado!")
            .setContentText("Comienza: $next")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Ya puedes continuar con: $next"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true).setContentIntent(open).build())
    }
}

class WorkoutRestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "com.alexchavarin.motus.REST_FINISHED") {
            WorkoutRestService.showFinished(context, intent.getStringExtra("next").orEmpty()
                .ifBlank { "tu siguiente serie" })
        }
    }
}

package com.alexchavarin.motus

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.content.ContextCompat
import java.util.Locale

/**
 * Opt-in Android foreground location service. Starts only from a visible screen
 * after fine-location permission. Once started, it survives app navigation and
 * screen lock. No ACCESS_BACKGROUND_LOCATION or remote coordinate uploads.
 */
class MotusGpsService : Service(), LocationListener {
    private var registered = false
    private lateinit var locations: LocationManager
    private var sessionId = 0L

    companion object {
        private const val CHANNEL = "motus_route_location"
        private const val NOTIFICATION_ID = 3181
        private const val KEY_SESSION = "session"
        private const val ACTION_START = "com.alexchavarin.motus.gps.START"
        private const val ACTION_PAUSE = "com.alexchavarin.motus.gps.PAUSE"
        private const val ACTION_RESUME = "com.alexchavarin.motus.gps.RESUME"
        private const val ACTION_STOP = "com.alexchavarin.motus.gps.STOP"

        fun hasPermission(context: Context) =
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED

        fun supported(sport: MotusSport) =
            sport == MotusSport.WALK || sport == MotusSport.RUN ||
                sport == MotusSport.CYCLE || sport == MotusSport.HIKE ||
                sport == MotusSport.GOLF

        fun start(context: Context, session: Long): Boolean {
            if (session <= 0 || !hasPermission(context)) return false
            return runCatching {
                ContextCompat.startForegroundService(context, Intent(context, MotusGpsService::class.java).apply {
                    action = ACTION_START
                    putExtra(KEY_SESSION, session)
                })
                true
            }.getOrDefault(false)
        }

        fun pause(context: Context) = command(context, ACTION_PAUSE)
        fun resume(context: Context) = command(context, ACTION_RESUME)
        fun stop(context: Context) = command(context, ACTION_STOP)

        private fun command(context: Context, actionName: String) {
            // Commands are only sent to the already-running instance.
            runCatching {
                context.startService(Intent(context, MotusGpsService::class.java).apply {
                    action = actionName
                })
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        locations = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val channel = NotificationChannel(
            CHANNEL, "MOTUS · Seguimiento de ruta", NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Indica cuándo MOTUS está registrando tu ubicación" }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val actionName = intent?.action
        if (actionName == ACTION_STOP) {
            shutdown()
            return START_NOT_STICKY
        }
        if (actionName == ACTION_PAUSE) {
            if (sessionId <= 0) { stopSelf(); return START_NOT_STICKY }
            if (sessionId > 0) {
                GpsProgressStore.setTracking(this, sessionId, active = true, paused = true)
                removeUpdates()
                refreshNotification()
            }
            return START_NOT_STICKY
        }
        if (actionName == ACTION_RESUME) {
            if (sessionId <= 0) { stopSelf(); return START_NOT_STICKY }
            if (sessionId > 0 && hasPermission(this)) {
                GpsProgressStore.setTracking(this, sessionId, active = true, paused = false)
                registerUpdates()
                refreshNotification()
            }
            return START_NOT_STICKY
        }
        if (actionName != ACTION_START) {
            stopSelf()
            return START_NOT_STICKY
        }

        sessionId = intent.getLongExtra(KEY_SESSION, 0L)
        val snapshot = GpsProgressStore.read(this)
        val workout = MotusStore.getActiveSession(this)
        if (sessionId <= 0 || snapshot.start != sessionId ||
            workout?.startedEpochMs != sessionId || !hasPermission(this)) {
            shutdown()
            return START_NOT_STICKY
        }
        try {
            val notification = buildNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            val pause = !workout.running
            GpsProgressStore.setTracking(this, sessionId, active = true, paused = pause)
            if (!pause) registerUpdates()
            refreshNotification()
        } catch (_: Exception) {
            // Android rejects foreground location service without valid runtime prerequisites.
            shutdown()
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(): Notification {
        val snap = GpsProgressStore.read(this)
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, MotusGpsService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val status = when {
            snap.paused -> "GPS en pausa"
            snap.points.isEmpty() -> "Buscando señal GPS"
            else -> String.format(Locale.getDefault(), "%.2f km registrados", snap.meters / 1000)
        }
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("MOTUS · Seguimiento GPS")
            .setContentText(status)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Detener GPS", stop)
            .build()
    }

    private fun refreshNotification() {
        runCatching {
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification())
        }
    }

    private fun registerUpdates() {
        if (registered || !hasPermission(this) || sessionId <= 0) return
        try {
            if (locations.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locations.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER, 2000L, 5f, this, Looper.getMainLooper()
                )
                registered = true
                GpsProgressStore.setSignal(this, sessionId, false)
            } else {
                GpsProgressStore.setSignal(this, sessionId, true)
            }
        } catch (_: SecurityException) {
            GpsProgressStore.setSignal(this, sessionId, true)
        } catch (_: IllegalArgumentException) {
            GpsProgressStore.setSignal(this, sessionId, true)
        }
    }

    override fun onLocationChanged(location: Location) {
        val snap = GpsProgressStore.read(this)
        if (!snap.tracking || snap.paused || snap.start != sessionId) return
        GpsProgressStore.update(this, sessionId, location)
        refreshNotification()
    }

    private fun removeUpdates() {
        if (registered) {
            locations.removeUpdates(this)
            registered = false
        }
    }

    private fun shutdown() {
        removeUpdates()
        if (sessionId > 0L) GpsProgressStore.setTracking(this, sessionId, active = false, paused = false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        removeUpdates()
        if (sessionId > 0L) GpsProgressStore.setTracking(this, sessionId, active = false, paused = false)
        super.onDestroy()
    }
}

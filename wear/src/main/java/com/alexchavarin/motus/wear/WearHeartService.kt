package com.alexchavarin.motus.wear

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import androidx.health.services.client.HealthServices
import androidx.health.services.client.ExerciseUpdateCallback
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.BatchingMode
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseConfig
import androidx.health.services.client.data.ExerciseLapSummary
import androidx.health.services.client.data.ExerciseType
import androidx.health.services.client.data.ExerciseUpdate
import com.google.android.gms.wearable.Wearable
import org.json.JSONObject
import java.nio.charset.StandardCharsets

/**
 * Foreground health recording: independent of the Compose activity and watch display.
 * Only started by a user action while the watch app is visible. No silent background start.
 */
class WearHeartService : Service() {
    companion object {
        const val ACTION_START = "com.alexchavarin.motus.wear.START"
        const val ACTION_STOP = "com.alexchavarin.motus.wear.STOP"
        private const val CHANNEL = "motus_wear_heart_recording"
        private const val NOTIFICATION = 8041
        private const val PREF = "motus_wear_heart_state"

        fun preferences(context: Context) =
            context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

        fun permitted(context: Context): Boolean {
            val name = if (Build.VERSION.SDK_INT >= 36)
                "android.permission.health.READ_HEART_RATE" else Manifest.permission.BODY_SENSORS
            return ContextCompat.checkSelfPermission(context, name) ==
                PackageManager.PERMISSION_GRANTED
        }
        fun start(context: Context) =
            ContextCompat.startForegroundService(context, Intent(context, WearHeartService::class.java)
                .setAction(ACTION_START))
        fun stop(context: Context) {
            runCatching {
                context.startService(Intent(context, WearHeartService::class.java).setAction(ACTION_STOP))
            }
        }
    }

    private val client by lazy { HealthServices.getClient(this).exerciseClient }
    private val executor by lazy { ContextCompat.getMainExecutor(this) }
    private var active = false
    private var starting = false
    private var lastSent = 0L

    private val callback = object : ExerciseUpdateCallback {
        override fun onRegistered() {
            preferences(this@WearHeartService).edit()
                .putString("status", "Sensor de Health Services registrado").apply()
        }
        override fun onRegistrationFailed(throwable: Throwable) {
            putState(false, "Error al registrar pulso: " + (throwable.message ?: "sin detalles"))
            shutDown(endExercise = false)
        }
        override fun onExerciseUpdateReceived(update: ExerciseUpdate) {
            if (update.exerciseStateInfo.state.isEnded) {
                putState(false, "Seguimiento terminado por Health Services")
                shutDown(endExercise = false)
                return
            }
            if (!active) return
            val last = update.latestMetrics.getData(DataType.HEART_RATE_BPM).lastOrNull() ?: return
            val value = last.value.toInt()
            if (value !in 35..230) return
            val now = System.currentTimeMillis()
            preferences(this@WearHeartService).edit()
                .putInt("bpm", value)
                .putLong("measured", now)
                .apply()
            if (now - lastSent >= 2700L) {
                lastSent = now
                transmit(value, now)
            }
        }
        override fun onLapSummaryReceived(lapSummary: ExerciseLapSummary) {}
        override fun onAvailabilityChanged(dataType: DataType<*, *>, availability: Availability) {}
    }

    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(CHANNEL, "MOTUS Wear · Pulso",
            NotificationManager.IMPORTANCE_LOW).apply {
            description = "Seguimiento deportivo visible mientras el reloj mide tu frecuencia cardíaca"
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun notification(): Notification {
        val activity = PendingIntent.getActivity(this, 0,
            Intent(this, WearMainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val stop = PendingIntent.getService(this, 1,
            Intent(this, WearHeartService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_myplaces)
            .setContentTitle("MOTUS Wear · Pulso en vivo")
            .setContentText("Registro activo. Puedes apagar la pantalla del reloj.")
            .setContentIntent(activity).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Detener", stop)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            shutDown(endExercise = true)
            return START_NOT_STICKY
        }
        if (intent?.action != ACTION_START || !permitted(this)) {
            putState(false, "Permiso cardíaco no concedido")
            stopSelf()
            return START_NOT_STICKY
        }
        if (active || starting) return START_NOT_STICKY
        try {
            if (Build.VERSION.SDK_INT >= 34)
                startForeground(NOTIFICATION, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
            else startForeground(NOTIFICATION, notification())
        } catch (e: Exception) {
            putState(false, "No se pudo iniciar seguimiento: " + (e.message ?: "revisa permisos"))
            stopSelf()
            return START_NOT_STICKY
        }
        starting = true
        putState(false, "Preparando Health Services…")

        val capabilitiesFuture = client.getCapabilitiesAsync()
        capabilitiesFuture.addListener({
            try {
                val capabilities = capabilitiesFuture.get()
                if (ExerciseType.WORKOUT !in capabilities.supportedExerciseTypes ||
                    DataType.HEART_RATE_BPM !in
                    capabilities.getExerciseTypeCapabilities(ExerciseType.WORKOUT).supportedDataTypes) {
                    putState(false, "Health Services no admite pulso en este tipo de entrenamiento")
                    shutDown(endExercise = false)
                    return@addListener
                }

                val currentFuture = client.getCurrentExerciseInfoAsync()
                currentFuture.addListener({
                    try {
                        val status = currentFuture.get().exerciseTrackedStatus.toString()
                        if (status == "OTHER_APP_IN_PROGRESS") {
                            putState(false, "Hay otro entrenamiento activo en el reloj")
                            shutDown(endExercise = false)
                            return@addListener
                        }
                        client.setUpdateCallback(callback)
                        val settings = ExerciseConfig.Builder(ExerciseType.WORKOUT)
                            .setDataTypes(setOf(DataType.HEART_RATE_BPM))
                            .setIsGpsEnabled(false)
                        if (BatchingMode.HEART_RATE_5_SECONDS in capabilities.supportedBatchingModeOverrides) {
                            settings.setBatchingModeOverrides(setOf(BatchingMode.HEART_RATE_5_SECONDS))
                        }
                        val started = client.startExerciseAsync(settings.build())
                        started.addListener({
                            try {
                                started.get()
                                starting = false
                                active = true
                                putState(true, "Midiendo incluso con pantalla apagada")
                            } catch (error: Exception) {
                                putState(false, "Error de Health Services: " + (error.message ?: "no disponible"))
                                shutDown(endExercise = false)
                            }
                        }, executor)
                    } catch (error: Exception) {
                        putState(false, "No se pudo consultar actividad: " + (error.message ?: "error"))
                        shutDown(endExercise = false)
                    }
                }, executor)
            } catch (error: Exception) {
                putState(false, "Sensor no disponible: " + (error.message ?: "error"))
                shutDown(endExercise = false)
            }
        }, executor)
        return START_NOT_STICKY
    }

    private fun transmit(value: Int, timestamp: Long) {
        val bytes = JSONObject()
            .put("bpm", value)
            .put("measuredAt", timestamp)
            .toString().toByteArray(StandardCharsets.UTF_8)
        Wearable.getNodeClient(this).connectedNodes
            .addOnSuccessListener { nodes ->
                preferences(this).edit().putInt("nodes", nodes.size).apply()
                if (nodes.isEmpty()) {
                    preferences(this).edit().putString("connection", "Sin teléfono conectado").apply()
                }
                nodes.forEach { node ->
                    Wearable.getMessageClient(this).sendMessage(node.id,
                        "/motus/v1/heart_rate", bytes)
                        .addOnSuccessListener {
                            preferences(this).edit().putString("connection",
                                "Enviado · esperando confirmación del teléfono").apply()
                        }
                        .addOnFailureListener { e ->
                            preferences(this).edit().putString("connection",
                                "Error de envío: " + (e.message ?: "no disponible")).apply()
                        }
                }
            }.addOnFailureListener { e ->
                preferences(this).edit().putInt("nodes", 0)
                    .putString("connection", "Wear OS desconectado: " + (e.message ?: "error")).apply()
            }
    }

    private fun putState(isActive: Boolean, status: String) {
        preferences(this).edit().putBoolean("active", isActive)
            .putString("status", status).apply()
    }

    private fun shutDown(endExercise: Boolean) {
        val shouldEnd = endExercise && (active || starting)
        active = false
        starting = false
        putState(false, "Seguimiento detenido")
        if (shouldEnd) {
            runCatching { client.endExerciseAsync() }
        }
        runCatching { client.clearUpdateCallbackAsync(callback) }
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }
    override fun onDestroy() {
        // Explicit stop tears down ExerciseClient; unexpected OS kill may stop delivery.
        if (active || starting) {
            runCatching { client.clearUpdateCallbackAsync(callback) }
        }
        putState(false, "Servicio detenido")
        super.onDestroy()
    }
}

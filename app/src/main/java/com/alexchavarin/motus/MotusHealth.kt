package com.alexchavarin.motus

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.LocalDate
import java.time.ZoneId
import java.time.Instant

/** Only reads daily activity after explicit Health Connect consent. Never uploads it. */
data class DayActivity(
    val steps: Long?, val km: Double?, val source: String,
    val estimatedDistance: Boolean = false
)

object MotusHealth {
    val permissions = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class)
    )
    fun available(context: Context) = runCatching {
        HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    }.getOrDefault(false)
    suspend fun granted(context: Context): Boolean = runCatching {
        HealthConnectClient.getOrCreate(context).permissionController
            .getGrantedPermissions().containsAll(permissions)
    }.getOrDefault(false)
    suspend fun today(context: Context, heightCm: Int): DayActivity? = runCatching {
        val zone = ZoneId.systemDefault()
        val from = LocalDate.now().atStartOfDay(zone).toInstant()
        val to = Instant.now()
        val result = HealthConnectClient.getOrCreate(context).aggregate(AggregateRequest(
            metrics = setOf(StepsRecord.COUNT_TOTAL, DistanceRecord.DISTANCE_TOTAL),
            timeRangeFilter = TimeRangeFilter.between(from, to)
        ))
        val steps = result[StepsRecord.COUNT_TOTAL]
        val meters = result[DistanceRecord.DISTANCE_TOTAL]?.inMeters
        val est = meters == null && steps != null
        DayActivity(steps, meters?.div(1000.0) ?: steps?.let { estimatedKm(it, heightCm) },
            "Health Connect", est)
    }.getOrNull()
    fun estimatedKm(steps: Long, heightCm: Int): Double =
        steps * (heightCm.coerceIn(100, 230) / 100.0) * 0.415 / 1000.0
}

/** Sensor fallback only counts activity since MOTUS started observing it on this day.
 * It does not claim to recreate a full day of steps since midnight. */
class MotusStepSensor(private val context: Context, private val onChange: (Long) -> Unit) : SensorEventListener {
    private val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor = manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val prefs = context.getSharedPreferences("motus_step_sensor", Context.MODE_PRIVATE)
    fun available() = sensor != null
    fun start(): Boolean {
        if (Build.VERSION.SDK_INT >= 29 && ContextCompat.checkSelfPermission(context,
            Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) return false
        return sensor != null && manager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
    }
    fun stop() { manager.unregisterListener(this) }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) { }
    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_STEP_COUNTER) return
        val today = LocalDate.now().toString()
        val count = event.values.first().toLong()
        val storedDay = prefs.getString("day", "")
        val base = prefs.getLong("base", count)
        val reset = storedDay != today || count < base
        val first = if (reset) count else base
        if (reset) prefs.edit().putString("day", today).putLong("base", first).apply()
        onChange((count - first).coerceAtLeast(0))
    }
}

/** Clear permission rationale accessible from Health Connect system settings. */
class HealthRationaleActivity : androidx.activity.ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(android.widget.ScrollView(this).apply {
            addView(android.widget.TextView(this@HealthRationaleActivity).apply {
                text = "MOTUS · Privacidad de actividad física\n\nMOTUS solicita leer pasos y distancia " +
                    "en Health Connect exclusivamente para mostrar tu actividad diaria en Inicio. " +
                    "Los datos se procesan en el dispositivo, no se envían a Gemini ni a servidores. " +
                    "Puedes revocar estos permisos en Health Connect en cualquier momento. " +
                    "Si eliges usar el sensor del teléfono, MOTUS contará pasos desde el primer registro del día con la app activa; la distancia será estimada."
                textSize = 18f
                setPadding(32, 48, 32, 48)
            })
        })
    }
}

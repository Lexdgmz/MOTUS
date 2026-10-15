package com.alexchavarin.motus

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDateTime
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pronóstico experimental y orientativo: nunca representa un aviso de Protección Civil.
 * Los ciclones y las inundaciones reales requieren fuentes oficiales y validación geográfica.
 */
data class ForecastNotice(
    val kind: String,
    val title: String,
    val detail: String,
    val localHour: String,
    val priority: Int
) {
    val notificationKey: String get() = "$kind:$localHour"
}

class HazardForecast {
    suspend fun check(latitude: Double, longitude: Double): List<ForecastNotice> =
        withContext(Dispatchers.IO) {
            val lat = String.format(Locale.US, "%.5f", latitude)
            val lon = String.format(Locale.US, "%.5f", longitude)
            val url = URL(
                "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=$lat&longitude=$lon" +
                    "&hourly=precipitation,precipitation_probability,weather_code" +
                    "&current=temperature_2m" +
                    "&timezone=auto&forecast_days=2"
            )
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 12000
            connection.readTimeout = 12000
            try {
                if (connection.responseCode !in 200..299) return@withContext emptyList()
                val obj = connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
                if (obj.optBoolean("error")) return@withContext emptyList()
                analyze(obj)
            } finally {
                connection.disconnect()
            }
        }

    private fun analyze(data: JSONObject): List<ForecastNotice> {
        val hourly = data.optJSONObject("hourly") ?: return emptyList()
        val times = hourly.optJSONArray("time") ?: return emptyList()
        val codes = hourly.optJSONArray("weather_code") ?: return emptyList()
        val rain = hourly.optJSONArray("precipitation") ?: return emptyList()
        val chance = hourly.optJSONArray("precipitation_probability")
        val first = runCatching {
            val now = LocalDateTime.now()
            val currentApiHour = data.optJSONObject("current")?.optString("time")
            val date = if (currentApiHour.isNullOrBlank()) now else LocalDateTime.parse(currentApiHour)
            date.withMinute(0).withSecond(0).withNano(0)
        }.getOrDefault(LocalDateTime.now().withMinute(0).withSecond(0).withNano(0))
        val notices = mutableListOf<ForecastNotice>()
        var totalRain = 0.0
        var strongRainHours = 0
        var firstHeavyHour: String? = null
        var firstThunderHour: String? = null
        var firstHailHour: String? = null
        var peakRain = 0.0
        val size = minOf(times.length(), codes.length(), rain.length())
        for (i in 0 until size) {
            val t = runCatching { LocalDateTime.parse(times.getString(i)) }.getOrNull() ?: continue
            if (t.isBefore(first) || !t.isBefore(first.plusHours(24))) continue
            val hour = times.getString(i)
            val code = codes.optInt(i, -1)
            val mm = rain.safeValue(i) ?: 0.0
            val probability = chance?.safeValue(i) ?: 100.0
            totalRain += mm
            if (mm > peakRain) peakRain = mm
            if (mm >= 10.0) strongRainHours++
            if ((mm >= 15.0 || (code == 82 && mm >= 8.0)) && probability >= 45.0 && firstHeavyHour == null) firstHeavyHour = hour
            if (code in listOf(95, 96, 99) && firstThunderHour == null) firstThunderHour = hour
            if (code in listOf(96, 99) && firstHailHour == null) firstHailHour = hour
        }
        if (firstHailHour != null) notices.add(ForecastNotice(
            "hail", "Posibilidad de granizo",
            "Se pronostica una tormenta que podría traer granizo. Busca resguardo si comienza.",
            firstHailHour, 4
        ))
        if (firstThunderHour != null) notices.add(ForecastNotice(
            "thunder", "Posible tormenta eléctrica",
            "Se prevén tormentas durante las próximas 24 horas. Evita espacios abiertos durante una tormenta.",
            firstThunderHour, 3
        ))
        if (totalRain >= 60.0 && strongRainHours >= 2) notices.add(ForecastNotice(
            "flood_precaution", "Precaución por lluvia acumulada",
            "Se prevén aproximadamente ${totalRain.toInt()} mm de lluvia en 24 h. En zonas vulnerables puede haber anegamientos. No es una alerta oficial de inundación.",
            firstHeavyHour ?: first.toString(), 3
        ))
        if (firstHeavyHour != null) notices.add(ForecastNotice(
            "rain", "Posible lluvia intensa",
            "El pronóstico indica lluvia fuerte, con picos de hasta ${peakRain.toInt()} mm/h. Evita cruzar corrientes de agua.",
            firstHeavyHour, 2
        ))
        return notices.sortedByDescending { it.priority }.take(3)
    }

    private fun JSONArray.safeValue(index: Int): Double? =
        if (isNull(index)) null else optDouble(index, Double.NaN).takeIf { it.isFinite() }
}

class HazardAlertSettings(private val context: Context) {
    private val prefs = context.getSharedPreferences("clima_alerts", Context.MODE_PRIVATE)
    var enabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(value) {
            prefs.edit().putBoolean("enabled", value).apply()
            if (value) schedule() else {
                prefs.edit().remove("latitude").remove("longitude").remove("last_key").apply()
                WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            }
        }

    fun rememberLocation(latitude: Double, longitude: Double) {
        if (!enabled) return
        prefs.edit().putString("latitude", latitude.toString())
            .putString("longitude", longitude.toString()).apply()
    }

    fun coordinates(): Pair<Double, Double>? {
        if (!enabled) return null
        val a = prefs.getString("latitude", null)?.toDoubleOrNull()
        val b = prefs.getString("longitude", null)?.toDoubleOrNull()
        return if (a != null && b != null) a to b else null
    }

    fun shouldNotify(notice: ForecastNotice): Boolean {
        val old = prefs.getString("last_key", null)
        if (old == notice.notificationKey) return false
        prefs.edit().putString("last_key", notice.notificationKey).apply()
        return true
    }

    private fun schedule() {
        val work = PeriodicWorkRequestBuilder<HazardAlertWorker>(30, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, work)
    }

    companion object { private const val WORK_NAME = "preventive_weather_notices" }
}

class HazardAlertWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val settings = HazardAlertSettings(applicationContext)
        val point = settings.coordinates() ?: return Result.success()
        return try {
            val notices = HazardForecast().check(point.first, point.second)
            val strongest = notices.firstOrNull() ?: return Result.success()
            if (settings.shouldNotify(strongest)) {
                HazardNotifier.show(applicationContext, strongest)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

object HazardNotifier {
    private const val CHANNEL = "clima_preventive_forecast"
    fun show(context: Context, notice: ForecastNotice) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Pronósticos preventivos", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Avisos orientativos del pronóstico meteorológico, no alertas oficiales"
            }
        )
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra("motus_open_weather", true)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pending = PendingIntent.getActivity(context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val noticeView = Notification.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(notice.title + " · Pronóstico")
            .setContentText(notice.detail)
            .setStyle(Notification.BigTextStyle().bigText(notice.detail +
                "\nInformación orientativa de Open-Meteo. Consulta Protección Civil."))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_STATUS)
            .build()
        manager.notify(101, noticeView)
    }
}

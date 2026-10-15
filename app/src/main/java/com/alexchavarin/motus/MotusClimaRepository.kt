package com.alexchavarin.motus

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A single day of weather, with the API's raw metric values retained for conversion. */
data class MotusClimaToday(
    val locality: String,
    val region: String,
    val date: String,
    val observationTime: String,
    val temperatureC: Double,
    val feelsLikeC: Double?,
    val highC: Double?,
    val lowC: Double?,
    val humidity: Int?,
    val rainProbability: Int?,
    val windKmh: Double?,
    val weatherCode: Int,
    val daylight: Boolean,
    val cached: Boolean = false,
)

class MotusClimaRepository(context: Context) {
    private val prefs = context.getSharedPreferences("clima_hoy_v1", Context.MODE_PRIVATE)

    var fahrenheit: Boolean
        get() = prefs.getBoolean("fahrenheit", false)
        set(value) { prefs.edit().putBoolean("fahrenheit", value).apply() }

    var mph: Boolean
        get() = prefs.getBoolean("mph", false)
        set(value) { prefs.edit().putBoolean("mph", value).apply() }

    var requestedLocationBefore: Boolean
        get() = prefs.getBoolean("requested_location", false)
        set(value) { prefs.edit().putBoolean("requested_location", value).apply() }

    /** Cache has no latitude or longitude and is display-only. */
    fun cachedToday(): MotusClimaToday? = runCatching {
        val json = JSONObject(prefs.getString("last_weather", null) ?: return null)
        val date = json.optString("date")
        if (date != java.time.LocalDate.now().toString()) return null
        parseCached(json).copy(cached = true)
    }.getOrNull()

    suspend fun fetch(
        latitude: Double,
        longitude: Double,
        locality: String,
        region: String,
    ): MotusClimaToday = withContext(Dispatchers.IO) {
        val lat = String.format(Locale.US, "%.5f", latitude)
        val lon = String.format(Locale.US, "%.5f", longitude)
        val uri = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,is_day" +
            "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
            "&temperature_unit=celsius&wind_speed_unit=kmh" +
            "&timezone=auto&forecast_days=1"
        val connection = URL(uri).openConnection() as HttpURLConnection
        connection.connectTimeout = 12_000
        connection.readTimeout = 12_000
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "ClimaHoy/0.1 Android")
        try {
            if (connection.responseCode !in 200..299) error("El servidor meteorológico no responde.")
            val response = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(response)
            if (json.optBoolean("error")) error(json.optString("reason", "Datos no disponibles."))
            val current = json.getJSONObject("current")
            val daily = json.getJSONObject("daily")
            fun todayDouble(key: String): Double? = daily.optJSONArray(key)?.let { arr ->
                if (arr.length() == 0 || arr.isNull(0)) null
                else arr.optDouble(0, Double.NaN).takeIf(Double::isFinite)
            }
            fun currentDouble(key: String): Double? = current.optDouble(key, Double.NaN).takeIf(Double::isFinite)
            val result = MotusClimaToday(
                locality = locality,
                region = region,
                date = daily.getJSONArray("time").getString(0),
                observationTime = current.optString("time"),
                temperatureC = current.getDouble("temperature_2m"),
                feelsLikeC = currentDouble("apparent_temperature"),
                highC = todayDouble("temperature_2m_max"),
                lowC = todayDouble("temperature_2m_min"),
                humidity = currentDouble("relative_humidity_2m")?.toInt(),
                rainProbability = todayDouble("precipitation_probability_max")?.toInt(),
                windKmh = currentDouble("wind_speed_10m"),
                weatherCode = current.optInt("weather_code"),
                daylight = current.optInt("is_day", 1) == 1,
            )
            prefs.edit().putString("last_weather", result.asCache().toString()).apply()
            result
        } finally {
            connection.disconnect()
        }
    }

    private fun MotusClimaToday.asCache(): JSONObject = JSONObject().apply {
        put("locality", locality)
        put("region", region)
        put("date", date)
        put("observationTime", observationTime)
        put("temperatureC", temperatureC)
        put("feelsLikeC", feelsLikeC)
        put("highC", highC)
        put("lowC", lowC)
        put("humidity", humidity)
        put("rainProbability", rainProbability)
        put("windKmh", windKmh)
        put("weatherCode", weatherCode)
        put("daylight", daylight)
    }

    private fun parseCached(json: JSONObject): MotusClimaToday = MotusClimaToday(
        locality = json.optString("locality", "Mi ubicación"),
        region = json.optString("region", ""),
        date = json.getString("date"),
        observationTime = json.optString("observationTime"),
        temperatureC = json.getDouble("temperatureC"),
        feelsLikeC = json.optionalDouble("feelsLikeC"),
        highC = json.optionalDouble("highC"),
        lowC = json.optionalDouble("lowC"),
        humidity = json.optionalDouble("humidity")?.toInt(),
        rainProbability = json.optionalDouble("rainProbability")?.toInt(),
        windKmh = json.optionalDouble("windKmh"),
        weatherCode = json.optInt("weatherCode"),
        daylight = json.optBoolean("daylight", true),
    )

    private fun JSONObject.optionalDouble(key: String): Double? =
        if (!has(key) || isNull(key)) null else optDouble(key, Double.NaN).takeIf(Double::isFinite)
}

fun motusClimaDescription(code: Int): String = when (code) {
    0 -> "Despejado"
    1 -> "Mayormente despejado"
    2 -> "Parcialmente nublado"
    3 -> "Nublado"
    45, 48 -> "Neblina"
    51, 53, 55, 56, 57 -> "Llovizna"
    61, 63, 65, 66, 67 -> "Lluvia"
    71, 73, 75, 77 -> "Nieve"
    80, 81, 82 -> "Chubascos"
    85, 86 -> "Nevadas"
    95, 96, 99 -> "Tormenta eléctrica"
    else -> "Condiciones actuales"
}

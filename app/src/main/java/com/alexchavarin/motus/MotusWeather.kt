package com.alexchavarin.motus

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.roundToInt

data class MotusWeather(
    val temp: Double, val feels: Double, val windKmh: Double,
    val rainMm: Double, val rainChance: Int?, val uv: Double?,
    val weatherCode: Int, val updatedAt: String
)
data class OutdoorAdvice(val score: Int, val title: String, val explanation: String)
object MotusForecast {
    fun advice(w: MotusWeather, sport: MotusSport): OutdoorAdvice {
        var score = 100
        val reasons = mutableListOf<String>()
        if (w.weatherCode in 95..99) {
            score -= 85; reasons.add("Tormenta eléctrica: evita entrenar al aire libre.")
        }
        if (w.weatherCode in 61..82 || w.rainMm > 1.5 ||
            (w.rainChance ?: 0) >= 75) {
            score -= 30; reasons.add("Lluvia o alta probabilidad de precipitación.")
        }
        if (w.windKmh >= 35) { score -= 30; reasons.add("Viento fuerte.") }
        if (w.weatherCode in 45..48) {
            score -= 23; reasons.add("Niebla: visibilidad reducida.")
        }
        if (w.weatherCode in 71..77 || w.weatherCode in 85..86) {
            score -= 35; reasons.add("Nieve o precipitación helada: ten precaución.")
        }
        if (w.feels >= 35 || w.feels <= 0) {
            score -= 38; reasons.add("Temperatura percibida extrema.")
        } else if (w.feels >= 30 || w.feels <= 7) {
            score -= 18; reasons.add("Temperatura que exige precauciones.")
        }
        if ((w.uv ?: 0.0) >= 8) {
            score -= 20; reasons.add("Radiación UV muy alta.")
        }
        if (sport in setOf(MotusSport.CYCLE, MotusSport.HIKE, MotusSport.TENNIS) &&
            (w.windKmh >= 25 || w.rainMm >= 1)) score -= 10
        score = score.coerceIn(0, 100)
        return OutdoorAdvice(score, when {
            score >= 80 -> "Buenas condiciones"
            score >= 55 -> "Aceptable con precauciones"
            else -> "Mejor posponer o entrenar bajo techo"
        }, reasons.joinToString(" ").ifBlank {
            "Sin alertas importantes en los datos disponibles. Comprueba siempre el entorno."
        })
    }
    private suspend fun location(context: Context): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
        for (provider in providers) {
            if (!runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)) continue
            val recent = runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
            if (recent != null && System.currentTimeMillis() - recent.time < 15 * 60_000L)
                return recent
        }
        val provider = providers.firstOrNull {
            runCatching { manager.isProviderEnabled(it) }.getOrDefault(false)
        } ?: return null
        return withTimeoutOrNull(18_000L) {
            suspendCancellableCoroutine<Location?> { cont ->
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        if (cont.isActive) cont.resume(location)
                        runCatching { manager.removeUpdates(this) }
                    }
                }
                try {
                    manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                    cont.invokeOnCancellation { runCatching { manager.removeUpdates(listener) } }
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
    }
    /** Location is rounded (~1km) before a user-approved request. Never stored. */
    suspend fun fetch(context: Context): MotusWeather = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED) throw IllegalStateException("Concede permiso de ubicación.")
        val fix = location(context) ?: throw IllegalStateException(
            "No se obtuvo ubicación. Activa GPS y vuelve a intentarlo."
        )
        val lat = String.format(Locale.US, "%.2f", fix.latitude)
        val lon = String.format(Locale.US, "%.2f", fix.longitude)
        val endpoint = "https://api.open-meteo.com/v1/forecast?latitude=" + lat +
            "&longitude=" + lon +
            "&current=temperature_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m" +
            "&hourly=precipitation_probability,uv_index&forecast_hours=1&timezone=auto"
        val conn = URL(endpoint).openConnection() as HttpURLConnection
        conn.connectTimeout = 12_000
        conn.readTimeout = 12_000
        try {
            if (conn.responseCode != 200) throw IllegalStateException("Servicio meteorológico no disponible.")
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val cur = json.getJSONObject("current")
            val hourly = json.optJSONObject("hourly")
            MotusWeather(
                cur.getDouble("temperature_2m"),
                cur.getDouble("apparent_temperature"),
                cur.getDouble("wind_speed_10m"),
                cur.optDouble("precipitation", 0.0),
                hourly?.optJSONArray("precipitation_probability")?.optInt(0),
                hourly?.optJSONArray("uv_index")?.optDouble(0),
                cur.optInt("weather_code", -1),
                cur.optString("time", "")
            )
        } finally { conn.disconnect() }
    }
}

@Composable
fun MotusWeatherScreen(sport: MotusSport, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var loading by remember { mutableStateOf(false) }
    var run by remember { mutableIntStateOf(0) }
    var weather by remember { mutableStateOf(MotusWeatherCache.last(ctx)) }
    var error by remember { mutableStateOf<String?>(null) }
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) run++ else error = "Ubicación no autorizada. Puedes entrenar sin esta consulta."
    }
    LaunchedEffect(Unit) {
        if (MotusWeatherCache.enabled(ctx) && MotusGpsService.hasPermission(ctx)
            && !MotusWeatherCache.fresh(ctx)) run++
    }
    LaunchedEffect(run) {
        if (run == 0) return@LaunchedEffect
        loading = true; error = null
        try {
            weather = MotusForecast.fetch(ctx)
            if (MotusWeatherCache.enabled(ctx) && weather != null)
                MotusWeatherCache.save(ctx, weather!!)
        }
        catch (e: Exception) { error = e.message ?: "No se pudo consultar el clima." }
        finally { loading = false }
    }
    val colors = MotusStyle.current
    Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())
        .padding(22.dp).padding(bottom = 145.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Volver", color = colors.text) }
            Icon(Icons.Default.Cloud, null, tint = colors.action)
            Spacer(Modifier.width(8.dp))
            Text("Clima para entrenar", color = colors.text, fontSize = 24.sp)
        }
        Glass(Modifier.fillMaxWidth()) {
            Text("¿Conviene entrenar al aire libre?", color = colors.text, fontSize = 20.sp)
            Text("Consulta voluntaria. MOTUS envía ubicación redondeada a Open-Meteo sólo al pulsar Consultar. No almacena coordenadas ni las envía a Gemini.",
                color = colors.text.copy(alpha = .80f), fontSize = 12.sp)
            Button(enabled = !loading, onClick = {
                if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED) run++
                else permission.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }) {
                Icon(Icons.Default.Refresh, null)
                Spacer(Modifier.width(6.dp))
                Text(if (loading) "Consultando…" else "Consultar condiciones")
            }
        }
        if (error != null) Glass(Modifier.fillMaxWidth()) {
            Text(error!!, color = colors.danger)
        }
        weather?.let { w ->
            val a = MotusForecast.advice(w, sport)
            Glass(Modifier.fillMaxWidth()) {
                Text(a.title, color = colors.text, fontSize = 24.sp)
                Text("Índice orientativo: " + a.score + "/100 · " + sport.label,
                    color = colors.action, fontSize = 16.sp)
                Text(a.explanation, color = colors.text.copy(alpha = .84f), fontSize = 13.sp)
                HorizontalDivider(color = colors.text.copy(alpha = .2f))
                Text(w.temp.roundToInt().toString() + " °C · sensación " +
                    w.feels.roundToInt() + " °C", color = colors.text, fontSize = 21.sp)
                Text("Viento: " + w.windKmh.roundToInt() + " km/h", color = colors.text)
                Text("Lluvia: " + w.rainMm + " mm · probabilidad " +
                    (w.rainChance?.toString() ?: "sin datos") + "%",
                    color = colors.text)
                Text("UV: " + (w.uv?.let { String.format(Locale.US,"%.1f",it) }
                    ?: "no disponible"), color = colors.text)
                Text("Fuente: Open-Meteo · " + w.updatedAt +
                    ". Orientativo; no sustituye alertas meteorológicas oficiales.",
                    color = colors.text.copy(alpha = .70f), fontSize = 11.sp)
            }
        }
    }
}

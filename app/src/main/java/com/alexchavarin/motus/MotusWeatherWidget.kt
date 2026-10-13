package com.alexchavarin.motus

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * Opt-in weather service, requesting approximate (~1 km) location through the existing
 * Open-Meteo API only while this card is visible. No raw GPS positions are cached.
 */
object MotusWeatherCache {
    private const val PREF = "motus_weather_widget_v1"
    private const val AGE = 30L * 60 * 1000
    private fun prefs(c: Context) = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
    fun enabled(c: Context) = prefs(c).getBoolean("enabled", false)
    fun setEnabled(c: Context, value: Boolean) =
        prefs(c).edit().putBoolean("enabled", value).apply()
    fun fresh(c: Context): Boolean =
        System.currentTimeMillis() - prefs(c).getLong("time", 0L) in 0..AGE
    fun last(c: Context): MotusWeather? = runCatching {
        val raw = prefs(c).getString("weather", null) ?: return@runCatching null
        val j = JSONObject(raw)
        MotusWeather(j.getDouble("temp"), j.getDouble("feels"),
            j.getDouble("wind"), j.getDouble("rain"),
            if (j.isNull("chance")) null else j.getInt("chance"),
            if (j.isNull("uv")) null else j.getDouble("uv"),
            j.getInt("code"), j.getString("updated"))
    }.getOrNull()
    fun save(c: Context, w: MotusWeather) {
        val j = JSONObject().apply {
            put("temp", w.temp); put("feels", w.feels)
            put("wind", w.windKmh); put("rain", w.rainMm)
            put("chance", w.rainChance ?: JSONObject.NULL)
            put("uv", w.uv ?: JSONObject.NULL)
            put("code", w.weatherCode); put("updated", w.updatedAt)
        }
        prefs(c).edit().putString("weather", j.toString())
            .putLong("time", System.currentTimeMillis()).apply()
    }
}
private fun weatherPermission(c: Context) =
    ContextCompat.checkSelfPermission(c, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

@Composable
fun MotusWeatherWidget(
    sport: MotusSport,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onDetails: () -> Unit
) {
    val context = LocalContext.current
    val palette = MotusStyle.current
    val haptic = rememberMotusHaptic()
    var enabled by remember { mutableStateOf(MotusWeatherCache.enabled(context)) }
    var reading by remember { mutableStateOf(MotusWeatherCache.last(context)) }
    var updating by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var revision by remember { mutableIntStateOf(0) }

    LaunchedEffect(enabled, revision) {
        if (!enabled) return@LaunchedEffect
        while (true) {
            if (!weatherPermission(context)) {
                error = "Habilita la ubicación precisa en Permisos para consultar el clima."
            } else if (!MotusWeatherCache.fresh(context) || revision > 0) {
                updating = true
                try {
                    val result = MotusForecast.fetch(context)
                    MotusWeatherCache.save(context, result)
                    reading = result
                    error = ""
                } catch (e: Exception) {
                    error = e.message ?: "No se pudo actualizar el clima."
                } finally { updating = false }
            }
            delay(30L * 60 * 1000)
        }
    }
    val advice = if (MotusWeatherCache.fresh(context))
        reading?.let { MotusForecast.advice(it, sport) } else null
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
        color = if (palette.lightStatusIcons) Color.White else palette.middle,
        shadowElevation = if (palette.lightStatusIcons) 2.dp else 0.dp,
        border = BorderStroke(1.dp, if (palette.lightStatusIcons) Color(0xFFE9EDF2)
            else palette.glassEdge.copy(alpha = .26f))) {
        Column(Modifier.padding(if (compact) 16.dp else 19.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(48.dp)
                    .background(MotusVisual.AuroraSky.copy(alpha = .46f),
                        RoundedCornerShape(17.dp)), contentAlignment = Alignment.Center) {
                    Icon(when {
                        (reading?.weatherCode ?: -1) in 95..99 -> Icons.Rounded.Thunderstorm
                        (reading?.weatherCode ?: -1) in 51..82 -> Icons.Rounded.WaterDrop
                        (reading?.weatherCode ?: -1) in 1..3 -> Icons.Rounded.Cloud
                        else -> Icons.Rounded.WbSunny
                    }, null, tint = MotusVisual.Route, modifier = Modifier.size(25.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text("Clima para entrenar", color = palette.text,
                        fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(if (!enabled) "Pronóstico disponible"
                        else if (reading == null) "Esperando condiciones"
                        else if (MotusWeatherCache.fresh(context)) "Actual · Open-Meteo"
                        else "Última consulta · datos antiguos",
                        color = palette.text.copy(alpha = .63f), fontSize = 11.sp)
                }
                reading?.let {
                    Text(it.temp.roundToInt().toString() + "°", color = palette.text,
                        fontSize = 29.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (!enabled) {
                Text("Activa el clima automático. MOTUS comparte una ubicación redondeada " +
                    "con Open-Meteo al abrir este panel y mientras esté visible; no comparte tu ruta.",
                    color = palette.text.copy(alpha = .7f), fontSize = 12.sp)
                TextButton(onClick = {
                    MotusWeatherCache.setEnabled(context, true)
                    enabled = true
                    haptic(MotusHapticEvent.CONFIRM)
                }) { Text("Activar pronóstico en Inicio", color = palette.action) }
            } else {
                advice?.let { a ->
                    val tint = when {
                        a.score < 55 -> palette.danger
                        a.score < 80 -> palette.warning
                        else -> palette.success
                    }
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(if (a.score < 55) Icons.Rounded.WarningAmber
                            else Icons.Rounded.CheckCircle,
                            null, modifier = Modifier.size(20.dp), tint = tint)
                        Text(a.title, color = tint, fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp)
                    }
                    Text(a.explanation, color = palette.text.copy(alpha = .75f),
                        fontSize = 12.sp, lineHeight = 17.sp)
                    Text("Sensación " + reading!!.feels.roundToInt() + "°  ·  Viento " +
                        reading!!.windKmh.roundToInt() + " km/h",
                        color = palette.text.copy(alpha = .68f), fontSize = 12.sp)
                }
                if (advice == null) Text(
                    when {
                        updating -> "Consultando condiciones actuales…"
                        reading != null -> "Estos datos ya no son recientes. Actualiza antes de tomar decisiones."
                        else -> "Sin información disponible. Puedes seguir entrenando."
                    }, color = palette.text.copy(alpha = .7f), fontSize = 12.sp)
                if (error.isNotEmpty()) Text(error, color = palette.danger, fontSize = 12.sp)
                Row {
                    TextButton(onClick = {
                        haptic(MotusHapticEvent.TICK); revision++
                    }, enabled = !updating && weatherPermission(context)) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Actualizar", fontSize = 12.sp)
                    }
                    TextButton(onClick = {
                        haptic(MotusHapticEvent.NAVIGATE); onDetails()
                    }) { Text("Ver detalles →", color = palette.action, fontSize = 12.sp) }
                }
                Text("Orientativo. Consulta también avisos meteorológicos oficiales.",
                    color = palette.text.copy(alpha = .58f), fontSize = 10.sp)
            }
        }
    }
}

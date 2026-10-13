package com.alexchavarin.motus

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.*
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.saveable.rememberSaveable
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

/**
 * One-line weather widget by default. Tap the card to reveal weather details
 * and exercise advice. Animation uses Compose transforms, not looping video.
 */
@Composable
fun MotusWeatherWidget(
    sport: MotusSport,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showDetailsButton: Boolean = true,
    onDetails: () -> Unit
) {
    val ctx = LocalContext.current
    val palette = MotusStyle.current
    val haptic = rememberMotusHaptic()
    var enabled by remember { mutableStateOf(MotusWeatherCache.enabled(ctx)) }
    var reading by remember { mutableStateOf(MotusWeatherCache.last(ctx)) }
    var updating by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var revision by remember { mutableIntStateOf(0) }
    var expanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(enabled, revision) {
        if (!enabled) return@LaunchedEffect
        while (true) {
            if (!weatherPermission(ctx)) {
                error = "Permite la ubicación precisa desde Permisos."
            } else if (!MotusWeatherCache.fresh(ctx) || revision > 0) {
                updating = true
                try {
                    val weather = MotusForecast.fetch(ctx)
                    MotusWeatherCache.save(ctx, weather)
                    reading = weather
                    error = ""
                } catch (e: Exception) {
                    error = e.message ?: "No fue posible consultar el pronóstico."
                } finally { updating = false }
            }
            delay(30L * 60 * 1000)
        }
    }
    val valid = enabled && MotusWeatherCache.fresh(ctx)
    val advice = reading?.takeIf { valid }?.let { MotusForecast.advice(it, sport) }
    val code = reading?.weatherCode ?: -1
    Surface(
        onClick = {
            haptic(MotusHapticEvent.SELECT)
            expanded = !expanded
        },
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (compact) 21.dp else 24.dp),
        color = if (palette.lightStatusIcons) Color.White else palette.middle,
        shadowElevation = if (palette.lightStatusIcons) 2.dp else 0.dp,
        border = BorderStroke(1.dp,
            if (palette.lightStatusIcons) Color(0xFFE9EDF2)
            else palette.glassEdge.copy(alpha = .26f))
    ) {
        Column(Modifier.animateContentSize()
            .padding(horizontal = if (compact) 14.dp else 18.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MotusAnimatedWeatherSymbol(code, Modifier.size(if (compact) 52.dp else 60.dp))
                Spacer(Modifier.weight(1f))
                Text(if (reading != null && enabled) "${reading!!.temp.roundToInt()}°"
                     else "--°",
                    fontSize = if (compact) 31.sp else 36.sp,
                    fontWeight = FontWeight.Bold, color = palette.text)
                // Minimal collapsed view: only animated weather and degrees.
                if (expanded) Icon(Icons.Rounded.ExpandLess,
                    contentDescription = "Ocultar información meteorológica",
                    tint = palette.text.copy(alpha = .4f),
                    modifier = Modifier.size(20.dp))
            }
            AnimatedVisibility(visible = expanded,
                enter = fadeIn(animationSpec = tween(160)) + expandVertically(tween(220)),
                exit = fadeOut(animationSpec = tween(120)) + shrinkVertically(tween(180))) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    HorizontalDivider(color = palette.text.copy(alpha = .10f))
                    if (!enabled) {
                        Text("Activa el pronóstico automático para consultar el clima local. " +
                            "MOTUS comparte coordenadas redondeadas con Open-Meteo; " +
                            "no comparte tu ruta GPS.",
                            color = palette.text.copy(alpha = .74f), fontSize = 12.sp)
                        TextButton(onClick = {
                            MotusWeatherCache.setEnabled(ctx, true)
                            enabled = true
                            revision++
                            haptic(MotusHapticEvent.CONFIRM)
                        }) { Text("Activar clima", color = palette.action) }
                    } else {
                        if (advice != null) {
                            val tint = when {
                                advice.score < 55 -> palette.danger
                                advice.score < 80 -> palette.warning
                                else -> palette.success
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (advice.score < 55) Icons.Rounded.WarningAmber
                                    else Icons.Rounded.CheckCircle, contentDescription = null,
                                    tint = tint, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(advice.title, color = tint,
                                    fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                            Text(advice.explanation, color = palette.text.copy(alpha = .78f),
                                fontSize = 12.sp, lineHeight = 18.sp)
                            Text("Sensación ${reading!!.feels.roundToInt()}° · " +
                                "Viento ${reading!!.windKmh.roundToInt()} km/h",
                                color = palette.text.copy(alpha = .70f), fontSize = 12.sp)
                            Text("Lluvia ${reading!!.rainMm} mm · " +
                                "Probabilidad ${reading!!.rainChance?.toString() ?: "sin datos"}%",
                                color = palette.text.copy(alpha = .70f), fontSize = 12.sp)
                        } else {
                            Text(if (updating) "Consultando condiciones…"
                                else if (!weatherPermission(ctx)) "Autoriza ubicación para consultar el clima."
                                else "Pronóstico no disponible o desactualizado.",
                                color = palette.text.copy(alpha = .72f), fontSize = 12.sp)
                        }
                        if (error.isNotBlank()) Text(error, color = palette.danger, fontSize = 12.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(enabled = !updating && weatherPermission(ctx),
                                onClick = { revision++; haptic(MotusHapticEvent.TICK) }) {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Actualizar", fontSize = 12.sp)
                            }
                            if (showDetailsButton) {
                                TextButton(onClick = {
                                    haptic(MotusHapticEvent.NAVIGATE)
                                    onDetails()
                                }) { Text("Detalles", color = palette.action, fontSize = 12.sp) }
                            }
                        }
                        Text("Orientativo; revisa alertas meteorológicas oficiales.",
                            fontSize = 10.sp, color = palette.text.copy(alpha = .6f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MotusAnimatedWeatherSymbol(code: Int, modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "Clima vivo")
    val drift by infinite.animateFloat(0f, 1f,
        animationSpec = infiniteRepeatable(
            tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "Deriva nube")
    val pulse by infinite.animateFloat(.94f, 1.05f,
        animationSpec = infiniteRepeatable(
            tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "Brillo clima")
    val glyph = when {
        code in 95..99 -> Icons.Rounded.Thunderstorm
        code in 51..82 || code in 85..86 -> Icons.Rounded.WaterDrop
        code in 45..48 -> Icons.Rounded.Cloud
        code in 1..3 -> Icons.Rounded.Cloud
        else -> Icons.Rounded.WbSunny
    }
    val tint = when {
        code in 95..99 -> Color(0xFF8F70C5)
        code in 51..82 || code in 85..86 -> Color(0xFF2A84FF)
        code in 45..48 -> Color(0xFF778AA1)
        code in 1..3 -> Color(0xFF468FE3)
        else -> Color(0xFFFFA24C)
    }
    val shape = RoundedCornerShape(19.dp)
    Box(modifier.background(tint.copy(alpha = .12f), shape),
        contentAlignment = Alignment.Center) {
        Icon(glyph, contentDescription = "Condición meteorológica",
            tint = tint, modifier = Modifier.fillMaxSize(.56f).graphicsLayer {
                translationX = if (code in 1..86) (drift - .5f) * 7.dp.toPx() else 0f
                scaleX = pulse; scaleY = pulse
            })
    }
}

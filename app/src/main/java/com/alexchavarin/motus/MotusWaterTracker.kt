package com.alexchavarin.motus

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

private val WaterYellow = MotusSicily.Gold
private val WaterInk = MotusSicily.Ink
private val WaterBlue = MotusSicily.Deep
private val WaterSurface = MotusSicily.Mist
private val WaterMuted = MotusSicily.Slate
private val WaterLocale = Locale("es", "MX")

internal data class MotusWaterEntry(val ml: Int, val recordedAt: Long)

/**
 * Local-only hydration log. Records are stored per device-local calendar day,
 * so crossing midnight starts a new daily total without deleting old entries.
 * No Health Connect, cloud, or Wear OS synchronization is implied.
 */
internal object MotusWaterStore {
    private const val PREFS = "motus_water_v1"
    private const val TARGET = "goal_ml"
    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun dailyKey(day: LocalDate) = "day_" + day.toString()

    fun goalMl(context: Context): Int =
        prefs(context).getInt(TARGET, 2000).coerceIn(500, 7000)

    fun setGoalMl(context: Context, value: Int): Boolean {
        if (value !in 500..7000) return false
        return prefs(context).edit().putInt(TARGET, value).commit()
    }

    fun entries(context: Context, day: LocalDate): List<MotusWaterEntry> {
        val raw = prefs(context).getString(dailyKey(day), "[]") ?: "[]"
        val array = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        return (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val amount = item.optInt("ml", 0)
            val timestamp = item.optLong("timestamp", 0L)
            if (amount !in 50..2000 || timestamp <= 0L) null
            else MotusWaterEntry(amount, timestamp)
        }
    }

    private fun save(context: Context, day: LocalDate, list: List<MotusWaterEntry>): Boolean {
        val json = JSONArray()
        list.forEach { entry ->
            json.put(JSONObject().apply {
                put("ml", entry.ml)
                put("timestamp", entry.recordedAt)
            })
        }
        return prefs(context).edit().putString(dailyKey(day), json.toString()).commit()
    }

    @Synchronized
    fun add(context: Context, day: LocalDate, ml: Int): Boolean {
        if (ml !in 50..2000) return false
        return save(context, day, entries(context, day) +
            MotusWaterEntry(ml, System.currentTimeMillis()))
    }

    @Synchronized
    fun undoLast(context: Context, day: LocalDate): Boolean {
        val records = entries(context, day)
        if (records.isEmpty()) return false
        return save(context, day, records.dropLast(1))
    }
}

private fun waterNumber(value: Int): String =
    NumberFormat.getIntegerInstance(WaterLocale).format(value)


/** MOTUS Water 2.0: photographic-clock hierarchy without fabricated values. */
@Composable
fun MotusWaterTrackerSheet(onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptic = rememberMotusHaptic()
    var date by remember { mutableStateOf(LocalDate.now()) }
    var records by remember { mutableStateOf(MotusWaterStore.entries(context, date)) }
    var goal by remember { mutableIntStateOf(MotusWaterStore.goalMl(context)) }
    var revision by remember { mutableIntStateOf(0) }
    var customInput by remember { mutableStateOf("") }
    var goalInput by remember { mutableStateOf(goal.toString()) }
    var editingGoal by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val total = records.sumOf { it.ml }
    val percentage = (total * 100f / goal.coerceAtLeast(1)).toInt()

    LaunchedEffect(context) {
        while (true) {
            delay(20_000L)
            val current = LocalDate.now()
            if (current != date) {
                date = current
                records = MotusWaterStore.entries(context, current)
                revision++
            }
        }
    }
    fun addWater(ml: Int) {
        val current = LocalDate.now()
        if (current != date) date = current
        if (MotusWaterStore.add(context, current, ml)) {
            records = MotusWaterStore.entries(context, current)
            error = ""
            revision++
            haptic(MotusHapticEvent.CONFIRM)
        } else error = "No se pudo guardar el registro. Inténtalo nuevamente."
    }

    MotusWellnessShell(
        title = "Agua bebida",
        date = date.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", WaterLocale))
            .replaceFirstChar { it.uppercase(WaterLocale) },
        symbol = Icons.Rounded.WaterDrop,
        accent = WaterBlue,
        secondary = WaterYellow,
        onDismiss = onDismiss
    ) {
        MotusWellnessHero(
            eyebrow = "Tu hidratación",
            value = waterNumber(total),
            unit = "de " + waterNumber(goal) + " ml",
            description = if (total >= goal) "Tu meta de hoy está completa."
                else "Faltan " + waterNumber(goal - total) + " ml para tu meta.",
            progress = total.toFloat() / goal.coerceAtLeast(1),
            accent = WaterBlue,
            secondary = WaterYellow,
            trailing = percentage.toString() + "%",
            artwork = MotusWellnessArtwork.WATER
        )

        MotusWellnessSectionTitle("Añadir agua", "REGISTRO RÁPIDO")
        Row(Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(100, 250, 500, 1000).forEach { ml ->
                val highlighted = ml == 250
                MotusWellnessAction(
                    label = if (ml == 1000) "+1 L" else "+${ml} ml",
                    accent = if (highlighted) WaterYellow else WaterBlue,
                    foreground = if (highlighted) WaterInk else Color.White,
                    modifier = Modifier.weight(1f)
                ) { addWater(ml) }
            }
        }

        MotusWellnessGlassCard {
            Row(Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customInput,
                    onValueChange = { customInput = it.filter(Char::isDigit).take(4) },
                    label = { Text("Otra cantidad (ml)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                )
                MotusWellnessAction(
                    label = "Añadir", accent = WaterBlue,
                    enabled = customInput.toIntOrNull()?.let { it in 50..2000 } == true
                ) {
                    val ml = customInput.toIntOrNull()
                    if (ml != null && ml in 50..2000) {
                        addWater(ml)
                        customInput = ""
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("META DIARIA", color = WaterMuted, fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold, letterSpacing = 1.3.sp)
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()) {
                    Text(waterNumber(goal) + " ml", color = WaterInk,
                        fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        editingGoal = !editingGoal
                        goalInput = goal.toString()
                    }) {
                        Icon(Icons.Rounded.Edit, contentDescription = null,
                            modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Cambiar", maxLines = 1)
                    }
                }
            }
            if (editingGoal) {
                Text("Personaliza tu meta entre 500 y 7,000 ml.",
                    color = WaterMuted, fontSize = 12.sp)
                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { goalInput = it.filter(Char::isDigit).take(4) },
                    label = { Text("Meta en ml") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(15.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MotusWellnessAction("Guardar meta", WaterYellow,
                        foreground = WaterInk, modifier = Modifier.weight(1f)) {
                        val target = goalInput.toIntOrNull()
                        if (target != null && MotusWaterStore.setGoalMl(context, target)) {
                            goal = target
                            editingGoal = false
                            error = ""
                        } else error = "La meta debe estar entre 500 y 7,000 ml."
                    }
                    TextButton(onClick = { editingGoal = false }) { Text("Cancelar") }
                }
            }
        }
        if (error.isNotBlank()) Text(error, color = Color(0xFFB42336),
            fontSize = 12.sp)

        MotusWellnessSectionTitle("Registros de hoy",
            records.size.toString() + if (records.size == 1) " registro" else " registros")
        MotusWellnessGlassCard {
            if (records.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    Surface(color = WaterBlue.copy(alpha = .10f),
                        shape = RoundedCornerShape(18.dp)) {
                        Box(Modifier.size(55.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.WaterDrop, contentDescription = null,
                                tint = WaterBlue, modifier = Modifier.size(29.dp))
                        }
                    }
                    Column {
                        Text("Tu registro comienza aquí",
                            color = WaterInk, fontWeight = FontWeight.SemiBold)
                        Text("Añade tu primera cantidad de agua.",
                            color = WaterMuted, fontSize = 12.sp)
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("Movimientos", color = WaterInk,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f), maxLines = 1)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WaterBlue.copy(alpha = .10f),
                        onClick = {
                            if (MotusWaterStore.undoLast(context, date)) {
                                records = MotusWaterStore.entries(context, date)
                                revision++
                                haptic(MotusHapticEvent.SELECT)
                            } else error = "No se pudo deshacer el último registro."
                        }
                    ) {
                        Row(Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Undo, "Deshacer último registro",
                                tint = WaterBlue, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Deshacer", color = WaterBlue,
                                fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                maxLines = 1)
                        }
                    }
                }
                val clock = remember { SimpleDateFormat("HH:mm", WaterLocale) }
                records.asReversed().forEachIndexed { index, entry ->
                    if (index > 0)
                        HorizontalDivider(color = WaterInk.copy(alpha = .06f))
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = WaterBlue.copy(alpha = .12f),
                            shape = RoundedCornerShape(14.dp)) {
                            Box(Modifier.size(43.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.WaterDrop,
                                    contentDescription = null, tint = WaterBlue,
                                    modifier = Modifier.size(22.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("+" + waterNumber(entry.ml) + " ml",
                            color = WaterInk, fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f))
                        Text(clock.format(Date(entry.recordedAt)), color = WaterMuted,
                            fontSize = 12.sp)
                    }
                }
            }
        }

        MotusWellnessSectionTitle("Últimos 7 días", "HISTORIAL")
        val days = remember(date, revision) {
            (6 downTo 0).map { offset ->
                val day = date.minusDays(offset.toLong())
                day to MotusWaterStore.entries(context, day).sumOf { it.ml }
            }
        }
        MotusWellnessGlassCard {
            Text("Volumen registrado por día", color = WaterMuted,
                fontSize = 12.sp)
            Row(
                modifier = Modifier.fillMaxWidth().height(144.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                days.forEach { (day, amount) ->
                    Column(Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.height(104.dp).fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                Modifier.fillMaxWidth(.65f)
                                    .fillMaxHeight(
                                        (amount.toFloat() / goal.coerceAtLeast(1))
                                            .coerceIn(0f, 1f)
                                    )
                                    .background(
                                        if (day == date) WaterYellow else WaterBlue,
                                        RoundedCornerShape(topStart = 9.dp,
                                            topEnd = 9.dp)
                                    )
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(day.format(DateTimeFormatter.ofPattern(
                            "EE", WaterLocale)).take(2).uppercase(WaterLocale),
                            color = if (day == date) WaterInk else WaterMuted,
                            fontSize = 11.sp,
                            fontWeight = if (day == date) FontWeight.Bold
                                else FontWeight.Medium)
                    }
                }
            }
            Text("Datos guardados únicamente en este dispositivo.",
                color = WaterMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(4.dp))
    }
}

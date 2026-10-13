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

private val WaterYellow = Color(0xFFFFB900)
private val WaterInk = Color(0xFF191B27)
private val WaterBlue = Color(0xFF009CDF)
private val WaterSurface = Color(0xFFFBFBFD)
private val WaterMuted = Color(0xFF677085)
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

@Composable
private fun MotusWaterRing(ml: Int, goal: Int) {
    val progress = (ml.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 650),
        label = "Progreso del agua"
    )
    Box(Modifier.size(158.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(10.dp)) {
            val width = 12.dp.toPx()
            drawArc(
                color = WaterBlue.copy(alpha = .12f),
                startAngle = -90f, sweepAngle = 360f, useCenter = false,
                style = Stroke(width = width, cap = StrokeCap.Round)
            )
            if (animated > 0f) drawArc(
                color = WaterBlue,
                startAngle = -90f, sweepAngle = animated * 360f,
                useCenter = false,
                style = Stroke(width = width, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(waterNumber(ml), fontSize = 29.sp, fontWeight = FontWeight.Bold,
                color = WaterInk)
            Text("de " + waterNumber(goal) + " ml", fontSize = 12.sp, color = WaterMuted)
            Text(((ml.toFloat() / goal.coerceAtLeast(1)) * 100f).toInt().toString() + "%",
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = WaterBlue)
        }
    }
}

/**
 * A genuine, persistent water tracker reached via the yellow droplet shortcut.
 * It does not alter the approved six-square home layout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MotusWaterTrackerSheet(onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptic = rememberMotusHaptic()
    var date by remember { mutableStateOf(LocalDate.now()) }
    var records by remember(date) { mutableStateOf(MotusWaterStore.entries(context, date)) }
    var goal by remember { mutableIntStateOf(MotusWaterStore.goalMl(context)) }
    var revision by remember { mutableIntStateOf(0) }
    var customInput by remember { mutableStateOf("") }
    var goalInput by remember { mutableStateOf(goal.toString()) }
    var editingGoal by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val total = records.sumOf { it.ml }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(context) {
        while (true) {
            delay(30_000L)
            val today = LocalDate.now()
            if (today != date) {
                date = today
                records = MotusWaterStore.entries(context, today)
                revision++
            }
        }
    }

    fun addWater(ml: Int) {
        val today = LocalDate.now()
        if (today != date) date = today
        if (MotusWaterStore.add(context, today, ml)) {
            records = MotusWaterStore.entries(context, today)
            error = ""
            revision++
            haptic(MotusHapticEvent.SELECT)
        } else {
            error = "No se pudo guardar el registro. Vuelve a intentarlo."
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WaterSurface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        scrimColor = Color(0xFF0C1023).copy(alpha = .42f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .navigationBarsPadding()
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(17.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = RoundedCornerShape(18.dp), color = WaterYellow) {
                    Box(Modifier.size(55.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null,
                            tint = WaterInk, modifier = Modifier.size(30.dp))
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Agua bebida", fontSize = 25.sp,
                        fontWeight = FontWeight.Bold, color = WaterInk)
                    Text(date.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", WaterLocale))
                        .replaceFirstChar { it.uppercase() },
                        fontSize = 12.sp, color = WaterMuted)
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = Color.White,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp, WaterBlue.copy(alpha = .12f))
            ) {
                Row(
                    Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MotusWaterRing(total, goal)
                    Column(Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(if (total >= goal) "¡Meta registrada!" else "Tu progreso de hoy",
                            color = WaterInk, fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold)
                        Text(
                            if (total >= goal) "Has alcanzado tu meta configurada."
                            else "Faltan " + waterNumber(goal - total) + " ml para tu meta.",
                            color = WaterMuted, fontSize = 12.sp, lineHeight = 17.sp
                        )
                        TextButton(onClick = {
                            editingGoal = !editingGoal
                            goalInput = goal.toString()
                        }, contentPadding = PaddingValues(0.dp)) {
                            Icon(Icons.Rounded.Edit, contentDescription = null,
                                modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Ajustar meta", fontSize = 12.sp)
                        }
                    }
                }
            }

            if (editingGoal) {
                Surface(color = Color(0xFFF1F6FA), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text("Tu meta diaria (500–7,000 ml)",
                            color = WaterInk, fontWeight = FontWeight.SemiBold)
                        OutlinedTextField(
                            value = goalInput,
                            onValueChange = { goalInput = it.filter(Char::isDigit).take(4) },
                            singleLine = true, label = { Text("Mililitros") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { editingGoal = false }) {
                                Text("Cancelar")
                            }
                            Button(
                                onClick = {
                                    val proposed = goalInput.toIntOrNull()
                                    if (proposed != null &&
                                        MotusWaterStore.setGoalMl(context, proposed)) {
                                        goal = proposed
                                        editingGoal = false
                                        error = ""
                                    } else {
                                        error = "Selecciona una meta entre 500 y 7,000 ml."
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WaterYellow, contentColor = WaterInk)
                            ) { Text("Guardar meta") }
                        }
                    }
                }
            }

            Text("Añadir agua", color = WaterInk, fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(150, 250, 500).forEach { ml ->
                    Button(
                        onClick = { addWater(ml) },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 5.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WaterYellow, contentColor = WaterInk)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null,
                            modifier = Modifier.size(15.dp))
                        Text(ml.toString() + " ml", fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customInput,
                    onValueChange = {
                        customInput = it.filter(Char::isDigit).take(4)
                    },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("Otra cantidad (ml)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(15.dp)
                )
                Button(
                    onClick = {
                        val ml = customInput.toIntOrNull()
                        if (ml != null && ml in 50..2000) {
                            addWater(ml)
                            customInput = ""
                        } else {
                            error = "Introduce una cantidad entre 50 y 2,000 ml."
                        }
                    },
                    enabled = customInput.toIntOrNull()?.let { it in 50..2000 } == true,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WaterBlue, contentColor = Color.White),
                    modifier = Modifier.height(56.dp),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Text("Añadir")
                }
            }
            if (error.isNotEmpty()) {
                Text(error, color = Color(0xFFB32336), fontSize = 12.sp)
            }

            HorizontalDivider(color = WaterInk.copy(alpha = .09f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Registros de hoy", color = WaterInk,
                        fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    Text(records.size.toString() + " registros",
                        fontSize = 12.sp, color = WaterMuted)
                }
                if (records.isNotEmpty()) TextButton(onClick = {
                    if (MotusWaterStore.undoLast(context, date)) {
                        records = MotusWaterStore.entries(context, date)
                        revision++
                        haptic(MotusHapticEvent.SELECT)
                    } else error = "No se pudo deshacer el último registro."
                }) {
                    Icon(Icons.Rounded.Undo, contentDescription = null,
                        modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Deshacer último")
                }
            }
            if (records.isEmpty()) {
                Text("Aún no has registrado agua hoy.",
                    color = WaterMuted, fontSize = 13.sp)
            } else {
                val formatter = remember { SimpleDateFormat("HH:mm", WaterLocale) }
                records.asReversed().take(6).forEach { entry ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WaterDrop, contentDescription = null,
                            tint = WaterBlue, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("+" + waterNumber(entry.ml) + " ml",
                            color = WaterInk, fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f))
                        Text(formatter.format(Date(entry.recordedAt)),
                            color = WaterMuted, fontSize = 12.sp)
                    }
                }
                if (records.size > 6) Text(
                    "Y " + (records.size - 6) + " registros anteriores de hoy.",
                    color = WaterMuted, fontSize = 12.sp)
            }

            HorizontalDivider(color = WaterInk.copy(alpha = .09f))
            Text("Últimos 7 días", color = WaterInk,
                fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            val days = remember(date, revision) {
                (6 downTo 0).map { offset ->
                    val day = date.minusDays(offset.toLong())
                    day to MotusWaterStore.entries(context, day).sumOf { it.ml }
                }
            }
            Row(
                Modifier.fillMaxWidth().height(92.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                days.forEach { (day, amount) ->
                    Column(Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.height(62.dp).fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter) {
                            Box(
                                Modifier.fillMaxWidth(.58f)
                                    .fillMaxHeight(
                                        (amount.toFloat() / goal.coerceAtLeast(1))
                                            .coerceIn(0f, 1f)
                                    )
                                    .background(
                                        if (day == date) WaterYellow else WaterBlue.copy(alpha = .60f),
                                        RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)
                                    )
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            day.format(DateTimeFormatter.ofPattern("EE", WaterLocale))
                                .take(2).uppercase(WaterLocale),
                            fontSize = 10.sp, color = WaterMuted
                        )
                    }
                }
            }
            Text(
                "Registros privados guardados en este dispositivo. " +
                    "La meta es personalizable y no sustituye indicaciones médicas.",
                color = WaterMuted, fontSize = 11.sp, lineHeight = 15.sp
            )
        }
    }
}

package com.alexchavarin.motus

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeFormatter
import java.util.Locale

internal data class MotusCycleDay(
    val date: LocalDate,
    val flow: String,
    val symptoms: List<String>,
    val notes: String
)

/** Local-only records. No fertility or pregnancy claims, no cloud uploads. */
internal object MotusCycleStore {
    private const val FILE = "motus_cycle_alpha6"
    private fun prefs(ctx: Context) =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun lastStart(ctx: Context): LocalDate? =
        prefs(ctx).getString("start", null)?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }
    fun cycleLength(ctx: Context): Int =
        prefs(ctx).getInt("cycleLength", 28).coerceIn(21, 45)
    fun periodLength(ctx: Context): Int =
        prefs(ctx).getInt("periodLength", 5).coerceIn(2, 10)

    fun configure(ctx: Context, cycle: Int, period: Int): Boolean {
        if (cycle !in 21..45 || period !in 2..10) return false
        return prefs(ctx).edit().putInt("cycleLength", cycle)
            .putInt("periodLength", period).commit()
    }
    fun recordStart(ctx: Context, day: LocalDate): Boolean {
        if (day.isAfter(LocalDate.now())) return false
        return prefs(ctx).edit().putString("start", day.toString()).commit()
    }
    fun entries(ctx: Context): List<MotusCycleDay> = runCatching {
        val raw = JSONArray(prefs(ctx).getString("entries", "[]"))
        (0 until raw.length()).mapNotNull { index ->
            val row = raw.optJSONObject(index) ?: return@mapNotNull null
            val date = runCatching {
                LocalDate.parse(row.optString("date"))
            }.getOrNull() ?: return@mapNotNull null
            val symptoms = row.optJSONArray("symptoms") ?: JSONArray()
            MotusCycleDay(date, row.optString("flow"), (0 until symptoms.length())
                .map { symptoms.optString(it) }.filter { it.isNotBlank() },
                row.optString("notes"))
        }.sortedByDescending { it.date }
    }.getOrDefault(emptyList())

    @Synchronized fun save(ctx: Context, value: MotusCycleDay): Boolean {
        if (value.date.isAfter(LocalDate.now()) || value.flow.length > 32 ||
            value.notes.length > 500 || value.symptoms.size > 10) return false
        val next = (entries(ctx).filterNot { it.date == value.date } + value)
            .sortedByDescending { it.date }.take(365)
        val data = JSONArray()
        next.forEach { item ->
            data.put(JSONObject().apply {
                put("date", item.date.toString())
                put("flow", item.flow)
                put("notes", item.notes)
                put("symptoms", JSONArray(item.symptoms))
            })
        }
        return prefs(ctx).edit().putString("entries", data.toString()).commit()
    }
}

@Composable
internal fun MotusCycleTrackerSheet(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val locale = Locale("es", "MX")
    val today = LocalDate.now()
    var selectedDay by remember { mutableStateOf(today) }
    var start by remember { mutableStateOf(MotusCycleStore.lastStart(ctx)) }
    var cycleLength by remember { mutableIntStateOf(MotusCycleStore.cycleLength(ctx)) }
    var periodLength by remember { mutableIntStateOf(MotusCycleStore.periodLength(ctx)) }
    var cycleInput by remember { mutableStateOf(cycleLength.toString()) }
    var periodInput by remember { mutableStateOf(periodLength.toString()) }
    var editingLength by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf("") }
    val allEntries = remember(revision) { MotusCycleStore.entries(ctx) }
    val current = allEntries.firstOrNull { it.date == selectedDay }
    var flow by remember(selectedDay, revision) { mutableStateOf(current?.flow ?: "Sin registrar") }
    var symptoms by remember(selectedDay, revision) {
        mutableStateOf(current?.symptoms?.toSet() ?: emptySet())
    }
    var notes by remember(selectedDay, revision) { mutableStateOf(current?.notes ?: "") }
    val niceDate = selectedDay.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))
    val startDays = start?.let { ChronoUnit.DAYS.between(it, today) }
    val dayOfCycle = startDays?.takeIf { it >= 0L }?.let {
        (it % cycleLength).toInt() + 1
    }
    val untilNext = startDays?.takeIf { it >= 0L }?.let {
        val remainder = it % cycleLength
        if (remainder == 0L && it > 0L) 0L else cycleLength - remainder
    }
    val estimate = untilNext?.let { today.plusDays(it) }
    val haptic = rememberMotusHaptic()

    fun pickDate() {
        val dialog = DatePickerDialog(ctx, { _, year, month, day ->
            val chosen = LocalDate.of(year, month + 1, day)
            if (!chosen.isAfter(today)) selectedDay = chosen
        }, selectedDay.year, selectedDay.monthValue - 1, selectedDay.dayOfMonth)
        dialog.datePicker.maxDate = System.currentTimeMillis()
        dialog.show()
    }

    MotusWellnessShell(
        title = "Mi periodo",
        date = "Seguimiento personal · ${today.format(DateTimeFormatter.ofPattern("d MMMM", locale))}",
        symbol = Icons.Rounded.CalendarMonth,
        accent = MotusSicily.Deep,
        secondary = MotusSicily.Gold,
        onDismiss = onDismiss
    ) {
        MotusWellnessHero(
            eyebrow = "Tu ciclo",
            value = dayOfCycle?.let { "Día $it" } ?: "—",
            unit = if (start == null) "REGISTRA TU ÚLTIMO INICIO"
                else "CICLO DE $cycleLength DÍAS",
            description = if (estimate == null) "Tus datos permanecen únicamente en el teléfono."
                else "Siguiente inicio aproximado: " +
                    estimate.format(DateTimeFormatter.ofPattern("d MMM", locale)),
            progress = dayOfCycle?.let { it.toFloat() / cycleLength } ?: 0f,
            accent = MotusSicily.Deep,
            secondary = MotusSicily.Gold,
            trailing = "ESTIMACIÓN",
            artwork = MotusWellnessArtwork.CYCLE
        )
        MotusWellnessGlassCard {
            Text("Configuración de tu ciclo", color = MotusSicily.Ink,
                fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(if (start == null) "No hay inicio registrado."
                else "Último inicio registrado: " +
                    start!!.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale)),
                color = MotusSicily.Slate, fontSize = 12.sp)
            Text("Duración habitual: $cycleLength días · Periodo: $periodLength días",
                color = MotusSicily.Ink, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MotusWellnessAction("Registrar inicio", MotusSicily.Deep,
                    modifier = Modifier.weight(1f)) {
                    if (MotusCycleStore.recordStart(ctx, selectedDay)) {
                        start = selectedDay
                        revision++
                        error = ""
                        haptic(MotusHapticEvent.CONFIRM)
                    } else error = "No se pudo registrar la fecha."
                }
                MotusWellnessAction(if (editingLength) "Cerrar" else "Ajustar duración",
                    MotusSicily.Gold, foreground = MotusSicily.Ink,
                    modifier = Modifier.weight(1f)) {
                    editingLength = !editingLength
                }
            }
            if (editingLength) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(cycleInput, { cycleInput = it.filter(Char::isDigit).take(2) },
                        label = { Text("Ciclo (21–45 días)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(periodInput, { periodInput = it.filter(Char::isDigit).take(2) },
                        label = { Text("Periodo (2–10 días)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f), singleLine = true)
                }
                MotusWellnessAction("Guardar duración", MotusSicily.Deep,
                    modifier = Modifier.fillMaxWidth()) {
                    val cycle = cycleInput.toIntOrNull()
                    val period = periodInput.toIntOrNull()
                    if (cycle != null && period != null &&
                        MotusCycleStore.configure(ctx, cycle, period)) {
                        cycleLength = cycle
                        periodLength = period
                        editingLength = false
                        error = ""
                    } else error = "El ciclo debe ser de 21 a 45 días y el periodo de 2 a 10."
                }
            }
            Text("Las fechas futuras son aproximaciones basadas en la duración indicada. " +
                "No sirven para confirmar fertilidad ni como anticonceptivo.",
                fontSize = 11.sp, color = MotusSicily.Slate)
        }
        MotusWellnessSectionTitle("Registro diario", "PRIVADO")
        MotusWellnessGlassCard {
            Surface(onClick = { pickDate() },
                color = Color.White.copy(alpha = .83f),
                shape = RoundedCornerShape(17.dp),
                border = BorderStroke(1.dp, MotusSicily.Sky)) {
                Row(Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CalendarMonth, "Cambiar fecha", tint = MotusSicily.Deep)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("FECHA SELECCIONADA", fontSize = 10.sp, color = MotusSicily.Slate)
                        Text(niceDate, fontSize = 17.sp, color = MotusSicily.Ink,
                            fontWeight = FontWeight.Bold)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = MotusSicily.Deep)
                }
            }
            Text("Flujo", color = MotusSicily.Ink, fontWeight = FontWeight.SemiBold)
            Row(Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Sin registrar", "Ligero", "Medio", "Abundante").forEach { option ->
                    FilterChip(selected = flow == option, onClick = { flow = option },
                        label = { Text(option) })
                }
            }
            Text("Síntomas", color = MotusSicily.Ink, fontWeight = FontWeight.SemiBold)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                listOf(
                    listOf("Cólicos", "Dolor de cabeza", "Sensibilidad"),
                    listOf("Fatiga", "Hinchazón", "Cambios de ánimo")
                ).forEach { row ->
                    Row(Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        row.forEach { label ->
                            FilterChip(selected = label in symptoms, onClick = {
                                symptoms = if (label in symptoms) symptoms - label
                                    else symptoms + label
                            }, label = { Text(label, fontSize = 11.sp) })
                        }
                    }
                }
            }
            OutlinedTextField(notes, { notes = it.take(500) },
                label = { Text("Notas personales (opcional)") },
                modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 4)
            MotusWellnessAction("Guardar registro del día", MotusSicily.Deep,
                modifier = Modifier.fillMaxWidth()) {
                if (MotusCycleStore.save(ctx, MotusCycleDay(
                    selectedDay, flow, symptoms.toList(), notes))) {
                    error = ""
                    revision++
                    haptic(MotusHapticEvent.CONFIRM)
                } else error = "No se pudieron guardar los datos."
            }
            if (error.isNotBlank()) Text(error, color = Color(0xFFB42336), fontSize = 12.sp)
        }
        MotusWellnessSectionTitle("Historial", "${allEntries.size} REGISTROS")
        MotusWellnessGlassCard {
            if (allEntries.isEmpty()) Text("Tu historial aparecerá al guardar el primer día.",
                fontSize = 13.sp, color = MotusSicily.Slate)
            allEntries.take(14).forEachIndexed { index, entry ->
                if (index > 0) HorizontalDivider(color = MotusSicily.Deep.copy(alpha = .09f))
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(entry.date.format(DateTimeFormatter.ofPattern("EEE d MMM", locale)),
                        color = MotusSicily.Ink, fontWeight = FontWeight.SemiBold)
                    Text(entry.flow + if (entry.symptoms.isNotEmpty())
                        " · " + entry.symptoms.joinToString(", ") else "",
                        color = MotusSicily.Slate, fontSize = 12.sp)
                    if (entry.notes.isNotBlank()) Text(entry.notes,
                        color = MotusSicily.Slate, fontSize = 12.sp)
                }
            }
            Text("Este módulo es un diario personal y no sustituye asesoramiento médico.",
                color = MotusSicily.Slate, fontSize = 10.sp)
        }
    }
}

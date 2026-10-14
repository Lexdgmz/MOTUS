package com.alexchavarin.motus

import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import java.util.UUID

private val SupplementOrange = Color(0xFFF78200)
private val SupplementInk = Color(0xFF181927)
private val SupplementMuted = Color(0xFF687184)
private val SupplementGreen = Color(0xFF248956)
private val SupplementLocale = Locale("es", "MX")

/** A daily supplement dose at a given local clock time. Two doses use two schedules. */
internal data class MotusSupplementSchedule(
    val id: String, val name: String, val dose: String, val atTime: String
)

/** Snapshot of the actual manual check-in, retained if the schedule is deleted. */
internal data class MotusSupplementIntake(
    val scheduleId: String, val name: String, val dose: String, val takenAt: Long
)

internal object MotusSupplementStore {
    private const val FILE = "motus_supplements_v1"
    private const val CATALOG = "schedules"
    private fun prefs(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private fun dayKey(date: LocalDate) = "taken_" + date.toString()

    fun schedules(context: Context): List<MotusSupplementSchedule> {
        val arr = runCatching {
            JSONArray(prefs(context).getString(CATALOG, "[]") ?: "[]")
        }.getOrDefault(JSONArray())
        return (0 until arr.length()).mapNotNull { i ->
            val j = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = j.optString("id")
            val name = j.optString("name")
            val dose = j.optString("dose")
            val time = j.optString("time")
            if (id.isBlank() || name.isBlank() ||
                runCatching { LocalTime.parse(time) }.isFailure) null
            else MotusSupplementSchedule(id, name, dose, time)
        }.sortedWith(compareBy({ it.atTime }, { it.name.lowercase(SupplementLocale) }))
    }

    private fun saveSchedules(context: Context, values: List<MotusSupplementSchedule>): Boolean {
        val arr = JSONArray()
        values.forEach { plan -> arr.put(JSONObject().apply {
            put("id", plan.id)
            put("name", plan.name)
            put("dose", plan.dose)
            put("time", plan.atTime)
        }) }
        return prefs(context).edit().putString(CATALOG, arr.toString()).commit()
    }

    @Synchronized
    fun upsert(
        context: Context, name: String, dose: String, time: String, id: String? = null
    ): Boolean {
        val cleanName = name.trim()
        val cleanDose = dose.trim()
        if (cleanName.length !in 1..80 || cleanDose.length !in 1..55 ||
            !Regex("[0-9]{2}:[0-9]{2}").matches(time) ||
            runCatching { LocalTime.parse(time) }.isFailure) return false
        val existing = schedules(context)
        if (existing.size >= 60 && id == null) return false
        if (id != null && existing.none { it.id == id }) return false
        val plan = MotusSupplementSchedule(
            id ?: UUID.randomUUID().toString(), cleanName, cleanDose, time)
        return saveSchedules(context,
            if (id == null) existing + plan
            else existing.map { if (it.id == id) plan else it })
    }

    @Synchronized
    fun delete(context: Context, id: String): Boolean {
        val existing = schedules(context)
        if (existing.none { it.id == id }) return false
        // Historical check-ins remain, even after deleting a schedule.
        return saveSchedules(context, existing.filterNot { it.id == id })
    }

    fun intakes(context: Context, day: LocalDate): List<MotusSupplementIntake> {
        val arr = runCatching {
            JSONArray(prefs(context).getString(dayKey(day), "[]") ?: "[]")
        }.getOrDefault(JSONArray())
        return (0 until arr.length()).mapNotNull { i ->
            val j = arr.optJSONObject(i) ?: return@mapNotNull null
            if (j.optString("scheduleId").isBlank() || j.optLong("timestamp") <= 0) null
            else MotusSupplementIntake(
                j.optString("scheduleId"), j.optString("name"),
                j.optString("dose"), j.optLong("timestamp"))
        }.sortedBy { it.takenAt }
    }

    private fun saveIntakes(
        context: Context, day: LocalDate, values: List<MotusSupplementIntake>
    ): Boolean {
        val arr = JSONArray()
        values.forEach { item -> arr.put(JSONObject().apply {
            put("scheduleId", item.scheduleId)
            put("name", item.name)
            put("dose", item.dose)
            put("timestamp", item.takenAt)
        }) }
        return prefs(context).edit().putString(dayKey(day), arr.toString()).commit()
    }

    @Synchronized
    fun setTaken(
        context: Context, day: LocalDate,
        plan: MotusSupplementSchedule, taken: Boolean
    ): Boolean {
        if (day != LocalDate.now()) return false
        val current = intakes(context, day)
        val already = current.any { it.scheduleId == plan.id }
        if (already == taken) return true
        return saveIntakes(context, day,
            if (taken) current + MotusSupplementIntake(
                plan.id, plan.name, plan.dose, System.currentTimeMillis())
            else current.filterNot { it.scheduleId == plan.id })
    }
}


/** Supplements 2.0 uses the same master composition as Water 2.0. */
@Composable
fun MotusSupplementTrackerSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberMotusHaptic()
    var today by remember { mutableStateOf(LocalDate.now()) }
    var plans by remember { mutableStateOf(MotusSupplementStore.schedules(context)) }
    var taken by remember { mutableStateOf(MotusSupplementStore.intakes(context, today)) }
    var revision by remember { mutableIntStateOf(0) }
    var formVisible by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<MotusSupplementSchedule?>(null) }
    var deleting by remember { mutableStateOf<MotusSupplementSchedule?>(null) }
    var name by remember { mutableStateOf("") }
    var dose by remember { mutableStateOf("") }
    var atTime by remember { mutableStateOf("08:00") }
    var error by remember { mutableStateOf("") }
    val complete = plans.count { plan -> taken.any { it.scheduleId == plan.id } }

    fun refresh() {
        plans = MotusSupplementStore.schedules(context)
        taken = MotusSupplementStore.intakes(context, today)
        revision++
    }
    fun resetForm() {
        formVisible = false
        selected = null
        name = ""
        dose = ""
        atTime = "08:00"
        error = ""
    }
    fun openForm(plan: MotusSupplementSchedule?) {
        selected = plan
        name = plan?.name.orEmpty()
        dose = plan?.dose.orEmpty()
        atTime = plan?.atTime ?: "08:00"
        error = ""
        formVisible = true
    }

    LaunchedEffect(context) {
        while (true) {
            delay(20_000L)
            if (LocalDate.now() != today) {
                today = LocalDate.now()
                taken = MotusSupplementStore.intakes(context, today)
                revision++
            }
        }
    }

    MotusWellnessShell(
        title = "Suplementos",
        date = today.format(DateTimeFormatter.ofPattern(
            "EEEE d 'de' MMMM", SupplementLocale))
            .replaceFirstChar { it.uppercase(SupplementLocale) },
        symbol = Icons.Rounded.Medication,
        accent = SupplementOrange,
        secondary = Color(0xFFFFB900),
        onDismiss = onDismiss
    ) {
        MotusWellnessHero(
            eyebrow = "Seguimiento de hoy",
            value = complete.toString() + " / " + plans.size,
            unit = "TOMAS CONFIRMADAS",
            description = when {
                plans.isEmpty() -> "Añade tu primera toma y su horario."
                complete == plans.size -> "¡Todas las tomas registradas!"
                else -> "Faltan " + (plans.size - complete) + " tomas para hoy."
            },
            progress = if (plans.isEmpty()) 0f
                else complete.toFloat() / plans.size,
            accent = SupplementOrange,
            secondary = Color(0xFFFFB900),
            trailing = if (plans.isEmpty()) "SIN REGISTROS"
                else (100 * complete / plans.size).toString() + "%",
            artwork = MotusWellnessArtwork.SUPPLEMENTS
        )

        MotusWellnessSectionTitle("Mis horarios",
            plans.size.toString() + if (plans.size == 1) " registrado"
                else " registrados")
        MotusWellnessAction(
            label = if (formVisible) "Cancelar edición" else "+ Agregar suplemento",
            accent = SupplementOrange,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (formVisible) resetForm() else openForm(null)
        }

        if (formVisible) {
            MotusWellnessGlassCard {
                Text(if (selected == null) "Nueva toma diaria" else "Editar horario",
                    color = SupplementInk, fontWeight = FontWeight.Bold,
                    fontSize = 18.sp)
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(80) },
                    label = { Text("Nombre del suplemento") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
                OutlinedTextField(
                    value = dose, onValueChange = { dose = it.take(55) },
                    label = { Text("Dosis o cantidad") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
                Surface(
                    onClick = {
                        val current = LocalTime.parse(atTime)
                        TimePickerDialog(
                            context,
                            { _, hour, minute ->
                                atTime = "%02d:%02d".format(Locale.US, hour, minute)
                            },
                            current.hour, current.minute, true
                        ).show()
                    },
                    color = Color.White.copy(alpha = .90f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp,
                        SupplementOrange.copy(alpha = .28f))
                ) {
                    Row(Modifier.fillMaxWidth().padding(15.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(13.dp),
                            color = SupplementOrange.copy(alpha = .15f)) {
                            Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null,
                                    tint = SupplementOrange)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("HORARIO DIARIO",
                                color = SupplementMuted, fontSize = 10.sp,
                                letterSpacing = 1.5.sp)
                            Text(atTime, fontSize = 22.sp,
                                color = SupplementInk,
                                fontWeight = FontWeight.Bold)
                        }
                        Icon(Icons.Rounded.Edit,
                            contentDescription = "Cambiar hora",
                            tint = SupplementOrange)
                    }
                }
                Text("Para dos tomas diarias, añade dos horarios. " +
                    "No se activan notificaciones automáticas.",
                    color = SupplementMuted, fontSize = 12.sp)
                MotusWellnessAction(
                    label = if (selected == null) "Guardar suplemento"
                        else "Guardar cambios",
                    accent = SupplementOrange,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = name.isNotBlank() && dose.isNotBlank()
                ) {
                    if (MotusSupplementStore.upsert(
                        context, name, dose, atTime, selected?.id)) {
                        refresh()
                        resetForm()
                        haptic(MotusHapticEvent.CONFIRM)
                    } else {
                        error = "Comprueba los datos o el límite de horarios."
                    }
                }
            }
        }
        if (error.isNotBlank())
            Text(error, color = Color(0xFFB42437), fontSize = 12.sp)

        if (plans.isEmpty()) {
            MotusWellnessGlassCard {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        color = SupplementOrange.copy(alpha = .12f),
                        shape = RoundedCornerShape(17.dp)
                    ) {
                        Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Medication, contentDescription = null,
                                tint = SupplementOrange,
                                modifier = Modifier.size(29.dp))
                        }
                    }
                    Column {
                        Text("Tu rutina comienza aquí",
                            color = SupplementInk,
                            fontWeight = FontWeight.SemiBold)
                        Text("No hay suplementos registrados todavía.",
                            color = SupplementMuted, fontSize = 12.sp)
                    }
                }
            }
        } else {
            plans.forEach { plan ->
                val checked = taken.any { it.scheduleId == plan.id }
                MotusWellnessGlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = if (checked)
                                SupplementGreen.copy(alpha = .13f)
                            else SupplementOrange.copy(alpha = .13f),
                            shape = RoundedCornerShape(17.dp)
                        ) {
                            Box(Modifier.size(55.dp), contentAlignment = Alignment.Center) {
                                Icon(
                                    if (checked) Icons.Rounded.CheckCircle
                                    else Icons.Rounded.Medication,
                                    contentDescription = null,
                                    tint = if (checked) SupplementGreen else SupplementOrange,
                                    modifier = Modifier.size(29.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(plan.name, color = SupplementInk,
                                fontWeight = FontWeight.Bold, fontSize = 16.sp,
                                maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(plan.dose, color = SupplementMuted,
                                fontSize = 12.sp, maxLines = 2)
                            Text(plan.atTime, color = SupplementOrange,
                                fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                        IconButton(onClick = { openForm(plan) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar horario",
                                tint = SupplementMuted)
                        }
                        IconButton(onClick = { deleting = plan }) {
                            Icon(Icons.Rounded.DeleteOutline,
                                contentDescription = "Eliminar horario",
                                tint = Color(0xFFB04444))
                        }
                    }
                    MotusWellnessAction(
                        label = if (checked) "✓ Tomado  ·  Deshacer"
                            else "Marcar como tomado",
                        accent = if (checked) SupplementGreen
                            else SupplementOrange,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val current = LocalDate.now()
                        if (current != today) {
                            today = current
                            taken = MotusSupplementStore.intakes(context, current)
                        }
                        if (MotusSupplementStore.setTaken(
                                context, current, plan, !checked)) {
                            refresh()
                            error = ""
                            haptic(MotusHapticEvent.CONFIRM)
                        } else error = "No se pudo actualizar la toma."
                    }
                }
            }
        }

        MotusWellnessSectionTitle("Últimos 7 días", "HISTORIAL")
        val history = remember(today, revision) {
            (0..6).map { offset ->
                val day = today.minusDays(offset.toLong())
                day to MotusSupplementStore.intakes(context, day)
            }
        }
        MotusWellnessGlassCard {
            val clock = remember { SimpleDateFormat("HH:mm", SupplementLocale) }
            history.forEachIndexed { index, pair ->
                val day = pair.first
                val entries = pair.second
                if (index > 0)
                    HorizontalDivider(color = SupplementInk.copy(alpha = .08f))
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        color = if (day == today)
                            SupplementOrange else SupplementOrange.copy(alpha = .12f),
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Box(Modifier.size(43.dp), contentAlignment = Alignment.Center) {
                            Text(entries.size.toString(),
                                color = if (day == today) Color.White
                                else SupplementOrange, fontSize = 18.sp,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (day == today) "Hoy"
                            else day.format(DateTimeFormatter.ofPattern(
                                "EEE d MMM", SupplementLocale))
                                .replaceFirstChar { it.uppercase(SupplementLocale) },
                            color = SupplementInk,
                            fontWeight = FontWeight.SemiBold, fontSize = 14.sp
                        )
                        if (entries.isEmpty())
                            Text("Sin tomas registradas",
                                color = SupplementMuted, fontSize = 12.sp)
                        entries.forEach { entry ->
                            Text(entry.name + " · " + entry.dose + " · " +
                                clock.format(Date(entry.takenAt)),
                                color = SupplementMuted, fontSize = 12.sp,
                                lineHeight = 17.sp)
                        }
                    }
                }
            }
            Text("Historial privado guardado en este dispositivo. MOTUS " +
                "no prescribe dosis ni verifica interacciones.",
                color = SupplementMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(4.dp))
    }

    deleting?.let { plan ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Eliminar horario") },
            text = { Text("¿Eliminar " + plan.name + " de tus horarios? " +
                "Los registros anteriores se conservarán.") },
            confirmButton = {
                TextButton(onClick = {
                    if (MotusSupplementStore.delete(context, plan.id)) {
                        refresh()
                        if (selected?.id == plan.id) resetForm()
                        deleting = null
                    } else {
                        error = "No se pudo eliminar el horario."
                        deleting = null
                    }
                }) { Text("Eliminar", color = Color(0xFFAD3535)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("Cancelar") }
            }
        )
    }
}

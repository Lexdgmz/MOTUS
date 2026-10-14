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

@Composable
private fun MotusSupplementProgress(completed: Int, total: Int) {
    val target = if (total == 0) 0f else
        completed.toFloat() / total
    val progress by animateFloatAsState(
        target, animationSpec = tween(600), label = "Suplementos tomados")
    Box(Modifier.size(134.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(11.dp)) {
            drawArc(SupplementOrange.copy(alpha = .15f), -90f, 360f, false,
                style = Stroke(11.dp.toPx(), cap = StrokeCap.Round))
            if (progress > 0f)
                drawArc(SupplementOrange, -90f, progress * 360f, false,
                    style = Stroke(11.dp.toPx(), cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(completed.toString() + " / " + total, color = SupplementInk,
                fontWeight = FontWeight.Bold, fontSize = 24.sp)
            Text("tomados hoy", color = SupplementMuted, fontSize = 11.sp)
        }
    }
}

/** Locally persistent daily supplement tracker. No medical prescribing or reminders. */
@OptIn(ExperimentalMaterial3Api::class)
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
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val complete = plans.count { p -> taken.any { it.scheduleId == p.id } }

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

    ModalBottomSheet(
        onDismissRequest = onDismiss, sheetState = sheet,
        containerColor = Color(0xFFFCFCFE),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        scrimColor = Color(0xFF101427).copy(alpha = .42f)
    ) {
        Column(
            Modifier.fillMaxWidth().fillMaxHeight(.90f)
                .verticalScroll(rememberScrollState())
                .imePadding().navigationBarsPadding()
                .padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = SupplementOrange, shape = RoundedCornerShape(17.dp)) {
                    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Medication, contentDescription = null,
                            tint = Color.White, modifier = Modifier.size(30.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Suplementos", fontWeight = FontWeight.Bold,
                        color = SupplementInk, fontSize = 25.sp)
                    Text(
                        today.format(DateTimeFormatter.ofPattern(
                            "EEEE d 'de' MMMM", SupplementLocale))
                            .replaceFirstChar { it.uppercase(SupplementLocale) },
                        color = SupplementMuted, fontSize = 12.sp
                    )
                }
            }
            Surface(
                color = Color.White, shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, SupplementOrange.copy(alpha = .19f))
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MotusSupplementProgress(complete, plans.size)
                    Column(Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            if (plans.isEmpty()) "Organiza tus suplementos"
                            else if (complete == plans.size) "¡Todo registrado!"
                            else "Tu seguimiento de hoy",
                            color = SupplementInk, fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        )
                        Text(
                            if (plans.isEmpty()) "Añade cada suplemento y su horario."
                            else if (complete == plans.size) "Marcaste todas las tomas de hoy."
                            else "Pendientes: " + (plans.size - complete),
                            color = SupplementMuted, fontSize = 12.sp, lineHeight = 16.sp
                        )
                    }
                }
            }
            Button(
                onClick = { if (formVisible) resetForm() else openForm(null) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SupplementOrange, contentColor = Color.White)
            ) {
                Icon(
                    if (formVisible) Icons.Rounded.Close else Icons.Rounded.Add,
                    contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (formVisible) "Cancelar" else "Agregar suplemento")
            }
            if (formVisible) {
                Surface(color = Color(0xFFFFF5E8),
                    shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        Text(if (selected == null) "Nueva toma diaria" else "Editar horario",
                            color = SupplementInk, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = name, onValueChange = { name = it.take(80) },
                            label = { Text("Nombre del suplemento") },
                            placeholder = { Text("Ej.: vitamina D") },
                            singleLine = true, modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(13.dp)
                        )
                        OutlinedTextField(
                            value = dose, onValueChange = { dose = it.take(55) },
                            label = { Text("Dosis o cantidad") },
                            placeholder = { Text("Ej.: 1 cápsula, 5 ml, 200 mg") },
                            singleLine = true, modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(13.dp)
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable {
                                val old = LocalTime.parse(atTime)
                                TimePickerDialog(
                                    context,
                                    { _, hour, minute ->
                                        atTime = "%02d:%02d".format(
                                            Locale.US, hour, minute)
                                    },
                                    old.hour, old.minute, true
                                ).show()
                            },
                            shape = RoundedCornerShape(13.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, SupplementOrange.copy(alpha = .20f))
                        ) {
                            Row(Modifier.padding(13.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null,
                                    tint = SupplementOrange)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Horario diario", color = SupplementMuted,
                                        fontSize = 11.sp)
                                    Text(atTime, color = SupplementInk, fontSize = 19.sp,
                                        fontWeight = FontWeight.SemiBold)
                                }
                                Icon(Icons.Rounded.Edit,
                                    contentDescription = "Elegir horario",
                                    tint = SupplementOrange)
                            }
                        }
                        Text("Puedes crear varios horarios del mismo suplemento. " +
                            "No se envían alarmas automáticas.",
                            color = SupplementMuted, fontSize = 11.sp,
                            lineHeight = 15.sp)
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (MotusSupplementStore.upsert(context,
                                        name, dose, atTime, selected?.id)) {
                                    refresh()
                                    resetForm()
                                    haptic(MotusHapticEvent.SELECT)
                                } else error = "Comprueba el nombre, la dosis y el horario."
                            },
                            enabled = name.isNotBlank() && dose.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SupplementInk, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(if (selected == null) "Guardar suplemento"
                                 else "Guardar cambios")
                        }
                    }
                }
            }
            if (error.isNotBlank()) {
                Text(error, color = Color(0xFFB42D35), fontSize = 12.sp)
            }
            Row(Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("Mis horarios", color = SupplementInk,
                    fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(plans.size.toString() + " registrados",
                    color = SupplementMuted, fontSize = 12.sp)
            }
            if (plans.isEmpty()) {
                Surface(color = Color(0xFFF0F2F6),
                    shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(19.dp)) {
                        Text("Todavía no has añadido suplementos.",
                            color = SupplementInk, fontWeight = FontWeight.Medium)
                        Text("MOTUS no sugiere ni prescribe dosis.",
                            color = SupplementMuted, fontSize = 12.sp)
                    }
                }
            }
            plans.forEach { plan ->
                val checked = taken.any { it.scheduleId == plan.id }
                Surface(
                    color = Color.White, shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp,
                        if (checked) SupplementGreen.copy(alpha = .30f)
                        else SupplementOrange.copy(alpha = .16f))
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (checked) Icons.Rounded.CheckCircle
                                else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (checked) SupplementGreen else SupplementOrange,
                                modifier = Modifier.size(29.dp)
                            )
                            Spacer(Modifier.width(9.dp))
                            Column(Modifier.weight(1f)) {
                                Text(plan.name, color = SupplementInk,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp, maxLines = 2,
                                    overflow = TextOverflow.Ellipsis)
                                Text(plan.dose + " · " + plan.atTime,
                                    color = SupplementMuted, fontSize = 12.sp)
                            }
                            IconButton(onClick = { openForm(plan) }) {
                                Icon(Icons.Rounded.Edit,
                                    contentDescription = "Editar " + plan.name,
                                    tint = SupplementMuted)
                            }
                            IconButton(onClick = { deleting = plan }) {
                                Icon(Icons.Rounded.DeleteOutline,
                                    contentDescription = "Eliminar " + plan.name,
                                    tint = Color(0xFFB04343))
                            }
                        }
                        Button(
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            shape = RoundedCornerShape(13.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (checked)
                                    SupplementGreen.copy(alpha = .14f)
                                    else SupplementOrange,
                                contentColor = if (checked) SupplementGreen else Color.White
                            ),
                            onClick = {
                                val current = LocalDate.now()
                                if (current != today) {
                                    today = current
                                    taken = MotusSupplementStore.intakes(context, current)
                                }
                                if (MotusSupplementStore.setTaken(
                                        context, current, plan, !checked)) {
                                    refresh()
                                    error = ""
                                    haptic(MotusHapticEvent.SELECT)
                                } else error = "No se pudo guardar. Inténtalo de nuevo."
                            }
                        ) {
                            Text(if (checked) "Tomado · deshacer" else "Marcar como tomado")
                        }
                    }
                }
            }
            HorizontalDivider(color = SupplementInk.copy(alpha = .10f))
            Text("Últimos 7 días", color = SupplementInk,
                fontSize = 18.sp, fontWeight = FontWeight.Bold)
            val history = remember(today, revision) {
                (0..6).map { offset ->
                    val day = today.minusDays(offset.toLong())
                    day to MotusSupplementStore.intakes(context, day)
                }
            }
            val clock = remember { SimpleDateFormat("HH:mm", SupplementLocale) }
            history.forEach { (day, entries) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (day == today) "Hoy" else day.format(
                                DateTimeFormatter.ofPattern("EEE d MMM", SupplementLocale)
                            ).replaceFirstChar { it.uppercase(SupplementLocale) },
                            color = SupplementInk, fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        )
                        if (entries.isEmpty()) Text("Sin tomas registradas",
                            color = SupplementMuted, fontSize = 11.sp)
                        entries.forEach { entry ->
                            Text(entry.name + " · " + entry.dose + " · " +
                                clock.format(Date(entry.takenAt)),
                                color = SupplementMuted, fontSize = 11.sp,
                                lineHeight = 15.sp, maxLines = 2,
                                overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Text(entries.size.toString(), color = SupplementOrange,
                        fontWeight = FontWeight.Bold)
                }
            }
            Text("Los registros se guardan únicamente en este dispositivo. " +
                "MOTUS no verifica interacciones, no prescribe dosis " +
                "y todavía no envía recordatorios automáticos.",
                color = SupplementMuted, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }

    deleting?.let { plan ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Eliminar horario") },
            text = { Text("¿Eliminar " + plan.name + " de tus horarios diarios? " +
                "Las tomas anteriores seguirán en el historial.") },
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
                }) { Text("Eliminar", color = Color(0xFFAE3434)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("Cancelar") }
            }
        )
    }
}

package com.alexchavarin.motus

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.text.DateFormat
import java.util.Date
import java.util.Locale

data class MotusHeartRate(val bpm: Int, val receivedAtMs: Long, val measuredAtMs: Long) {
    fun fresh(now: Long = System.currentTimeMillis()): Boolean =
        bpm in 35..230 && now >= receivedAtMs && now - receivedAtMs < 35_000L
}

data class MotusPulseSample(val bpm: Int, val timeMs: Long)
data class MotusPulseStats(
    val minimum: Int = 0,
    val maximum: Int = 0,
    val average: Int = 0,
    val count: Int = 0,
    val firstMs: Long = 0L,
    val lastMs: Long = 0L
)

private class MotusHeartDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "motus_wear_heart_v1.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE pulse (id INTEGER PRIMARY KEY AUTOINCREMENT, bpm INTEGER NOT NULL, measured INTEGER NOT NULL, received INTEGER NOT NULL, session_id INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX pulse_time ON pulse(measured)")
        db.execSQL("CREATE INDEX pulse_session ON pulse(session_id, measured)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
}

/** Everything received from the watch stays on the phone, stored for up to 30 days. */
object MotusWearStore {
    private const val PREF = "motus_wear_live_v1"
    private const val PATH = "/motus/v1/heart_rate"
    private const val MAX_RECORDS = 25_000
    private const val KEEP_MS = 30L * 24 * 60 * 60 * 1000
    private var helper: MotusHeartDatabase? = null
    private fun db(context: Context): SQLiteDatabase {
        if (helper == null) helper = MotusHeartDatabase(context.applicationContext)
        return helper!!.writableDatabase
    }
    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun latest(context: Context): MotusHeartRate? {
        val p = prefs(context)
        val pulse = MotusHeartRate(
            p.getInt("bpm", 0), p.getLong("received", 0L), p.getLong("measured", 0L)
        )
        return pulse.takeIf { it.fresh() }
    }

    fun lastReceived(context: Context): MotusHeartRate? {
        val p = prefs(context)
        val pulse = MotusHeartRate(
            p.getInt("bpm", 0), p.getLong("received", 0L), p.getLong("measured", 0L)
        )
        return pulse.takeIf { it.bpm in 35..230 && it.receivedAtMs > 0L }
    }

    @Synchronized fun accept(context: Context, path: String, bytes: ByteArray) {
        if (path != PATH || bytes.size !in 2..512) return
        runCatching {
            val j = JSONObject(String(bytes, StandardCharsets.UTF_8))
            val bpm = j.getInt("bpm")
            val measured = j.getLong("measuredAt")
            val now = System.currentTimeMillis()
            if (bpm !in 35..230 || measured > now + 15_000 ||
                now - measured !in 0L..60_000L) return
            val previous = lastReceived(context)
            // Replayed messages must not inflate statistics.
            if (previous != null && previous.measuredAtMs == measured &&
                previous.bpm == bpm) return

            val activeId = MotusStore.getActiveSession(context)?.startedEpochMs ?: 0L
            val values = ContentValues().apply {
                put("bpm", bpm)
                put("measured", measured)
                put("received", now)
                put("session_id", activeId)
            }
            db(context).insertOrThrow("pulse", null, values)
            prefs(context).edit()
                .putInt("bpm", bpm).putLong("received", now)
                .putLong("measured", measured).apply()

            val counter = prefs(context).getInt("prune_counter", 0) + 1
            if (counter >= 100) {
                val database = db(context)
                database.delete("pulse", "measured < ?",
                    arrayOf((now - KEEP_MS).toString()))
                database.execSQL(
                    "DELETE FROM pulse WHERE id NOT IN (SELECT id FROM pulse ORDER BY id DESC LIMIT " +
                        MAX_RECORDS + ")"
                )
                prefs(context).edit().putInt("prune_counter", 0).apply()
            } else {
                prefs(context).edit().putInt("prune_counter", counter).apply()
            }
        }
    }

    @Synchronized fun markWorkoutFinished(context: Context, start: Long) {
        if (start <= 0L) return
        val count = queryStats(context, "session_id = ?", arrayOf(start.toString())).count
        if (count > 0) prefs(context).edit().putLong("last_session", start).apply()
    }

    fun lastWorkoutStart(context: Context): Long = prefs(context).getLong("last_session", 0L)

    @Synchronized fun queryStats(context: Context, where: String, args: Array<String>): MotusPulseStats {
        db(context).rawQuery(
            "SELECT MIN(bpm), MAX(bpm), AVG(bpm), COUNT(*), MIN(measured), MAX(measured) FROM pulse WHERE " + where,
            args
        ).use { c ->
            if (!c.moveToFirst() || c.getInt(3) == 0) return MotusPulseStats()
            return MotusPulseStats(c.getInt(0), c.getInt(1),
                kotlin.math.round(c.getDouble(2)).toInt(), c.getInt(3), c.getLong(4), c.getLong(5))
        }
    }
    fun lastDay(context: Context): MotusPulseStats =
        queryStats(context, "measured >= ?",
            arrayOf((System.currentTimeMillis() - 24L * 60 * 60 * 1000).toString()))
    fun forWorkout(context: Context, started: Long): MotusPulseStats =
        if (started <= 0L) MotusPulseStats()
        else queryStats(context, "session_id = ?", arrayOf(started.toString()))

    @Synchronized fun samples(context: Context, started: Long = 0L): List<MotusPulseSample> {
        val filter = if (started > 0) "session_id = ?" else "measured >= ?"
        val args = arrayOf(if (started > 0L) started.toString()
            else (System.currentTimeMillis() - 24L * 60 * 60 * 1000).toString())
        val data = mutableListOf<MotusPulseSample>()
        // Up to 1500 raw samples are downsampled to 90 points for an efficient chart.
        db(context).query("pulse", arrayOf("bpm", "measured"), filter, args,
            null, null, "measured DESC", "1500").use { c ->
            while (c.moveToNext()) data.add(MotusPulseSample(c.getInt(0), c.getLong(1)))
        }
        data.reverse()
        if (data.size <= 90) return data
        return (0 until 90).map { index ->
            data[(index * (data.size - 1) / 89)]
        }
    }

    @Synchronized fun clear(context: Context) {
        db(context).delete("pulse", null, null)
        prefs(context).edit().clear().apply()
    }
}

class MotusWearListener : WearableListenerService() {
    override fun onMessageReceived(message: MessageEvent) {
        super.onMessageReceived(message)
        if (message.path != "/motus/v1/heart_rate") return
        MotusWearStore.accept(applicationContext, message.path, message.data)
        // Acknowledge actual processing to distinguish arrival from a queued send.
        runCatching {
            val json = JSONObject(String(message.data, StandardCharsets.UTF_8))
            val timestamp = json.optLong("measuredAt", 0L)
            val stored = MotusWearStore.lastReceived(applicationContext)
            if (timestamp > 0L && stored?.measuredAtMs == timestamp) {
                val reply = JSONObject().put("measuredAt", timestamp).toString()
                    .toByteArray(StandardCharsets.UTF_8)
                Wearable.getMessageClient(applicationContext).sendMessage(
                    message.sourceNodeId, "/motus/v1/ack", reply
                )
            }
        }
    }
}

@Composable
private fun rememberPulse(): MotusHeartRate? {
    val context = androidx.compose.ui.platform.LocalContext.current
    var live by remember { mutableStateOf(MotusWearStore.latest(context)) }
    LaunchedEffect(context) {
        while (true) {
            live = MotusWearStore.latest(context)
            delay(1100L)
        }
    }
    return live
}

@Composable
fun MotusWorkoutPulse() {
    val live = rememberPulse()
    val palette = MotusStyle.current
    val beat by rememberInfiniteTransition(label = "Latido discreto").animateFloat(
        initialValue = 0.95f, targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(680), RepeatMode.Reverse),
        label = "Pulso"
    )
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center) {
            Text("♥", color = palette.action,
                modifier = Modifier.graphicsLayer {
                    scaleX = if (live != null) beat else 1f
                    scaleY = if (live != null) beat else 1f
                }, fontSize = 24.sp)
            Spacer(Modifier.width(7.dp))
            Text(if (live == null) "— lpm" else live.bpm.toString() + " lpm",
                color = palette.text, fontSize = 26.sp,
                fontWeight = FontWeight.Medium)
        }
        Text(if (live != null) "PULSO EN VIVO · GALAXY WATCH"
            else "RELOJ · SIN LECTURA RECIENTE",
            color = palette.text.copy(alpha = .78f), fontSize = 10.sp,
            letterSpacing = 1.sp, textAlign = TextAlign.Center)
    }
}

/** Optional full status card in Settings; the compact variation only appears when live. */
@Composable
fun MotusWearPanel(compact: Boolean = false) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val live = rememberPulse()
    var connected by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(context, compact) {
        if (!compact) while (true) {
            Wearable.getNodeClient(context).connectedNodes
                .addOnSuccessListener { connected = it.isNotEmpty() }
                .addOnFailureListener { connected = false }
            delay(15_000L)
        }
    }
    if (compact && live == null) return
    val palette = MotusStyle.current
    Glass(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("♥", color = palette.action, fontSize = 25.sp)
            Spacer(Modifier.width(8.dp))
            Text("MOTUS Wear", color = palette.text, fontSize = 18.sp)
        }
        Text(if (live == null) "Sin lectura en vivo"
             else live.bpm.toString() + " lpm",
            color = palette.text, fontSize = if (compact) 29.sp else 39.sp)
        if (!compact) {
            Text(when (connected) {
                true -> "Wear OS vinculado. Abre MOTUS Wear y pulsa Medir pulso."
                false -> "Revisa la conexión del Galaxy Watch 5 en Galaxy Wearable."
                null -> "Comprobando conexión con Wear OS..."
            }, color = palette.text.copy(alpha = .8f), fontSize = 12.sp)
            val latestSaved = MotusWearStore.lastReceived(context)
            if (live == null && latestSaved != null) {
                Text("Última señal recibida del reloj: " +
                    java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT)
                        .format(java.util.Date(latestSaved.receivedAtMs)),
                    color = palette.text.copy(alpha = .78f), fontSize = 12.sp)
            }
            Text("Las lecturas dejan de ser en vivo después de 35 segundos sin datos.",
                color = palette.text.copy(alpha = .7f), fontSize = 11.sp)
        }
    }
}

@Composable
private fun PulseGraph(values: List<MotusPulseSample>) {
    val palette = MotusStyle.current
    val low = (values.minOfOrNull { it.bpm } ?: 60) - 5
    val high = (values.maxOfOrNull { it.bpm } ?: 120) + 5
    val minX = values.firstOrNull()?.timeMs ?: 0L
    val maxX = values.lastOrNull()?.timeMs ?: 1L
    Canvas(Modifier.fillMaxWidth().height(135.dp)) {
        if (values.size < 2) return@Canvas
        val rangeY = (high - low).coerceAtLeast(1).toFloat()
        val rangeX = (maxX - minX).coerceAtLeast(1L).toFloat()
        val line = Path()
        values.forEachIndexed { i, sample ->
            val x = size.width * ((sample.timeMs - minX) / rangeX)
            val y = size.height * (.9f - .8f * ((sample.bpm - low) / rangeY))
            if (i == 0) line.moveTo(x, y) else line.lineTo(x, y)
        }
        drawPath(line, color = palette.action, style = Stroke(width = 2.8.dp.toPx()))
    }
}

@Composable
fun MotusWearEvolution() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val palette = MotusStyle.current
    var summary by remember { mutableStateOf(MotusWearStore.lastDay(context)) }
    var last by remember { mutableStateOf(MotusWearStore.lastReceived(context)) }
    var history by remember { mutableStateOf(MotusWearStore.samples(context)) }
    var lastSession by remember { mutableStateOf(MotusWearStore.lastWorkoutStart(context)) }
    var workoutStats by remember { mutableStateOf(MotusWearStore.forWorkout(context, lastSession)) }
    var confirmation by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        while (true) {
            summary = MotusWearStore.lastDay(context)
            last = MotusWearStore.lastReceived(context)
            history = MotusWearStore.samples(context)
            lastSession = MotusWearStore.lastWorkoutStart(context)
            workoutStats = MotusWearStore.forWorkout(context, lastSession)
            delay(4_000L)
        }
    }
    Glass(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("♥", color = palette.action, fontSize = 27.sp)
            Spacer(Modifier.width(10.dp))
            Text("Datos de MOTUS Wear", color = palette.text, fontSize = 20.sp)
        }
        Text("Frecuencia cardíaca real recibida del Galaxy Watch 5.",
            color = palette.text.copy(alpha = .76f), fontSize = 12.sp)
        if (summary.count == 0) {
            Text("Aún no hay registros. Abre MOTUS Wear en tu reloj y toca Medir pulso.",
                color = palette.text, fontSize = 14.sp)
        } else {
            Text("ÚLTIMAS 24 HORAS", color = palette.text.copy(alpha = .75f),
                fontSize = 11.sp, letterSpacing = 1.5.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(summary.average.toString(), color = palette.text,
                        fontSize = 30.sp, fontWeight = FontWeight.Light)
                    Text("Media · lpm", color = palette.text.copy(alpha = .73f), fontSize = 10.sp)
                }
                Column {
                    Text(summary.minimum.toString(), color = palette.text,
                        fontSize = 30.sp, fontWeight = FontWeight.Light)
                    Text("Mínimo", color = palette.text.copy(alpha = .73f), fontSize = 10.sp)
                }
                Column {
                    Text(summary.maximum.toString(), color = palette.text,
                        fontSize = 30.sp, fontWeight = FontWeight.Light)
                    Text("Máximo", color = palette.text.copy(alpha = .73f), fontSize = 10.sp)
                }
            }
            PulseGraph(history)
            Text("Muestras recibidas: " + summary.count.toString(),
                color = palette.text.copy(alpha = .84f), fontSize = 12.sp)
            Text("Última medición: " + (last?.measuredAtMs?.let {
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())
                    .format(Date(it))
            } ?: "Sin fecha"),
                color = palette.text.copy(alpha = .8f), fontSize = 12.sp)
        }

        if (workoutStats.count > 0) {
            Spacer(Modifier.height(8.dp))
            Text("ÚLTIMO ENTRENAMIENTO CON PULSO", color = palette.text.copy(alpha = .82f),
                fontSize = 12.sp, letterSpacing = 1.sp)
            Text("Media " + workoutStats.average + " lpm  ·  Mín " +
                workoutStats.minimum + "  ·  Máx " + workoutStats.maximum,
                color = palette.text, fontSize = 14.sp)
            Text(workoutStats.count.toString() + " mediciones asociadas a esa rutina",
                color = palette.text.copy(alpha = .75f), fontSize = 11.sp)
        }

        Text("MOTUS Wear solo transmite pulso y momento de medición en esta versión. No obtiene saturación, calorías ni sueño.",
            color = palette.text.copy(alpha = .72f), fontSize = 11.sp)
        Text("Los registros se guardan en este teléfono hasta 30 días o 25 000 muestras y no se envían a Gemini.",
            color = palette.text.copy(alpha = .67f), fontSize = 11.sp)
        if (summary.count > 0) TextButton(onClick = { confirmation = true }) {
            Text("Eliminar historial cardíaco", color = palette.action)
        }
    }
    if (confirmation) {
        AlertDialog(
            onDismissRequest = { confirmation = false },
            title = { Text("¿Eliminar historial del reloj?") },
            text = { Text("Se borrarán las pulsaciones guardadas en MOTUS, incluida la información de entrenamientos. Esto no afecta los datos del reloj ni Health Connect.") },
            confirmButton = {
                TextButton(onClick = {
                    MotusWearStore.clear(context)
                    summary = MotusPulseStats()
                    history = emptyList()
                    last = null
                    lastSession = 0L
                    workoutStats = MotusPulseStats()
                    confirmation = false
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmation = false }) { Text("Cancelar") }
            }
        )
    }
}

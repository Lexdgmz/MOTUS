package com.alexchavarin.motus

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import org.json.JSONObject
import org.json.JSONArray
import java.util.Locale

data class GpsProgress(
    val start: Long = 0,
    val meters: Double = 0.0,
    val speedKph: Double = 0.0,
    val altitude: Double? = null,
    val points: List<Pair<Double, Double>> = emptyList(),
    val tracking: Boolean = false,
    val paused: Boolean = false,
    val noSignal: Boolean = false
)

internal data class MotusRecordedRoute(
    val sport: String, val progress: GpsProgress,
    val durationMinutes: Int, val finishedAt: Long
)

/** Stores only on-device route data. No data is sent to Gemini. */
object GpsProgressStore {
    private const val KEY = "motus_gps_local"
    private fun prefs(c: Context) = c.getSharedPreferences(KEY, Context.MODE_PRIVATE)
    fun read(c: Context): GpsProgress = parse(prefs(c).getString("current", null))
    fun last(c: Context): GpsProgress = parse(prefs(c).getString("last", null))
    private fun parse(raw: String?): GpsProgress = runCatching {
        val obj = JSONObject(raw ?: "{}")
        val pairs = obj.optJSONArray("points")
        val items = mutableListOf<Pair<Double, Double>>()
        if (pairs != null) for (i in 0 until pairs.length()) {
            val pair = pairs.optJSONArray(i)
            if (pair != null && pair.length() == 2) {
                items.add(pair.optDouble(0) to pair.optDouble(1))
            }
        }
        GpsProgress(
            obj.optLong("start"), obj.optDouble("meters"), obj.optDouble("speed"),
            if (obj.isNull("altitude")) null else obj.optDouble("altitude"), items,
            obj.optBoolean("tracking", false), obj.optBoolean("paused", false),
            obj.optBoolean("noSignal", false)
        )
    }.getOrDefault(GpsProgress())
    private fun write(c: Context, key: String, d: GpsProgress) {
        val j = JSONObject()
        j.put("start", d.start)
        j.put("meters", d.meters)
        j.put("speed", d.speedKph)
        j.put("altitude", d.altitude ?: JSONObject.NULL)
        j.put("tracking", d.tracking)
        j.put("paused", d.paused)
        j.put("noSignal", d.noSignal)
        val route = org.json.JSONArray()
        d.points.forEach { (lat, lon) ->
            route.put(org.json.JSONArray().put(lat).put(lon))
        }
        j.put("points", route)
        prefs(c).edit().putString(key, j.toString()).apply()
    }
    @Synchronized fun ensure(c: Context, start: Long) {
        if (read(c).start != start) write(c, "current", GpsProgress(start = start))
    }
    @Synchronized fun setTracking(c: Context, start: Long, active: Boolean, paused: Boolean) {
        val value = read(c)
        if (value.start == start) write(c, "current", value.copy(
            tracking = active, paused = paused, speedKph = if (paused || !active) 0.0 else value.speedKph
        ))
    }
    @Synchronized fun setSignal(c: Context, start: Long, noSignal: Boolean) {
        val value = read(c)
        if (value.start == start) write(c, "current", value.copy(noSignal = noSignal))
    }
    @Synchronized fun update(c: Context, start: Long, location: Location): GpsProgress {
        val old = read(c)
        if (old.start != start || !old.tracking || old.paused ||
            !location.hasAccuracy() || location.accuracy > 35f) return old
        val last = old.points.lastOrNull()
        val meters = if (last == null) 0f else FloatArray(1).also {
            Location.distanceBetween(last.first, last.second, location.latitude, location.longitude, it)
        }[0]
        if (last != null && (meters < 5f || meters > 120f)) return old
        val pts = old.points.toMutableList()
        pts.add(location.latitude to location.longitude)
        if (pts.size > 700) {
            val reduced = pts.filterIndexed { index, _ -> index % 2 == 0 }.toMutableList()
            if (reduced.last() != pts.last()) reduced.add(pts.last())
            pts.clear()
            pts.addAll(reduced)
        }
        val next = old.copy(
            meters = old.meters + meters,
            speedKph = if (location.hasSpeed()) location.speed.coerceIn(0f, 35f) * 3.6 else 0.0,
            altitude = if (location.hasAltitude()) location.altitude else old.altitude,
            points = pts
        )
        write(c, "current", next)
        return next
    }
    @Synchronized fun discard(c: Context, start: Long) {
        if (read(c).start == start) prefs(c).edit().remove("current").apply()
    }
    internal fun history(c: Context): List<MotusRecordedRoute> = runCatching {
        val rows = JSONArray(prefs(c).getString("routes_v6", "[]"))
        (0 until rows.length()).mapNotNull { index ->
            val entry = rows.optJSONObject(index) ?: return@mapNotNull null
            MotusRecordedRoute(entry.optString("sport", "unknown"),
                parse(entry.toString()), entry.optInt("durationMinutes"),
                entry.optLong("finishedAt"))
        }
    }.getOrDefault(emptyList())

    @Synchronized fun complete(c: Context, start: Long, sport: String = "unknown",
        durationMinutes: Int = 0) {
        val current = read(c)
        if (current.start == start && current.start != 0L) {
            write(c, "last", current)
            if (current.points.isNotEmpty()) {
                val pref = prefs(c)
                val old = runCatching {
                    JSONArray(pref.getString("routes_v6", "[]"))
                }.getOrDefault(JSONArray())
                val route = JSONObject(pref.getString("last", "{}") ?: "{}").apply {
                    put("sport", sport)
                    put("durationMinutes", durationMinutes)
                    put("finishedAt", System.currentTimeMillis())
                }
                val next = JSONArray().put(route)
                for (i in 0 until minOf(old.length(), 19)) next.put(old.get(i))
                pref.edit().putString("routes_v6", next.toString()).apply()
            }
            prefs(c).edit().remove("current").apply()
        }
    }
}

/** Live GPS UI is a reader; the foreground service owns location updates. */
@Composable
fun MotusGpsPanel(sessionStart: Long, sport: MotusSport, running: Boolean) {
    if (!MotusGpsService.supported(sport)) return
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var allowed by remember { mutableStateOf(MotusGpsService.hasPermission(ctx)) }
    var snapshot by remember(sessionStart) { mutableStateOf(GpsProgressStore.read(ctx)) }
    var status by remember { mutableStateOf("") }

    val beginTracking: () -> Unit = {
        GpsProgressStore.ensure(ctx, sessionStart)
        if (MotusGpsService.start(ctx, sessionStart)) {
            status = "Activando ubicación..."
        } else status = "No fue posible iniciar el GPS. Comprueba el permiso y la ubicación."
        snapshot = GpsProgressStore.read(ctx)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        allowed = granted
        if (granted) beginTracking()
        else status = "Sin permiso GPS. El temporizador seguirá funcionando."
    }

    LaunchedEffect(sessionStart) {
        while (true) {
            snapshot = GpsProgressStore.read(ctx)
            delay(1200L)
        }
    }

    val colors = MotusStyle.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("RUTA GPS · " + sport.label, color = colors.text, fontSize = 19.sp)
        Text(when {
            !allowed -> "Puedes activar el GPS si quieres guardar tu recorrido."
            snapshot.tracking && snapshot.paused -> "Ubicación en pausa. Puedes reanudar la sesión."
            snapshot.tracking && snapshot.noSignal -> "GPS activo, pero la ubicación del teléfono está desactivada."
            snapshot.tracking && snapshot.points.isEmpty() -> "Buscando señal GPS al aire libre..."
            snapshot.tracking -> "Grabando ruta. Puedes bloquear el teléfono o cambiar de pantalla."
            else -> "El GPS está detenido. Tus ejercicios siguen disponibles sin ubicación."
        }, color = colors.text.copy(alpha = .8f), fontSize = 12.sp)

        if (!allowed) {
            TextButton(onClick = { permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }) {
                Text("Activar GPS", color = colors.action)
            }
        } else if (!snapshot.tracking) {
            TextButton(onClick = beginTracking) {
                Text("Iniciar seguimiento GPS", color = colors.action)
            }
        } else {
            TextButton(onClick = {
                MotusGpsService.stop(ctx)
                status = "Seguimiento detenido por el usuario."
            }) {
                Text("Detener seguimiento GPS", color = colors.danger)
            }
        }
        if (status.isNotEmpty()) Text(status, color = colors.text.copy(alpha = .7f), fontSize = 11.sp)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("DISTANCIA", color = colors.text.copy(alpha = .75f), fontSize = 10.sp)
                Text(String.format(Locale.getDefault(), "%.2f km", snapshot.meters / 1000.0),
                    color = colors.text, fontSize = 25.sp)
            }
            Column {
                Text("VELOCIDAD", color = colors.text.copy(alpha = .75f), fontSize = 10.sp)
                Text(String.format(Locale.getDefault(), "%.1f km/h",
                    if (running && snapshot.tracking && !snapshot.paused) snapshot.speedKph else 0.0),
                    color = colors.text, fontSize = 25.sp)
            }
        }
        Text("Altitud GPS: " + (snapshot.altitude?.let {
            String.format(Locale.getDefault(), "%.0f m", it)
        } ?: "sin medición"), color = colors.text.copy(alpha = .8f), fontSize = 13.sp)

        if (snapshot.points.isNotEmpty()) {
            MotusRouteMap(snapshot.points)
        } else {
            Text("Inicia el GPS para ver tu posición en OpenStreetMap.",
                color = colors.text.copy(alpha = .7f), fontSize = 12.sp)
        }
        Text("MOTUS no envía tus coordenadas a Gemini. El seguimiento se detiene al terminar o cuando lo desactivas.",
            color = colors.text.copy(alpha = .65f), fontSize = 11.sp)
    }
}

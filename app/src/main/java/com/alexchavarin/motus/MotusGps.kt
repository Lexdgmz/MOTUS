package com.alexchavarin.motus

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.util.Locale

data class GpsProgress(
    val start: Long = 0,
    val meters: Double = 0.0,
    val speedKph: Double = 0.0,
    val altitude: Double? = null,
    val points: List<Pair<Double, Double>> = emptyList()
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
            if (obj.isNull("altitude")) null else obj.optDouble("altitude"), items
        )
    }.getOrDefault(GpsProgress())
    private fun write(c: Context, key: String, d: GpsProgress) {
        val j = JSONObject()
        j.put("start", d.start)
        j.put("meters", d.meters)
        j.put("speed", d.speedKph)
        j.put("altitude", d.altitude ?: JSONObject.NULL)
        val route = org.json.JSONArray()
        d.points.forEach { (lat, lon) ->
            route.put(org.json.JSONArray().put(lat).put(lon))
        }
        j.put("points", route)
        prefs(c).edit().putString(key, j.toString()).apply()
    }
    fun ensure(c: Context, start: Long) {
        if (read(c).start != start) write(c, "current", GpsProgress(start = start))
    }
    fun update(c: Context, start: Long, location: Location): GpsProgress {
        val old = read(c)
        if (old.start != start || !location.hasAccuracy() || location.accuracy > 35f) return old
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
    fun complete(c: Context, start: Long) {
        val current = read(c)
        if (current.start == start && current.start != 0L) {
            write(c, "last", current)
            prefs(c).edit().remove("current").apply()
        }
    }
}

@Composable
fun MotusGpsPanel(sessionStart: Long, sport: MotusSport, running: Boolean) {
    if (sport !in listOf(MotusSport.WALK, MotusSport.RUN, MotusSport.CYCLE)) return
    val ctx = androidx.compose.ui.platform.LocalContext.current
    fun hasLocation(): Boolean =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    var allowed by remember { mutableStateOf(hasLocation()) }
    var snapshot by remember(sessionStart) { mutableStateOf(GpsProgressStore.read(ctx)) }
    val ask = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> allowed = granted }
    DisposableEffect(ctx, sessionStart, allowed, running) {
        val manager = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        var listener: LocationListener? = null
        if (allowed && running && sessionStart > 0) {
            GpsProgressStore.ensure(ctx, sessionStart)
            listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    snapshot = GpsProgressStore.update(ctx, sessionStart, location)
                }
            }
            try {
                if (manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 5f, listener!!)
                }
            } catch (_: SecurityException) { allowed = false }
        }
        onDispose { listener?.let { manager.removeUpdates(it) } }
    }
    LaunchedEffect(sessionStart) {
        while (true) {
            snapshot = GpsProgressStore.read(ctx)
            delay(1400L)
        }
    }
    val colors = MotusStyle.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text("GPS · " + sport.label, color = colors.text, fontSize = 19.sp)
        if (!allowed) {
            Text("Permite ubicación precisa para medir distancia y ruta.", color = colors.text)
            TextButton(onClick = { ask.launch(Manifest.permission.ACCESS_FINE_LOCATION) }) {
                Text("Activar GPS", color = colors.action)
            }
        } else {
            Text("Solo registra mientras esta pantalla está abierta y el temporizador activo.",
                color = colors.text.copy(alpha = .7f), fontSize = 12.sp)
            Text(String.format(Locale.getDefault(), "%.2f km · %.1f km/h",
                snapshot.meters / 1000.0, if (running) snapshot.speedKph else 0.0),
                color = colors.text, fontSize = 24.sp)
            Text("Altitud GPS: " + (snapshot.altitude?.let {
                String.format(Locale.getDefault(), "%.0f m", it)
            } ?: "sin señal"),
                color = colors.text.copy(alpha = .8f), fontSize = 13.sp)
            if (snapshot.points.size > 1) {
                Canvas(Modifier.fillMaxWidth().height(145.dp)) {
                    val points = snapshot.points
                    val minLon = points.minOf { it.second }
                    val minLat = points.minOf { it.first }
                    val xSpan = (points.maxOf { it.second } - minLon).coerceAtLeast(.0000001)
                    val ySpan = (points.maxOf { it.first } - minLat).coerceAtLeast(.0000001)
                    val route = Path()
                    points.forEachIndexed { index, pair ->
                        val x = size.width * (.08f + .84f * ((pair.second - minLon) / xSpan).toFloat())
                        val y = size.height * (.92f - .84f * ((pair.first - minLat) / ySpan).toFloat())
                        if (index == 0) route.moveTo(x, y) else route.lineTo(x, y)
                    }
                    drawPath(route, colors.info, style = Stroke(4.dp.toPx()))
                }
                Text("Recorrido GPS orientativo, sin mapa cartográfico.",
                    color = colors.text.copy(alpha = .7f), fontSize = 11.sp)
            }
        }
    }
}

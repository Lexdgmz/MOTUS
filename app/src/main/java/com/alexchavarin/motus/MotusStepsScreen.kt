package com.alexchavarin.motus

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal data class MotusOutdoorSession(
    val date: Long, val sport: String, val minutes: Int, val estimatedCalories: Int
)
internal object MotusOutdoorHistory {
    fun sessions(ctx: Context): List<MotusOutdoorSession> {
        val data = runCatching {
            JSONArray(ctx.getSharedPreferences("motus_profile_metrics_v1", Context.MODE_PRIVATE)
                .getString("workout_details", "[]"))
        }.getOrDefault(JSONArray())
        return (0 until data.length()).mapNotNull { index ->
            val item = data.optJSONObject(index) ?: return@mapNotNull null
            val sport = item.optString("sport")
            if (sport !in setOf("walk", "run")) return@mapNotNull null
            MotusOutdoorSession(item.optLong("date"), sport, item.optInt("minutes"),
                item.optInt("estimateKcal"))
        }.sortedByDescending { it.date }.take(24)
    }
}

internal data class MotusWeekStep(val name: String, val count: Long)

internal object MotusStepHistory {
    val permissions = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class)
    )
    suspend fun week(ctx: Context): List<MotusWeekStep> = withContext(Dispatchers.IO) {
        val client = HealthConnectClient.getOrCreate(ctx)
        if (HealthPermission.getReadPermission(StepsRecord::class) !in
            client.permissionController.getGrantedPermissions()) return@withContext emptyList()
        val zone = ZoneId.systemDefault()
        (6 downTo 0).map { dayOffset ->
            val day = LocalDate.now().minusDays(dayOffset.toLong())
            val start = day.atStartOfDay(zone).toInstant()
            val end = day.plusDays(1).atStartOfDay(zone).toInstant()
            val result = runCatching {
                client.aggregate(AggregateRequest(
                    setOf(StepsRecord.COUNT_TOTAL),
                    TimeRangeFilter.between(start, end)
                ))[StepsRecord.COUNT_TOTAL] ?: 0L
            }.getOrDefault(0L)
            MotusWeekStep(day.format(DateTimeFormatter.ofPattern("EEE",
                Locale("es", "MX"))).replaceFirstChar { it.uppercase() }, result)
        }
    }
}

@Composable
internal fun MotusStepsScreen(onBack: () -> Unit, onHealth: () -> Unit,
    heightCm: Int) {
    val ctx = LocalContext.current
    val pal = MotusStyle.current
    val sessions = remember { MotusOutdoorHistory.sessions(ctx) }
    val routes = remember { GpsProgressStore.history(ctx) }
    val legacy = remember { GpsProgressStore.last(ctx) }
    var revision by remember { mutableIntStateOf(0) }
    var authorized by remember { mutableStateOf(false) }
    var daily by remember { mutableStateOf<DayActivity?>(null) }
    var week by remember { mutableStateOf<List<MotusWeekStep>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    val available = remember { MotusHealth.available(ctx) }
    val launcher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { revision++ }
    LaunchedEffect(revision) {
        if (!available) return@LaunchedEffect
        loading = true
        try {
            val client = HealthConnectClient.getOrCreate(ctx)
            authorized = client.permissionController.getGrantedPermissions()
                .containsAll(MotusStepHistory.permissions)
            if (authorized) {
                daily = MotusHealth.today(ctx, heightCm)
                week = MotusStepHistory.week(ctx)
            } else {
                daily = null
                week = emptyList()
            }
        } finally { loading = false }
    }
    val tiles = if (pal.lightStatusIcons) Color.White else pal.middle
    Column(Modifier.fillMaxSize().background(pal.top).systemBarsPadding()
        .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)
        .padding(bottom = 132.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, "Volver", tint = pal.text)
            }
            Column(Modifier.weight(1f)) {
                Text("MOTUS · MOVIMIENTO", color = MotusVisual.Route,
                    letterSpacing = 2.sp, fontSize = 11.sp)
                Text("Mis pasos", color = pal.text,
                    fontSize = 34.sp, fontWeight = FontWeight.Bold)
            }
            Icon(Icons.Rounded.DirectionsWalk, null, tint = MotusVisual.Orange,
                modifier = Modifier.size(30.dp))
        }
        Surface(color = tiles, shape = RoundedCornerShape(27.dp),
            border = BorderStroke(1.dp, pal.text.copy(alpha = .1f))) {
            Column(Modifier.padding(19.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("HOY", color = MotusVisual.Route, fontSize = 11.sp,
                    letterSpacing = 1.9.sp)
                Text(daily?.steps?.let { "%,d".format(Locale.getDefault(), it) } ?: "—",
                    fontSize = 43.sp, fontWeight = FontWeight.Bold, color = pal.text)
                Text("pasos", color = pal.text.copy(alpha = .63f), fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("DISTANCIA", color = pal.text.copy(alpha = .65f), fontSize = 11.sp)
                        Text(daily?.km?.let { "%.2f km".format(Locale.getDefault(), it) } ?: "—",
                            color = pal.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("FUENTE", color = pal.text.copy(alpha = .65f), fontSize = 11.sp)
                        Text(daily?.source ?: "Sin conexión", color = pal.text,
                            fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
                if (daily?.estimatedDistance == true) Text("Distancia estimada por longitud de paso.",
                    color = pal.text.copy(alpha = .64f), fontSize = 11.sp)
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (!authorized) {
                    Text("Conecta Health Connect para consultar pasos y distancia reales.",
                        color = pal.text.copy(alpha = .7f), fontSize = 12.sp)
                    Button(onClick = { launcher.launch(MotusStepHistory.permissions) },
                        enabled = available,
                        colors = ButtonDefaults.buttonColors(containerColor = MotusVisual.Route)) {
                        Text("Conectar pasos")
                    }
                } else {
                    TextButton(onClick = { revision++ }) { Text("Actualizar ↻") }
                }
            }
        }
        Text("Últimos 7 días", color = pal.text,
            fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Surface(color = tiles, shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (week.isEmpty()) {
                    Text("La gráfica aparecerá con permiso de Health Connect.",
                        color = pal.text.copy(alpha = .7f), fontSize = 13.sp)
                } else {
                    val high = week.maxOf { it.count }.coerceAtLeast(1L).toFloat()
                    Row(Modifier.fillMaxWidth().height(154.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.Bottom) {
                        week.forEach { item ->
                            Column(Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(if (item.count > 999) "%.1fk".format(Locale.getDefault(),
                                    item.count / 1000.0) else item.count.toString(),
                                    color = pal.text.copy(alpha = .72f), fontSize = 10.sp)
                                Box(Modifier.fillMaxWidth()
                                    .height((115f * item.count / high).coerceAtLeast(4f).dp)
                                    .background(MotusVisual.Route,
                                        RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp)))
                                Text(item.name, fontSize = 10.sp, color = pal.text)
                            }
                        }
                    }
                }
                Text("Solo registros disponibles. Un día sin información puede aparecer como 0.",
                    color = pal.text.copy(alpha = .58f), fontSize = 10.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Caminatas y carreras", color = pal.text, fontSize = 20.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("${sessions.size} sesiones", color = pal.text.copy(alpha = .65f),
                fontSize = 12.sp)
        }
        if (sessions.isEmpty()) {
            Text("Todavía no tienes entrenamientos de caminar o correr finalizados.",
                color = pal.text.copy(alpha = .7f), fontSize = 13.sp)
        } else sessions.forEach { item ->
            Surface(color = tiles, shape = RoundedCornerShape(21.dp),
                border = BorderStroke(1.dp, pal.text.copy(alpha = .09f))) {
                Row(Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (item.sport == "run") Icons.Rounded.DirectionsRun
                        else Icons.Rounded.DirectionsWalk, null,
                        tint = if (item.sport == "run") MotusVisual.Orange else MotusVisual.Route)
                    Column(Modifier.weight(1f)) {
                        Text(if (item.sport == "run") "Carrera" else "Caminata",
                            color = pal.text, fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold)
                        Text(java.text.SimpleDateFormat("d MMM yyyy", Locale("es", "MX"))
                            .format(java.util.Date(item.date)), color = pal.text.copy(alpha = .66f),
                            fontSize = 11.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${item.minutes} min", fontSize = 17.sp, color = pal.text,
                            fontWeight = FontWeight.Bold)
                        Text("${item.estimatedCalories} kcal aprox.",
                            color = pal.text.copy(alpha = .65f), fontSize = 11.sp)
                    }
                }
            }
        }
        Text("Mis recorridos GPS", color = pal.text,
            fontSize = 20.sp, fontWeight = FontWeight.Bold)
        val shownRoutes = if (routes.isNotEmpty()) routes else
            if (legacy.points.isNotEmpty()) listOf(
                MotusRecordedRoute("unknown", legacy, 0, legacy.start)) else emptyList()
        if (shownRoutes.isEmpty()) {
            Surface(color = tiles, shape = RoundedCornerShape(22.dp)) {
                Text("Activa el GPS al caminar o correr. Cuando finalices, " +
                    "aquí verás tu recorrido sobre el mapa.",
                    Modifier.padding(20.dp), color = pal.text.copy(alpha = .7f),
                    fontSize = 13.sp)
            }
        } else shownRoutes.take(10).forEach { route ->
            Surface(color = tiles, shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(when (route.sport) {
                        "walk" -> "Ruta caminando"
                        "run" -> "Ruta corriendo"
                        else -> "Recorrido anterior"
                    }, fontSize = 17.sp, color = pal.text, fontWeight = FontWeight.Bold)
                    Text("%.2f km".format(Locale.getDefault(), route.progress.meters / 1000.0) +
                        if (route.durationMinutes > 0) " · ${route.durationMinutes} min" else "",
                        fontSize = 14.sp, color = pal.text)
                    if (route.progress.points.isNotEmpty()) {
                        MotusRouteMap(route.progress.points)
                    } else Text("Sin coordenadas GPS disponibles.",
                        color = pal.text.copy(alpha = .7f))
                }
            }
        }
        TextButton(onClick = onHealth) {
            Icon(Icons.Rounded.Favorite, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Ver toda mi salud")
        }
        Text("Los recorridos se almacenan en el teléfono. OpenStreetMap " +
            "descarga mosaicos para mostrar el mapa, cuando hay conexión.",
            color = pal.text.copy(alpha = .6f), fontSize = 11.sp)
    }
}

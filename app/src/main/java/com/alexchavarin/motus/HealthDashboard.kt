package com.alexchavarin.motus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale

private data class DashboardActions(
    val profile: () -> Unit, val gym: () -> Unit, val progress: () -> Unit,
    val history: () -> Unit, val settings: () -> Unit,
    val refresh: () -> Unit, val connectHealth: () -> Unit,
    val sensorPermission: () -> Unit
)
private fun currentSteps(activity: DayActivity?): String = activity?.steps?.let {
    NumberFormat.getIntegerInstance().format(it)
} ?: "—"
private fun currentKm(activity: DayActivity?): String = activity?.km?.let {
    String.format(Locale.getDefault(), "%.2f km", it)
} ?: "—"

@Composable
private fun DashboardSurface(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val pal = MotusStyle.current
    Surface(
        modifier = modifier, shape = RoundedCornerShape(24.dp),
        color = if (pal.lightStatusIcons) Color.White else pal.top,
        border = BorderStroke(1.dp, if (pal.lightStatusIcons) Color(0xFFF0F1F4)
            else pal.text.copy(alpha = .19f)),
        shadowElevation = if (pal.lightStatusIcons) 2.dp else 0.dp
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp), content = content)
    }
}

@Composable
private fun DashboardHeader(title: String, icon: ImageVector, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(33.dp).background(accent.copy(alpha = .105f),
            RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = accent,
                modifier = Modifier.size(19.dp))
        }
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = accent)
    }
}

@Composable
private fun DashboardMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 12.sp,
            color = MotusStyle.current.text.copy(alpha = .74f))
        Text(value, fontSize = 27.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            color = MotusStyle.current.text)
    }
}

@Composable
private fun DashboardActivity(
    activity: DayActivity?, healthAuthorized: Boolean, healthAvailable: Boolean,
    sensorsGranted: Boolean, onRefresh: () -> Unit, onConnectHealth: () -> Unit,
    onSensorPermission: () -> Unit
) {
    MotusFoldCard("Actividad", currentSteps(activity) + " pasos · " + currentKm(activity),
        Icons.Rounded.DirectionsWalk, MotusVisual.Orange) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DashboardMetric("Pasos hoy", currentSteps(activity), Modifier.weight(1f))
            DashboardMetric("Distancia", currentKm(activity), Modifier.weight(1f))
        }
        Text(activity?.let { "Fuente: " + it.source +
            if (it.estimatedDistance) " · distancia estimada" else "" }
            ?: "Todavía no hay datos de actividad.",
            fontSize = 12.sp, color = MotusStyle.current.text.copy(alpha = .7f))
        if (!healthAuthorized && healthAvailable) {
            TextButton(onClick = onConnectHealth) {
                Text("Conectar Health Connect", color = MotusVisual.Orange)
            }
        }
        if (activity == null && !sensorsGranted) {
            TextButton(onClick = onSensorPermission) {
                Text("Habilitar sensor de pasos", color = MotusVisual.Orange)
            }
        }
        TextButton(onClick = onRefresh) {
            Text("Actualizar datos ↻", color = MotusVisual.Orange)
        }
    }
}

@Composable
private fun DashboardTraining(profile: FitnessProfile, sessions: Int,
    onGym: () -> Unit, onProgress: () -> Unit) {
    MotusFoldCard("Entrenamientos", "${sessions} completados · " + profile.goal,
        Icons.Rounded.FitnessCenter, MotusVisual.Sleep) {
        Text(sessions.toString(), fontSize = 33.sp, fontWeight = FontWeight.Bold,
            color = MotusStyle.current.text)
        Text("Entrenamientos completados", fontSize = 12.sp,
            color = MotusStyle.current.text.copy(alpha = .7f))
        Text("Tu meta: " + profile.goal, fontSize = 14.sp, color = MotusStyle.current.text)
        Row {
            TextButton(onClick = onGym) { Text("Entrenar →", color = MotusVisual.Orange) }
            TextButton(onClick = onProgress) { Text("Evolución", color = MotusStyle.current.text) }
        }
    }
}

@Composable
private fun DashboardGps(onHistory: () -> Unit) {
    val ctx = LocalContext.current
    val gps = remember { GpsProgressStore.last(ctx) }
    MotusFoldCard("Rutas GPS",
        if (gps.points.isEmpty()) "Sin rutas registradas"
        else String.format(Locale.getDefault(), "%.2f km · Última ruta", gps.meters / 1000),
        Icons.Rounded.Map, MotusVisual.Route) {
        Text(if (gps.points.isEmpty()) "Tu próxima ruta aparecerá aquí."
            else String.format(Locale.getDefault(), "%.2f km", gps.meters / 1000),
            color = MotusStyle.current.text, fontWeight = FontWeight.Bold, fontSize = 22.sp)
        if (gps.points.isNotEmpty()) {
            MotusRouteMap(gps.points)
        }
        TextButton(onClick = onHistory) {
            Text("Ver historial de rutas →", color = MotusVisual.Route)
        }
    }
}

@Composable
private fun DashboardMusic() {
    MotusFoldCard("Tu música", "Toca para abrir el reproductor",
        Icons.Rounded.MusicNote, MotusVisual.Orange) {
        MotusMusicPlayer(compact = true)
    }
}

@Composable
private fun DashboardHeart() {
    val ctx = LocalContext.current
    var last by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(
        MotusWearStore.lastReceived(ctx)) }
    var recent by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(
        MotusWearStore.lastDay(ctx)) }
    androidx.compose.runtime.LaunchedEffect(ctx) {
        while (true) {
            last = MotusWearStore.lastReceived(ctx)
            recent = MotusWearStore.lastDay(ctx)
            kotlinx.coroutines.delay(3_000L)
        }
    }
    MotusFoldCard("Corazón",
        if (recent.count > 0) "${recent.average} lpm · Promedio de 24 horas"
        else last?.let { "${it.bpm} lpm · Última lectura" } ?: "Sin lecturas recientes",
        Icons.Rounded.Favorite, MotusVisual.Destructive) {
        if (recent.count > 0) {
            Text(recent.average.toString() + " lpm",
                fontSize = 30.sp, fontWeight = FontWeight.Bold,
                color = MotusStyle.current.text)
            Text("Frecuencia media · últimas 24 horas",
                color = MotusStyle.current.text.copy(alpha = .68f), fontSize = 12.sp)
            Text("Mín. " + recent.minimum + "   ·   Máx. " + recent.maximum,
                color = MotusStyle.current.text, fontSize = 13.sp)
        } else {
            Text("Sin lecturas recientes",
                fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                color = MotusStyle.current.text)
            Text("Abre MOTUS Wear en tu Galaxy Watch para enviar una medición.",
                color = MotusStyle.current.text.copy(alpha = .65f), fontSize = 12.sp)
        }
        last?.let {
            Text("Última lectura: " + it.bpm + " lpm",
                color = MotusStyle.current.text.copy(alpha = .74f), fontSize = 12.sp)
        }
    }
}

@Composable
fun HealthDashboardPhone(
    profile: FitnessProfile, sessions: Int, activity: DayActivity?,
    healthAuthorized: Boolean, healthAvailable: Boolean, sensorsGranted: Boolean,
    onProfile: () -> Unit, onGym: () -> Unit, onProgress: () -> Unit,
    onWeather: () -> Unit,
    onHistory: () -> Unit, onSettings: () -> Unit, onRefresh: () -> Unit,
    onConnectHealth: () -> Unit, onSensorPermission: () -> Unit
) {
    val pal = MotusStyle.current
    Column(Modifier.fillMaxSize().background(
            if (pal.lightStatusIcons) MotusVisual.SoftMist else pal.top)
        .systemBarsPadding().verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 146.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("MOTUS", color = MotusVisual.Heart,
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Resumen", color = pal.text,
                    fontSize = 35.sp, fontWeight = FontWeight.Bold)
            }
            Surface(shape = RoundedCornerShape(16.dp),
                color = if (pal.lightStatusIcons) Color.White else pal.middle,
                border = BorderStroke(1.dp, pal.text.copy(alpha = .09f))) {
                Text("Hoy", Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
                    color = pal.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        MotusProfileHero(profile = profile, onClick = onProfile, tablet = false)
        MotusHomeAtAGlance(
            profile = profile, sessions = sessions, activity = activity,
            healthAvailable = healthAvailable, healthAuthorized = healthAuthorized,
            sensorPermission = sensorsGranted, onWeather = onWeather,
            onConnectHealth = onConnectHealth, onSensorPermission = onSensorPermission,
            onRefresh = onRefresh, onGym = onGym, onProgress = onProgress
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Datos anclados", color = pal.text,
                fontSize = 21.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = onSettings) {
                Text("Personalizar", color = MotusVisual.Heart)
            }
        }
        DashboardHeart()
        DashboardGps(onHistory)
        DashboardMusic()
        Spacer(Modifier.height(8.dp))
    }
}

/**
 * Content-only tablet dashboard. Root MotusTabletSidebar persists across all
 * destinations, so this screen never creates a second navigation rail.
 */
@Composable
fun HealthDashboardTablet(
    profile: FitnessProfile, sessions: Int, activity: DayActivity?,
    healthAuthorized: Boolean, healthAvailable: Boolean, sensorsGranted: Boolean,
    onProfile: () -> Unit, onGym: () -> Unit, onProgress: () -> Unit,
    onWeather: () -> Unit,
    onHistory: () -> Unit, onSettings: () -> Unit, onRefresh: () -> Unit,
    onConnectHealth: () -> Unit, onSensorPermission: () -> Unit
) {
    val pal = MotusStyle.current
    Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 24.dp).padding(bottom = 42.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("MOTUS", color = MotusVisual.Heart,
                    fontSize = 12.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Text("Resumen", color = pal.text, fontSize = 34.sp,
                    fontWeight = FontWeight.Bold)
                Text("Hola, " + profile.name + " · Tu salud y movimiento",
                    color = pal.text.copy(alpha = .65f), fontSize = 13.sp)
            }
            Surface(shape = RoundedCornerShape(16.dp),
                color = if (pal.lightStatusIcons) Color.White else pal.middle,
                border = BorderStroke(1.dp, pal.text.copy(alpha = .09f))) {
                Text("Hoy", Modifier.padding(horizontal = 17.dp, vertical = 10.dp),
                    color = pal.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        MotusProfileHero(profile = profile, onClick = onProfile, tablet = true)
        MotusWeatherWidget(sport = MotusSport.WALK, onDetails = onWeather)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Datos anclados", color = pal.text, fontSize = 21.sp,
                fontWeight = FontWeight.Bold)
            TextButton(onClick = onSettings) { Text("Personalizar", color = MotusVisual.Heart) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.weight(1.15f)) {
                DashboardActivity(activity, healthAuthorized, healthAvailable, sensorsGranted,
                    onRefresh, onConnectHealth, onSensorPermission)
            }
            Box(Modifier.weight(1f)) {
                DashboardTraining(profile, sessions, onGym, onProgress)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.weight(1f)) { DashboardHeart() }
            Box(Modifier.weight(1f)) { DashboardGps(onHistory) }
        }
        DashboardMusic()
    }
}

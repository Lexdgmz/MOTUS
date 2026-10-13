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
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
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
    DashboardSurface(Modifier.fillMaxWidth()) {
        DashboardHeader("Actividad", Icons.Default.DirectionsWalk, MotusVisual.Orange)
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
    DashboardSurface(Modifier.fillMaxWidth()) {
        DashboardHeader("Entrenamientos", Icons.Default.FitnessCenter, MotusVisual.Sleep)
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
    DashboardSurface(Modifier.fillMaxWidth()) {
        DashboardHeader("Rutas GPS", Icons.Default.Map, MotusVisual.Route)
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
    DashboardSurface(Modifier.fillMaxWidth()) {
        DashboardHeader("Tu música", Icons.Default.MusicNote, MotusVisual.Orange)
        MotusMusicPlayer(compact = true)
    }
}

@Composable
private fun DashboardHeart() {
    DashboardSurface(Modifier.fillMaxWidth()) {
        DashboardHeader("Frecuencia cardiaca", Icons.Default.Favorite, Color(0xFFE85D75))
        // The panel displays actual Wear OS data or the disconnected state.
        MotusWearPanel(compact = true)
    }
}

@Composable
fun HealthDashboardPhone(
    profile: FitnessProfile, sessions: Int, activity: DayActivity?,
    healthAuthorized: Boolean, healthAvailable: Boolean, sensorsGranted: Boolean,
    onProfile: () -> Unit, onGym: () -> Unit, onProgress: () -> Unit,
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
            Column {
                Text("MOTUS", color = MotusVisual.Orange,
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Resumen", color = pal.text, fontSize = 35.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onProfile,
                modifier = Modifier.background(
                    if (pal.lightStatusIcons) Color.White else pal.middle, CircleShape)) {
                Icon(Icons.Default.Person, "Editar perfil", tint = pal.text)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Datos anclados", color = pal.text,
                fontSize = 21.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = onSettings) {
                Text("Ajustes", color = MotusVisual.Orange)
            }
        }
        DashboardActivity(activity, healthAuthorized, healthAvailable, sensorsGranted,
            onRefresh, onConnectHealth, onSensorPermission)
        DashboardTraining(profile, sessions, onGym, onProgress)
        DashboardHeart()
        DashboardGps(onHistory)
        DashboardMusic()
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SidebarItem(title: String, icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    val pal = MotusStyle.current
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp),
        color = if (active) MotusVisual.Orange.copy(alpha = .12f) else Color.Transparent) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Icon(icon, contentDescription = null,
                tint = if (active) MotusVisual.Orange else pal.text,
                modifier = Modifier.size(21.dp))
            Text(title, fontSize = 15.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) MotusVisual.Orange else pal.text)
        }
    }
}

@Composable
fun HealthDashboardTablet(
    profile: FitnessProfile, sessions: Int, activity: DayActivity?,
    healthAuthorized: Boolean, healthAvailable: Boolean, sensorsGranted: Boolean,
    onProfile: () -> Unit, onGym: () -> Unit, onProgress: () -> Unit,
    onHistory: () -> Unit, onSettings: () -> Unit, onRefresh: () -> Unit,
    onConnectHealth: () -> Unit, onSensorPermission: () -> Unit
) {
    val pal = MotusStyle.current
    Row(Modifier.fillMaxSize().background(
            if (pal.lightStatusIcons) MotusVisual.SoftMist else pal.top)
        .systemBarsPadding().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Surface(modifier = Modifier.width(230.dp).fillMaxHeight(),
            shape = RoundedCornerShape(26.dp),
            color = if (pal.lightStatusIcons) Color.White else pal.middle) {
            Column(Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("MOTUS", Modifier.padding(start = 12.dp, top = 18.dp, bottom = 26.dp),
                    color = MotusVisual.Orange, fontWeight = FontWeight.Bold,
                    fontSize = 22.sp, letterSpacing = 3.sp)
                SidebarItem("Resumen", Icons.Default.Home, true, {})
                SidebarItem("Entrenar", Icons.Default.FitnessCenter, false, onGym)
                SidebarItem("Evolución", Icons.Default.BarChart, false, onProgress)
                SidebarItem("Historial", Icons.Default.History, false, onHistory)
                SidebarItem("Ajustes", Icons.Default.Settings, false, onSettings)
                Spacer(Modifier.weight(1f))
                HorizontalDivider()
                SidebarItem("Mi perfil", Icons.Default.Person, false, onProfile)
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())
            .padding(bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Resumen", color = pal.text, fontSize = 34.sp,
                        fontWeight = FontWeight.Bold)
                    Text("Hola, " + profile.name + " · Tu salud y movimiento",
                        color = pal.text.copy(alpha = .65f), fontSize = 13.sp)
                }
                IconButton(onClick = onProfile) {
                    Icon(Icons.Default.AccountCircle, "Mi perfil", tint = MotusVisual.Orange)
                }
            }
            Text("Datos anclados", color = pal.text, fontSize = 21.sp,
                fontWeight = FontWeight.Bold)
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
}

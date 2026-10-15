package com.alexchavarin.motus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Composable
private fun MotusTitleBar(title: String, subtitle: String) {
    val pal = MotusStyle.current
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("MOTUS", color = pal.action, fontSize = 11.sp,
            letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
        Text(title, color = pal.text, fontSize = 34.sp,
            fontWeight = FontWeight.Bold, lineHeight = 40.sp)
        Text(subtitle, color = pal.text.copy(alpha = .65f), fontSize = 13.sp)
    }
}

@Composable
private fun MotusStatCard(title: String, value: String, description: String,
    icon: ImageVector, accent: Color, modifier: Modifier = Modifier) {
    val pal = MotusStyle.current
    Surface(modifier = modifier, shape = RoundedCornerShape(24.dp),
        color = if (pal.lightStatusIcons) Color.White else pal.middle,
        shadowElevation = if (pal.lightStatusIcons) 2.dp else 0.dp,
        border = BorderStroke(1.dp, if (pal.lightStatusIcons) Color(0xFFE9EDF2)
            else pal.glassEdge.copy(alpha = .2f))) {
        Column(Modifier.padding(19.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.size(34.dp).background(accent.copy(alpha = .11f),
                    RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent,
                        modifier = Modifier.size(20.dp))
                }
                Text(title, color = pal.text.copy(alpha = .70f),
                    fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            Text(value, color = pal.text, fontWeight = FontWeight.Bold, fontSize = 31.sp,
                lineHeight = 36.sp)
            Text(description, color = pal.text.copy(alpha = .62f),
                fontSize = 12.sp)
        }
    }
}

@Composable
fun MotusHistoryDashboard(onGym: () -> Unit, onProgress: () -> Unit) {
    val ctx = LocalContext.current
    val pal = MotusStyle.current
    val tablet = LocalConfiguration.current.screenWidthDp >= 840
    val sessions = MotusStore.sessions(ctx)
    val minutes = MotusStore.minutes(ctx)
    val last = MotusStore.lastDate(ctx)
    val gps = GpsProgressStore.last(ctx)
    Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())
        .padding(horizontal = if (tablet) 26.dp else 20.dp, vertical = 22.dp)
        .padding(bottom = if (tablet) 36.dp else 150.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        MotusTitleBar("Historial", "Cada entrenamiento cuenta.")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MotusStatCard("Sesiones", sessions.toString(), "Realizadas",
                Icons.Rounded.FitnessCenter, MotusVisual.Orange, Modifier.weight(1f))
            MotusStatCard("Tiempo", minutes.toString() + " min", "Acumulados",
                Icons.Rounded.Timer, MotusVisual.Route, Modifier.weight(1f))
        }
        Glass(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.EventAvailable, contentDescription = null,
                    tint = MotusVisual.Nutrition)
                Spacer(Modifier.width(10.dp))
                Text("Última sesión", color = pal.text,
                    fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            Text(last.ifBlank { "Sin entrenamientos registrados" },
                color = pal.text, fontSize = 17.sp)
            TextButton(onClick = onGym) {
                Text("Iniciar un entrenamiento →", color = pal.action)
            }
        }
        Glass(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Route, null, tint = MotusVisual.Route)
                Spacer(Modifier.width(10.dp))
                Text("Tu última ruta", color = pal.text,
                    fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            if (gps.points.isNotEmpty()) {
                Text(String.format(Locale.getDefault(), "%.2f km registrados",
                    gps.meters / 1000.0), color = pal.text, fontSize = 23.sp,
                    fontWeight = FontWeight.Bold)
                MotusRouteMap(gps.points)
            } else {
                Text("Todavía no tienes recorridos guardados. Empieza una caminata, " +
                    "carrera o recorrido en bicicleta y activa el GPS.",
                    color = pal.text.copy(alpha = .7f), fontSize = 13.sp)
            }
        }
        Text("Logros", color = pal.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        MotusAwards.all(ctx).forEach { award ->
            Surface(shape = RoundedCornerShape(21.dp),
                color = if (pal.lightStatusIcons) Color.White else pal.middle,
                border = BorderStroke(1.dp,
                    if (pal.lightStatusIcons) Color(0xFFE9EDF2)
                    else pal.glassEdge.copy(alpha = .25f))) {
                Row(Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                    Box(Modifier.size(44.dp).background(
                        if (award.unlocked) MotusVisual.SoftAmber.copy(alpha = .53f)
                        else pal.text.copy(alpha = .07f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center) {
                        Icon(if (award.unlocked) Icons.Rounded.EmojiEvents
                            else Icons.Rounded.Lock, null,
                            tint = if (award.unlocked) MotusVisual.Orange
                                else pal.text.copy(alpha = .38f))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(award.title, color = pal.text, fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold)
                        Text(award.condition, color = pal.text.copy(alpha = .68f),
                            fontSize = 12.sp)
                    }
                }
            }
        }
        TextButton(onClick = onProgress) {
            Text("Ver mi evolución →", color = pal.action)
        }
    }
}

@Composable
fun MotusProgressDashboard(
    profile: FitnessProfile, onGallery: () -> Unit, onHistory: () -> Unit
) {
    val ctx = LocalContext.current
    val pal = MotusStyle.current
    val tablet = LocalConfiguration.current.screenWidthDp >= 840
    Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())
        .padding(horizontal = if (tablet) 26.dp else 20.dp, vertical = 22.dp)
        .padding(bottom = if (tablet) 36.dp else 150.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        MotusTitleBar("Evolución", "Tus metas y resultados, a tu manera.")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MotusStatCard("Semana", MotusStore.sessionsThisWeek(ctx).toString(),
                "Sesiones registradas",
                Icons.Rounded.DateRange, MotusVisual.Orange, Modifier.weight(1f))
            MotusStatCard("Objetivo", profile.daysPerWeek.toString(),
                "Días por semana",
                Icons.Rounded.Flag, MotusVisual.Nutrition, Modifier.weight(1f))
        }
        Glass(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.TrackChanges, contentDescription = null,
                    tint = MotusVisual.Orange)
                Spacer(Modifier.width(9.dp))
                Text("Tu meta personal", color = pal.text,
                    fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            GoalProgressGraphic(profile, MotusStore.sessionsThisWeek(ctx))
            Text("Tus avances se calculan a partir de los registros disponibles.",
                color = pal.text.copy(alpha = .66f), fontSize = 12.sp)
        }
        Glass(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Collections, contentDescription = null,
                    tint = MotusVisual.Sleep)
                Spacer(Modifier.width(9.dp))
                Text("Galería de progreso", color = pal.text,
                    fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Text("Compara tus fotografías y revisa cambios con el tiempo.",
                color = pal.text.copy(alpha = .7f), fontSize = 13.sp)
            Button(onClick = onGallery, shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = pal.action)) {
                Text("Abrir galería", color = Color.White)
            }
        }
        val progressPhotos = remember { MotusProgressPhotos.all(ctx) }
        if (progressPhotos.size >= 2) {
            val first = progressPhotos.last()
            val newest = progressPhotos.first()
            Surface(
                color = if (pal.lightStatusIcons) Color.White else pal.middle,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, pal.text.copy(alpha = .1f))
            ) {
                Column(Modifier.padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Text("Antes y después", fontSize = 19.sp,
                        fontWeight = FontWeight.Bold, color = pal.text)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(first, newest).forEachIndexed { index, photo ->
                            Column(Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                val bitmap = remember(photo.file.path) {
                                    MotusProgressPhotos.thumbnail(photo.file, 540)
                                }
                                if (bitmap != null) Image(bitmap.asImageBitmap(),
                                    contentDescription = if (index == 0)
                                        "Primera fotografía" else "Más reciente",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(150.dp)
                                        .clip(RoundedCornerShape(15.dp)))
                                Text(if (index == 0) "Primera foto" else "Más reciente",
                                    color = pal.text, fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold)
                                Text(photo.date.toString(), fontSize = 11.sp,
                                    color = pal.text.copy(alpha = .63f))
                            }
                        }
                    }
                    val weightChange = if (first.weight != null && newest.weight != null)
                        "Peso: %+.1f kg".format(Locale.getDefault(), newest.weight - first.weight)
                    else null
                    val waistChange = if (first.waist != null && newest.waist != null)
                        "Cintura: %+.1f cm".format(Locale.getDefault(), newest.waist - first.waist)
                    else null
                    listOfNotNull(weightChange, waistChange).takeIf { it.isNotEmpty() }?.let {
                        Text(it.joinToString(" · "), color = MotusSicily.Deep,
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = onGallery) {
                        Text("Comparar otras fotografías →", color = pal.action)
                    }
                }
            }
        }
        MotusWearEvolution()
        TextButton(onClick = onHistory) {
            Text("Ver mis entrenamientos →", color = pal.action)
        }
    }
}

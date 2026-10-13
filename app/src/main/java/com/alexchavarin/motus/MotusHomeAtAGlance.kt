package com.alexchavarin.motus

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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

/** Compact, expandable two-column overview matching the editorial home reference. */
@Composable
fun MotusHomeAtAGlance(
    profile: FitnessProfile,
    sessions: Int,
    activity: DayActivity?,
    healthAvailable: Boolean,
    healthAuthorized: Boolean,
    sensorPermission: Boolean,
    onWeather: () -> Unit,
    onConnectHealth: () -> Unit,
    onSensorPermission: () -> Unit,
    onRefresh: () -> Unit,
    onGym: () -> Unit,
    onProgress: () -> Unit
) {
    val ctx = LocalContext.current
    val stats = remember(sessions) { MotusProfileStats.read(ctx) }
    val steps = activity?.steps?.let { NumberFormat.getIntegerInstance().format(it) } ?: "—"
    val distance = activity?.km?.let {
        String.format(Locale.getDefault(), "%.2f km", it)
    } ?: "Sin distancia"
    val energy = stats.estimatedCalories?.let {
        NumberFormat.getIntegerInstance().format(it)
    } ?: "—"
    val (progress, label) = MotusProfileStats.goalProgress(profile, stats)
    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top) {
            Box(Modifier.weight(1f)) {
                MotusWeatherWidget(sport = MotusSport.WALK,
                    modifier = Modifier.heightIn(min = 128.dp),
                    compact = true, onDetails = onWeather)
            }
            Box(Modifier.weight(1f)) {
                MotusHomeQuickTile("Actividad de hoy", steps, "pasos · $distance",
                    Icons.Rounded.DirectionsWalk, MotusVisual.Heart) {
                    Text(activity?.let { "Fuente: " + it.source } ?: "Sin pasos registrados.",
                        color = MotusStyle.current.text.copy(alpha = .74f), fontSize = 12.sp)
                    if (healthAvailable && !healthAuthorized)
                        TextButton(onClick = onConnectHealth) {
                            Text("Conectar Health Connect", fontSize = 11.sp)
                        }
                    if (activity == null && !sensorPermission)
                        TextButton(onClick = onSensorPermission) {
                            Text("Permitir pasos", fontSize = 11.sp)
                        }
                    TextButton(onClick = onRefresh) {
                        Text("Actualizar ↻", fontSize = 11.sp, color = MotusVisual.Heart)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top) {
            Box(Modifier.weight(1f)) {
                MotusHomeQuickTile("Entrenamientos",
                    stats.weekSessions.toString(), "esta semana",
                    Icons.Rounded.FitnessCenter, MotusVisual.Exercise) {
                    Text("${stats.sessions} sesiones completadas en total.",
                        color = MotusStyle.current.text.copy(alpha = .76f), fontSize = 12.sp)
                    TextButton(onClick = onGym) {
                        Text("Entrenar →", fontSize = 11.sp, color = MotusVisual.Exercise)
                    }
                }
            }
            Box(Modifier.weight(1f)) {
                MotusHomeQuickTile("Calorías", energy,
                    if (stats.estimatedCalories == null) "Sin estimaciones"
                    else "kcal estimadas",
                    Icons.Rounded.LocalFireDepartment, MotusVisual.Orange) {
                    Text("Las estimaciones se guardan al completar sesiones " +
                        "desde la versión 5.0.1.",
                        color = MotusStyle.current.text.copy(alpha=.73f),
                        fontSize = 12.sp)
                }
            }
        }
        MotusFoldCard("Tu enfoque de hoy", profile.goal,
            Icons.Rounded.TrackChanges, MotusVisual.Heart) {
            Text(label, color = MotusStyle.current.text, fontSize = 13.sp)
            LinearProgressIndicator(progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = MotusVisual.Heart,
                trackColor = MotusVisual.Heart.copy(alpha = .12f))
            Text("${(progress*100).toInt()}% de tu objetivo",
                color = MotusStyle.current.text.copy(alpha = .66f),
                fontSize = 12.sp)
            TextButton(onClick = onProgress) {
                Text("Ver evolución →", color = MotusVisual.Insight)
            }
        }
    }
}

@Composable
private fun MotusHomeQuickTile(
    title: String, value: String, subtitle: String,
    icon: ImageVector, tint: Color,
    details: @Composable ColumnScope.() -> Unit
) {
    val pal = MotusStyle.current
    val haptic = rememberMotusHaptic()
    var expanded by rememberSaveable { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth().heightIn(min = 128.dp),
        onClick = { expanded = !expanded; haptic(MotusHapticEvent.SELECT) },
        shape = RoundedCornerShape(24.dp),
        color = if (pal.lightStatusIcons) Color.White else pal.middle,
        border = BorderStroke(1.dp, pal.text.copy(alpha = .07f)),
        shadowElevation = if (pal.lightStatusIcons) 2.dp else 0.dp
    ) {
        Column(Modifier.fillMaxWidth().animateContentSize().padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.size(34.dp).background(tint.copy(alpha = .13f),
                    RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
                    Icon(icon, null, modifier = Modifier.size(18.dp), tint = tint)
                }
                Text(title, fontSize = 11.sp, color = pal.text.copy(alpha = .69f),
                    modifier = Modifier.weight(1f), maxLines = 2,
                    lineHeight = 13.sp, overflow = TextOverflow.Ellipsis)
                Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ChevronRight,
                    contentDescription = if (expanded) "Contraer $title" else "Expandir $title",
                    modifier = Modifier.size(16.dp),
                    tint = pal.text.copy(alpha = .46f))
            }
            Text(value, fontSize = 29.sp, fontWeight = FontWeight.Bold,
                color = pal.text, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 11.sp, maxLines = 2,
                lineHeight = 13.sp, color = pal.text.copy(alpha = .64f))
            AnimatedVisibility(expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut()) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    HorizontalDivider(color = pal.text.copy(alpha = .07f))
                    details()
                }
            }
        }
    }
}

package com.alexchavarin.motus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/** All cards are built from actual local profile/session data. No sample metrics. */
@Composable
fun MotusProfileOverview(
    profile: FitnessProfile,
    refreshKey: Int,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onProgress: () -> Unit,
    onWorkout: () -> Unit,
    onHealth: () -> Unit, onSteps: () -> Unit
) {
    val ctx = LocalContext.current
    val pal = MotusStyle.current
    val stats = androidx.compose.runtime.remember(refreshKey) { MotusProfileStats.read(ctx) }
    val achievements = androidx.compose.runtime.remember(stats) {
        MotusProfileStats.trophies(stats)
    }
    val (progress, progressLabel) = MotusProfileStats.goalProgress(profile, stats)
    val cardColor = if (pal.lightStatusIcons) Color.White else pal.middle
    Column(
        Modifier.fillMaxSize()
            .background(if (pal.lightStatusIcons) MotusVisual.SoftMist else pal.top)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 19.dp)
            .padding(top = 12.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Volver a Resumen",
                    tint = pal.text)
            }
            Column(Modifier.weight(1f)) {
                Text("MI PERFIL", fontSize = 23.sp, color = pal.text,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("TU HISTORIA · TUS METAS", color = pal.text.copy(alpha = .55f),
                    letterSpacing = 1.5.sp, fontSize = 10.sp)
            }
            TextButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp),
                    tint = MotusVisual.Orange)
                Spacer(Modifier.width(5.dp))
                Text("Editar", color = MotusVisual.Orange)
            }
        }
        MotusProfileShowcase(profile = profile, onEdit = onEdit)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(onClick = onHealth, modifier = Modifier.weight(1f),
                color = cardColor, shape = RoundedCornerShape(21.dp),
                border = BorderStroke(1.dp, pal.text.copy(alpha = .10f))) {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Favorite, null, tint = MotusVisual.Heart)
                    Spacer(Modifier.width(9.dp))
                    Text("Mi salud", color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
            Surface(onClick = onSteps, modifier = Modifier.weight(1f),
                color = cardColor, shape = RoundedCornerShape(21.dp),
                border = BorderStroke(1.dp, pal.text.copy(alpha = .10f))) {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DirectionsWalk, null, tint = MotusVisual.Route)
                    Spacer(Modifier.width(9.dp))
                    Text("Mis pasos", color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }

        ProfilePanel(cardColor) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val narrow = maxWidth < 490.dp
                if (narrow) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            ProfileFact("Edad", "${profile.age} años",
                                Icons.Rounded.Cake, MotusVisual.Orange,
                                Modifier.weight(1f))
                            ProfileFact("Peso", niceWeight(profile.weightKg) + " kg",
                                Icons.Rounded.MonitorWeight, MotusVisual.Heart,
                                Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            ProfileFact("Altura",
                                String.format(Locale.getDefault(), "%.2f m", profile.heightCm / 100f),
                                Icons.Rounded.Straighten, MotusVisual.Route,
                                Modifier.weight(1f))
                            ProfileFact("Meta", profile.goal,
                                Icons.Rounded.Flag, MotusVisual.Ready,
                                Modifier.weight(1f))
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ProfileFact("Edad", "${profile.age} años",
                            Icons.Rounded.Cake, MotusVisual.Orange, Modifier.weight(1f))
                        ProfileFact("Peso", niceWeight(profile.weightKg) + " kg",
                            Icons.Rounded.MonitorWeight, MotusVisual.Heart, Modifier.weight(1f))
                        ProfileFact("Altura",
                            String.format(Locale.getDefault(), "%.2f m", profile.heightCm/100f),
                            Icons.Rounded.Straighten, MotusVisual.Route, Modifier.weight(1f))
                        ProfileFact("Meta", profile.goal,
                            Icons.Rounded.Flag, MotusVisual.Ready, Modifier.weight(1.3f))
                    }
                }
            }
        }

        ProfilePanel(cardColor) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("Tu progreso", color = pal.text, fontSize = 18.sp,
                    fontWeight = FontWeight.Bold)
                TextButton(onClick = onProgress) {
                    Text("Ver detalles →", color = MotusVisual.Orange, fontSize = 12.sp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(progress = { progress },
                        modifier = Modifier.fillMaxSize(),
                        strokeWidth = 9.dp,
                        color = MotusVisual.Orange,
                        trackColor = pal.text.copy(alpha = .09f))
                    Text("${(progress * 100f).toInt()}%", color = pal.text,
                        fontWeight = FontWeight.Bold, fontSize = 27.sp)
                }
                Column(Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(progressLabel, color = pal.text,
                        fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(
                        if (progress >= 1f) "¡Objetivo alcanzado!"
                        else if (stats.sessions == 0) "Completa tu primera sesión para empezar."
                        else "Sigue avanzando a tu ritmo.",
                        color = pal.text.copy(alpha = .65f),
                        fontSize = 12.sp, lineHeight = 16.sp
                    )
                    LinearProgressIndicator(progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(9.dp),
                        color = MotusVisual.Orange,
                        trackColor = pal.text.copy(alpha = .09f),
                        strokeCap = androidx.compose.ui.graphics.StrokeCap.Round)
                }
            }
            Text("${stats.weekSessions} de ${profile.daysPerWeek} sesiones esta semana",
                color = pal.text.copy(alpha=.70f), fontSize = 12.sp)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            ProfileNumberCard(
                label = "Calorías totales",
                value = stats.estimatedCalories?.let { "%,d".format(Locale.getDefault(), it) }
                    ?: "Sin datos",
                unit = if (stats.estimatedCalories == null) "Se registrarán desde 5.0.1"
                    else "kcal estimadas",
                icon = Icons.Rounded.LocalFireDepartment,
                tint = MotusVisual.Orange,
                modifier = Modifier.weight(1f), cardColor = cardColor)
            ProfileNumberCard(
                label = "Días activos",
                value = stats.days.toString(), unit = "días de entrenamiento",
                icon = Icons.Rounded.DateRange, tint = MotusVisual.Route,
                modifier = Modifier.weight(1f), cardColor = cardColor)
            ProfileNumberCard(
                label = "Trofeos",
                value = achievements.size.toString(), unit = "logros obtenidos",
                icon = Icons.Rounded.EmojiEvents, tint = MotusVisual.Caution,
                modifier = Modifier.weight(1f), cardColor = cardColor)
        }

        ProfilePanel(cardColor) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.FitnessCenter, null,
                    tint = MotusVisual.Exercise, modifier = Modifier.size(23.dp))
                Spacer(Modifier.width(9.dp))
                Text("Ejercicios preferidos", color = pal.text, fontSize = 17.sp,
                    fontWeight = FontWeight.Bold)
            }
            if (stats.favorites.isEmpty()) {
                Text("Tus ejercicios más frecuentes aparecerán después de registrar entrenamientos.",
                    color = pal.text.copy(alpha = .70f), fontSize = 13.sp)
                TextButton(onClick = onWorkout) {
                    Text("Empezar a entrenar →", color = MotusVisual.Exercise)
                }
            } else {
                stats.favorites.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { exercise ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = MotusVisual.AuroraSky.copy(alpha = .45f),
                                shape = RoundedCornerShape(18.dp)) {
                                Text(exercise, modifier = Modifier.padding(
                                    horizontal = 11.dp, vertical = 12.dp),
                                    color = pal.text, fontSize = 12.sp,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        ProfilePanel(cardColor) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.EmojiEvents, null,
                    tint = MotusVisual.Caution, modifier = Modifier.size(23.dp))
                Spacer(Modifier.width(9.dp))
                Text("Trofeos y logros", color = pal.text,
                    fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
            if (achievements.isEmpty()) {
                Text("Completa una sesión para conseguir tu primer trofeo.",
                    color = pal.text.copy(alpha = .68f), fontSize = 13.sp)
            } else {
                achievements.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        row.forEach { item ->
                            Column(Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Box(Modifier.size(56.dp).background(
                                    when (item.kind) {
                                        "days" -> MotusVisual.AuroraPink
                                        "sessions" -> MotusVisual.AuroraSky
                                        "time" -> MotusVisual.AuroraMint
                                        else -> MotusVisual.SoftAmber
                                    }, RoundedCornerShape(19.dp)),
                                    contentAlignment = Alignment.Center) {
                                    Icon(when(item.kind) {
                                        "days" -> Icons.Rounded.EventAvailable
                                        "sessions" -> Icons.Rounded.FitnessCenter
                                        "time" -> Icons.Rounded.Timer
                                        else -> Icons.Rounded.EmojiEvents
                                    }, contentDescription = null, tint = MotusVisual.Orange)
                                }
                                Text(item.title, color = pal.text,
                                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                    maxLines = 2)
                                Text(item.detail, color = pal.text.copy(alpha = .6f),
                                    fontSize = 11.sp)
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        Text("Las calorías mostradas son estimaciones calculadas para sesiones " +
            "registradas desde esta versión. No sustituyen una medición clínica.",
            color = pal.text.copy(alpha = .56f), fontSize = 10.sp, lineHeight = 15.sp)
    }
}

private fun niceWeight(v: Float): String =
    if (v % 1f == 0f) v.toInt().toString()
    else String.format(Locale.getDefault(), "%.1f", v)

@Composable
private fun ProfilePanel(color: Color, content: @Composable ColumnScope.() -> Unit) {
    val pal = MotusStyle.current
    Surface(shape = RoundedCornerShape(24.dp), color = color,
        shadowElevation = if (pal.lightStatusIcons) 2.dp else 0.dp,
        border = BorderStroke(1.dp, pal.text.copy(alpha = .08f))) {
        Column(Modifier.fillMaxWidth().padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp), content = content)
    }
}

@Composable
private fun ProfileFact(label: String, value: String, icon: ImageVector,
    tint: Color, modifier: Modifier = Modifier) {
    val pal = MotusStyle.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(39.dp).background(tint.copy(alpha = .12f),
            RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null,
                modifier = Modifier.size(20.dp), tint = tint)
        }
        Text(label, color = pal.text.copy(alpha = .68f), fontSize = 12.sp)
        Text(value, color = pal.text, fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 3, overflow = TextOverflow.Ellipsis, lineHeight = 18.sp)
    }
}

@Composable
private fun ProfileNumberCard(label: String, value: String, unit: String,
    icon: ImageVector, tint: Color, modifier: Modifier, cardColor: Color) {
    val pal = MotusStyle.current
    Surface(modifier = modifier, shape = RoundedCornerShape(20.dp),
        color = cardColor,
        border = BorderStroke(1.dp, pal.text.copy(alpha = .07f))) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(23.dp))
            Text(label, color = pal.text.copy(alpha = .7f),
                fontSize = 11.sp, maxLines = 2, lineHeight = 13.sp)
            Text(value, color = pal.text, fontSize = 18.sp,
                maxLines = 1, fontWeight = FontWeight.Bold,
                overflow = TextOverflow.Ellipsis)
            Text(unit, color = pal.text.copy(alpha = .58f),
                fontSize = 10.sp, maxLines = 2, lineHeight = 12.sp)
        }
    }
}

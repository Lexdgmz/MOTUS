package com.alexchavarin.motus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val routineColors = listOf(
    MotusVisual.Ready, MotusVisual.Caution, MotusVisual.Orange,
    MotusVisual.Destructive, MotusVisual.Insight, MotusVisual.Exercise
)

private fun displayTime(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val h = safe / 3600
    val m = safe % 3600 / 60
    val s = safe % 60
    return if (h > 0) (h.toString() + " h " + (if (m > 0) "$m min" else ""))
        else if (m > 0 && s > 0) "$m min $s s"
        else if (m > 0) "$m min"
        else "$s s"
}

private fun workoutIcon(id: String, sport: MotusSport): ImageVector {
    return when {
        id.contains("bike") || id.startsWith("cycle") -> Icons.Rounded.DirectionsBike
        id.startsWith("walk") || id == "treadmill" -> Icons.Rounded.DirectionsWalk
        id.startsWith("run") -> Icons.Rounded.DirectionsRun
        id.startsWith("swim") -> Icons.Rounded.Pool
        id.contains("squat") || id.contains("leg_") || id == "lunge" ->
            Icons.Rounded.AccessibilityNew
        id.contains("chest") || id.contains("shoulder") || id.contains("curl") ||
            id.contains("triceps") || id.contains("pulldown") || id.contains("row") ->
            Icons.Rounded.FitnessCenter
        id.contains("plank") || id.contains("dead_bug") -> Icons.Rounded.SelfImprovement
        else -> MotusSportSymbol.forSport(sport)
    }
}

/** Third stage of training: functional workout data in colorful editorial panels. */
@Composable
fun MotusColorRoutinePresentation(
    list: List<WorkoutExercise>, sport: MotusSport, minutes: Int,
    ai: Boolean, generating: Boolean, error: String,
    onBack: () -> Unit, onStart: () -> Unit,
    onRegenerate: () -> Unit, onSettings: () -> Unit,
    onReplace: (Int, String) -> Unit
) {
    val pal = MotusStyle.current
    val haptic = rememberMotusHaptic()
    val tablet = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 840
    var replacementIndex by remember { mutableStateOf<Int?>(null) }
    Column(
        Modifier.fillMaxSize().systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (tablet) 30.dp else 20.dp, vertical = 17.dp)
            .padding(bottom = 138.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack,
                    contentDescription = "Volver a selección de tiempo", tint = pal.text)
            }
            Text("TU RUTINA", modifier = Modifier.weight(1f),
                color = MotusVisual.Exercise, fontSize = 11.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Surface(
                shape = RoundedCornerShape(15.dp),
                color = MotusVisual.Exercise.copy(alpha = .10f)
            ) {
                Text("03 / 03",
                    Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    color = MotusVisual.Exercise, fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("Así será tu sesión", color = pal.text,
            fontWeight = FontWeight.Bold, fontSize = if (tablet) 35.sp else 29.sp,
            lineHeight = 37.sp)
        Text(sport.label + " · " + minutes + " min · " +
            (if (ai) "Rutina con Gemini" else "Rutina preparada para ti"),
            color = pal.text.copy(alpha = .67f), fontSize = 13.sp)
        if (generating) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = MotusVisual.Exercise)
            Text("Preparando tu rutina personalizada…",
                color = pal.text.copy(alpha = .66f), fontSize = 12.sp)
        }
        if (error.isNotBlank()) {
            Text(error, color = pal.danger, fontSize = 12.sp)
        }
        if (list.isEmpty()) {
            Surface(color = if (pal.lightStatusIcons) Color.White else pal.middle,
                shape = RoundedCornerShape(25.dp)) {
                Text("Todavía no hay ejercicios. Vuelve a elegir una actividad y duración.",
                    Modifier.padding(22.dp), color = pal.text)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(list.size.toString() + " bloques",
                    color = pal.text.copy(alpha = .72f), fontSize = 12.sp)
                Text("·", color = pal.text.copy(alpha = .43f))
                Text(list.sumOf { it.sets }.toString() + " series",
                    color = pal.text.copy(alpha = .72f), fontSize = 12.sp)
            }
            list.forEachIndexed { index, exercise ->
                val accent = routineColors[index % routineColors.size]
                MotusRoutineColorCard(
                    exercise = exercise,
                    number = index + 1,
                    accent = accent,
                    sport = sport,
                    allowChange = sport == MotusSport.GYM,
                    onChange = { replacementIndex = index }
                )
            }
            if (sport.trackingOnly) {
                Text("Seguimiento continuo, sin series artificiales. " +
                    "MOTUS registra los datos disponibles durante el entrenamiento.",
                    color = pal.text.copy(alpha = .64f),
                    fontSize = 12.sp, lineHeight = 18.sp)
            }
            if (sport == MotusSport.GYM) {
                OutlinedButton(
                    enabled = !generating,
                    onClick = { haptic(MotusHapticEvent.SELECT); onRegenerate() },
                    modifier = Modifier.fillMaxWidth().height(49.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp),
                        tint = MotusVisual.Insight)
                    Spacer(Modifier.width(8.dp))
                    Text("Personalizar con Gemini", color = pal.text)
                }
                TextButton(onClick = onSettings,
                    modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Configurar Gemini y descansos",
                        color = MotusVisual.Insight, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    onClick = {
                        haptic(MotusHapticEvent.CONFIRM)
                        onStart()
                    },
                    enabled = !generating && list.isNotEmpty(),
                    modifier = Modifier.size(146.dp),
                    shape = CircleShape,
                    color = MotusVisual.Ready,
                    border = BorderStroke(1.5.dp,
                        Color.White.copy(alpha = .62f)),
                    shadowElevation = 8.dp
                ) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null,
                            tint = Color.White, modifier = Modifier.size(36.dp))
                        Text("Comenzar", color = Color.White,
                            fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text("La sesión comenzará cuando pulses Comenzar.",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center, fontSize = 11.sp,
                color = pal.text.copy(alpha = .52f))
        }
    }

    replacementIndex?.let { idx ->
        val exercise = list.getOrNull(idx)
        val alternatives = if (exercise == null) emptyList()
            else ExerciseAlternatives.forExercise(exercise.id)
        AlertDialog(
            onDismissRequest = { replacementIndex = null },
            title = { Text("Cambiar " + (exercise?.title ?: "ejercicio")) },
            text = {
                Column(Modifier.heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())) {
                    alternatives.forEach { replacement ->
                        TextButton(onClick = {
                            onReplace(idx, replacement)
                            replacementIndex = null
                        }) {
                            Text(ExerciseCatalog.items[replacement]?.first ?: replacement)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { replacementIndex = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun MotusRoutineColorCard(
    exercise: WorkoutExercise,
    number: Int,
    accent: Color,
    sport: MotusSport,
    allowChange: Boolean,
    onChange: () -> Unit
) {
    val pal = MotusStyle.current
    val whiteBase = if (pal.lightStatusIcons) Color.White
        else pal.middle
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        color = whiteBase,
        border = BorderStroke(1.dp, accent.copy(alpha = .31f)),
        shadowElevation = if (pal.lightStatusIcons) 3.dp else 0.dp
    ) {
        Box(
            Modifier.fillMaxWidth()
                .background(Brush.linearGradient(listOf(
                    accent.copy(alpha = if (pal.lightStatusIcons) .38f else .23f),
                    accent.copy(alpha = .18f),
                    whiteBase.copy(alpha = .95f)
                )))
                .padding(horizontal = 19.dp, vertical = 20.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("BLOQUE " + number.toString().padStart(2, '0'),
                        color = pal.text.copy(alpha = .60f), fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold, letterSpacing = 1.5.sp)
                    Text(exercise.title, color = pal.text, fontSize = 21.sp,
                        fontWeight = FontWeight.Bold, lineHeight = 25.sp,
                        maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Text(displayTime(exercise.workSec * exercise.sets),
                        color = pal.text, fontSize = 17.sp,
                        fontWeight = FontWeight.Medium)
                    Text(
                        if (exercise.sets <= 1) exercise.reps
                        else exercise.sets.toString() + " series · " +
                            displayTime(exercise.workSec) + " cada una",
                        color = pal.text.copy(alpha = .69f),
                        fontSize = 12.sp, maxLines = 2)
                    if (allowChange) {
                        TextButton(onClick = onChange,
                            contentPadding = PaddingValues(0.dp)) {
                            Text("Cambiar ejercicio ↗",
                                color = pal.text.copy(alpha = .80f),
                                fontSize = 12.sp)
                        }
                    }
                }
                MotusRoutineGlassIcon(
                    icon = workoutIcon(exercise.id, sport),
                    tint = accent
                )
            }
        }
    }
}

@Composable
private fun MotusRoutineGlassIcon(
    icon: ImageVector, tint: Color
) {
    Box(Modifier.size(85.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            for (r in listOf(.43f, .58f, .74f)) {
                drawCircle(tint.copy(alpha = .15f),
                    radius = size.minDimension * r,
                    style = Stroke(width = 1.2.dp.toPx()))
            }
        }
        Surface(
            modifier = Modifier.size(67.dp),
            shape = CircleShape,
            color = Color.White.copy(alpha = .24f),
            border = BorderStroke(2.dp, Brush.sweepGradient(listOf(
                Color.White.copy(alpha = .92f),
                tint.copy(alpha = .37f),
                Color.White.copy(alpha = .27f),
                Color.White.copy(alpha = .90f)
            ))),
            shadowElevation = 3.dp
        ) {
            Box(
                Modifier.background(Brush.linearGradient(listOf(
                    Color.White.copy(alpha = .33f),
                    tint.copy(alpha = .16f),
                    Color.White.copy(alpha = .31f)
                ))),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null,
                    tint = MotusVisual.Ink.copy(alpha = .80f),
                    modifier = Modifier.size(31.dp))
            }
        }
    }
}

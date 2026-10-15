package com.alexchavarin.motus

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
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


/** Solid panels, real series, independent expansion, no invented exercises. */
@Composable
fun MotusColorRoutinePresentation(
    list: List<WorkoutExercise>, sport: MotusSport, minutes: Int,
    ai: Boolean, generating: Boolean, error: String,
    onBack: () -> Unit, onStart: () -> Unit,
    onRegenerate: () -> Unit, onSettings: () -> Unit,
    onOwnRoutine: () -> Unit,
    onReplace: (Int, Int, String) -> Unit
) {
    val pal = MotusStyle.current
    val haptic = rememberMotusHaptic()
    val context = androidx.compose.ui.platform.LocalContext.current
    val tablet = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 840
    val expanded = remember { mutableStateMapOf<Int, Boolean>() }
    val expandedSeries = remember { mutableStateMapOf<String, Boolean>() }
    var replacement by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var starting by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().systemBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = if (tablet) 30.dp else 19.dp, vertical = 12.dp)
        .padding(bottom = 125.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)) {

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack,
                    contentDescription = "Volver a elegir tiempo", tint = pal.text)
            }
            Column(Modifier.weight(1f)) {
                Text("Tu rutina", color = pal.text,
                    fontSize = if (tablet) 33.sp else 27.sp, fontWeight = FontWeight.Bold)
                Text(list.size.toString() + " bloques · " + minutes + " min seleccionados",
                    color = pal.text.copy(alpha = .64f), fontSize = 11.sp)
            }
            if (sport == MotusSport.GYM) {
                Surface(
                    onClick = {
                        haptic(MotusHapticEvent.SELECT)
                        onRegenerate()
                    },
                    enabled = !generating,
                    shape = RoundedCornerShape(19.dp),
                    color = MotusVisual.Exercise.copy(alpha = .09f),
                    border = BorderStroke(1.dp, MotusVisual.Exercise.copy(alpha = .28f))
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null,
                            tint = MotusVisual.Exercise, modifier = Modifier.size(17.dp))
                        Text("Personalizar con iA", color = MotusVisual.Exercise,
                            fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 2)
                    }
                }
            }
        }
        Surface(shape = RoundedCornerShape(16.dp),
            color = MotusVisual.Exercise.copy(alpha = .10f)) {
            Text("03 / 04", color = MotusVisual.Exercise,
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Text("Revisa los ejercicios y las series antes de prepararte. " +
            "El cronómetro todavía no ha comenzado.",
            color = pal.text.copy(alpha = .67f),
            fontSize = 12.sp, lineHeight = 18.sp)
        if (generating) {
            LinearProgressIndicator(Modifier.fillMaxWidth(),
                color = MotusVisual.Exercise)
            Text("Preparando tu rutina personalizada…", color = pal.text,
                fontSize = 12.sp)
        }
        if (error.isNotBlank()) {
            Text(error, color = pal.danger, fontSize = 12.sp)
        }
        if (list.isEmpty()) {
            Text("No hay ejercicios disponibles. Regresa y elige otra duración.",
                color = pal.text.copy(alpha = .75f), fontSize = 13.sp)
        } else {
            list.forEachIndexed { index, exercise ->
                val expandedNow = expanded[index] == true
                val accent = routineColors[index % routineColors.size]
                val useDarkText = index % routineColors.size in listOf(0, 1, 2)
                val ink = if (useDarkText) MotusVisual.Ink else Color.White
                Surface(
                    modifier = Modifier.fillMaxWidth()
                        .animateContentSize(animationSpec = tween(280)),
                    shape = RoundedCornerShape(25.dp),
                    color = accent,
                    shadowElevation = if (pal.lightStatusIcons) 5.dp else 2.dp,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = .22f))
                ) {
                    Column(Modifier.fillMaxWidth().padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(Modifier.fillMaxWidth().clickable {
                            expanded[index] = !expandedNow
                            haptic(MotusHapticEvent.SELECT)
                        }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            Column(Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("BLOQUE " + (index + 1).toString().padStart(2, '0'),
                                    color = ink.copy(alpha = .77f),
                                    fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp)
                                Text(exercise.title, color = ink,
                                    fontSize = 19.sp, fontWeight = FontWeight.Bold,
                                    maxLines = 3, overflow = TextOverflow.Ellipsis,
                                    lineHeight = 23.sp)
                                Text(displayTime(exercise.workSec * exercise.sets) + " · " +
                                    exercise.sets.toString() + " " +
                                    if (exercise.sets == 1) "serie" else "series",
                                    color = ink.copy(alpha = .86f),
                                    fontSize = 13.sp)
                            }
                            RoutineRoundGlassIcon(
                                workoutIcon(exercise.id, sport), ink)
                            Icon(
                                if (expandedNow) Icons.Rounded.ExpandLess
                                else Icons.Rounded.ExpandMore,
                                contentDescription = if (expandedNow) "Cerrar bloque"
                                    else "Abrir bloque",
                                tint = ink, modifier = Modifier.size(26.dp))
                        }
                        AnimatedVisibility(
                            visible = expandedNow,
                            enter = fadeIn(tween(180)) +
                                expandVertically(tween(280)),
                            exit = fadeOut(tween(150)) +
                                shrinkVertically(tween(250))
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Series del bloque", color = ink,
                                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                (0 until exercise.sets).forEach { setIndex ->
                                    val rowKey = index.toString() + "-" + setIndex
                                    val opened = expandedSeries[rowKey] == true
                                    val realId = exercise.exerciseIdForSet(setIndex)
                                    val realTitle = ExerciseCatalog.items[realId]?.first
                                        ?: exercise.title
                                    Surface(
                                        modifier = Modifier.fillMaxWidth()
                                            .animateContentSize(animationSpec = tween(220)),
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White.copy(alpha = .95f)
                                    ) {
                                        Column(Modifier.fillMaxWidth()
                                            .padding(horizontal = 13.dp, vertical = 10.dp)) {
                                            Row(Modifier.fillMaxWidth().clickable {
                                                expandedSeries[rowKey] = !opened
                                                haptic(MotusHapticEvent.TICK)
                                            }, horizontalArrangement = Arrangement.spacedBy(7.dp),
                                                verticalAlignment = Alignment.CenterVertically) {
                                                Column(Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text("Serie " + (setIndex + 1),
                                                        color = MotusVisual.Graphite,
                                                        fontSize = 11.sp)
                                                    Text(realTitle, color = MotusVisual.Ink,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold)
                                                    Text("Duración " +
                                                        displayTime(exercise.workSec),
                                                        color = MotusVisual.Graphite,
                                                        fontSize = 12.sp)
                                                }
                                                Icon(
                                                    if (opened) Icons.Rounded.ExpandLess
                                                    else Icons.Rounded.ExpandMore,
                                                    contentDescription =
                                                        if (opened) "Cerrar serie" else "Ver serie",
                                                    tint = MotusVisual.Graphite,
                                                    modifier = Modifier.size(21.dp))
                                            }
                                            AnimatedVisibility(opened) {
                                                Column(Modifier.fillMaxWidth()
                                                    .padding(top = 10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        ExerciseCatalog.items[realId]?.second
                                                            ?: exercise.tip,
                                                        color = MotusVisual.Graphite,
                                                        fontSize = 12.sp, lineHeight = 16.sp)
                                                    Text("Repeticiones: " + exercise.reps,
                                                        color = MotusVisual.Graphite,
                                                        fontSize = 12.sp)
                                                    if (sport == MotusSport.GYM) {
                                                        TextButton(onClick = {
                                                            haptic(MotusHapticEvent.SELECT)
                                                            replacement = index to setIndex
                                                        }) {
                                                            Icon(Icons.Rounded.SwapHoriz,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(16.dp),
                                                                tint = MotusVisual.Exercise)
                                                            Spacer(Modifier.width(5.dp))
                                                            Text("Cambiar ejercicio",
                                                                color = MotusVisual.Exercise,
                                                                fontSize = 12.sp)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (sport == MotusSport.GYM) {
            TextButton(onClick = onOwnRoutine,
                modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Icon(Icons.Rounded.Bookmark, null,
                    tint = MotusVisual.Exercise)
                Spacer(Modifier.width(7.dp))
                Text("Mi propia rutina", color = MotusVisual.Exercise)
            }
            TextButton(onClick = onSettings,
                modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("Configurar iA y descansos", color = MotusVisual.Insight)
            }
        }
        Button(
            onClick = {
                if (!starting && !generating && list.isNotEmpty()) {
                    starting = true
                    haptic(MotusHapticEvent.CONFIRM)
                    MotusUISounds.confirm(context)
                    onStart()
                }
            },
            enabled = list.isNotEmpty() && !generating && !starting,
            modifier = Modifier.fillMaxWidth().heightIn(min = 65.dp),
            shape = RoundedCornerShape(21.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MotusVisual.Exercise,
                contentColor = Color.White)
        ) {
            Text("Continuar a preparación", fontSize = 17.sp,
                fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(11.dp))
            Icon(Icons.Rounded.ArrowForward, contentDescription = null)
        }
    }

    replacement?.let { request ->
        val blockIndex = request.first
        val setIndex = request.second
        val exercise = list.getOrNull(blockIndex)
        val alternatives = exercise?.let {
            ExerciseAlternatives.forExercise(it.exerciseIdForSet(setIndex))
        } ?: emptyList()
        AlertDialog(
            onDismissRequest = { replacement = null },
            title = { Text("Cambiar serie " + (setIndex + 1)) },
            text = {
                Column(Modifier.heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState())) {
                    if (alternatives.isEmpty()) {
                        Text("No hay alternativas disponibles.")
                    }
                    alternatives.forEach { id ->
                        TextButton(onClick = {
                            onReplace(blockIndex, setIndex, id)
                            haptic(MotusHapticEvent.SELECT)
                            replacement = null
                        }, modifier = Modifier.fillMaxWidth()) {
                            Text(ExerciseCatalog.items[id]?.first ?: id,
                                modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { replacement = null }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
private fun RoutineRoundGlassIcon(icon: ImageVector, tint: Color) {
    Surface(modifier = Modifier.size(54.dp),
        shape = CircleShape,
        color = Color.White.copy(alpha = .22f),
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = .72f))) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null,
                modifier = Modifier.size(27.dp), tint = tint)
        }
    }
}

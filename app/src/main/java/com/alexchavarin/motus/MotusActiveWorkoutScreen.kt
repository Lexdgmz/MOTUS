package com.alexchavarin.motus

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

private val WorkoutBlue = Color(0xFF0C68CF)
private val WorkoutWhite = Color.White
private val WorkoutGlass = Color.White.copy(alpha = .15f)
private val WorkoutEdge = Color.White.copy(alpha = .28f)

/** Immersive full-bleed session screen. All actions use the existing session engine. */
@Composable
fun MotusActiveWorkoutScreen(
    ex: WorkoutExercise?, workout: List<WorkoutExercise>,
    index: Int, total: Int, set: Int, segment: String,
    seconds: Int, segmentTotal: Int, running: Boolean,
    sport: MotusSport, started: Long, profile: FitnessProfile,
    nextExercise: String, onPause: () -> Unit, onSkip: () -> Unit,
    onSkipExercise: () -> Unit, onCancel: () -> Unit, onExit: () -> Unit
) {
    if (ex == null) return
    val context = LocalContext.current
    val haptic = rememberMotusHaptic()
    val isRest = segment == "rest"
    val mapSupported = MotusGpsService.supported(sport)
    val smallPhone = LocalConfiguration.current.screenWidthDp < 370
    val totalTime = segmentTotal.coerceAtLeast(1)
    val remaining = seconds.coerceIn(0, totalTime)
    val countdown by animateFloatAsState(
        remaining.toFloat() / totalTime,
        animationSpec = tween(550), label = "Arco temporal")
    val earlierWork = workout.take(index).sumOf { it.workSec * it.sets }
    val earlierSets = (set - 1).coerceAtLeast(0) * ex.workSec
    val thisSet = if (isRest) ex.workSec else
        (segmentTotal - seconds).coerceIn(0, segmentTotal)
    val estimatedEnergy = MotusCalories.estimate(
        sport, profile.weightKg,
        (earlierWork + earlierSets + thisSet).coerceAtLeast(0) / 60.0)
    var routeVisible by remember { mutableStateOf(false) }
    var gps by remember(started) { mutableStateOf(GpsProgressStore.read(context)) }
    var gpsAllowed by remember(started) {
        mutableStateOf(MotusGpsService.hasPermission(context))
    }
    var gpsMessage by remember(started) { mutableStateOf("") }
    val beginGps: () -> Unit = {
        GpsProgressStore.ensure(context, started)
        gpsMessage = if (MotusGpsService.start(context, started))
            "Iniciando GPS…" else "No se pudo iniciar el GPS"
        gps = GpsProgressStore.read(context)
    }
    val gpsPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { allowed ->
        gpsAllowed = allowed
        if (allowed) beginGps()
        else gpsMessage = "La rutina sigue sin ubicación."
    }
    LaunchedEffect(started, mapSupported) {
        while (mapSupported) {
            gps = GpsProgressStore.read(context)
            delay(1200L)
        }
    }
    Column(Modifier.fillMaxSize().background(WorkoutBlue)
        .systemBarsPadding().verticalScroll(rememberScrollState())
        .padding(horizontal = if (smallPhone) 14.dp else 19.dp, vertical = 12.dp)
        .padding(bottom = 38.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(onClick = { haptic(MotusHapticEvent.NAVIGATE); onExit() },
                modifier = Modifier.size(43.dp), shape = CircleShape,
                color = WorkoutGlass, border = BorderStroke(1.dp, WorkoutEdge)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.ArrowBack, "Volver sin detener entrenamiento",
                        tint = WorkoutWhite)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(if (isRest) "DESCANSO" else "ENTRENAMIENTO ACTIVO",
                    color = WorkoutWhite.copy(alpha=.78f), fontSize = 11.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                Text(sport.label, color = WorkoutWhite,
                    fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            Surface(color = WorkoutGlass, shape = RoundedCornerShape(90.dp),
                border = BorderStroke(1.dp, WorkoutEdge)) {
                Text(if (running) "● En curso" else "● En pausa",
                    Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    color = WorkoutWhite, fontSize = 11.sp)
            }
        }
        Column(Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(ex.title, color = WorkoutWhite, fontSize = 24.sp,
                fontWeight = FontWeight.Bold, lineHeight = 28.sp,
                textAlign = TextAlign.Center, maxLines = 2,
                overflow = TextOverflow.Ellipsis)
            Text(if (sport.trackingOnly) "Seguimiento continuo"
                else "Bloque " + (index+1) + " de " + total +
                    " · Serie " + set + " de " + ex.sets,
                color = WorkoutWhite.copy(alpha=.75f), fontSize = 13.sp)
        }

        Box(Modifier.fillMaxWidth().height(if (smallPhone) 233.dp else 265.dp),
            contentAlignment = Alignment.Center) {
            Box(Modifier.size(if (smallPhone) 215.dp else 244.dp),
                contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 12.dp.toPx()
                    drawArc(WorkoutWhite.copy(alpha = .20f), -90f, 360f, false,
                        style = Stroke(stroke, cap = StrokeCap.Round))
                    drawArc(MotusVisual.Time, -90f, 360f * countdown, false,
                        style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (isRest) "DESCANSO RESTANTE" else "TIEMPO RESTANTE",
                        fontSize = 11.sp, letterSpacing = 1.5.sp,
                        color = WorkoutWhite.copy(alpha = .78f))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(remaining.toString(), color = WorkoutWhite,
                            fontSize = if (remaining > 9999) 43.sp
                                else if (remaining > 999) 54.sp else 73.sp,
                            lineHeight = 81.sp, fontWeight = FontWeight.Light)
                        Text("/" + totalTime, color = WorkoutWhite.copy(alpha=.77f),
                            fontSize = if (totalTime > 999) 21.sp else 28.sp,
                            modifier = Modifier.padding(bottom = 13.dp),
                            fontWeight = FontWeight.Light)
                    }
                    Text("segundos", color = WorkoutWhite.copy(alpha=.82f),
                        fontSize = 12.sp)
                }
            }
        }

        LinearProgressIndicator(
            progress = { (1f-countdown).coerceIn(0f,1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp)
                .clip(RoundedCornerShape(90.dp)),
            color = MotusVisual.Time,
            trackColor = WorkoutWhite.copy(alpha = .23f))
        if (!sport.trackingOnly) {
            Text(if (isRest) "Recupérate · Próximo: " + nextExercise
                else "Serie " + set + " · " + ex.reps +
                    " repeticiones · Próximo: " + nextExercise,
                modifier = Modifier.fillMaxWidth(), maxLines = 3,
                color = WorkoutWhite.copy(alpha = .87f),
                fontSize = 12.sp, textAlign = TextAlign.Center,
                lineHeight = 17.sp)
        }
        Text("DATOS EN VIVO", color = WorkoutWhite.copy(alpha=.82f),
            fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        if (mapSupported) {
            Row(Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                WorkoutStat("CALORÍAS", "≈ " + estimatedEnergy,
                    "kcal estimadas", Icons.Rounded.LocalFireDepartment,
                    Modifier.weight(1f))
                WorkoutStat("DISTANCIA",
                    if (gps.points.isEmpty()) "—" else
                        String.format(Locale.getDefault(),"%.2f", gps.meters/1000),
                    if (gps.points.isEmpty()) "Sin datos GPS" else "km",
                    Icons.Rounded.Route, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                WorkoutStat("VELOCIDAD",
                    if (gps.points.isEmpty()) "—" else
                        String.format(Locale.getDefault(),"%.1f",
                            if (running && gps.tracking && !gps.paused)
                                gps.speedKph else 0.0),
                    if (gps.points.isEmpty()) "Sin datos GPS" else "km/h",
                    Icons.Rounded.Speed, Modifier.weight(1f))
                Surface(onClick = {
                    routeVisible = !routeVisible
                    haptic(MotusHapticEvent.SELECT)
                }, modifier = Modifier.weight(1f).heightIn(min=103.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = WorkoutGlass, border = BorderStroke(1.dp,WorkoutEdge)) {
                    Column(Modifier.padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Map, null, tint=WorkoutWhite)
                        Text("MAPA", color=WorkoutWhite.copy(alpha=.75f),
                            fontSize=11.sp)
                        Text(if (routeVisible) "Cerrar ruta ↑" else "Ver ruta →",
                            color=WorkoutWhite, fontSize=13.sp,
                            fontWeight=FontWeight.SemiBold)
                    }
                }
            }
            AnimatedVisibility(routeVisible) {
                Surface(shape = RoundedCornerShape(22.dp), color = Color.White) {
                    Column(Modifier.fillMaxWidth().padding(13.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("OpenStreetMap · tu recorrido",
                            color=MotusVisual.Ink, fontWeight=FontWeight.Bold,
                            fontSize=14.sp)
                        Text(when {
                            !gpsAllowed -> "Autoriza la ubicación para grabar el recorrido."
                            gps.tracking && gps.paused -> "GPS en pausa"
                            gps.tracking && gps.points.isEmpty() -> "Buscando señal GPS"
                            gps.tracking -> "Grabando ruta en el teléfono"
                            else -> "Seguimiento GPS detenido"
                        }, color=MotusVisual.Graphite, fontSize=12.sp)
                        if (gps.points.isNotEmpty()) MotusRouteMap(gps.points)
                        if (!gpsAllowed) TextButton(onClick = {
                            gpsPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }) { Text("Permitir GPS", color=MotusVisual.Exercise) }
                        else if (!gps.tracking) TextButton(onClick = beginGps) {
                            Text("Iniciar GPS", color=MotusVisual.Exercise)
                        }
                        else TextButton(onClick = {
                            MotusGpsService.stop(context)
                            gpsMessage = "GPS detenido"
                        }) { Text("Detener GPS", color=MotusVisual.Destructive) }
                        if (gpsMessage.isNotBlank()) Text(gpsMessage,
                            color=MotusVisual.Graphite, fontSize=11.sp)
                    }
                }
            }
        } else {
            WorkoutStat("CALORÍAS", "≈ " + estimatedEnergy,
                "kcal estimadas", Icons.Rounded.LocalFireDepartment)
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)) {
            WorkoutControl(if (running) "Pausar" else "Continuar",
                if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                Modifier.weight(1f), false) {
                haptic(MotusHapticEvent.CONFIRM); onPause()
            }
            WorkoutControl(if (sport.trackingOnly) "Finalizar"
                else if (isRest) "Siguiente" else "Completar serie",
                Icons.Rounded.CheckCircle, Modifier.weight(1f), true) {
                haptic(MotusHapticEvent.CONFIRM); onSkip()
            }
        }
        if (!isRest && !sport.trackingOnly) {
            Surface(onClick = {
                haptic(MotusHapticEvent.SELECT); onSkipExercise()
            }, modifier=Modifier.fillMaxWidth().heightIn(min=51.dp),
                color=WorkoutGlass, shape=RoundedCornerShape(19.dp),
                border=BorderStroke(1.dp,WorkoutEdge)) {
                Row(Modifier.padding(12.dp),
                    horizontalArrangement=Arrangement.Center,
                    verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Rounded.SkipNext, null, tint=WorkoutWhite)
                    Spacer(Modifier.width(9.dp))
                    Text("Saltar ejercicio",color=WorkoutWhite,
                        fontSize=14.sp,fontWeight=FontWeight.SemiBold)
                }
            }
        }
        Surface(onClick = {
            haptic(MotusHapticEvent.DESTRUCTIVE); onCancel()
        }, modifier=Modifier.fillMaxWidth().heightIn(min=50.dp),
            color=Color(0xFFB92C59).copy(alpha=.47f),
            shape=RoundedCornerShape(19.dp),
            border=BorderStroke(1.dp,WorkoutEdge)) {
            Row(Modifier.padding(12.dp),horizontalArrangement=Arrangement.Center,
                verticalAlignment=Alignment.CenterVertically) {
                Icon(Icons.Rounded.DeleteOutline, null, tint=WorkoutWhite)
                Spacer(Modifier.width(8.dp))
                Text("Eliminar entrenamiento",color=WorkoutWhite,fontSize=13.sp)
            }
        }
        MotusMusicPlayer(compact=true)
    }
}

@Composable
private fun WorkoutStat(label:String,value:String,note:String,
    icon:androidx.compose.ui.graphics.vector.ImageVector,modifier:Modifier=Modifier) {
    Surface(modifier=modifier.heightIn(min=103.dp),color=WorkoutGlass,
        shape=RoundedCornerShape(22.dp),
        border=BorderStroke(1.dp,WorkoutEdge)) {
        Column(Modifier.padding(13.dp),
            verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically,
                horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Icon(icon,null,tint=WorkoutWhite,modifier=Modifier.size(20.dp))
                Text(label,color=WorkoutWhite.copy(alpha=.78f),
                    fontSize=10.sp,maxLines=1)
            }
            Text(value,color=WorkoutWhite,fontSize=25.sp,
                fontWeight=FontWeight.Bold,maxLines=1,
                overflow=TextOverflow.Ellipsis)
            Text(note,color=WorkoutWhite.copy(alpha=.75f),
                fontSize=11.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun WorkoutControl(label:String,
    icon:androidx.compose.ui.graphics.vector.ImageVector,
    modifier:Modifier,primary:Boolean,onClick:()->Unit) {
    val ink=if(primary)Color(0xFF1254A4)else WorkoutWhite
    Surface(onClick=onClick,modifier=modifier.heightIn(min=66.dp),
        color=if(primary)Color.White.copy(alpha=.94f)else WorkoutGlass,
        shape=RoundedCornerShape(20.dp),
        border=BorderStroke(1.dp,WorkoutEdge)) {
        Row(Modifier.padding(horizontal=10.dp,vertical=9.dp),
            horizontalArrangement=Arrangement.Center,
            verticalAlignment=Alignment.CenterVertically) {
            Icon(icon,null,tint=ink,modifier=Modifier.size(21.dp))
            Spacer(Modifier.width(6.dp))
            Text(label,color=ink,fontSize=12.sp,maxLines=2,
                lineHeight=15.sp,textAlign=TextAlign.Center,
                fontWeight=FontWeight.SemiBold)
        }
    }
}

package com.alexchavarin.motus

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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

private val Pearl = Color.White
private val Frost = Color.White.copy(alpha = .15f)
private val FrostEdge = Color.White.copy(alpha = .27f)
private val RoseInk = Color(0xFF713454)
private val Shell = RoundedCornerShape(28.dp)

/** Cinematic procedural ambience. The pulse is slow, subtle and stops changing if paused. */
@Composable
private fun MotusRoseAtmosphere(rest: Boolean, running: Boolean) {
    val slow = rememberInfiniteTransition(label = "Luz ambiental MOTUS")
    val breath by slow.animateFloat(
        initialValue = -.06f, targetValue = .06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000), repeatMode = RepeatMode.Reverse),
        label = "Respiración cromática")
    val shift = if (running) breath else 0f
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(brush = Brush.verticalGradient(
            colors = if (rest) listOf(
                Color(0xFF473042), Color(0xFF9D3E64),
                Color(0xFFE7507B), Color(0xFF653D58))
            else listOf(
                Color(0xFF332D40), Color(0xFF9E436A),
                Color(0xFFDE4C7E), Color(0xFF493248))
        ))
        fun halo(x: Float, y: Float, r: Float, color: Color, opacity: Float) {
            val p = Offset(w * x, h * y)
            val radius = w * r
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = opacity),
                        color.copy(alpha = opacity * .46f),
                        Color.Transparent),
                    center = p, radius = radius),
                center = p, radius = radius
            )
        }
        // Volumetric bloom, warm edge reflections and diffuse smoky plumes.
        halo(.55f + shift, .38f, .82f, Color(0xFFFFB4A8), .48f)
        halo(.83f - shift, .26f, .57f, Color(0xFFFF1C71), .43f)
        halo(.15f, .47f + shift, .56f, Color(0xFFDB7E88), .31f)
        halo(.53f, .57f + shift, .49f, Color(0xFFFFD3BC), .32f)
        halo(.02f + shift, .14f, .43f, Color(0xFFC8A08C), .27f)
        halo(.94f, .74f, .75f, Color(0xFF8D397A), .51f)
        halo(.27f, .94f, .63f, Color(0xFF231F31), .49f)
        // A quiet vignette anchors bright white text at the edges.
        drawRect(brush = Brush.verticalGradient(listOf(
            Color(0xFF1F1B2C).copy(alpha = .32f),
            Color.Transparent, Color.Transparent,
            Color(0xFF242034).copy(alpha = .34f)
        )))
    }
}

/** Block D, polish pass: large remaining/total readout, fine U-arc and one glass console.
 * All actual workout transitions, GPS permissions and media remain wired to the engine.
 */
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
    val resting = segment == "rest"
    val hasGps = MotusGpsService.supported(sport)
    val narrow = LocalConfiguration.current.screenWidthDp < 370
    val totalTime = segmentTotal.coerceAtLeast(1)
    val remaining = seconds.coerceIn(0, totalTime)
    val completion by animateFloatAsState(
        targetValue = (1f - remaining.toFloat() / totalTime).coerceIn(0f, 1f),
        animationSpec = tween(650), label = "Arco de progreso suave")

    val past = workout.take(index).sumOf { it.sets * it.workSec }
    val previousSets = (set - 1).coerceAtLeast(0) * ex.workSec
    val segmentElapsed = if (resting) ex.workSec else
        (totalTime - seconds).coerceIn(0, totalTime)
    val estimatedCalories = MotusCalories.estimate(
        sport, profile.weightKg,
        (past + previousSets + segmentElapsed).coerceAtLeast(0) / 60.0)

    var routeOpen by remember { mutableStateOf(false) }
    var musicOpen by remember { mutableStateOf(false) }
    var gps by remember(started) { mutableStateOf(GpsProgressStore.read(context)) }
    var gpsAllowed by remember(started) {
        mutableStateOf(MotusGpsService.hasPermission(context))
    }
    var gpsMessage by remember(started) { mutableStateOf("") }
    val startGps: () -> Unit = {
        GpsProgressStore.ensure(context, started)
        gpsMessage = if (MotusGpsService.start(context, started))
            "Activando GPS…" else "No fue posible activar el GPS"
        gps = GpsProgressStore.read(context)
    }
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        gpsAllowed = granted
        if (granted) startGps()
        else gpsMessage = "Puedes continuar sin registrar ubicación."
    }
    LaunchedEffect(started, hasGps) {
        while (hasGps) {
            gps = GpsProgressStore.read(context)
            delay(1200L)
        }
    }

    Box(Modifier.fillMaxSize()) {
        MotusRoseAtmosphere(resting, running)

        Column(
            modifier = Modifier.fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (narrow) 16.dp else 22.dp, vertical = 13.dp)
                .padding(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Single understated top navigation with no duplicated exercise title.
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = {
                        haptic(MotusHapticEvent.NAVIGATE)
                        onExit()
                    },
                    modifier = Modifier.size(44.dp),
                    shape = CircleShape, color = Frost,
                    border = BorderStroke(1.dp, FrostEdge)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.ArrowBack,
                            contentDescription = "Volver sin detener el entrenamiento",
                            tint = Pearl, modifier = Modifier.size(23.dp))
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(if (resting) "RECUPERACIÓN" else "TU ENTRENAMIENTO",
                        color = Pearl.copy(alpha = .72f), fontSize = 10.sp,
                        fontWeight = FontWeight.Medium, letterSpacing = 1.6.sp)
                    Text(sport.label, color = Pearl, fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold)
                }
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = Frost, border = BorderStroke(1.dp, FrostEdge)
                ) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Box(Modifier.size(7.dp).background(
                            if (running) Color(0xFF9CF8D5)
                            else Color(0xFFFFE0AC), CircleShape))
                        Text(if (running) "En curso" else "En pausa",
                            color = Pearl, fontSize = 11.sp)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(ex.title, modifier = Modifier.fillMaxWidth(),
                color = Pearl, fontSize = if (narrow) 22.sp else 24.sp,
                lineHeight = 28.sp, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center, maxLines = 2,
                overflow = TextOverflow.Ellipsis)
            Text(
                if (sport.trackingOnly) "Actividad continua"
                else "Bloque " + (index + 1) + " de " + total +
                    "  ·  Serie " + set + " de " + ex.sets,
                color = Pearl.copy(alpha = .75f),
                fontSize = 12.sp, textAlign = TextAlign.Center
            )

            // The U-shaped white arc is intentionally open: like the reference,
            // it frames the hero digits without forming a dashboard ring.
            Box(Modifier.fillMaxWidth().height(if (narrow) 292.dp else 320.dp),
                contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val radius = minOf(w * .475f, h * .61f)
                    val center = Offset(w * .5f, h * .41f)
                    val arcTop = Offset(center.x - radius, center.y - radius)
                    val arcSize = Size(radius * 2f, radius * 2f)
                    val stroke = 4.dp.toPx()
                    val arcStart = 162f
                    val arcSweep = -144f
                    // Faint runway on the full arc, then brighter completed segment.
                    drawArc(
                        Pearl.copy(alpha = .23f), arcStart, arcSweep,
                        false, topLeft = arcTop, size = arcSize,
                        style = Stroke(stroke, cap = StrokeCap.Round))
                    drawArc(
                        Pearl.copy(alpha = .97f), arcStart,
                        arcSweep * completion,
                        false, topLeft = arcTop, size = arcSize,
                        style = Stroke(stroke + 1.dp.toPx(), cap = StrokeCap.Round))
                    // A precise lit endpoint lends a tangible sense of progress.
                    if (completion > .015f) {
                        val a = Math.toRadians(
                            (arcStart + arcSweep * completion).toDouble())
                        val tip = Offset(
                            center.x + radius * kotlin.math.cos(a).toFloat(),
                            center.y + radius * kotlin.math.sin(a).toFloat())
                        drawCircle(Pearl.copy(alpha = .93f),
                            radius = 3.4.dp.toPx(), center = tip)
                    }
                }
                Column(
                    modifier = Modifier.align(Alignment.Center)
                        .offset(y = (-30).dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Center) {
                        Text(remaining.toString(),
                            color = Pearl,
                            fontSize = when {
                                remaining >= 10000 -> 59.sp
                                remaining >= 1000 -> 69.sp
                                else -> 88.sp
                            }, fontWeight = FontWeight.ExtraLight,
                            lineHeight = 96.sp, letterSpacing = (-3).sp)
                        Text("/" + totalTime,
                            color = Pearl.copy(alpha = .70f),
                            fontSize = if (totalTime >= 1000) 23.sp else 30.sp,
                            fontWeight = FontWeight.Light,
                            modifier = Modifier.padding(bottom = 14.dp))
                    }
                    Text(
                        if (resting) "Descanso restante"
                        else if (sport.trackingOnly) "Segundos restantes"
                        else "Tiempo de la serie",
                        color = Pearl.copy(alpha = .82f),
                        fontSize = 15.sp, fontWeight = FontWeight.Light)
                }
            }

            if (!sport.trackingOnly) {
                Text(
                    if (resting) "Respira. Próximo: " + nextExercise
                    else "A tu ritmo  ·  " + ex.reps + " repeticiones",
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2, textAlign = TextAlign.Center,
                    color = Pearl.copy(alpha = .86f),
                    fontSize = 12.sp, lineHeight = 17.sp
                )
            }

            // One softly glassed console replaces the previous four large tiles.
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = Shell,
                color = Color(0xFFE9D8E4).copy(alpha = .18f),
                border = BorderStroke(1.dp, Pearl.copy(alpha = .34f)),
                shadowElevation = 8.dp
            ) {
                Column(Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(15.dp)) {
                    Row(Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("En esta sesión",
                            color = Pearl, fontSize = 14.sp,
                            fontWeight = FontWeight.Medium)
                        Text("DATOS EN VIVO", color = Pearl.copy(alpha = .64f),
                            fontSize = 9.sp, letterSpacing = 1.4.sp)
                    }
                    Row(Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MotusRoseMetric(
                            "ENERGÍA", "≈ " + estimatedCalories, "kcal estimadas",
                            Color(0xFFFFD27F), Modifier.weight(1f))
                        if (hasGps) {
                            MotusRoseMetric(
                                "DISTANCIA",
                                if (gps.points.isEmpty()) "—"
                                else String.format(Locale.getDefault(), "%.2f",
                                    gps.meters / 1000.0),
                                if (gps.points.isEmpty()) "Sin GPS" else "km",
                                Color(0xFF9CEBD4), Modifier.weight(1f))
                            MotusRoseMetric(
                                "VELOCIDAD",
                                if (gps.points.isEmpty()) "—"
                                else String.format(Locale.getDefault(), "%.1f",
                                    if (running && gps.tracking && !gps.paused)
                                        gps.speedKph else 0.0),
                                if (gps.points.isEmpty()) "Sin GPS" else "km/h",
                                Color(0xFFFFA7C5), Modifier.weight(1f))
                        } else {
                            MotusRoseMetric("BLOQUE", "" + (index + 1) + "/" + total,
                                "en rutina", Color(0xFF9CEBD4), Modifier.weight(1f))
                            MotusRoseMetric("SERIE", "" + set + "/" + ex.sets,
                                "actual", Color(0xFFFFA7C5), Modifier.weight(1f))
                        }
                    }
                    if (hasGps) {
                        HorizontalDivider(color = Pearl.copy(alpha = .18f))
                        Row(Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Place, null, tint = Pearl,
                                modifier = Modifier.size(19.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Recorrido GPS", color = Pearl,
                                    fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    if (!gps.tracking) "GPS opcional · sin seguimiento"
                                    else if (gps.paused) "Seguimiento en pausa"
                                    else if (gps.points.isEmpty()) "Buscando señal"
                                    else "Grabando ruta",
                                    color = Pearl.copy(alpha = .66f), fontSize = 11.sp)
                            }
                            TextButton(onClick = {
                                routeOpen = !routeOpen
                                haptic(MotusHapticEvent.SELECT)
                            }) {
                                Text(if (routeOpen) "Ocultar ↑" else "Ver mapa ↗",
                                    color = Pearl, fontSize = 12.sp)
                            }
                        }
                        AnimatedVisibility(routeOpen) {
                            Column(Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(shape = RoundedCornerShape(19.dp),
                                    color = Pearl) {
                                    Column(Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("OpenStreetMap · recorrido real",
                                            color = MotusVisual.Ink,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold)
                                        if (gps.points.isNotEmpty()) {
                                            MotusRouteMap(gps.points)
                                        } else {
                                            Text("El mapa aparecerá cuando el GPS obtenga tu posición.",
                                                color = MotusVisual.Graphite, fontSize = 11.sp)
                                        }
                                        if (!gpsAllowed) {
                                            TextButton(onClick = {
                                                permission.launch(
                                                    Manifest.permission.ACCESS_FINE_LOCATION)
                                            }) {
                                                Text("Autorizar GPS",
                                                    color = MotusVisual.Exercise)
                                            }
                                        } else if (!gps.tracking) {
                                            TextButton(onClick = startGps) {
                                                Text("Iniciar GPS",
                                                    color = MotusVisual.Exercise)
                                            }
                                        } else {
                                            TextButton(onClick = {
                                                MotusGpsService.stop(context)
                                                gpsMessage = "Seguimiento detenido"
                                            }) {
                                                Text("Detener GPS",
                                                    color = MotusVisual.Destructive)
                                            }
                                        }
                                        if (gpsMessage.isNotEmpty()) {
                                            Text(gpsMessage,
                                                color = MotusVisual.Graphite,
                                                fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(9.dp))
            Row(Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                MotusRoseAction(
                    title = if (running) "Pausar" else "Continuar",
                    icon = if (running) Icons.Rounded.Pause
                        else Icons.Rounded.PlayArrow,
                    primary = false, modifier = Modifier.weight(1f)
                ) {
                    haptic(MotusHapticEvent.CONFIRM)
                    onPause()
                }
                MotusRoseAction(
                    title = if (sport.trackingOnly) "Finalizar"
                        else if (resting) "Siguiente" else "Completar serie",
                    icon = Icons.Rounded.ArrowForward,
                    primary = true, modifier = Modifier.weight(1f)
                ) {
                    haptic(MotusHapticEvent.CONFIRM)
                    onSkip()
                }
            }

            if (!resting && !sport.trackingOnly) {
                TextButton(onClick = {
                    haptic(MotusHapticEvent.SELECT)
                    onSkipExercise()
                }) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = null,
                        tint = Pearl.copy(alpha = .82f),
                        modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Saltar este ejercicio",
                        color = Pearl.copy(alpha = .85f), fontSize = 13.sp)
                }
            }
            Row(Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = {
                    haptic(MotusHapticEvent.SELECT)
                    musicOpen = !musicOpen
                }) {
                    Icon(Icons.Rounded.MusicNote, null,
                        tint = Pearl.copy(alpha = .80f),
                        modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (musicOpen) "Ocultar música" else "Música",
                        color = Pearl.copy(alpha = .80f), fontSize = 12.sp)
                }
                TextButton(onClick = {
                    haptic(MotusHapticEvent.DESTRUCTIVE)
                    onCancel()
                }) {
                    Icon(Icons.Rounded.DeleteOutline, null,
                        tint = Pearl.copy(alpha = .79f),
                        modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Eliminar entrenamiento",
                        color = Pearl.copy(alpha = .81f), fontSize = 12.sp)
                }
            }
            AnimatedVisibility(musicOpen) {
                MotusMusicPlayer(compact = true)
            }
        }
    }
}

@Composable
private fun MotusRoseMetric(
    label: String, value: String, unit: String,
    tint: Color, modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = Pearl.copy(alpha = .76f),
            fontSize = 9.sp, letterSpacing = .7.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = Pearl, fontSize = 23.sp,
            fontWeight = FontWeight.Light, maxLines = 1,
            overflow = TextOverflow.Ellipsis)
        Text(unit, color = Pearl.copy(alpha = .75f),
            fontSize = 10.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(23.dp).height(3.dp)
                .background(tint, RoundedCornerShape(4.dp)))
            Box(Modifier.size(4.dp).background(tint.copy(alpha = .82f), CircleShape))
            Box(Modifier.size(4.dp).background(Pearl.copy(alpha = .30f), CircleShape))
        }
    }
}

@Composable
private fun MotusRoseAction(
    title: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
    primary: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit
) {
    val ink = if (primary) RoseInk else Pearl
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 63.dp),
        color = if (primary) Pearl.copy(alpha = .95f) else Frost,
        border = BorderStroke(1.dp, Pearl.copy(alpha = .43f)),
        shape = RoundedCornerShape(23.dp)
    ) {
        Row(Modifier.padding(horizontal = 9.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = ink, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(6.dp))
            Text(title, color = ink, textAlign = TextAlign.Center,
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 2, lineHeight = 15.sp)
        }
    }
}

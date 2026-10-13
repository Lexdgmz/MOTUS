package com.alexchavarin.motus

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private val RoseWhite = Color.White
private val RosePlum = Color(0xFF382B43)
private val RoseGlass = Color.White.copy(alpha = .12f)
private val RoseEdge = Color.White.copy(alpha = .26f)

/** Animated soft-focus aurora inspired by the supplied pastel light studies.
 * The pink/coral glow remains isolated inside MotusHeroTime. */
/** Android drawable explicitly chosen for the *current series*.
 * Use an exercise illustration where available; otherwise use a sport-specific
 * background instead of showing an unrelated gym movement. */
private fun motusWorkoutArtwork(exerciseId: String, sport: MotusSport): Int = when {
    exerciseId in setOf("squat", "goblet_squat", "leg_press", "lunge",
        "hip_bridge", "leg_curl") -> R.drawable.glass_squat
    exerciseId in setOf("lat_pulldown", "cable_row", "dumbbell_row") ->
        R.drawable.glass_lat_pulldown
    exerciseId in setOf("chest_press", "incline_pushup", "shoulder_press") ->
        R.drawable.glass_chest_press
    exerciseId in setOf("biceps_curl", "hammer_curl", "triceps_pushdown",
        "overhead_triceps", "lateral_raise") -> R.drawable.glass_biceps_curl
    exerciseId == "bike" || exerciseId.startsWith("cycle_") ->
        R.drawable.glass_bike
    exerciseId == "treadmill" || exerciseId == "elliptical" ||
        exerciseId.startsWith("walk_") || exerciseId.startsWith("run_") ->
        R.drawable.glass_treadmill
    exerciseId.startsWith("swim_") -> R.drawable.motus_swim_scene
    else -> when (sport) {
        MotusSport.GYM, MotusSport.FREE, MotusSport.AEROBICS, MotusSport.DANCE ->
            R.drawable.motus_bg_gym
        MotusSport.WALK, MotusSport.RUN, MotusSport.HIKE ->
            R.drawable.motus_bg_walk
        MotusSport.CYCLE -> R.drawable.motus_bg_cycle
        MotusSport.SWIM -> R.drawable.motus_swim_scene
        MotusSport.BOX -> R.drawable.motus_bg_box
        MotusSport.TENNIS, MotusSport.GOLF -> R.drawable.motus_bg_tennis
    }
}

@Composable
private fun MotusSportPhotoBackground(sport: MotusSport, exerciseId: String) {
    val transition = rememberInfiniteTransition(label = "Aurora MOTUS")
    val drift by transition.animateFloat(
        initialValue = -.11f, targetValue = .11f,
        animationSpec = infiniteRepeatable(tween(11000), RepeatMode.Reverse),
        label = "Movimiento lento")
    val breathe by transition.animateFloat(
        initialValue = .86f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(7800), RepeatMode.Reverse),
        label = "Respiración de luz")
    val tint = when (sport) {
        MotusSport.WALK, MotusSport.RUN -> 0
        else -> 1
    }
    val artwork = motusWorkoutArtwork(exerciseId, sport)
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // Neutral pearl-blue stage. All color comes from slow, diffuse light.
        drawRect(Brush.verticalGradient(listOf(
            Color(0xFF293044), Color(0xFF59617E),
            Color(0xFF6D6688), Color(0xFF282A42))))
        fun bloom(x: Float, y: Float, radius: Float, color: Color, alpha: Float) {
            val center = Offset(w*x, h*y)
            val r = w*radius*breathe
            drawCircle(brush = Brush.radialGradient(
                0f to color.copy(alpha=alpha),
                .30f to color.copy(alpha=alpha*.76f),
                .62f to color.copy(alpha=alpha*.27f),
                1f to Color.Transparent,
                center=center, radius=r),
                radius=r, center=center)
        }
        // Reference studies: ice-blue, lilac, coral and a touch of warm apricot.
        bloom(.16f+drift,.18f,.98f,Color(0xFF7DE6FF),.55f)
        bloom(.86f-drift,.33f,.92f,Color(0xFF9184FF),.64f)
        bloom(.21f-drift*.55f,.70f,.96f,Color(0xFFC0A4FF),.47f)
        bloom(.88f+drift*.4f,.75f,.82f,
            if(tint==0) Color(0xFFFFB6A4) else Color(0xFFFFC5B3),.39f)
        bloom(.53f+drift*.25f,.56f,.78f,Color(0xFFABC8FF),.24f)
        // Filmic vignetting preserves legibility and the immersive night mood.
        drawRect(Brush.verticalGradient(listOf(
            Color(0xFF171A2A).copy(alpha=.57f),
            Color(0xFF22243A).copy(alpha=.10f),
            Color.Transparent,
            Color(0xFF171629).copy(alpha=.64f))))
    }

        // Images are explicitly bound to the active exercise, not merely the sport.
        // Crossfade on series changes without resetting the workout timer.
        androidx.compose.animation.Crossfade(
            targetState = artwork,
            animationSpec = tween(durationMillis = 850),
            label = "Ilustración del ejercicio"
        ) { drawable ->
            Image(
                painter = painterResource(drawable),
                contentDescription = null,
                modifier = Modifier.fillMaxSize().alpha(
                    if (drawable == R.drawable.motus_swim_scene) .74f else .59f
                ),
                contentScale = ContentScale.Fit
            )
        }
        // The few sports awaiting dedicated illustrations have a recognizable
        // pictogram over their local color artwork, never a mismatched exercise.
        if (artwork in setOf(
                R.drawable.motus_bg_gym, R.drawable.motus_bg_box,
                R.drawable.motus_bg_tennis, R.drawable.motus_bg_walk,
                R.drawable.motus_bg_cycle
            )
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = MotusSportSymbol.forSport(sport),
                    contentDescription = null,
                    tint = RoseWhite.copy(alpha = .25f),
                    modifier = Modifier.size(260.dp)
                )
            }
        }
        // Foreground readability on both phone and tablet. The coral halo
        // is independent and remains inside MotusHeroTime.
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
            Color(0xFF0C1020).copy(alpha = .33f),
            Color(0xFF12192A).copy(alpha = .16f),
            Color(0xFF0A0E20).copy(alpha = .62f)
        ))))
    }
}

/** A luminous U and one oversized editorial readout. */
@Composable
private fun MotusHeroTime(remaining: Int, duration: Int, resting: Boolean,
    modifier: Modifier = Modifier) {
    val progress by animateFloatAsState(
        targetValue = (1f - remaining.toFloat() / duration.coerceAtLeast(1))
            .coerceIn(0f, 1f),
        animationSpec = tween(680), label = "Arco fino")
    Box(modifier, contentAlignment = Alignment.Center) {
        // Glow sampled from the final supplied peach/coral reference: it only
        // lives behind the clock, never across the whole photographic background.
        Image(
            painter = painterResource(R.drawable.motus_halo_clock),
            contentDescription = null,
            modifier = Modifier.align(Alignment.Center)
                .size(285.dp)
                .alpha(.92f),
            contentScale = ContentScale.FillBounds
        )
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width * .5f
            val cy = size.height * .397f
            val r = minOf(size.width * .425f, size.height * .50f)
            val top = Offset(cx-r, cy-r)
            val arcSize = Size(r*2f, r*2f)
            val glowCenter = Offset(cx, size.height * .43f)
            drawCircle(Brush.radialGradient(listOf(
                Color(0xFFFFD6C7).copy(alpha = .17f),
                Color(0xFFFF9BAC).copy(alpha = .07f), Color.Transparent),
                center = glowCenter, radius = size.width * .43f),
                center = glowCenter, radius = size.width * .43f)
            drawArc(RoseWhite.copy(alpha=.24f),180f,-180f,false,
                topLeft=top,size=arcSize,
                style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
            drawArc(RoseWhite.copy(alpha=.15f),180f,-180f*progress,false,
                topLeft=top,size=arcSize,
                style=Stroke(11.dp.toPx(),cap=StrokeCap.Round))
            drawArc(RoseWhite.copy(alpha=.98f),180f,-180f*progress,false,
                topLeft=top,size=arcSize,
                style=Stroke(3.2.dp.toPx(),cap=StrokeCap.Round))
            val a = Math.toRadians((180f-180f*progress).toDouble())
            val dot = Offset(cx+r*cos(a).toFloat(),cy+r*sin(a).toFloat())
            drawCircle(RoseWhite.copy(alpha=.17f),radius=7.dp.toPx(),center=dot)
            drawCircle(RoseWhite,radius=2.8.dp.toPx(),center=dot)
        }
        Column(Modifier.align(Alignment.TopCenter).padding(top=33.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center) {
                Text(remaining.toString(),color=RoseWhite,
                    fontSize=when {
                        remaining >= 10000 -> 50.sp
                        remaining >= 1000 -> 63.sp
                        else -> 86.sp
                    },fontWeight=FontWeight.ExtraLight,
                    lineHeight=94.sp,letterSpacing=(-3).sp)
                Text("/"+duration,modifier=Modifier.padding(bottom=13.dp),
                    color=RoseWhite.copy(alpha=.68f),
                    fontSize=if(duration>=1000)23.sp else 29.sp,
                    fontWeight=FontWeight.ExtraLight)
            }
            Text(if(resting)"Descanso restante" else "Tiempo restante",
                color=RoseWhite.copy(alpha=.87f),fontSize=13.sp,
                fontWeight=FontWeight.Light)
        }
    }
}

/** Reorganized live-workout screen: metrics compact, sticky actions, details on demand. */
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
    val landscapeTablet = LocalConfiguration.current.screenWidthDp >= 840
    val duration = segmentTotal.coerceAtLeast(1)
    val remaining = seconds.coerceIn(0, duration)
    val past = workout.take(index).sumOf { it.sets * it.workSec }
    val previously = (set - 1).coerceAtLeast(0) * ex.workSec
    val currentWork = if (resting) ex.workSec
        else (duration - seconds).coerceIn(0, duration)
    val calories = MotusCalories.estimate(sport, profile.weightKg,
        (past + previously + currentWork).coerceAtLeast(0) / 60.0)

    var routeOpen by remember { mutableStateOf(false) }
    var musicOpen by remember { mutableStateOf(false) }
    var detailsOpen by remember { mutableStateOf(false) }
    var gps by remember(started) { mutableStateOf(GpsProgressStore.read(context)) }
    var gpsAllowed by remember(started) {
        mutableStateOf(MotusGpsService.hasPermission(context))
    }
    var gpsMessage by remember(started) { mutableStateOf("") }
    val startGps: () -> Unit = {
        GpsProgressStore.ensure(context, started)
        gpsMessage = if (MotusGpsService.start(context, started))
            "Activando GPS…" else "No se pudo iniciar el GPS"
        gps = GpsProgressStore.read(context)
    }
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        gpsAllowed = granted
        if (granted) startGps()
        else gpsMessage = "Puedes continuar sin ubicación."
    }
    LaunchedEffect(started, hasGps) {
        while (hasGps) {
            gps = GpsProgressStore.read(context)
            delay(1200L)
        }
    }

    Box(Modifier.fillMaxSize()) {
        MotusSportPhotoBackground(sport, ex.exerciseIdForSet((set - 1).coerceAtLeast(0)))

        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(horizontal = if (landscapeTablet) 40.dp
                        else if (narrow) 15.dp else 19.dp)
                    .padding(top = 8.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = {
                            haptic(MotusHapticEvent.NAVIGATE)
                            onExit()
                        },
                        modifier = Modifier.size(39.dp),
                        shape = CircleShape, color = RoseGlass,
                        border = BorderStroke(1.dp, RoseEdge)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.ArrowBack,
                                contentDescription = "Regresar sin finalizar",
                                tint = RoseWhite, modifier = Modifier.size(20.dp))
                        }
                    }
                    Column(Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("MOTUS / EN MOVIMIENTO",
                            color=RoseWhite.copy(alpha=.63f),
                            fontSize=9.sp,letterSpacing=1.5.sp)
                        Text(sport.label,color=RoseWhite,
                            fontSize=16.sp,fontWeight=FontWeight.Medium)
                    }
                    Surface(shape=RoundedCornerShape(90.dp),
                        color=RoseWhite.copy(alpha=.10f),
                        border=BorderStroke(1.dp,RoseEdge)) {
                        Row(Modifier.padding(horizontal=12.dp,vertical=8.dp),
                            verticalAlignment=Alignment.CenterVertically,
                            horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(6.dp).background(
                                if(running)Color(0xFFAEF5D1)
                                else Color(0xFFFFDDB4),CircleShape))
                            Text(if(running)"En curso" else "En pausa",
                                color=RoseWhite,fontSize=10.sp)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(ex.titleForSet((set - 1).coerceAtLeast(0)), color = RoseWhite,
                    fontSize = if (narrow) 20.sp else 23.sp,
                    lineHeight = 27.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center, maxLines = 2,
                    overflow = TextOverflow.Ellipsis)
                Text(
                    if (sport.trackingOnly) "Actividad continua"
                    else "Bloque " + (index + 1) + " de " + total +
                        "  ·  Serie " + set + " de " + ex.sets,
                    color = RoseWhite.copy(alpha = .70f),
                    fontSize = 11.sp, textAlign = TextAlign.Center)

                // Hero stays one compact composition, not two disconnected regions.
                MotusHeroTime(
                    remaining, duration, resting,
                    modifier = Modifier.fillMaxWidth()
                        .height(if (narrow) 235.dp else 264.dp)
                )
                if (!sport.trackingOnly) {
                    Text(if (resting) "Siguiente: " + nextExercise
                        else "A tu ritmo · " + ex.reps,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center, maxLines = 1,
                        color = RoseWhite.copy(alpha = .77f),
                        fontSize = 11.sp, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(9.dp))

                // Single compact sheet. No inner opaque rectangle or giant GPS tile.
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(25.dp))
                        .background(Brush.verticalGradient(listOf(
                            RoseWhite.copy(alpha=.17f),
                            Color(0xFFBCC1C8).copy(alpha=.09f),
                            Color(0xFF27252F).copy(alpha=.19f)
                        )))
                        .border(1.dp,RoseWhite.copy(alpha=.38f),
                            RoundedCornerShape(25.dp))
                ) {
                    Column(Modifier.fillMaxWidth().padding(
                        horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("Tu sesión", fontSize = 12.sp,
                                color = RoseWhite,
                                fontWeight = FontWeight.Medium)
                            Text("DATOS EN VIVO", fontSize = 9.sp,
                                color = RoseWhite.copy(alpha = .65f),
                                letterSpacing = 1.4.sp)
                        }
                        Row(Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            MotusCompactMetric("CALORÍAS", "≈ " + calories,
                                "kcal", Color(0xFFFFD787), Modifier.weight(1f))
                            if (hasGps) {
                                MotusCompactMetric("DISTANCIA",
                                    if (gps.points.isEmpty()) "—"
                                    else String.format(Locale.getDefault(), "%.2f",
                                        gps.meters / 1000.0),
                                    if (gps.points.isEmpty()) "sin GPS" else "km",
                                    Color(0xFF92EDCB), Modifier.weight(1f))
                                MotusCompactMetric("VELOCIDAD",
                                    if (gps.points.isEmpty()) "—"
                                    else String.format(Locale.getDefault(), "%.1f",
                                        if (running && gps.tracking && !gps.paused)
                                            gps.speedKph else 0.0),
                                    if (gps.points.isEmpty()) "sin GPS" else "km/h",
                                    Color(0xFFFFABB9), Modifier.weight(1f))
                            } else {
                                MotusCompactMetric("BLOQUE", "" + (index + 1) + "/" + total,
                                    "actual", Color(0xFF92EDCB), Modifier.weight(1f))
                                MotusCompactMetric("SERIE", "" + set + "/" + ex.sets,
                                    "actual", Color(0xFFFFABB9), Modifier.weight(1f))
                            }
                        }
                        if (hasGps) {
                            HorizontalDivider(color = RoseWhite.copy(alpha = .21f))
                            Row(Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Place, null,
                                    tint = RoseWhite.copy(alpha = .77f),
                                    modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (gps.tracking) "Ruta activa" else "GPS opcional",
                                    modifier = Modifier.weight(1f),
                                    fontSize = 12.sp,
                                    color = RoseWhite.copy(alpha = .86f))
                                TextButton(onClick = {
                                    routeOpen = !routeOpen
                                    haptic(MotusHapticEvent.SELECT)
                                }, contentPadding = PaddingValues(horizontal = 5.dp,
                                    vertical = 0.dp)) {
                                    Text(if (routeOpen) "Cerrar ↑" else "Ver mapa ↗",
                                        color = RoseWhite, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(routeOpen && hasGps) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        color = RoseWhite, shape = RoundedCornerShape(23.dp)
                    ) {
                        Column(Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text("Tu recorrido · OpenStreetMap",
                                color = MotusVisual.Ink,
                                fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            if (gps.points.isNotEmpty()) {
                                MotusRouteMap(gps.points)
                            } else {
                                Text("El mapa se mostrará cuando exista una posición GPS.",
                                    color = MotusVisual.Graphite, fontSize = 12.sp)
                            }
                            if (!gpsAllowed) {
                                TextButton(onClick = {
                                    permission.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                                }) { Text("Autorizar ubicación") }
                            } else if (!gps.tracking) {
                                TextButton(onClick = startGps) { Text("Iniciar GPS") }
                            } else {
                                TextButton(onClick = {
                                    MotusGpsService.stop(context)
                                    gpsMessage = "Seguimiento detenido"
                                }) { Text("Detener GPS") }
                            }
                            if (gpsMessage.isNotBlank()) {
                                Text(gpsMessage,
                                    color = MotusVisual.Graphite, fontSize = 12.sp)
                            }
                        }
                    }
                }
                AnimatedVisibility(detailsOpen) {
                    Column(Modifier.fillMaxWidth().padding(top = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(if (resting) "Recupera el aliento. Siguiente: " + nextExercise
                            else "Próximo: " + nextExercise,
                            color = RoseWhite.copy(alpha = .85f),
                            fontSize = 12.sp, lineHeight = 18.sp)
                        if (!resting && !sport.trackingOnly) {
                            Text("Repeticiones: " + ex.reps,
                                color = RoseWhite.copy(alpha = .85f), fontSize = 12.sp)
                        }
                    }
                }
                AnimatedVisibility(musicOpen) {
                    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        MotusMusicPlayer(compact = true)
                    }
                }
            }

            // Pinned actions: no more buttons cut off below a scrolling dashboard.
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF1D1C25).copy(alpha = .61f),
                border = BorderStroke(1.dp, RoseWhite.copy(alpha = .23f)),
                shape = RoundedCornerShape(topStart = 27.dp, topEnd = 27.dp)
            ) {
                Column(Modifier.fillMaxWidth()
                    .padding(horizontal = if (narrow) 15.dp else 19.dp, vertical = 9.dp)
                    .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MotusPremiumAction(
                            label = if (running) "Pausar" else "Continuar",
                            icon = if (running) Icons.Rounded.Pause
                                else Icons.Rounded.PlayArrow,
                            primary = false, modifier = Modifier.weight(1f)
                        ) {
                            haptic(MotusHapticEvent.CONFIRM)
                            onPause()
                        }
                        MotusPremiumAction(
                            label = if (sport.trackingOnly) "Finalizar"
                                else if (resting) "Siguiente" else "Completar serie",
                            icon = Icons.Rounded.ArrowForward,
                            primary = true, modifier = Modifier.weight(1.38f)
                        ) {
                            haptic(MotusHapticEvent.CONFIRM)
                            onSkip()
                        }
                    }
                    Row(Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically) {
                        if (!resting && !sport.trackingOnly) {
                            MotusQuietAction("Saltar", Icons.Rounded.SkipNext) {
                                haptic(MotusHapticEvent.SELECT)
                                onSkipExercise()
                            }
                        } else {
                            MotusQuietAction("Detalles", Icons.Rounded.Info) {
                                detailsOpen = !detailsOpen
                                haptic(MotusHapticEvent.TICK)
                            }
                        }
                        MotusQuietAction("Música", Icons.Rounded.MusicNote) {
                            musicOpen = !musicOpen
                            haptic(MotusHapticEvent.TICK)
                        }
                        MotusQuietAction("Eliminar", Icons.Rounded.DeleteOutline) {
                            haptic(MotusHapticEvent.DESTRUCTIVE)
                            onCancel()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MotusCompactMetric(
    label: String, value: String, unit: String,
    accent: Color, modifier: Modifier = Modifier
) {
    Column(modifier,
        verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = RoseWhite.copy(alpha = .77f),
            fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = RoseWhite, fontSize = 23.sp,
            fontWeight = FontWeight.Light,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(unit, color = RoseWhite.copy(alpha = .78f),
            fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(24.dp).height(3.dp)
                .background(accent, RoundedCornerShape(3.dp)))
            Box(Modifier.size(4.dp).background(accent, CircleShape))
            Box(Modifier.size(4.dp).background(RoseWhite.copy(alpha = .32f),
                CircleShape))
        }
    }
}

@Composable
private fun MotusPremiumAction(
    label: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
    primary: Boolean, modifier: Modifier, onClick: () -> Unit
) {
    val color = if (primary) RosePlum else RoseWhite
    Surface(onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp),
        shape = RoundedCornerShape(24.dp),
        color = if (primary) RoseWhite.copy(alpha = .95f)
            else RoseWhite.copy(alpha = .14f),
        border = BorderStroke(1.dp, RoseWhite.copy(alpha = .40f))
    ) {
        Row(Modifier.padding(horizontal = 9.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = null,
                tint = color, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, color = color,
                fontSize = 12.sp, maxLines = 2,
                lineHeight = 14.sp, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun MotusQuietAction(
    label: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    TextButton(onClick = onClick,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp)) {
        Icon(icon, contentDescription = null,
            tint = RoseWhite.copy(alpha = .83f),
            modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = RoseWhite.copy(alpha = .83f),
            fontSize = 11.sp)
    }
}

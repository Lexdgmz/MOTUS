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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import kotlin.math.cos
import kotlin.math.sin

private val RoseWhite = Color.White
private val RosePlum = Color(0xFF723654)
private val RoseGlass = Color.White.copy(alpha = .19f)
private val RoseEdge = Color.White.copy(alpha = .35f)

/**
 * Block D 5.0.7: layered ambient color and organic translucent ribbon.
 * No downloads, background photo permissions, external texture or fake sensor data.
 * All effects are local Compose Canvas drawings and a subtle breathing animation.
 */
@Composable
private fun MotusCinematicBackdrop(rest: Boolean, running: Boolean) {
    val transition = rememberInfiniteTransition(label = "Ambiente líquido")
    val pulse by transition.animateFloat(
        initialValue = -.035f, targetValue = .035f,
        animationSpec = infiniteRepeatable(tween(7500), RepeatMode.Reverse),
        label = "Luz de fondo")
    val p = if (running) pulse else 0f
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(brush = Brush.verticalGradient(
            if (rest) listOf(
                Color(0xFF362837), Color(0xFF91465E),
                Color(0xFFE86987), Color(0xFFAC5275),
                Color(0xFF38273C)
            ) else listOf(
                Color(0xFF2E2635), Color(0xFF84405B),
                Color(0xFFE9517D), Color(0xFFBF5F80),
                Color(0xFF322439)
            )
        ))
        fun haze(x: Float, y: Float, r: Float, c: Color, alpha: Float) {
            val center = Offset(w * x, h * y)
            val radius = w * r
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(c.copy(alpha = alpha),
                        c.copy(alpha = alpha * .70f),
                        c.copy(alpha = alpha * .20f),
                        Color.Transparent),
                    center = center, radius = radius
                ), center = center, radius = radius)
        }
        // This intentionally resembles scattered studio light rather than a flat gradient.
        haze(.55f + p, .37f, .95f, Color(0xFFFFC0AC), .53f)
        haze(.80f - p, .30f, .65f, Color(0xFFF7095D), .48f)
        haze(.04f, .45f, .66f, Color(0xFFE1B49D), .39f)
        haze(.53f, .58f + p, .59f, Color(0xFFFFD4B9), .46f)
        haze(.15f, .14f, .52f, Color(0xFFEB9CB9), .18f)
        haze(.91f, .81f, .74f, Color(0xFF8E427F), .49f)
        haze(.09f, .92f, .64f, Color(0xFF2C213C), .67f)
        // Curled, satin-like light, slightly offset from the face of the timepiece.
        val plume = Path().apply {
            moveTo(-w * .17f, h * .25f)
            cubicTo(w * .09f, h * .05f, w * .22f, h * .26f,
                w * .41f, h * .14f)
            cubicTo(w * .72f, h * -.02f, w * .92f, h * .21f,
                w * 1.17f, h * .10f)
            lineTo(w * 1.12f, h * .19f)
            cubicTo(w * .82f, h * .31f, w * .64f, h * .13f,
                w * .43f, h * .24f)
            cubicTo(w * .11f, h * .38f, w * .07f, h * .17f,
                -w * .17f, h * .35f)
            close()
        }
        drawPath(plume, brush = Brush.verticalGradient(listOf(
            Color.White.copy(alpha = .03f),
            Color(0xFFFFCBB6).copy(alpha = .15f),
            Color(0xFF9A354B).copy(alpha = .13f),
            Color.Transparent
        )))
        val wisp = Path().apply {
            moveTo(-w * .09f, h * .25f)
            cubicTo(w * .20f, h * .14f, w * .28f, h * .27f,
                w * .49f, h * .13f)
            cubicTo(w * .66f, h * .02f, w * .79f, h * .10f,
                w * 1.07f, h * .15f)
        }
        drawPath(wisp, brush = Brush.horizontalGradient(listOf(
            Color.Transparent, Color(0xFFFFF4DB).copy(alpha = .16f),
            Color.Transparent
        )), style = Stroke(width = 3.dp.toPx(),
            cap = StrokeCap.Round))
        drawRect(Brush.verticalGradient(listOf(
            Color(0xFF201F30).copy(alpha = .45f),
            Color.Transparent, Color.Transparent,
            Color(0xFF231C2F).copy(alpha = .45f)
        )))
        // Very low-amplitude deterministic grain to break digital flatness.
        for (i in 0 until 210) {
            val xx = ((i * 97) % 211) / 211f * w
            val yy = ((i * 173) % 223) / 223f * h
            drawCircle(Color.White.copy(alpha = if (i % 3 == 0) .025f else .012f),
                radius = if (i % 4 == 0) 1.1f else .6f,
                center = Offset(xx, yy))
        }
    }
}

/** Thin illuminated U-arc and oversized, editorial remaining/total seconds. */
@Composable
private fun MotusHeroTime(
    remaining: Int, duration: Int, resting: Boolean,
    modifier: Modifier = Modifier
) {
    val completion by animateFloatAsState(
        targetValue = (1f - remaining.toFloat() / duration.coerceAtLeast(1))
            .coerceIn(0f, 1f),
        animationSpec = tween(660),
        label = "Evolución de tiempo"
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width * .5f
            val cy = size.height * .40f
            val r = minOf(size.width * .425f, size.height * .49f)
            val position = Offset(cx - r, cy - r)
            val dimensions = Size(r * 2f, r * 2f)
            // From left to right via bottom: an actual U, not an upper semicircle.
            drawArc(RoseWhite.copy(alpha = .72f),
                startAngle = 180f, sweepAngle = -180f, useCenter = false,
                topLeft = position, size = dimensions,
                style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round))
            drawArc(RoseWhite.copy(alpha = .97f),
                startAngle = 180f, sweepAngle = -180f * completion,
                useCenter = false, topLeft = position, size = dimensions,
                style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            val a = Math.toRadians((180f - 180f * completion).toDouble())
            val dot = Offset(cx + r * cos(a).toFloat(),
                cy + r * sin(a).toFloat())
            drawCircle(RoseWhite.copy(alpha = .96f),
                radius = 3.dp.toPx(), center = dot)
        }
        Column(Modifier.align(Alignment.TopCenter)
            .padding(top = 35.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Row(verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center) {
                Text(remaining.toString(), color = RoseWhite,
                    fontSize = when {
                        remaining >= 10000 -> 50.sp
                        remaining >= 1000 -> 61.sp
                        else -> 87.sp
                    }, fontWeight = FontWeight.ExtraLight,
                    lineHeight = 93.sp, letterSpacing = (-3).sp)
                Text("/" + duration,
                    modifier = Modifier.padding(bottom = 12.dp),
                    color = RoseWhite.copy(alpha = .72f),
                    fontSize = if (duration > 999) 23.sp else 29.sp,
                    fontWeight = FontWeight.Light)
            }
            Text(if (resting) "Descanso restante" else "Tiempo restante",
                color = RoseWhite.copy(alpha = .84f),
                fontSize = 13.sp, fontWeight = FontWeight.Light)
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
        MotusCinematicBackdrop(resting, running)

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
                    Text(sport.label.uppercase(Locale.getDefault()),
                        modifier = Modifier.weight(1f), color = RoseWhite.copy(alpha = .84f),
                        fontSize = 11.sp, letterSpacing = 2.sp,
                        fontWeight = FontWeight.SemiBold)
                    Surface(
                        shape = RoundedCornerShape(90.dp),
                        color = RoseGlass,
                        border = BorderStroke(1.dp, RoseEdge)
                    ) {
                        Text(if (running) "● Activo" else "Ⅱ En pausa",
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            color = RoseWhite, fontSize = 11.sp)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(ex.title, color = RoseWhite,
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
                        .height(if (narrow) 243.dp else 274.dp)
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
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = Color(0xFFE8BACB).copy(alpha = .23f),
                    border = BorderStroke(1.dp, RoseWhite.copy(alpha = .34f)),
                    shadowElevation = 4.dp
                ) {
                    Column(Modifier.fillMaxWidth().padding(
                        horizontal = 18.dp, vertical = 15.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("Tu sesión", fontSize = 13.sp,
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
                color = Color(0xFF3A293B).copy(alpha = .76f),
                border = BorderStroke(1.dp, RoseWhite.copy(alpha = .16f)),
                shape = RoundedCornerShape(topStart = 27.dp, topEnd = 27.dp)
            ) {
                Column(Modifier.fillMaxWidth()
                    .padding(horizontal = if (narrow) 15.dp else 19.dp, vertical = 12.dp)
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
        Text(value, color = RoseWhite, fontSize = 25.sp,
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

package com.alexchavarin.motus

import android.Manifest
import android.os.Build
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.BiasAlignment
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

/** A fixed, full-bleed photographic backdrop for the selected MOTUS activity.
 * It never changes when the next block or set starts. */
internal fun motusActivityPhotoName(sport: MotusSport): String = when (sport) {
    MotusSport.GYM -> "motus_bg_gym"
    MotusSport.WALK -> "motus_bg_walk"
    MotusSport.RUN -> "motus_bg_run"
    MotusSport.CYCLE -> "motus_bg_cycle"
    MotusSport.SWIM -> "motus_bg_swim"
    MotusSport.FREE -> "motus_bg_free"
    MotusSport.BOX -> "motus_bg_box"
    MotusSport.HIKE -> "motus_bg_hike"
    MotusSport.TENNIS -> "motus_bg_tennis"
    MotusSport.GOLF -> "motus_bg_golf"
    MotusSport.AEROBICS -> "motus_bg_aerobics"
    MotusSport.DANCE -> "motus_bg_dance"
}

@Composable
private fun MotusSportPhotoBackground(sport: MotusSport) {
    val context = LocalContext.current
    // Dynamic resolution allows the photo ZIP to be installed in GitHub Actions
    // before Android compilation. If it has not been uploaded, the project can
    // still build with its older gradient backdrop as a safe placeholder.
    val photoResource = remember(sport, context) {
        val name = motusActivityPhotoName(sport)
        @Suppress("DEPRECATION")
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (id != 0) id else R.drawable.motus_bg_gym
    }
    Box(Modifier.fillMaxSize()) {
        // Full screen behind status/navigation bars, cards and clock, not just
        // the timer's center. Crop keeps portrait photography edge-to-edge.
        Image(
            painter = painterResource(photoResource),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = when (sport) {
                MotusSport.SWIM -> BiasAlignment(-.13f, 0f)
                MotusSport.BOX -> BiasAlignment(.10f, 0f)
                MotusSport.FREE -> BiasAlignment(0f, -.07f)
                else -> Alignment.Center
            }
        )
        // White studio photography needs its own readable foreground treatment.
        val brightPhoto = sport == MotusSport.FREE
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0xFF101525).copy(alpha = if (brightPhoto) .58f else .38f),
                    .27f to Color(0xFF101525).copy(alpha = if (brightPhoto) .40f else .12f),
                    .58f to Color(0xFF101525).copy(alpha = if (brightPhoto) .36f else .20f),
                    1f to Color(0xFF0C1020).copy(alpha = if (brightPhoto) .57f else .68f)
                )
            )
        )
    }
}

/** Format the real countdown without changing its stored seconds. */
private fun motusClock(seconds: Int): String {
    val value = seconds.coerceAtLeast(0)
    val hours = value / 3600
    val minutes = (value % 3600) / 60
    val secs = value % 60
    return if (hours > 0) {
        hours.toString() + ":" + minutes.toString().padStart(2, '0') +
            ":" + secs.toString().padStart(2, '0')
    } else {
        minutes.toString() + ":" +
            secs.toString().padStart(2, '0')
    }
}

/** Frameless coral illumination with a delicate semicircular progress arc. */
@Composable
private fun MotusHeroTime(remaining: Int, duration: Int, resting: Boolean,
    modifier: Modifier = Modifier) {
    val progress by animateFloatAsState(
        targetValue = (1f - remaining.toFloat() / duration.coerceAtLeast(1))
            .coerceIn(0f, 1f),
        animationSpec = tween(680), label = "Progreso del contador")
    val remainingLabel = motusClock(remaining)
    val durationLabel = motusClock(duration)
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width * .5f
            val cy = size.height * .42f
            val center = Offset(cx, cy)
            val r = minOf(size.width * .405f, size.height * .50f)
            // Every color stop fades within a circle. There is no bitmap edge.
            val outerRadius = r * 1.20f
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0xFFFF9FA7).copy(alpha = .39f),
                    .34f to Color(0xFFFFB9A8).copy(alpha = .25f),
                    .70f to Color(0xFFFFA5AD).copy(alpha = .08f),
                    1f to Color.Transparent,
                    center = center,
                    radius = outerRadius
                ),
                radius = outerRadius,
                center = center
            )
            val innerRadius = r * .70f
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0xFFFF929F).copy(alpha = .24f),
                    .67f to Color(0xFFFFCDC0).copy(alpha = .07f),
                    1f to Color.Transparent,
                    center = center,
                    radius = innerRadius
                ),
                radius = innerRadius,
                center = center
            )
            val top = Offset(cx-r, cy-r)
            val arcSize = Size(r*2f, r*2f)
            drawArc(RoseWhite.copy(alpha=.30f),180f,-180f,false,
                topLeft=top,size=arcSize,
                style=Stroke(1.7.dp.toPx(),cap=StrokeCap.Round))
            drawArc(RoseWhite.copy(alpha=.11f),180f,-180f*progress,false,
                topLeft=top,size=arcSize,
                style=Stroke(9.dp.toPx(),cap=StrokeCap.Round))
            drawArc(RoseWhite.copy(alpha=.97f),180f,-180f*progress,false,
                topLeft=top,size=arcSize,
                style=Stroke(2.8.dp.toPx(),cap=StrokeCap.Round))
            val angle = Math.toRadians((180f-180f*progress).toDouble())
            val dot = Offset(cx+r*cos(angle).toFloat(),cy+r*sin(angle).toFloat())
            drawCircle(RoseWhite.copy(alpha=.18f),radius=7.dp.toPx(),center=dot)
            drawCircle(RoseWhite,radius=2.8.dp.toPx(),center=dot)
        }
        Column(
            Modifier.align(Alignment.TopCenter).padding(top=46.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                AnimatedContent(
                    targetState = remainingLabel,
                    transitionSpec = {
                        (fadeIn(tween(230)) + scaleIn(
                            initialScale = .96f, animationSpec = tween(260)))
                            .togetherWith(
                                fadeOut(tween(260)) + scaleOut(
                                    targetScale = 1.035f,
                                    animationSpec = tween(260)))
                    },
                    label = "Disolución líquida de los segundos"
                ) { value ->
                    Text(
                        value, color = RoseWhite,
                        fontSize = when {
                            value.length >= 8 -> 49.sp
                            value.length >= 6 -> 57.sp
                            else -> 72.sp
                        },
                        fontWeight = FontWeight.ExtraLight,
                        lineHeight = 78.sp, letterSpacing = (-2.2).sp,
                        maxLines = 1
                    )
                }
                Text(
                    " / " + durationLabel,
                    modifier=Modifier.padding(bottom=13.dp),
                    color=RoseWhite.copy(alpha=.76f),
                    fontSize=if(durationLabel.length>=8)18.sp else 21.sp,
                    fontWeight=FontWeight.Light, maxLines=1
                )
            }
            Text(if(resting)"Descanso restante" else "Tiempo restante",
                color=RoseWhite.copy(alpha=.94f),fontSize=13.sp,
                fontWeight=FontWeight.Medium)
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
    val awaitingContinue = resting && !running && seconds == 0
    val restMessage = when {
        awaitingContinue -> MotusRestMotivation.onFinished(index, set)
        !resting -> ""
        segmentTotal >= 90 && seconds <= segmentTotal / 2 ->
            MotusRestMotivation.during(index, set)
        else -> MotusRestMotivation.onStart(index, set, index + 1, workout.size)
    }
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
    val originalTitle = ex.titleForSet((set - 1).coerceAtLeast(0))
    val displayTitle = when {
        sport == MotusSport.FREE -> "Movimiento libre"
        sport.trackingOnly -> "Sesión de " + sport.label.lowercase(Locale.getDefault())
        originalTitle.contains(" · ") ->
            originalTitle.substringAfter(" · ").replaceFirstChar { it.uppercase() }
        else -> originalTitle
    }
    val blockDescription = if (sport.trackingOnly) "Actividad continua"
        else "Bloque " + (index + 1) + " de " + total +
            "  ·  Serie " + set + " de " + ex.sets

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

    val workoutBackdrop = rememberLayerBackdrop()
    val smartGlassAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val workoutGlassPalette = MotusStyle.current
    Box(Modifier.fillMaxSize()) {
        // Record the real full-resolution workout photograph before drawing
        // any controls. SmartGlass samples this layer without capturing itself.
        Box(Modifier.fillMaxSize()
            .then(if (smartGlassAvailable) Modifier.layerBackdrop(workoutBackdrop)
                else Modifier)) {
            MotusSportPhotoBackground(sport)
        }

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
                        modifier = Modifier.size(39.dp)
                            .workoutSmartGlass(workoutBackdrop, workoutGlassPalette,
                                CircleShape, smartGlassAvailable),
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
                            Text(when {
                                awaitingContinue -> "Esperando tu señal"
                                running -> "En curso"
                                else -> "En pausa"
                            }, color=RoseWhite,fontSize=10.sp)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(displayTitle, color = RoseWhite,
                    fontSize = if (narrow) 20.sp else 23.sp,
                    lineHeight = 27.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center, maxLines = 2,
                    overflow = TextOverflow.Ellipsis)
                Text(blockDescription,
                    color = RoseWhite.copy(alpha = .86f),
                    fontSize = 11.sp, textAlign = TextAlign.Center)

                // Hero stays one compact composition, not two disconnected regions.
                if (awaitingContinue) {
                    Text("DESCANSO TERMINADO", color = Color(0xFFACF6D0),
                        fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth())
                }
                MotusHeroTime(
                    remaining, duration, resting,
                    modifier = Modifier.fillMaxWidth()
                        .height(if (narrow) 235.dp else 264.dp)
                )
                if (resting && (awaitingContinue ||
                        MotusStore.restMotivationEnabled(context))) {
                    Text(restMessage, color = RoseWhite.copy(alpha = .94f),
                        fontSize = 13.sp, lineHeight = 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp))
                    if (awaitingContinue) Text(
                        "La siguiente serie comenzará únicamente al tocar Seguir.",
                        color = RoseWhite.copy(alpha = .78f),
                        textAlign = TextAlign.Center, fontSize = 11.sp,
                        modifier = Modifier.fillMaxWidth())
                }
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
                        .workoutSmartGlass(workoutBackdrop, workoutGlassPalette,
                            RoundedCornerShape(25.dp), smartGlassAvailable)
                        .clip(RoundedCornerShape(25.dp))
                        .background(Color(0xFF172338).copy(alpha = .18f))
                        .border(1.dp,RoseWhite.copy(alpha=.35f),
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

            // One floating SmartGlass dock, not an opaque footer.
            // The screen already uses systemBarsPadding(), so applying
            // navigationBarsPadding() a second time created the empty strip
            // beneath the buttons on phones with gesture navigation.
            Box(
                Modifier.fillMaxWidth()
                    .padding(horizontal = if (narrow) 12.dp else 18.dp)
                    .padding(top = 4.dp, bottom = 10.dp)
            ) {
                val dockShape = RoundedCornerShape(29.dp)
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .workoutSmartGlass(
                            workoutBackdrop, workoutGlassPalette,
                            dockShape, smartGlassAvailable
                        )
                        .clip(dockShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF17352F).copy(alpha = .23f),
                                    Color(0xFF0C2025).copy(alpha = .37f)
                                )
                            )
                        )
                        .border(
                            BorderStroke(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(
                                        RoseWhite.copy(alpha = .65f),
                                        RoseWhite.copy(alpha = .22f),
                                        RoseWhite.copy(alpha = .49f)
                                    )
                                )
                            ),
                            dockShape
                        )
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        if (awaitingContinue) {
                            Surface(
                                modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                                shape = RoundedCornerShape(21.dp),
                                color = RoseWhite.copy(alpha = .10f),
                                border = BorderStroke(
                                    1.dp, RoseWhite.copy(alpha = .22f)
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "En espera",
                                        color = RoseWhite.copy(alpha = .9f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        } else {
                            MotusPremiumAction(
                                label = if (running) "Pausar" else "Continuar",
                                icon = if (running) Icons.Rounded.Pause
                                    else Icons.Rounded.PlayArrow,
                                primary = false,
                                modifier = Modifier.weight(1f)
                            ) {
                                haptic(MotusHapticEvent.CONFIRM)
                                onPause()
                            }
                        }
                        MotusPremiumAction(
                            label = if (sport.trackingOnly) "Finalizar"
                                else if (awaitingContinue) "Seguir"
                                else if (resting) "Saltar descanso"
                                else "Completar serie",
                            icon = Icons.Rounded.ArrowForward,
                            primary = true,
                            modifier = Modifier.weight(1.38f)
                        ) {
                            haptic(MotusHapticEvent.CONFIRM)
                            onSkip()
                        }
                    }

                    // Quiet utilities share the same optical surface.
                    // Three 56dp touch targets replace the heavy bordered pill.
                    val utilityShape = RoundedCornerShape(19.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(utilityShape)
                            .background(RoseWhite.copy(alpha = .075f))
                            .border(
                                0.8.dp, RoseWhite.copy(alpha = .18f),
                                utilityShape
                            )
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!resting && !sport.trackingOnly) {
                            MotusQuietAction(
                                "Saltar", Icons.Rounded.SkipNext,
                                modifier = Modifier.weight(1f)
                            ) {
                                haptic(MotusHapticEvent.SELECT)
                                onSkipExercise()
                            }
                        } else {
                            MotusQuietAction(
                                "Detalles", Icons.Rounded.Info,
                                modifier = Modifier.weight(1f)
                            ) {
                                detailsOpen = !detailsOpen
                                haptic(MotusHapticEvent.TICK)
                            }
                        }
                        MotusQuietAction(
                            "Música", Icons.Rounded.MusicNote,
                            modifier = Modifier.weight(1f)
                        ) {
                            musicOpen = !musicOpen
                            haptic(MotusHapticEvent.TICK)
                        }
                        MotusQuietAction(
                            "Eliminar", Icons.Rounded.DeleteOutline,
                            modifier = Modifier.weight(1f)
                        ) {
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
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    primary: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(21.dp)
    val foreground = if (primary) RosePlum else RoseWhite
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp),
        shape = shape,
        // Only the surrounding dock samples the photograph. Refracting
        // each child a second time caused doubled edges and visual seams.
        color = if (primary) RoseWhite.copy(alpha = .97f)
            else RoseWhite.copy(alpha = .10f),
        border = BorderStroke(
            1.dp, if (primary) RoseWhite.copy(alpha = .93f)
                else RoseWhite.copy(alpha = .25f)
        ),
        shadowElevation = if (primary) 2.dp else 0.dp
    ) {
        Row(
            Modifier.padding(horizontal = 9.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null,
                tint = foreground, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                label, color = foreground, fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2, lineHeight = 14.sp
            )
        }
    }
}

@Composable
private fun MotusQuietAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 5.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                icon, contentDescription = null,
                tint = RoseWhite.copy(alpha = .92f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(3.dp))
            Text(
                label, color = RoseWhite.copy(alpha = .95f),
                fontSize = 11.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * MOTUS SmartGlass on the in-app workout surface. On Android 12 it uses the
 * real captured photograph with blur; Android 13+ adds GPU lens refraction.
 * The existing photo and controls are unchanged if the effect is unavailable.
 */
private fun Modifier.workoutSmartGlass(
    backdrop: LayerBackdrop,
    palette: MotusPalette,
    shape: androidx.compose.ui.graphics.Shape,
    enabled: Boolean
): Modifier = if (enabled) {
    motusReactiveGlass(
        backdrop = backdrop, shape = shape, palette = palette,
        tintAlpha = .13f, blurRadius = 7.dp,
        lensHeight = 21.dp, lensAmount = 32.dp
    )
} else this

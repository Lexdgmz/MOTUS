package com.alexchavarin.motus

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * MOTUS Alpha 1.1: interactive liquid membrane attached to the entire bottom edge.
 * The surface follows the pointer horizontally and vertically; its shoulders stay
 * anchored, creating visible drag, inertia and elastic release rather than a rigid
 * pre-rendered shape. Compose-only implementation, no video or GPU shader required.
 */
@Composable
fun LiquidEntranceScreen(onEnter: () -> Unit) {
    val theme = MotusStyle.current
    var targetRise by remember { mutableFloatStateOf(0f) }
    var pointerFraction by remember { mutableFloatStateOf(.5f) }
    var opening by remember { mutableStateOf(false) }

    // Physical-ish tension: follows the user's hand with a slight lag and bounces back.
    val risePx by animateFloatAsState(
        targetValue = targetRise,
        animationSpec = spring(dampingRatio = .46f, stiffness = 290f),
        label = "Elastic liquid membrane"
    )
    val fingerX by animateFloatAsState(
        targetValue = pointerFraction,
        animationSpec = spring(dampingRatio = .60f, stiffness = 350f),
        label = "Liquid horizontal inertia"
    )
    val expand by animateFloatAsState(
        targetValue = if (opening) 1f else 0f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "Liquid entry reveal"
    )
    val motion = rememberInfiniteTransition(label = "Liquid caustics")
    val phase by motion.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(6500, easing = LinearEasing)),
        label = "Gentle ripples"
    )
    val shimmer by motion.animateFloat(
        initialValue = -.30f,
        targetValue = .30f,
        animationSpec = infiniteRepeatable(tween(5100, easing = LinearEasing), RepeatMode.Reverse),
        label = "Glass reflections"
    )

    LaunchedEffect(opening) {
        if (opening) {
            delay(610L) // reveal covers the screen before switching destination
            onEnter()
        }
    }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Brush.verticalGradient(
            listOf(theme.top, theme.middle, theme.bottom)
        ))
    ) {
        val screenWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
        val screenHeightPx = with(LocalDensity.current) { maxHeight.toPx() }
        val maximumRise = screenHeightPx * .41f
        val progress = (risePx / maximumRise).coerceIn(0f, 1f)
        val reached = (progress / .69f).coerceIn(0f, 1f)

        Column(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)
                .statusBarsPadding().padding(top = 62.dp, start = 22.dp, end = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "MOTUS", fontSize = 46.sp, fontWeight = FontWeight.Light,
                letterSpacing = 7.sp, color = theme.text
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Jala el cristal hacia el centro",
                color = theme.text.copy(alpha = .77f),
                fontSize = 14.sp, textAlign = TextAlign.Center
            )
        }

        // Hit target covers the bottom half; the glass itself stays attached to the bottom.
        Box(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(.72f)
                .align(Alignment.BottomCenter)
                .pointerInput(maximumRise, screenWidthPx, opening) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            pointerFraction = (offset.x / size.width).coerceIn(.15f, .85f)
                        },
                        onDragEnd = {
                            if (!opening && targetRise >= maximumRise * .69f) {
                                opening = true
                                targetRise = maximumRise
                            } else {
                                targetRise = 0f
                            }
                        },
                        onDragCancel = { if (!opening) targetRise = 0f }
                    ) { change, delta ->
                        change.consume()
                        if (!opening) {
                            pointerFraction = (change.position.x / size.width).coerceIn(.15f, .85f)
                            targetRise = (targetRise - delta.y).coerceIn(0f, maximumRise)
                        }
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val baseY = h * .61f
                val tipX = (fingerX * w).coerceIn(w * .15f, w * .85f)
                // The body stretches under the hand while the bottom edges remain grounded.
                val lift = progress * h * .49f
                val idleRippling = sin(phase.toDouble()).toFloat() * (2.dp.toPx() + 3.dp.toPx() * progress)
                val tipY = baseY - lift - idleRippling
                val grip = w * (.070f + progress * .012f)
                val spread = w * (.49f - progress * .10f)
                val leftRoot = max(0f, tipX - spread)
                val rightRoot = min(w, tipX + spread)
                val leftWaist = tipX - w * (.16f - progress * .046f)
                val rightWaist = tipX + w * (.16f - progress * .046f)
                val secondaryWave = sin((phase * 1.31f).toDouble()).toFloat() * 5.dp.toPx() * (1f + progress)

                fun liquidTop(): Path = Path().apply {
                    moveTo(0f, baseY + 4.dp.toPx())
                    cubicTo(leftRoot * .32f, baseY + 4.dp.toPx() + secondaryWave * .25f,
                        leftRoot * .76f, baseY - 2.dp.toPx(),
                        leftRoot, baseY - lift * .035f)
                    cubicTo(leftRoot + (tipX - leftRoot) * .30f, baseY - lift * .095f,
                        leftWaist, tipY + lift * .31f,
                        tipX - grip, tipY + grip * .15f)
                    quadraticTo(tipX, tipY - grip * (.17f + progress * .12f),
                        tipX + grip, tipY + grip * .15f)
                    cubicTo(rightWaist, tipY + lift * .31f,
                        rightRoot - (rightRoot - tipX) * .30f, baseY - lift * .095f,
                        rightRoot, baseY - lift * .035f)
                    cubicTo(rightRoot + (w - rightRoot) * .24f, baseY + secondaryWave * .20f,
                        w * .91f, baseY + 5.dp.toPx(),
                        w, baseY + 4.dp.toPx())
                }

                val surface = liquidTop()
                val membrane = Path().apply {
                    addPath(surface)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }

                // Layered transparency makes the profile visibly stretch; highlights shift
                // under the pointer to suggest refraction, not an opaque blurred sheet.
                drawPath(
                    membrane,
                    brush = Brush.verticalGradient(
                        0f to theme.glassEdge.copy(alpha = .56f),
                        .20f to theme.glow.copy(alpha = .32f),
                        .62f to theme.secondary.copy(alpha = .26f),
                        1f to theme.action.copy(alpha = .38f),
                        startY = tipY, endY = h
                    )
                )
                clipPath(membrane) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(theme.glassEdge.copy(alpha = .48f),
                                theme.glow.copy(alpha = .17f), Color.Transparent),
                            center = Offset(tipX + shimmer * w * .24f, tipY + lift * .35f),
                            radius = w * .48f
                        ),
                        center = Offset(tipX + shimmer * w * .24f, tipY + lift * .35f),
                        radius = w * .48f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(theme.secondary.copy(alpha = .26f), Color.Transparent),
                            center = Offset(w * (.60f - shimmer * .25f), h * .88f),
                            radius = w * .48f
                        ),
                        center = Offset(w * (.60f - shimmer * .25f), h * .88f),
                        radius = w * .48f
                    )
                }
                drawPath(surface, theme.glow.copy(alpha = .14f),
                    style = Stroke(width = 13.dp.toPx(), cap = StrokeCap.Round))
                drawPath(surface, theme.glassEdge.copy(alpha = .90f),
                    style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(theme.glassEdge.copy(alpha = .10f + .12f * progress),
                    radius = w * (.12f + .14f * progress),
                    center = Offset(tipX, tipY + lift * .28f))
            }

            Column(
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                    .padding(bottom = 63.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (progress > .16f) "¡Vamos!" else "Desliza hacia arriba ↑",
                    color = theme.text.copy(alpha = if (progress > .16f) .52f + .48f * reached else .90f),
                    fontSize = if (progress > .16f) 30.sp else 17.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(14.dp))
                Text("Creada por Alex Chavarin · Con asistencia de ChatGPT",
                    color = theme.text.copy(alpha = .75f), fontSize = 10.sp)
            }
        }

        // A liquid bloom floods the view instead of an abrupt page replacement.
        if (expand > 0.001f) {
            Canvas(Modifier.fillMaxSize()) {
                val center = Offset(size.width * fingerX, size.height * .83f)
                val coverage = max(size.width, size.height) * 1.80f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(theme.glassEdge.copy(alpha = .96f),
                            theme.glow.copy(alpha = .95f), theme.middle),
                        center = center,
                        radius = coverage * expand
                    ),
                    center = center,
                    radius = coverage * expand
                )
            }
        }
    }
}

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
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.pow

/**
 * Alpha 1.2: one continuous liquid surface that responds locally to the pointer.
 * - The original user-supplied embossed photograph is the only welcome backdrop.
 * - The champagne-gold specular highlight responds to drag position and time.
 * - No sharp cone control points or decorative overlay circles.
 * - Release before the threshold: spring back; beyond it: cover the screen.
 * This is an efficient 2D approximation, not physical refraction through a shader.
 */
@Composable
fun LiquidEntranceScreen(onEnter: () -> Unit) {
    var requestedRise by remember { mutableFloatStateOf(0f) }
    var requestedX by remember { mutableFloatStateOf(.5f) }
    var opening by remember { mutableStateOf(false) }
    val callback by rememberUpdatedState(onEnter)

    val rise by animateFloatAsState(
        targetValue = requestedRise,
        animationSpec = spring(dampingRatio = .65f, stiffness = 185f),
        label = "Liquid vertical tension"
    )
    val fingerX by animateFloatAsState(
        targetValue = requestedX,
        animationSpec = spring(dampingRatio = .78f, stiffness = 225f),
        label = "Liquid lateral tension"
    )
    val curtain by animateFloatAsState(
        targetValue = if (opening) 1f else 0f,
        animationSpec = tween(740, easing = FastOutSlowInEasing),
        label = "Liquid reveal"
    )
    val motion = rememberInfiniteTransition(label = "Gold and glass movement")
    val wave by motion.animateFloat(
        initialValue = 0f, targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(6400, easing = LinearEasing)),
        label = "Membrane wave"
    )
    val shimmer by motion.animateFloat(
        initialValue = -.5f, targetValue = .5f,
        animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing), RepeatMode.Reverse),
        label = "Reactive gold glint"
    )

    LaunchedEffect(opening) {
        if (opening) {
            delay(720L)
            callback()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Capture the BoxWithConstraints width here, before entering nested BoxScope.
        val availableWidthDp = maxWidth
        val density = LocalDensity.current
        val widthPx = with(density) { availableWidthDp.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val maxRise = heightPx * .43f
        val progress = (rise / maxRise).coerceIn(0f, 1f)
        val glintShift = shimmer * 125f + (fingerX - .5f) * 210f + progress * 65f

        Image(
            painter = painterResource(R.drawable.welcome_embossed),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
                .statusBarsPadding().padding(top = 59.dp, start = 22.dp, end = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val metallic = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF806037), Color(0xFFCAA66B), Color(0xFFFFF4D9),
                    Color(0xFFAB7D3E), Color(0xFFE3C58A), Color(0xFF715431)
                ),
                start = Offset(-110f + glintShift, 0f),
                end = Offset(465f + glintShift, 74f)
            )
            Text(
                text = "MOTUS", fontSize = if (availableWidthDp < 350.dp) 46.sp else 55.sp,
                letterSpacing = 6.sp, fontWeight = FontWeight.Light,
                style = TextStyle(
                    brush = metallic,
                    shadow = Shadow(Color(0x557D5F3D), Offset(0f, 2f), 3f)
                )
            )
            Spacer(Modifier.height(13.dp))
            Text("Bienvenido", color = Color(0xFF5D5A59), fontSize = 23.sp,
                fontWeight = FontWeight.Light, textAlign = TextAlign.Center)
        }

        // Gesture target is roomy, but the material remains fixed to the lower edge.
        Box(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(.76f)
                .align(Alignment.BottomCenter)
                .pointerInput(widthPx, maxRise, opening) {
                    detectDragGestures(
                        onDragStart = { touch ->
                            requestedX = (touch.x / size.width).coerceIn(.12f, .88f)
                        },
                        onDragEnd = {
                            if (!opening && requestedRise >= maxRise * .62f) {
                                opening = true
                                requestedRise = maxRise
                            } else if (!opening) {
                                requestedRise = 0f
                            }
                        },
                        onDragCancel = { if (!opening) requestedRise = 0f }
                    ) { change, delta ->
                        change.consume()
                        if (!opening) {
                            requestedX = (change.position.x / size.width)
                                .coerceIn(.12f, .88f)
                            requestedRise = (requestedRise - delta.y)
                                .coerceIn(0f, maxRise)
                        }
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val baseline = h * .665f
                val focus = fingerX * w
                val lift = progress * h * .535f
                val dispersion = w * (.305f + progress * .012f)
                val count = 72
                val dx = w / count
                val positions = FloatArray(count + 1) { it * dx }

                // The Gaussian-like bell distributes the pull instead of creating a point.
                // Edge pinning guarantees the ends remain fixed to the bottom sheet.
                fun surfaceY(x: Float): Float {
                    val dist = (x - focus) / dispersion
                    val envelope = exp((-1.15 * dist * dist).toDouble()).toFloat()
                    val edgePin = sin(PI * (x / w).toDouble()).coerceAtLeast(0.0)
                        .pow(.26).toFloat()
                    val trailingWave = sin((wave + x / w * 7.2f).toDouble()).toFloat() *
                        (1.3.dp.toPx() + progress * 2.2.dp.toPx()) * edgePin
                    return baseline - lift * envelope * edgePin + trailingWave
                }

                val heights = FloatArray(count + 1) { i -> surfaceY(positions[i]) }
                val surface = Path().apply {
                    moveTo(positions[0], heights[0])
                    for (i in 0 until count) {
                        val m0 = if (i == 0) 0f else
                            (heights[i + 1] - heights[i - 1]) / (2f * dx)
                        val m1 = if (i + 1 == count) 0f else
                            (heights[i + 2] - heights[i]) / (2f * dx)
                        cubicTo(
                            positions[i] + dx / 3f, heights[i] + m0 * dx / 3f,
                            positions[i + 1] - dx / 3f, heights[i + 1] - m1 * dx / 3f,
                            positions[i + 1], heights[i + 1]
                        )
                    }
                }
                val material = Path().apply {
                    addPath(surface)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }

                drawPath(
                    material,
                    brush = Brush.verticalGradient(
                        0f to Color(0xB6FFFFFF),
                        .21f to Color(0x70F1F3FC),
                        .62f to Color(0x4EA5BEDB),
                        1f to Color(0x78B9BDCC),
                        startY = baseline - lift,
                        endY = h
                    )
                )
                clipPath(material) {
                    val highlight = Offset(focus + shimmer * w * .20f,
                        baseline - lift * .56f)
                    drawRect(
                        brush = Brush.radialGradient(
                            listOf(Color(0x78FFFFFF), Color(0x35FFF4D8), Color.Transparent),
                            center = highlight,
                            radius = w * .75f
                        )
                    )
                    drawRect(
                        brush = Brush.linearGradient(
                            listOf(Color.Transparent, Color(0x2CFFFFFF), Color.Transparent),
                            start = Offset(-w * .22f + shimmer * w, baseline),
                            end = Offset(w * 1.2f + shimmer * w, h)
                        )
                    )
                }
                drawPath(surface, Color(0x3CA6A9B9),
                    style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round))
                drawPath(
                    surface,
                    brush = Brush.linearGradient(
                        listOf(Color(0x9CFFFFFF), Color(0xEFFFFFFF),
                            Color(0x99D0C7D2), Color(0xD9FFFFFF)),
                        start = Offset(-.1f * w + shimmer * w * .4f, baseline - lift),
                        end = Offset(1.1f * w + shimmer * w * .4f, baseline)
                    ),
                    style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Column(
                modifier = Modifier.align(Alignment.BottomCenter)
                    .offset(x = ((fingerX - .5f) * availableWidthDp.value * .28f).dp)
                    .navigationBarsPadding().padding(bottom = 62.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (progress >= .12f) "¡Vamos!" else "Desliza el cristal hacia arriba ↑",
                    color = Color(0xFF4D5361).copy(alpha = .75f + .25f * progress),
                    fontSize = if (progress >= .12f) 30.sp else 16.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(13.dp))
                Text(
                    "Creada por Alex Chavarin · Con asistencia de ChatGPT",
                    color = Color(0xFF5F6370), fontSize = 10.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        if (curtain > 0.001f) {
            Canvas(Modifier.fillMaxSize()) {
                val center = Offset(size.width * fingerX, size.height * .58f)
                val floodRadius = max(size.width, size.height) * 1.65f * curtain
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFF8F5EC), Color(0xFFE6D8BC), Color(0xFFD4D6E7)),
                        center = center,
                        radius = floodRadius
                    ),
                    center = center,
                    radius = floodRadius
                )
            }
        }
    }
}

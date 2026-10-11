package com.alexchavarin.motus

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Alpha 1: full-width liquid-glass entrance. Pull the liquid edge towards screen center.
 * The top edge follows a smoothed Bezier surface; it returns with spring tension or
 * opens onboarding/home after crossing the threshold. This is a Compose animation,
 * not a noninteractive pre-rendered movie. */
@Composable
fun LiquidEntranceScreen(onEnter: () -> Unit) {
    val c = MotusStyle.current
    var rawPull by remember { mutableFloatStateOf(0f) }
    var opening by remember { mutableStateOf(false) }
    val pulled by animateFloatAsState(
        targetValue = rawPull,
        animationSpec = spring(dampingRatio = .53f, stiffness = 240f),
        label = "Burbuja liquid glass"
    )
    BoxWithConstraints(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(c.top, c.middle, c.bottom))
        )
    ) {
        val totalPx = with(LocalDensity.current) { maxHeight.toPx() }
        val distance = totalPx * .41f
        val progress = (pulled / distance).coerceIn(0f, 1f)
        Column(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter)
                .statusBarsPadding().padding(top = 64.dp, start = 22.dp, end = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("MOTUS", fontSize = 46.sp, fontWeight = FontWeight.Light,
                letterSpacing = 7.sp, color = c.text)
            Spacer(Modifier.height(12.dp))
            Text("Desliza el cristal hacia el centro", fontSize = 14.sp,
                textAlign = TextAlign.Center, color = c.text.copy(alpha = .82f))
        }
        Box(
            Modifier.fillMaxWidth().fillMaxHeight(.69f).align(Alignment.BottomCenter)
                .pointerInput(distance, opening) {
                    detectDragGestures(
                        onDragEnd = {
                            if (!opening && rawPull > distance * .69f) {
                                opening = true
                                onEnter()
                            } else rawPull = 0f
                        },
                        onDragCancel = { rawPull = 0f }
                    ) { change, drag ->
                        change.consume()
                        if (!opening) rawPull = (rawPull - drag.y).coerceIn(0f, distance)
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val width = size.width
                val height = size.height
                val restEdge = height * .70f
                val rise = progress * height * .56f
                val tipY = restEdge - rise
                val p = Path().apply {
                    moveTo(0f, height)
                    lineTo(0f, restEdge + 14.dp.toPx())
                    cubicTo(width * .23f, restEdge + 4.dp.toPx(),
                        width * .27f, tipY + rise * .08f, width * .5f, tipY)
                    cubicTo(width * .73f, tipY + rise * .08f,
                        width * .77f, restEdge + 4.dp.toPx(), width, restEdge + 14.dp.toPx())
                    lineTo(width, height)
                    close()
                }
                drawPath(p, brush = Brush.verticalGradient(
                    0f to c.glassEdge.copy(alpha = .74f),
                    .25f to c.glow.copy(alpha = .32f),
                    .70f to c.secondary.copy(alpha = .27f),
                    1f to c.action.copy(alpha = .35f),
                    startY = tipY, endY = height
                ))
                drawPath(p, color = c.glassEdge.copy(alpha = .85f),
                    style = Stroke(width = 1.8.dp.toPx()))
                drawCircle(c.glow.copy(alpha = .12f + progress * .24f),
                    radius = width * (.22f + progress * .16f),
                    center = Offset(width * .5f, tipY + rise * .40f))
            }
            Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                .padding(bottom = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (progress > .25f) "¡Vamos!" else "Desliza hacia arriba ↑",
                    color = c.text, fontSize = if (progress > .25f) 30.sp else 17.sp,
                    fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(14.dp))
                Text("Creada por Alex Chavarin · Con asistencia de ChatGPT",
                    color = c.text.copy(alpha = .78f), fontSize = 10.sp)
            }
        }
    }
}

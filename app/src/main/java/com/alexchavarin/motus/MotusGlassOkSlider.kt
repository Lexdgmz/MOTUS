package com.alexchavarin.motus

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * MOTUS slide-to-continue control inspired by the approved blue crystal sample.
 *
 * The glass knob starts on the right and must be dragged left to arm "OK".
 * Releasing early springs home; only finishing the gesture invokes onConfirm.
 * TalkBack's accessibility click can confirm as an alternative to dragging.
 */
@Composable
fun MotusGlassOkSlider(
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val blue = MotusVisual.Exercise
    val haptic = rememberMotusHaptic()
    val latestConfirm by rememberUpdatedState(onConfirm)
    var dragPx by remember { mutableFloatStateOf(0f) }
    var ticked by remember { mutableStateOf(false) }
    val knob = 67.dp
    val density = LocalDensity.current
    val knobTravel by rememberUpdatedState(dragPx)
    val easedDrag by animateFloatAsState(dragPx,
        animationSpec = spring(dampingRatio = .86f, stiffness = Spring.StiffnessHigh),
        label = "Retorno del deslizante OK")

    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text("DESLIZA EL CRISTAL HACIA LA IZQUIERDA",
            color = MotusStyle.current.text.copy(alpha = .54f),
            fontSize = 10.sp, letterSpacing = 1.sp)
        BoxWithConstraints(Modifier.fillMaxWidth().height(83.dp)) {
            val travel = with(density) { (maxWidth - knob - 10.dp).toPx() }.coerceAtLeast(1f)
            val progress = (easedDrag / travel).coerceIn(0f, 1f)
            val shape = RoundedCornerShape(43.dp)
            val gesture = Modifier.fillMaxSize().semantics {
                role = Role.Button
                contentDescription = "OK. Desliza hacia la izquierda para continuar"
                onClick(label = "Confirmar duración y continuar") {
                    if (!enabled) false else {
                        haptic(MotusHapticEvent.CONFIRM)
                        latestConfirm()
                        true
                    }
                }
            }.pointerInput(enabled, travel) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragPx = 0f
                        ticked = false
                    },
                    onHorizontalDrag = { change, amount ->
                        if (!enabled) return@detectHorizontalDragGestures
                        change.consume()
                        dragPx = (dragPx - amount).coerceIn(0f, travel)
                        if (dragPx >= travel * .81f && !ticked) {
                            ticked = true
                            haptic(MotusHapticEvent.SELECT)
                        }
                        if (dragPx < travel * .75f) ticked = false
                    },
                    onDragEnd = {
                        val success = enabled && dragPx >= travel * .81f
                        dragPx = 0f
                        ticked = false
                        if (success) {
                            haptic(MotusHapticEvent.CONFIRM)
                            latestConfirm()
                        }
                    },
                    onDragCancel = {
                        dragPx = 0f
                        ticked = false
                    }
                )
            }
            Box(gesture) {
                // Glass perimeter and blue atmosphere are layered separately.
                Surface(
                    modifier = Modifier.fillMaxSize().padding(2.dp),
                    shape = shape,
                    color = Color(0xFFE7F3FF).copy(alpha = .86f),
                    border = BorderStroke(1.5.dp, Brush.sweepGradient(listOf(
                        Color.White, blue.copy(alpha = .43f),
                        Color.White.copy(alpha = .75f), blue.copy(alpha = .26f),
                        Color.White
                    ))),
                    shadowElevation = 5.dp
                ) {
                    Box(Modifier.fillMaxSize().clip(shape)
                        .background(Brush.horizontalGradient(listOf(
                            Color(0xFF183F8C),
                            Color(0xFF1465E4),
                            Color(0xFF009DDC),
                            Color(0xFFB7DEFF)
                        )))) {
                        // Dark glass chamber, with the approved white "OK" label.
                        Box(
                            Modifier.align(Alignment.CenterStart)
                                .fillMaxHeight().fillMaxWidth(.50f)
                                .background(Brush.horizontalGradient(listOf(
                                    Color(0xC21A3974),
                                    Color(0x991E60CD),
                                    Color.Transparent
                                )))
                        )
                        Text("OK", modifier = Modifier.align(Alignment.CenterStart)
                            .padding(start = 27.dp),
                            color = Color.White, fontSize = 22.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        // Tiny embossed grip dots, each with an individual highlight.
                        Canvas(Modifier.align(Alignment.Center).width(61.dp).height(36.dp)) {
                            val stepX = size.width / 6f
                            val stepY = size.height / 4f
                            for (r in 1..3) for (c in 1..5) {
                                val center = Offset(c * stepX, r * stepY)
                                drawCircle(Color.White.copy(alpha = .24f),
                                    radius = 3.8.dp.toPx(), center = center)
                                drawCircle(Color.White.copy(alpha = .47f),
                                    radius = 1.9.dp.toPx(),
                                    center = center.copy(y = center.y - 1.dp.toPx()))
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(24.dp)
                            .align(Alignment.TopCenter)
                            .background(Brush.verticalGradient(listOf(
                                Color.White.copy(alpha = .31f),
                                Color.Transparent
                            )), RoundedCornerShape(100.dp)))
                        if (progress > .05f) {
                            Box(Modifier.fillMaxWidth(progress).fillMaxHeight()
                                .background(blue.copy(alpha = progress * .21f)))
                        }
                    }
                }
                // The right-hand thumb is a tactile transparent glass disk.
                Surface(
                    modifier = Modifier.align(Alignment.CenterEnd)
                        .offset(x = with(density) { (-easedDrag).toDp() })
                        .padding(end = 8.dp)
                        .size(knob),
                    shape = CircleShape,
                    color = Color.White.copy(alpha = .30f),
                    border = BorderStroke(2.dp, Brush.sweepGradient(listOf(
                        Color.White, Color.White.copy(alpha = .48f),
                        blue.copy(alpha = .31f), Color.White
                    ))),
                    shadowElevation = 5.dp
                ) {
                    Box(Modifier.fillMaxSize()
                        .background(Brush.linearGradient(listOf(
                            Color.White.copy(alpha = .46f),
                            Color(0xFF8EC9FF).copy(alpha = .46f),
                            Color.White.copy(alpha = .22f)
                        )))) {
                        Canvas(Modifier.fillMaxSize().padding(13.dp)) {
                            for (i in 0..5) {
                                val xx = size.width * i / 5f
                                drawLine(Color.White.copy(alpha = .24f),
                                    start = Offset(xx, size.height),
                                    end = Offset((xx + 14.dp.toPx()).coerceAtMost(size.width), 0f),
                                    strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round)
                            }
                        }
                    }
                }
            }
        }
    }
}

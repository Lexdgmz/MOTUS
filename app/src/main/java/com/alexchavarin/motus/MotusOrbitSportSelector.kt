package com.alexchavarin.motus

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * MOTUS 5.0.3 A. Curved, endlessly rotating sport selector.
 * Swipe advances the highlighted sport, tap commits the sport and opens time.
 * The visible list is composed of actual MotusSport enum entries, not fake modes.
 */
@Composable
fun MotusOrbitSportSelector(
    current: MotusSport,
    onChoose: (MotusSport) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MotusStyle.current
    val sports = remember { MotusSport.values().toList() }
    var focused by rememberSaveable { mutableIntStateOf(current.ordinal) }
    val haptic = rememberMotusHaptic()
    val scope = rememberCoroutineScope()
    var committing by remember { mutableStateOf(false) }
    val chooseNow by rememberUpdatedState(onChoose)
    val sportColors = listOf(
        MotusVisual.Exercise, MotusVisual.Heart, MotusVisual.Ready,
        MotusVisual.Insight, MotusVisual.Orange, MotusVisual.Route,
        MotusVisual.Caution
    )
    fun navigate(delta: Int) {
        if (committing) return
        focused = ((focused + delta) % sports.size + sports.size) % sports.size
        haptic(MotusHapticEvent.TICK)
    }
    fun confirm(index: Int) {
        if (committing) return
        committing = true
        focused = index
        haptic(MotusHapticEvent.CONFIRM)
        scope.launch {
            kotlinx.coroutines.delay(170)
            chooseNow(sports[index])
            committing = false
        }
    }

    BoxWithConstraints(
        modifier.fillMaxWidth().clipToBounds()
            .pointerInput(sports.size) {
                var dragDistance = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragDistance = 0f },
                    onVerticalDrag = { change, drag ->
                        change.consume()
                        dragDistance += drag
                        val tick = 52.dp.toPx()
                        while (abs(dragDistance) >= tick) {
                            val direction = if (dragDistance < 0f) 1 else -1
                            navigate(direction)
                            dragDistance -= direction * -tick
                        }
                    },
                    onDragEnd = { dragDistance = 0f }
                )
            }
    ) {
        val centerOffset = maxHeight * .47f
        Canvas(Modifier.fillMaxSize()) {
            val curve = Path().apply {
                moveTo(size.width * .96f, size.height * .02f)
                cubicTo(
                    size.width * .76f, size.height * .22f,
                    size.width * .76f, size.height * .36f,
                    size.width * .76f, size.height * .48f
                )
                cubicTo(
                    size.width * .76f, size.height * .63f,
                    size.width * .79f, size.height * .79f,
                    size.width * .97f, size.height * .99f
                )
            }
            drawPath(curve, palette.text.copy(alpha = .12f),
                style = Stroke(width = 1.35.dp.toPx(), cap = StrokeCap.Round))
            val markerY = size.height * .48f
            drawLine(
                color = MotusVisual.Exercise,
                start = Offset(size.width * .82f, markerY),
                end = Offset(size.width * .97f, markerY),
                strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round
            )
        }
        sports.forEachIndexed { index, sport ->
            val raw = index - focused
            val delta = ((raw + sports.size + sports.size / 2) % sports.size) -
                sports.size / 2
            if (abs(delta) <= 4) {
                key(sport.id) {
                    val distance = abs(delta)
                    val y by animateDpAsState(
                        targetValue = (delta * 83).dp,
                        animationSpec = spring(dampingRatio = .82f,
                            stiffness = Spring.StiffnessMediumLow),
                        label = "Órbita de ${sport.label}"
                    )
                    val opacity by animateFloatAsState(
                        targetValue = (1f - distance * .20f).coerceAtLeast(.14f),
                        label = "Profundidad de ${sport.label}"
                    )
                    val chosen = distance == 0
                    val tint = if (chosen) MotusVisual.Exercise
                        else sportColors[index % sportColors.size]
                    Row(
                        modifier = Modifier.align(Alignment.TopStart)
                            .offset(
                                x = (distance * 9).dp,
                                y = centerOffset + y - 36.dp
                            )
                            .fillMaxWidth(.83f)
                            .height(74.dp)
                            .alpha(opacity),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(sport.label,
                            modifier = Modifier.weight(1f),
                            color = if (chosen) palette.text
                                else palette.text.copy(alpha = .77f),
                            textAlign = TextAlign.End, maxLines = 2,
                            fontSize = if (chosen) 21.sp else 17.sp,
                            lineHeight = 22.sp,
                            fontWeight = if (chosen) FontWeight.SemiBold
                                else FontWeight.Normal)
                        Surface(
                            onClick = { confirm(index) },
                            modifier = Modifier.size(
                                width = if (chosen) 72.dp else 58.dp,
                                height = if (chosen) 62.dp else 54.dp
                            ),
                            shape = RoundedCornerShape(if (chosen) 25.dp else 20.dp),
                            color = if (chosen) MotusVisual.Exercise.copy(alpha = .11f)
                                else palette.glass.copy(alpha = .09f),
                            border = BorderStroke(if (chosen) 1.6.dp else .8.dp,
                                if (chosen) MotusVisual.Exercise.copy(alpha = .80f)
                                else palette.glassEdge.copy(alpha = .27f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(MotusSportSymbol.forSport(sport),
                                    contentDescription = "Elegir ${sport.label}",
                                    tint = tint,
                                    modifier = Modifier.size(if (chosen) 31.dp else 25.dp))
                            }
                        }
                    }
                    // Make the sport label tappable as well as its glass icon.
                    Surface(
                        onClick = { confirm(index) },
                        modifier = Modifier.align(Alignment.TopStart)
                            .offset(y = centerOffset + y - 34.dp)
                            .width(165.dp).height(68.dp)
                            .alpha(0f),
                        color = Color.Transparent
                    ) {}
                }
            }
        }
        Text("DESLIZA PARA EXPLORAR · TOCA PARA ELEGIR",
            modifier = Modifier.align(Alignment.BottomCenter)
                .padding(bottom = 7.dp),
            color = palette.text.copy(alpha = .47f),
            textAlign = TextAlign.Center, fontSize = 10.sp,
            letterSpacing = 1.sp)
    }
}

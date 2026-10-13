package com.alexchavarin.motus

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

/**
 * Glass ruler with springing ticks, vertical number transitions and quick presets.
 * Value belongs to the caller and persists through MotusStore; no local timer reset.
 */
@Composable
fun MotusTimePicker(
    minutes: Int,
    onMinutesChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "TU TIEMPO",
    minMinutes: Int = 30,
    maxMinutes: Int = 240,
    stepMinutes: Int = 15,
    compact: Boolean = false
) {
    require(minMinutes < maxMinutes && stepMinutes > 0 &&
        (maxMinutes - minMinutes) % stepMinutes == 0)

    val palette = MotusStyle.current
    val haptic = rememberMotusHaptic()
    val selected = minutes.coerceIn(minMinutes, maxMinutes)
    val currentValue by rememberUpdatedState(selected)
    val updatedOnChange by rememberUpdatedState(onMinutesChange)
    val spacingPx = with(LocalDensity.current) { (if (compact) 48.dp else 39.dp).toPx() }
    val pointCount = (maxMinutes - minMinutes) / stepMinutes
    val animatedIndex by animateFloatAsState(
        targetValue = (selected - minMinutes).toFloat() / stepMinutes,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium),
        label = "Deslizamiento elástico del selector"
    )
    fun setValue(value: Int) {
        val next = value.coerceIn(minMinutes, maxMinutes)
        if (next != currentValue) haptic(MotusHapticEvent.TICK)
        updatedOnChange(next)
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = palette.text.copy(alpha = .74f), fontSize = 11.sp,
                letterSpacing = 1.7.sp, modifier = Modifier.weight(1f))
            Text(stepMinutes.toString() + " min / paso",
                color = palette.text.copy(alpha = .67f), fontSize = 11.sp)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimeNudgeButton(false, selected > minMinutes) { setValue(selected - stepMinutes) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedContent(
                    targetState = selected,
                    transitionSpec = {
                        val direction = if (targetState >= initialState) 1 else -1
                        (slideInVertically { direction * it / 2 } + fadeIn())
                            .togetherWith(slideOutVertically { -direction * it / 2 } + fadeOut())
                    },
                    label = "Minutos animados"
                ) { displayed ->
                    Text(
                        if (compact) displayed.toString() + " min" else "%02d".format(displayed),
                        color = palette.text,
                        fontSize = if (compact) 37.sp else 61.sp,
                        fontWeight = FontWeight.Light,
                        lineHeight = if (compact) 44.sp else 67.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
                if (!compact) Text(
                    when {
                        selected < 60 -> selected.toString() + " minutos"
                        selected % 60 == 0 -> (selected / 60).toString() + " h"
                        else -> (selected / 60).toString() + " h " +
                            (selected % 60).toString() + " min"
                    },
                    color = palette.text.copy(alpha = .76f), fontSize = 13.sp
                )
            }
            TimeNudgeButton(true, selected < maxMinutes) { setValue(selected + stepMinutes) }
        }
        Canvas(
            Modifier.fillMaxWidth().height(if (compact) 70.dp else 88.dp)
                .semantics {
                    contentDescription = "Escala de tiempo deslizable entre " +
                        minMinutes + " y " + maxMinutes + " minutos"
                    stateDescription = selected.toString() + " minutos seleccionados"
                }
                .pointerInput(minMinutes, maxMinutes, stepMinutes, spacingPx) {
                    var pointerIndex = 0
                    var remainder = 0f
                    detectHorizontalDragGestures(
                        onDragStart = {
                            pointerIndex = (currentValue - minMinutes) / stepMinutes
                            remainder = 0f
                        },
                        onHorizontalDrag = { change, distance ->
                            change.consume()
                            remainder += distance
                            val threshold = spacingPx * .70f
                            while (abs(remainder) >= threshold) {
                                val direction = if (remainder < 0f) 1 else -1
                                val next = (pointerIndex + direction).coerceIn(0, pointCount)
                                if (next == pointerIndex) {
                                    remainder = 0f
                                    break
                                }
                                pointerIndex = next
                                haptic(MotusHapticEvent.TICK)
                                updatedOnChange(minMinutes + pointerIndex * stepMinutes)
                                remainder -= if (direction == 1) -threshold else threshold
                            }
                        }
                    )
                }
        ) {
            val centerX = size.width / 2f
            val centerY = size.height * .54f
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(
                    palette.secondary.copy(alpha = .08f),
                    MotusVisual.Time.copy(alpha = .17f),
                    palette.secondary.copy(alpha = .08f)
                )),
                topLeft = Offset(0f, centerY - 17.dp.toPx()),
                size = Size(size.width, 34.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx())
            )
            for (i in 0..pointCount) {
                val x = centerX + (i - animatedIndex) * spacingPx
                if (x < 0f || x > size.width) continue
                val emphasis = (1f - abs(i - animatedIndex) / 6f).coerceIn(.23f, 1f)
                val height = (if (i % 2 == 0) 30f else 18f).dp.toPx()
                val active = abs(i - animatedIndex) < .55f
                drawLine(
                    if (active) MotusVisual.Time else palette.text.copy(alpha = .58f * emphasis),
                    Offset(x, centerY - height / 2f),
                    Offset(x, centerY + height / 2f),
                    strokeWidth = (if (active) 4.dp else 2.dp).toPx(),
                    cap = StrokeCap.Round
                )
            }
            val glowRadius = 19.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(listOf(
                    MotusVisual.Time.copy(alpha = .22f), MotusVisual.Time.copy(alpha = 0f)
                ), center = Offset(centerX, centerY), radius = glowRadius),
                center = Offset(centerX, centerY), radius = glowRadius
            )
            drawRoundRect(
                color = MotusVisual.Time,
                topLeft = Offset(centerX - 2.5.dp.toPx(), centerY - 27.dp.toPx()),
                size = Size(5.dp.toPx(), 54.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx())
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(minMinutes.toString() + " min", color = palette.text.copy(alpha = .64f),
                fontSize = 11.sp)
            Text("DESLIZA PARA AJUSTAR", color = palette.text.copy(alpha = .77f),
                fontSize = 9.sp, letterSpacing = .8.sp)
            Text(if (maxMinutes >= 60) (maxMinutes / 60).toString() + " h"
                else maxMinutes.toString() + " min",
                color = palette.text.copy(alpha = .64f), fontSize = 11.sp)
        }
        if (!compact) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                (if (maxMinutes <= 10) (minMinutes..maxMinutes).toList()
                    else listOf(30, 45, 60, 120, 240)).forEach { quick ->
                    if (quick in minMinutes..maxMinutes &&
                        (quick - minMinutes) % stepMinutes == 0) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            onClick = { setValue(quick) },
                            shape = RoundedCornerShape(50),
                            color = if (quick == selected) MotusVisual.Time.copy(alpha = .24f)
                                else palette.glass.copy(alpha = if (palette.oled) .08f
                                else if (palette.lightStatusIcons) .96f else .2f),
                            border = BorderStroke(1.dp,
                                if (quick == selected) MotusVisual.Time
                                else palette.glassEdge.copy(alpha = .48f))
                        ) {
                            Text(if (quick >= 60 && quick % 60 == 0) (quick / 60).toString() + "h"
                                else quick.toString() + "m",
                                color = palette.text, fontSize = 11.sp, maxLines = 1,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeNudgeButton(increase: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val palette = MotusStyle.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bounce by animateFloatAsState(if (pressed) .88f else 1f,
        animationSpec = spring(dampingRatio = .48f, stiffness = Spring.StiffnessMedium),
        label = "Rebote de botones de tiempo")
    Surface(
        modifier = Modifier.size(44.dp).scale(bounce),
        onClick = onClick, enabled = enabled, interactionSource = interaction,
        shape = CircleShape,
        color = palette.glass.copy(alpha = if (palette.oled) .11f
            else if (palette.lightStatusIcons) .95f else .3f),
        border = BorderStroke(1.dp, palette.glassEdge.copy(alpha = .7f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(if (increase) Icons.Default.Add else Icons.Default.Remove,
                contentDescription = if (increase) "Aumentar tiempo" else "Reducir tiempo",
                tint = palette.text.copy(alpha = if (enabled) 1f else .3f),
                modifier = Modifier.size(20.dp))
        }
    }
}

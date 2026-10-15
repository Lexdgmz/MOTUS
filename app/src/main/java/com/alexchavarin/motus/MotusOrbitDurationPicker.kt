package com.alexchavarin.motus

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 5.0.3 Block B. An editorial arc-inspired time wheel, backed by the same
 * persisted workout-minute value as the previous pink ruler.
 *
 * Vertical drags step 15 minutes; touching any visible arc label picks it.
 * The caller owns the state, so device rotation or backing out cannot reset
 * the user-selected duration. Unlike the session countdown, this is editable.
 */
@Composable
fun MotusOrbitDurationPicker(
    minutes: Int,
    onMinutesChange: (Int) -> Unit,
    onTimeTapped: () -> Unit = {},
    modifier: Modifier = Modifier,
    tablet: Boolean = false,
    minMinutes: Int = 30,
    maxMinutes: Int = 240,
    stepMinutes: Int = 15
) {
    require(minMinutes < maxMinutes && stepMinutes > 0 &&
        (maxMinutes - minMinutes) % stepMinutes == 0)
    val pal = MotusStyle.current
    val haptic = rememberMotusHaptic()
    val context = androidx.compose.ui.platform.LocalContext.current
    val latestOnChange by rememberUpdatedState(onMinutesChange)
    val latestOnTimeTapped by rememberUpdatedState(onTimeTapped)
    val count = (maxMinutes - minMinutes) / stepMinutes + 1
    val selectedIndex = (((minutes.coerceIn(minMinutes, maxMinutes) - minMinutes).toFloat() /
        stepMinutes).roundToInt()).coerceIn(0, count - 1)
    val selectedIndexNow by rememberUpdatedState(selectedIndex)
    val selected = minMinutes + selectedIndex * stepMinutes
    val smoothIndex by animateFloatAsState(
        selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = .83f,
            stiffness = Spring.StiffnessMediumLow),
        label = "Rotación radial de tiempo"
    )
    fun choose(index: Int) {
        val bounded = index.coerceIn(0, count - 1)
        if (bounded != selectedIndexNow) {
            haptic(MotusHapticEvent.TICK)
            MotusUISounds.tick(context)
            latestOnChange(minMinutes + bounded * stepMinutes)
        }
    }

    val height = if (tablet) 490.dp else
        (LocalConfiguration.current.screenHeightDp * .37f).dp.coerceIn(265.dp, 355.dp)
    val radiusDp = if (tablet) 275.dp else height * .53f
    val rightDp = if (tablet) 99.dp else 65.dp
    val centerY = height / 2f
    val pink = MotusVisual.Time
    val valueText = if (selected < 60) "$selected min"
        else if (selected % 60 == 0) "${selected / 60} h"
        else "${selected / 60} h ${selected % 60} min"

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("DESLIZA PARA AJUSTAR",
                color = pal.text.copy(alpha = .52f), fontSize = 10.sp,
                letterSpacing = 1.4.sp, modifier = Modifier.weight(1f))
            Text("15 min / paso", color = pink,
                fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(height).clipToBounds()
                .semantics {
                    contentDescription = "Selector radial de duración. Desliza " +
                        "hacia arriba o abajo para elegir un tiempo."
                    stateDescription = "$selected minutos, $valueText"
                }
                .pointerInput(minMinutes, maxMinutes, stepMinutes) {
                    var remainingDrag = 0f
                    var gestureIndex = 0
                    detectVerticalDragGestures(
                        onDragStart = {
                            gestureIndex = selectedIndexNow
                            remainingDrag = 0f
                        },
                        onVerticalDrag = { change, drag ->
                            change.consume()
                            remainingDrag += drag
                            val threshold = 43.dp.toPx()
                            while (abs(remainingDrag) >= threshold) {
                                val delta = if (remainingDrag < 0f) 1 else -1
                                val next = (gestureIndex + delta).coerceIn(0, count - 1)
                                if (next == gestureIndex) {
                                    remainingDrag = 0f
                                    break
                                }
                                gestureIndex = next
                                haptic(MotusHapticEvent.TICK)
                                latestOnChange(minMinutes + next * stepMinutes)
                                remainingDrag -= if (delta == 1) -threshold else threshold
                            }
                        },
                        onDragEnd = { remainingDrag = 0f }
                    )
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = radiusDp.toPx()
                val right = rightDp.toPx()
                val cy = centerY.toPx()
                fun point(angle: Float): Offset {
                    return Offset(
                        right - radius * (1f - cos(angle)),
                        cy + radius * sin(angle)
                    )
                }
                val path = Path()
                val divisions = 96
                for (i in 0..divisions) {
                    val angle = -1.25f + i * (2.50f / divisions)
                    val pt = point(angle)
                    if (i == 0) path.moveTo(pt.x, pt.y)
                    else path.lineTo(pt.x, pt.y)
                }
                drawPath(path, pal.text.copy(alpha = .12f),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round))
                // A short pink arc and bright marker make the selected time tangible.
                val activePath = Path()
                for (i in 0..24) {
                    val angle = -.15f + i * (.30f / 24)
                    val pt = point(angle)
                    if (i == 0) activePath.moveTo(pt.x, pt.y)
                    else activePath.lineTo(pt.x, pt.y)
                }
                drawPath(activePath, pink.copy(alpha = .83f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(
                    Brush.radialGradient(
                        listOf(pink.copy(alpha = .20f), pink.copy(alpha = 0f)),
                        center = point(0f), radius = 25.dp.toPx()),
                    radius = 25.dp.toPx(), center = point(0f))
                drawCircle(pink, radius = 5.dp.toPx(), center = point(0f))
                drawCircle(Color.White, radius = 2.dp.toPx(), center = point(0f))
            }

            // Tappable, spring-animated time labels follow the same circular rail.
            for (index in 0 until count) {
                val diff = index - smoothIndex
                if (abs(diff) <= 2.6f) {
                    key(index) {
                        val angle = diff * .395f
                        val x = rightDp - radiusDp *
                            (1f - cos(angle).toFloat()) + 16.dp
                        val y = centerY + radiusDp * sin(angle).toFloat() - 30.dp
                        val distance = abs(diff)
                        val focused = index == selectedIndex
                        val alpha = (1f - distance * .22f).coerceIn(.50f, 1f)
                        val item = minMinutes + index * stepMinutes
                        val tileShape = RoundedCornerShape(23.dp)
                        Surface(
                            modifier = Modifier.offset(x = x, y = y)
                                .width(if (tablet) 137.dp else 116.dp)
                                .height(62.dp)
                                .alpha(alpha)
                                .then(if (focused) Modifier.motusTintedGlass(
                                    tint = pink, shape = tileShape,
                                    intensity = .52f
                                ) else Modifier),
                            onClick = {
                                choose(index)
                                latestOnTimeTapped()
                            },
                            shape = tileShape,
                            color = Color.Transparent
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(item.toString(),
                                    color = if (focused) pal.text else pal.text.copy(alpha = .68f),
                                    fontWeight = if (focused) FontWeight.Bold
                                        else FontWeight.Light,
                                    fontSize = if (focused) 39.sp else 26.sp,
                                    textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }

            // Editorial description, positioned beyond the selected arc.
            Column(
                modifier = Modifier.align(Alignment.CenterEnd)
                    .fillMaxWidth(if (tablet) .52f else .43f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("DURACIÓN",
                    color = pink, fontSize = 10.sp,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.SemiBold)
                Text(valueText,
                    fontSize = if (tablet) 29.sp else 24.sp,
                    lineHeight = 30.sp, fontWeight = FontWeight.Bold,
                    color = pal.text, maxLines = 2)
                Text("Opción ${(selectedIndex + 1).toString().padStart(2, '0')} de $count",
                    color = pal.text.copy(alpha = .50f), fontSize = 11.sp)
                Text("Toca una cifra o desliza por la curva.",
                    color = pal.text.copy(alpha = .66f), fontSize = 12.sp,
                    lineHeight = 18.sp, maxLines = 3)
            }
        }

        // Explicit controls are also useful with accessibility services.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center) {
            IconButton(onClick = { choose(selectedIndex - 1) },
                modifier = Modifier.motusTintedGlass(
                    tint = pink, shape = RoundedCornerShape(18.dp),
                    intensity = .36f
                ),
                enabled = selectedIndex > 0) {
                Icon(Icons.Rounded.Remove, contentDescription = "Reducir 15 minutos",
                    tint = if (selectedIndex > 0) pal.text else pal.text.copy(alpha = .27f))
            }
            Text("DE $minMinutes MIN A ${maxMinutes / 60} H",
                modifier = Modifier.weight(1f),
                color = pal.text.copy(alpha = .57f), fontSize = 11.sp,
                textAlign = TextAlign.Center, letterSpacing = 1.3.sp)
            IconButton(onClick = { choose(selectedIndex + 1) },
                modifier = Modifier.motusTintedGlass(
                    tint = pink, shape = RoundedCornerShape(18.dp),
                    intensity = .36f
                ),
                enabled = selectedIndex < count - 1) {
                Icon(Icons.Rounded.Add, contentDescription = "Aumentar 15 minutos",
                    tint = if (selectedIndex < count - 1) pal.text
                        else pal.text.copy(alpha = .27f))
            }
        }
    }
}

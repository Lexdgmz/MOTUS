package com.alexchavarin.motus

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Press response modeled after the liquid-pill reference: compressed then spring rebound. */
@Composable
fun Modifier.liquidClickable(onClick: () -> Unit): Modifier {
    val haptic = rememberMotusHaptic()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f,
        spring(dampingRatio = .52f, stiffness = 360f), label = "liquid press")
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = null, onClick = {
            haptic(MotusHapticEvent.NAVIGATE); onClick()
        })
}

/** Real timer-driven glass sphere; hue and illuminated volume drain with seconds. */
@Composable
fun LiquidRestSphere(seconds: Int, totalSeconds: Int) {
    val progress = (seconds.toFloat() / totalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    val liquid by animateFloatAsState(progress, tween(320), label = "liquid level")
    val transition = rememberInfiniteTransition(label = "sphere movement")
    val phase by transition.animateFloat(0f, 1f,
        infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "energy waves")
    val palette = MotusStyle.current
    Box(Modifier.size(292.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * .40f
            // Outward moving, fading energy rings and sparks.
            repeat(3) { index ->
                val wave = ((phase + index / 3f) % 1f)
                drawCircle(palette.glow.copy(alpha = (1f - wave) * .26f * liquid),
                    radius = r * (1.07f + wave * .32f), center = center,
                    style = Stroke((2f + (1f - wave) * 3f).dp.toPx()))
            }
            repeat(12) { i ->
                val angle = i * PI / 6.0 + phase.toDouble() * .9
                val radius = r * (1.08f + .18f * ((phase + i / 12f) % 1f))
                val p = Offset(center.x + cos(angle).toFloat() * radius.toFloat(),
                    center.y + sin(angle).toFloat() * radius.toFloat())
                drawCircle(palette.glow.copy(alpha = liquid * (.25f + .28f * sin(phase.toDouble() * 2 * PI + i).toFloat().let { kotlin.math.abs(it) })),
                    radius = (2.2f + 2f * liquid).dp.toPx(), center = p)
            }
            drawCircle(Brush.radialGradient(listOf(
                palette.glow.copy(alpha = .32f * liquid + .09f),
                palette.action.copy(alpha = .45f * liquid + .12f),
                Color.White.copy(alpha = .14f),
                palette.bottom.copy(alpha = .42f)),
                center = Offset(center.x - r * .33f, center.y - r * .43f), radius = r * 1.95f),
                radius = r, center = center)
            // Draining colored glass inside the transparent outer sphere.
            drawCircle(Brush.verticalGradient(listOf(
                palette.info.copy(alpha = .13f + .55f * liquid),
                palette.action.copy(alpha = .08f + .31f * liquid),
                Color.Transparent)), radius = r * (.47f + .48f * liquid), center = center)
            drawCircle(Color.White.copy(alpha = .51f), r, center, style = Stroke(1.6.dp.toPx()))
            drawArc(Color.White.copy(alpha = .58f), 199f, 95f, false,
                topLeft = Offset(center.x - r * .90f, center.y - r * .90f),
                size = androidx.compose.ui.geometry.Size(r * 1.8f, r * 1.8f),
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .35f), Color.Transparent),
                center = Offset(center.x - r*.4f, center.y-r*.51f), radius = r * .73f),
                radius = r * .75f, center = Offset(center.x-r*.17f,center.y-r*.14f))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("RECUPERA ENERGÍA", color = palette.text.copy(alpha=.88f), fontSize = 10.sp,
                letterSpacing = 2.sp)
            Spacer(Modifier.height(10.dp))
            Text("%02d:%02d".format(seconds / 60, seconds % 60), color = palette.text,
                fontWeight = FontWeight.Light, fontSize = 56.sp)
            Text("${(100f * liquid).toInt()}%", color = palette.text.copy(alpha = .78f), fontSize = 13.sp)
        }
    }
}

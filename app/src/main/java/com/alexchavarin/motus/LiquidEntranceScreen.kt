package com.alexchavarin.motus

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Sicily splash: preserves the approved minimalist white welcome composition.
 * Five seconds including a 600 ms exit, followed by the existing
 * AnimatedContent fade/slide navigation in MainActivity.
 */
@Composable
fun LiquidEntranceScreen(name: String = "", onEnter: () -> Unit) {
    val enter by rememberUpdatedState(onEnter)
    val loop = rememberInfiniteTransition(label = "Aurora Sicily")
    val left by loop.animateColor(
        initialValue = Color(0xFFED91C5), targetValue = Color(0xFF9C94E7),
        animationSpec = infiniteRepeatable(tween(2550), RepeatMode.Reverse),
        label = "Azul Sicily")
    val center by loop.animateColor(
        initialValue = Color(0xFFB8DDF6), targetValue = Color(0xFFB9E6C9),
        animationSpec = infiniteRepeatable(tween(3100), RepeatMode.Reverse),
        label = "Luz Sicily")
    val right by loop.animateColor(
        initialValue = Color(0xFFFFC49B), targetValue = Color(0xFFF5B8D6),
        animationSpec = infiniteRepeatable(tween(2850), RepeatMode.Reverse),
        label = "Dorado Sicily")
    val rotation by loop.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "Carga MOTUS")
    var departing by remember { mutableStateOf(false) }
    val fade by animateFloatAsState(if (departing) 0f else 1f,
        animationSpec = tween(600, easing = FastOutSlowInEasing), label = "Salida bienvenida")
    val rise by animateFloatAsState(if (departing) -25f else 0f,
        animationSpec = tween(600, easing = FastOutSlowInEasing), label = "Transición vertical")
    LaunchedEffect(Unit) {
        delay(4400L)
        departing = true
        delay(600L)
        enter()
    }
    val isShort = LocalConfiguration.current.screenHeightDp < 640
    val firstName = name.trim().substringBefore(" ").take(24)
    val greeting = "Bienvenido," + if (firstName.isBlank()) "" else "\n$firstName"

    Box(Modifier.fillMaxSize().background(Color.White)) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Color.White)
            val radius = size.width * 1.32f
            val bloomHeight = size.height * .82f
            val glows = listOf(
                Triple(left, Offset(size.width * .05f, bloomHeight), .96f),
                Triple(center, Offset(size.width * .46f, bloomHeight * .96f), .88f),
                Triple(right, Offset(size.width * .99f, bloomHeight * .98f), .95f)
            )
            glows.forEach { (tint, point, power) ->
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to tint.copy(alpha = power),
                        .38f to tint.copy(alpha = power * .64f),
                        .75f to tint.copy(alpha = power * .16f),
                        1f to Color.Transparent,
                        center = point, radius = radius
                    ), center = point, radius = radius
                )
            }
        }
        Text("MOTUS", color = Color.Black,
            fontSize = 24.sp, letterSpacing = 2.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.TopStart)
                .statusBarsPadding().padding(start = 35.dp, top = 34.dp)
                .graphicsLayer { alpha = fade; translationY = rise })
        Text(greeting,
            fontSize = if (isShort) 37.sp else 44.sp,
            lineHeight = if (isShort) 45.sp else 54.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF090B0D),
            modifier = Modifier.align(Alignment.CenterStart)
                .offset(y = if (isShort) (-58).dp else (-65).dp)
                .padding(start = 35.dp, end = 20.dp)
                .graphicsLayer { alpha = fade; translationY = rise })
        Canvas(Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
            .padding(bottom = if (isShort) 31.dp else 48.dp).size(36.dp)
            .graphicsLayer { alpha = fade }) {
            drawArc(Color(0xFF101820), rotation, 268f, false,
                style = Stroke(width = 2.35.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

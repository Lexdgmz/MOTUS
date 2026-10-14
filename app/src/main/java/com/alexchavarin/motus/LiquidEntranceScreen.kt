package com.alexchavarin.motus

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Welcome 5.1.5, adapted from the user-approved white / vivid lime reference.
 * Pure animated Compose; no artificial loading loop, no startup delay beyond
 * the existing three seconds, and no accidental second navigation event.
 */
@Composable
fun LiquidEntranceScreen(
    name: String = "",
    onEnter: () -> Unit
) {
    val enter by rememberUpdatedState(onEnter)
    var appeared by remember { mutableStateOf(false) }
    val opacity by animateFloatAsState(
        if (appeared) 1f else 0f,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "Aparece bienvenida"
    )
    val loop = rememberInfiniteTransition(label = "Carga visual MOTUS")
    val rotation by loop.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(1350, easing = androidx.compose.animation.core.LinearEasing),
            RepeatMode.Restart
        ), label = "Anillo de carga"
    )
    LaunchedEffect(Unit) {
        appeared = true
        delay(3000L)
        enter()
    }
    val short = LocalConfiguration.current.screenHeightDp < 640
    val titleName = name.trim().ifEmpty { "MOTUS" }
        .substringBefore(" ").take(24)
    Box(Modifier.fillMaxSize().background(Color.White)) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.White,
                    .38f to Color.White,
                    .57f to Color(0xFFFFFEF1),
                    .73f to Color(0xFFF7FFA0),
                    .90f to Color(0xFFDFFF31),
                    1f to Color(0xFFBEFF00)
                )
            )
            drawCircle(
                Brush.radialGradient(
                    0f to Color(0xFFDCFF00).copy(alpha = .54f),
                    1f to Color.Transparent,
                    center = Offset(size.width * .52f, size.height * .91f),
                    radius = size.width * .96f
                ),
                radius = size.width * .96f,
                center = Offset(size.width * .52f, size.height * .91f)
            )
        }
        Text(
            text = "Welcome,\n" + titleName,
            color = Color(0xFF090B0D),
            modifier = Modifier.align(Alignment.CenterStart)
                .padding(start = 35.dp, end = 24.dp, bottom = if (short) 95.dp else 150.dp)
                .graphicsLayer { alpha = opacity },
            fontSize = if (short) 35.sp else 43.sp,
            lineHeight = if (short) 44.sp else 54.sp,
            fontWeight = FontWeight.Bold
        )
        Canvas(
            modifier = Modifier.align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (short) 32.dp else 51.dp)
                .size(37.dp)
        ) {
            drawArc(
                color = Color(0xFF151515),
                startAngle = rotation,
                sweepAngle = 264f,
                useCenter = false,
                style = Stroke(width = 2.3.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

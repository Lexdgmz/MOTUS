package com.alexchavarin.motus

import androidx.compose.animation.core.*
import androidx.compose.animation.animateColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** MOTUS 6.0: living Aurora welcome, official mark, Spanish salutation. */
@Composable
fun LiquidEntranceScreen(name: String = "", onEnter: () -> Unit) {
    val enter by rememberUpdatedState(onEnter)
    var appeared by remember { mutableStateOf(false) }
    val opacity by animateFloatAsState(if (appeared) 1f else 0f,
        animationSpec = tween(650, easing = FastOutSlowInEasing), label = "Aparecer")
    val loop = rememberInfiniteTransition(label = "Aurora viva")
    val glowA by loop.animateColor(
        initialValue = Color(0xFFFFD9E9), targetValue = Color(0xFFBBEAFF),
        animationSpec = infiniteRepeatable(tween(2800), RepeatMode.Reverse),
        label = "Color de aurora uno")
    val glowB by loop.animateColor(
        initialValue = Color(0xFFE4D5FF), targetValue = Color(0xFFD9FFB6),
        animationSpec = infiniteRepeatable(tween(3800), RepeatMode.Reverse),
        label = "Color de aurora dos")
    val glowC by loop.animateColor(
        initialValue = Color(0xFFFFE7AC), targetValue = Color(0xFFFFC5D6),
        animationSpec = infiniteRepeatable(tween(3400), RepeatMode.Reverse),
        label = "Color de aurora tres")
    val rotation by loop.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
        label = "Anillo")
    LaunchedEffect(Unit) {
        appeared = true
        delay(3000)
        enter()
    }
    val short = LocalConfiguration.current.screenHeightDp < 640
    val firstName = name.trim().substringBefore(" ").take(24)
    Box(Modifier.fillMaxSize().background(Color(0xFFFFFAFD))) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFFFFFAFD), glowA, glowB, glowC)))
            val radius = size.width * 1.02f
            drawCircle(Brush.radialGradient(
                listOf(glowB.copy(alpha = .79f), Color.Transparent),
                center = Offset(size.width * .1f, size.height * .28f), radius = radius
            ), radius = radius, center = Offset(size.width * .1f, size.height * .28f))
            drawCircle(Brush.radialGradient(
                listOf(glowC.copy(alpha = .68f), Color.Transparent),
                center = Offset(size.width * .85f, size.height * .81f), radius = radius
            ), radius = radius, center = Offset(size.width * .85f, size.height * .81f))
        }
        Column(Modifier.align(Alignment.Center)
            .padding(horizontal = 26.dp).graphicsLayer { alpha = opacity },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (short) 19.dp else 27.dp)) {
            Image(painterResource(R.drawable.motus_icon),
                contentDescription = "Logo de MOTUS",
                modifier = Modifier.size(if (short) 110.dp else 146.dp),
                contentScale = ContentScale.Fit)
            Text("Bienvenido," + if (firstName.isEmpty()) "" else "\n$firstName",
                color = Color(0xFF191A25), textAlign = TextAlign.Center,
                fontSize = if (short) 33.sp else 40.sp,
                lineHeight = if (short) 41.sp else 49.sp,
                fontWeight = FontWeight.Bold)
            Text("Tu movimiento, tu bienestar.",
                color = Color(0xFF494C61), fontSize = 13.sp,
                letterSpacing = .7.sp, textAlign = TextAlign.Center)
        }
        Canvas(Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
            .padding(bottom = if (short) 30.dp else 49.dp).size(34.dp)) {
            drawArc(Color(0xFF30354A), rotation, 268f, false,
                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

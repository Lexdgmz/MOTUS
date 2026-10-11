package com.alexchavarin.motus

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Accessible, reliable slide-up entrance. No complex liquid-mesh simulation. */
@Composable
fun LiquidEntranceScreen(onEnter: () -> Unit) {
    var pull by remember { mutableFloatStateOf(0f) }
    var opening by remember { mutableStateOf(false) }
    val onEnterLatest by rememberUpdatedState(onEnter)
    val movingLight = rememberInfiniteTransition(label = "Reflejo del oro")
    val shine by movingLight.animateFloat(
        initialValue = -90f, targetValue = 165f,
        animationSpec = infiniteRepeatable(
            animation = tween(5000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "Oro champagne"
    )
    LaunchedEffect(opening) {
        if (opening) {
            delay(460)
            onEnterLatest()
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val heightPx = constraints.maxHeight.toFloat()
        val threshold = heightPx * .25f
        val maxPull = heightPx * .58f
        val slideY by animateFloatAsState(
            targetValue = if (opening) maxPull else pull,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            ), label = "Tarjeta deslizable"
        )
        val ready = pull >= threshold
        val gold = Brush.linearGradient(
            listOf(Color(0xFF795632), Color(0xFFC99E5B),
                Color(0xFFFFF7D9), Color(0xFFBB8745), Color(0xFF82572D)),
            start = Offset(shine, 0f),
            end = Offset(430f + shine, 65f)
        )
        Image(painter = painterResource(R.drawable.welcome_embossed),
            contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding()
                .padding(top = 48.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("MOTUS", fontSize = 52.sp, letterSpacing = 5.sp,
                fontWeight = FontWeight.Light,
                style = TextStyle(brush = gold,
                    shadow = Shadow(Color(0x44795731), Offset(0f, 2f), 4f)))
            Spacer(Modifier.height(12.dp))
            Text("Bienvenido", color = Color(0xFF56565A),
                fontSize = 21.sp, fontWeight = FontWeight.Light)
        }
        val sheetShape = RoundedCornerShape(38.dp)
        Column(
            modifier = Modifier.align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .fillMaxWidth().height(205.dp)
                .graphicsLayer { translationY = -slideY }
                .pointerInput(opening, threshold, maxPull) {
                    if (!opening) detectVerticalDragGestures(
                        onVerticalDrag = { change, dy ->
                            change.consume()
                            pull = (pull - dy).coerceIn(0f, maxPull)
                        },
                        onDragEnd = {
                            if (pull >= threshold) opening = true else pull = 0f
                        },
                        onDragCancel = { pull = 0f }
                    )
                }
                .shadow(13.dp, sheetShape)
                .clip(sheetShape)
                .background(Brush.verticalGradient(
                    listOf(Color(0xD9FFFFFF), Color(0xACEDF0F5), Color(0x9AD1D8E5))))
                .border(1.2.dp, Color(0xEFFFFFFF), sheetShape)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("↑", fontSize = 39.sp, color = Color(0xFF7D6546))
            Spacer(Modifier.height(8.dp))
            Text(if (ready) "Suelta para comenzar" else "Desliza para comenzar",
                fontSize = 19.sp, color = Color(0xFF343947),
                fontWeight = FontWeight.Medium)
        }
    }
}

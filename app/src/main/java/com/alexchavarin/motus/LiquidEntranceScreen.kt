package com.alexchavarin.motus

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * MOTUS Alpha 4.4.3. White, shared phone/tablet welcome.
 * No taps, permissions, video playback, network requests or audio sessions.
 * The host screen transition begins 3000ms after composition.
 */
@Composable
fun LiquidEntranceScreen(onEnter: () -> Unit) {
    val enter by rememberUpdatedState(onEnter)
    var appeared by remember { mutableStateOf(false) }
    val opacity by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(650, easing = FastOutSlowInEasing), label = "MOTUS fade")
    val logoScale by animateFloatAsState(
        targetValue = if (appeared) 1f else .92f,
        animationSpec = tween(780, easing = FastOutSlowInEasing), label = "MOTUS logo")
    LaunchedEffect(Unit) {
        appeared = true
        delay(3_000L)
        enter()
    }
    val compact = LocalConfiguration.current.screenHeightDp < 620
    val iconSize = if (compact) 116.dp else 146.dp
    Box(
        Modifier.fillMaxSize().background(Color.White)
            .statusBarsPadding().navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center).alpha(opacity)
                .graphicsLayer { scaleX = logoScale; scaleY = logoScale },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val iconShape = RoundedCornerShape(if (compact) 30.dp else 38.dp)
            Box(
                Modifier.size(iconSize)
                    .shadow(13.dp, iconShape, ambientColor = Color(0x29FF8B47),
                        spotColor = Color(0x28FF914E))
                    .clip(iconShape)
                    .background(Color(0xFFFFFBF8))
                    .border(1.dp, Color(0xFFFFEFE4), iconShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.motus_brand_mark),
                    contentDescription = "Símbolo de MOTUS",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
            Spacer(Modifier.height(28.dp))
            Text(
                "MOTUS", fontFamily = FontFamily.SansSerif,
                fontSize = if (compact) 34.sp else 39.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 5.sp,
                color = MotusVisual.Ink
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Bienvenido", fontFamily = FontFamily.SansSerif,
                fontSize = if (compact) 18.sp else 22.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 1.7.sp,
                color = MotusVisual.Graphite
            )
        }
        Row(
            Modifier.align(Alignment.BottomCenter)
                .padding(bottom = if (compact) 24.dp else 35.dp)
                .alpha(opacity),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(MotusVisual.Orange, Color(0xFFFFA24C), Color(0xFFFFD3A8)).forEach {
                Box(Modifier.size(6.dp).clip(CircleShape).background(it))
            }
        }
    }
}

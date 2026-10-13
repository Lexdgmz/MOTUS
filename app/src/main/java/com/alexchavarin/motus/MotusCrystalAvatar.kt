package com.alexchavarin.motus

import android.graphics.BitmapFactory
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import java.io.File

/**
 * A single prominent crystal portrait shared by phone and tablet.
 * Center of the portrait stays sharp; the effects live on separate lightweight
 * Compose layers. The photo keeps using the user-approved crop in avatar.jpg.
 */
@Composable
fun MotusCrystalAvatar(
    tablet: Boolean,
    onProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val file = File(context.filesDir, "avatar.jpg")
    val portrait = remember(file.path, file.lastModified()) {
        runCatching { BitmapFactory.decodeFile(file.path) }.getOrNull()
    }
    val haptic = rememberMotusHaptic()
    val diameter = if (tablet) 196.dp else 166.dp
    val shine = rememberInfiniteTransition(label = "Crystal Health avatar")
    val sweep by shine.animateFloat(
        initialValue = .12f, targetValue = .30f,
        animationSpec = infiniteRepeatable(tween(4500), RepeatMode.Reverse),
        label = "Luz sutil de la esfera"
    )
    Box(
        modifier = modifier.fillMaxWidth().height(diameter + 26.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(diameter + 23.dp).background(
            Brush.radialGradient(listOf(
                MotusVisual.Heart.copy(alpha = .10f),
                MotusVisual.AuroraLilac.copy(alpha = .15f),
                Color.Transparent
            )), CircleShape))
        Surface(
            onClick = { haptic(MotusHapticEvent.NAVIGATE); onProfile() },
            modifier = Modifier.size(diameter),
            shape = CircleShape,
            color = Color.White.copy(alpha = .16f),
            shadowElevation = if (tablet) 9.dp else 7.dp,
            border = BorderStroke(2.dp, Brush.sweepGradient(listOf(
                Color.White.copy(alpha = .88f),
                MotusVisual.AuroraSky.copy(alpha = .70f),
                MotusVisual.Heart.copy(alpha = .30f),
                Color.White.copy(alpha = .90f),
                MotusVisual.AuroraLilac.copy(alpha = .60f),
                Color.White.copy(alpha = .88f)
            )))
        ) {
            Box(Modifier.fillMaxSize().padding(8.dp).clip(CircleShape)) {
                if (portrait != null) {
                    Image(
                        bitmap = portrait.asImageBitmap(),
                        contentDescription = "Abrir y editar mi fotografía",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.motus_heart_launcher),
                        contentDescription = "Abrir perfil y añadir mi fotografía",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                Box(Modifier.fillMaxSize().background(
                    Brush.linearGradient(listOf(
                        Color.White.copy(alpha = sweep),
                        Color.Transparent,
                        MotusVisual.AuroraSky.copy(alpha = .05f),
                        Color.White.copy(alpha = .10f)
                    ))
                ))
                Box(Modifier.fillMaxWidth(.67f).height(36.dp)
                    .align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(
                        Color.White.copy(alpha = .24f),
                        Color.Transparent
                    )), CircleShape))
            }
        }
    }
}

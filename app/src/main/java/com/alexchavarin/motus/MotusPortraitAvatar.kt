package com.alexchavarin.motus

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File

/** A rectangular profile photo fading into the header, not a small circle. */
@Composable
fun MotusPortraitAvatar(tablet: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val file = File(context.filesDir, "avatar.jpg")
    val bitmap = remember(file.path, file.lastModified()) {
        runCatching { BitmapFactory.decodeFile(file.path) }.getOrNull()
    }
    val haptic = rememberMotusHaptic()
    Box(Modifier.size(if (tablet) 132.dp else 96.dp, if (tablet) 110.dp else 90.dp)
        .clickable {
            haptic(MotusHapticEvent.NAVIGATE)
            onClick()
        }, contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(bitmap.asImageBitmap(), "Abrir mi perfil", Modifier.matchParentSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    // Two intersecting alpha masks fade ALL four sides and corners.
                    // The central face stays crisp; only the outer 12–16% softens.
                    drawRect(Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            .15f to Color.White,
                            .85f to Color.White,
                            1f to Color.Transparent)),
                        blendMode = BlendMode.DstIn)
                    drawRect(Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            .14f to Color.White,
                            .84f to Color.White,
                            1f to Color.Transparent)),
                        blendMode = BlendMode.DstIn)
                }, contentScale = ContentScale.Crop)
        } else {
            Box(Modifier.size(if (tablet) 70.dp else 60.dp)
                .background(MotusVisual.SoftAmber, RoundedCornerShape(21.dp)),
                contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.AccountCircle, "Mi perfil",
                    Modifier.size(if (tablet) 36.dp else 31.dp),
                    tint = MotusVisual.Orange)
            }
        }
    }
}

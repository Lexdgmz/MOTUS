package com.alexchavarin.motus

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

/** Wide personal cover: portrait blends into the interface at the edges. */
@Composable
internal fun MotusProfileShowcase(profile: FitnessProfile, onEdit: () -> Unit) {
    val ctx = LocalContext.current
    val photo = remember { File(ctx.filesDir, "avatar.jpg") }
    val bitmap = remember(photo.lastModified()) {
        runCatching { BitmapFactory.decodeFile(photo.path) }.getOrNull()
    }
    val haptic = rememberMotusHaptic()
    val shape = RoundedCornerShape(29.dp)
    Surface(onClick = {
        haptic(MotusHapticEvent.NAVIGATE)
        onEdit()
    }, shape = shape, color = Color(0xFFB0D8E0),
        border = BorderStroke(1.dp, Color.White.copy(alpha = .5f)),
        modifier = Modifier.fillMaxWidth().height(285.dp)) {
        Box(Modifier.fillMaxSize().clip(shape)
            .background(Brush.linearGradient(listOf(
                Color(0xFF8CBFD6), Color(0xFFCAC8FA),
                Color(0xFFFFD6E0), Color(0xFFF2DFC4)
            )))) {
            if (bitmap != null) {
                Image(bitmap.asImageBitmap(), contentDescription = "Retrato de tu perfil",
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(Brush.verticalGradient(
                                0f to Color.Black, .48f to Color.Black,
                                1f to Color.Transparent), blendMode = BlendMode.DstIn)
                            drawRect(Brush.horizontalGradient(
                                0f to Color.Transparent, .14f to Color.Black,
                                .86f to Color.Black, 1f to Color.Transparent),
                                blendMode = BlendMode.DstIn)
                        })
            } else {
                Icon(Icons.Rounded.Person, "Agrega tu fotografía",
                    modifier = Modifier.align(Alignment.Center).size(98.dp),
                    tint = Color.White.copy(alpha = .75f))
            }
            Box(Modifier.fillMaxWidth().height(148.dp).align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(
                    Color.Transparent, Color(0xCD172239)))))
            Column(Modifier.align(Alignment.BottomStart).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("TU HISTORIA EN MOVIMIENTO", color = Color.White.copy(alpha = .9f),
                    fontSize = 10.sp, letterSpacing = 1.8.sp)
                Text(profile.name.ifBlank { "Tu perfil" }, color = Color.White,
                    fontSize = 30.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text("Toca tu retrato para editar tu información.",
                    color = Color.White.copy(alpha = .88f), fontSize = 12.sp)
            }
        }
    }
}

package com.alexchavarin.motus

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

/**
 * The editorial photo card approved for 5.0.1.
 * Unlike the crystal orb, it has a rectangular portrait softened into a warm
 * gradient. A tap navigates to the actual profile overview.
 */
@Composable
fun MotusProfileHero(
    profile: FitnessProfile,
    modifier: Modifier = Modifier,
    detailed: Boolean = false,
    tablet: Boolean = false,
    onClick: () -> Unit
) {
    val ctx = LocalContext.current
    val imageFile = File(ctx.filesDir, "avatar.jpg")
    val bitmap = remember(imageFile.path, imageFile.lastModified()) {
        runCatching { BitmapFactory.decodeFile(imageFile.path) }.getOrNull()
    }
    val haptic = rememberMotusHaptic()
    val pal = MotusStyle.current
    val shape = RoundedCornerShape(if (tablet) 30.dp else 27.dp)
    val cardHeight = if (tablet) 246.dp else if (detailed) 208.dp else 226.dp
    val title = profile.name.ifBlank { "Tu perfil" }
    Surface(
        onClick = { haptic(MotusHapticEvent.NAVIGATE); onClick() },
        modifier = modifier.fillMaxWidth().height(cardHeight),
        shape = shape,
        color = if (pal.lightStatusIcons) Color(0xFFFFEBC8) else pal.middle,
        shadowElevation = if (pal.lightStatusIcons) 5.dp else 0.dp,
        border = BorderStroke(1.dp, Color.White.copy(alpha = .47f))
    ) {
        Box(Modifier.fillMaxSize().clip(shape)) {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(
                Color(0xFF9D6D48), Color(0xFFF6B24C),
                Color(0xFFFFE2A7), Color(0xFF9DC6D5)
            ))))
            // Portrait is a full-height right-side editorial crop, softened from
            // the left and bottom without blurring the face.
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Fotografía del perfil",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxHeight().fillMaxWidth(if (detailed) .55f else .64f)
                        .align(Alignment.CenterEnd)
                )
                Box(Modifier.fillMaxHeight().fillMaxWidth(.76f)
                    .align(Alignment.CenterStart)
                    .background(Brush.horizontalGradient(listOf(
                        Color(0xFFA36F49).copy(alpha = .93f),
                        Color(0xFFD99A45).copy(alpha = .86f),
                        Color(0xFFF6B85C).copy(alpha = .45f),
                        Color.Transparent))))
                Box(Modifier.fillMaxWidth(.65f).height(52.dp).align(Alignment.BottomEnd)
                    .background(Brush.verticalGradient(listOf(Color.Transparent,
                        Color(0xFFF6B85C).copy(alpha = .55f)))))
            } else {
                Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(.40f)
                    .fillMaxHeight(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Person, "Añadir retrato",
                        modifier = Modifier.size(90.dp), tint = Color.White.copy(alpha = .76f))
                }
            }
            Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(if (detailed) .55f else .62f)
                .padding(start = 19.dp, end = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (detailed) "TU PERFIL" else "HOLA",
                    color = Color.White.copy(alpha = .91f), fontSize = 11.sp,
                    letterSpacing = 2.8.sp, fontWeight = FontWeight.Medium)
                Text(title, color = Color.White, fontWeight = FontWeight.Bold,
                    fontSize = if (title.length > 15) 25.sp else 32.sp, lineHeight = 33.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(if (detailed) "En movimiento hacia una vida más saludable."
                    else "Cada movimiento cuenta. Sigue construyendo tu bienestar.",
                    color = Color.White.copy(alpha = .96f), fontSize = 12.sp,
                    lineHeight = 17.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (!detailed) {
                    Surface(color = Color.White.copy(alpha = .91f),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.padding(top = 3.dp)) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("Ver tu perfil", color = Color(0xFF6F4225),
                                fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(5.dp))
                            Icon(Icons.Rounded.ArrowForward, null,
                                modifier = Modifier.size(15.dp), tint = Color(0xFF6F4225))
                        }
                    }
                }
            }
        }
    }
}

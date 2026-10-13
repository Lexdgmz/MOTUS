package com.alexchavarin.motus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Full-bleed cover-screen player. The artwork is the page, not an embedded widget.
 * Controls the user's authorized Android media sessions, not a mock player.
 */
@Composable
fun MotusCoverMusicFullScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val haptic = rememberMotusHaptic()
    var authorized by remember { mutableStateOf(MotusMedia.granted(ctx)) }
    var current by remember { mutableStateOf<NowPlaying?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            authorized = MotusMedia.granted(ctx)
            current = if (authorized) MotusMedia.current(ctx) else null
            delay(1300L)
        }
    }
    BackHandler { onBack() }
    Box(Modifier.fillMaxSize().background(MotusVisual.Ink)) {
        current?.cover?.let { artwork ->
            Image(artwork.asImageBitmap(), "Portada del álbum", Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
            Color.Black.copy(alpha = .54f), Color.Black.copy(alpha = .18f),
            Color.Black.copy(alpha = .83f)))))
        Column(Modifier.fillMaxSize().safeDrawingPadding()
            .padding(horizontal = 15.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { haptic(MotusHapticEvent.NAVIGATE); onBack() },
                    modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.ArrowBack, "Volver a MOTUS", tint = Color.White)
                }
                Spacer(Modifier.width(5.dp))
                Text("MOTUS MÚSICA", color = Color.White,
                    fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                Icon(Icons.Rounded.GraphicEq, null, tint = Color.White,
                    modifier = Modifier.size(23.dp))
            }
            Spacer(Modifier.weight(1f))
            if (!authorized) {
                Text("Activa los controles multimedia", color = Color.White,
                    fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                Text("Concede acceso a las sesiones multimedia para controlar tu música.",
                    color = Color.White.copy(alpha = .84f), fontSize = 12.sp)
                Button(onClick = { MotusMedia.askAccess(ctx) },
                    colors = ButtonDefaults.buttonColors(containerColor = MotusVisual.Orange)) {
                    Text("Permitir controles")
                }
            } else if (current == null) {
                Icon(Icons.Rounded.MusicNote, null, tint = Color.White,
                    modifier = Modifier.size(46.dp))
                Text("Tu música aparecerá aquí", color = Color.White,
                    fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Text("Inicia Spotify, YouTube Music u otro reproductor compatible.",
                    color = Color.White.copy(alpha = .8f), fontSize = 12.sp)
            } else {
                Text(current!!.title, color = Color.White, fontSize = 20.sp,
                    fontWeight = FontWeight.Bold, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                Text(current!!.artist, color = Color.White.copy(alpha = .83f),
                    fontSize = 13.sp, maxLines = 1)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly) {
                    IconButton(onClick = {
                        haptic(MotusHapticEvent.TICK); MotusMedia.previous(ctx)
                    }, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, "Anterior", tint = Color.White,
                            modifier = Modifier.size(35.dp))
                    }
                    Surface(onClick = {
                        haptic(MotusHapticEvent.SELECT); MotusMedia.toggle(ctx)
                    }, shape = CircleShape, color = Color.White,
                        modifier = Modifier.size(58.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(if (current!!.isPlaying) Icons.Rounded.Pause
                                else Icons.Rounded.PlayArrow, "Reproducir o pausar",
                                tint = MotusVisual.Ink, modifier = Modifier.size(32.dp))
                        }
                    }
                    IconButton(onClick = {
                        haptic(MotusHapticEvent.TICK); MotusMedia.next(ctx)
                    }, modifier = Modifier.size(52.dp)) {
                        Icon(Icons.Rounded.SkipNext, "Siguiente", tint = Color.White,
                            modifier = Modifier.size(35.dp))
                    }
                }
                TextButton(onClick = { MotusMedia.openSource(ctx) },
                    modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Abrir reproductor ↗", color = Color.White,
                        fontSize = 11.sp)
                }
            }
        }
    }
}

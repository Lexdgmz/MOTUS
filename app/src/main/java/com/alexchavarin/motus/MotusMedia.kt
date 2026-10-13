package com.alexchavarin.motus

import android.graphics.Bitmap
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import android.service.notification.NotificationListenerService
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** System-approved notification listener gives access to active media sessions. */
class MotusNotificationListener : NotificationListenerService()

data class NowPlaying(val title: String, val artist: String, val isPlaying: Boolean, val cover: Bitmap?, val packageName: String)

object MotusMedia {
    fun granted(context: Context): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    private fun controllers(context: Context): List<MediaController> = runCatching {
        val service = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        service.getActiveSessions(ComponentName(context, MotusNotificationListener::class.java))
    }.getOrDefault(emptyList())

    private fun active(context: Context): MediaController? =
        controllers(context).firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers(context).firstOrNull { it.metadata != null }

    fun current(context: Context): NowPlaying? = active(context)?.let { c ->
        val metadata = c.metadata
        NowPlaying(metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
            .ifBlank { "Reproducción multimedia" },
            metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
                .ifBlank { c.packageName },
            c.playbackState?.state == PlaybackState.STATE_PLAYING,
            metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON),
            c.packageName)
    }
    fun openSource(context: Context) {
        val controller = active(context) ?: return
        runCatching {
            controller.sessionActivity?.send()
                ?: context.packageManager.getLaunchIntentForPackage(controller.packageName)?.let {
                    context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
        }
    }
    fun previous(context: Context) { runCatching { active(context)?.transportControls?.skipToPrevious() } }
    fun toggle(context: Context) { runCatching {
        active(context)?.let {
            if (it.playbackState?.state == PlaybackState.STATE_PLAYING) it.transportControls.pause()
            else it.transportControls.play()
        }
    } }
    fun next(context: Context) { runCatching { active(context)?.transportControls?.skipToNext() } }
    fun askAccess(context: Context) {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

@Composable
fun MotusMusicPlayer(compact: Boolean = false) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptic = rememberMotusHaptic()
    var authorized by remember { mutableStateOf(MotusMedia.granted(context)) }
    var playing by remember { mutableStateOf<NowPlaying?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            authorized = MotusMedia.granted(context)
            playing = if (authorized) MotusMedia.current(context) else null
            delay(1500L)
        }
    }
    // Keep the cover sharp: no background blur, colour gradients or opaque veil.
    val albumVisible = playing?.cover != null
    val white = if (albumVisible) Color.White else MotusStyle.current.text
    Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(27.dp),
        color = MotusStyle.current.glass.copy(alpha = if (MotusStyle.current.lightStatusIcons) 1f else .13f),
        border = BorderStroke(1.dp, MotusStyle.current.glassEdge.copy(alpha = .48f))) {
        Box(Modifier.fillMaxWidth()) {
            val artwork = playing?.cover
            if (artwork != null) {
                Image(artwork.asImageBitmap(), "Portada nítida del álbum. Toca para abrir la aplicación musical.",
                    Modifier.matchParentSize().clickable { MotusMedia.openSource(context) },
                    contentScale = ContentScale.Crop)
            }
        Column(Modifier.fillMaxWidth()
            .padding(if (compact) 12.dp else 16.dp)
            .background(if (albumVisible) Color.Black.copy(alpha = .63f) else Color.Transparent,
                RoundedCornerShape(19.dp))
            .padding(if (albumVisible) 11.dp else 0.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.MusicNote, null, tint = MotusStyle.current.info)
                Spacer(Modifier.width(9.dp))
                Text("TU MÚSICA", color = white, fontSize = 12.sp, letterSpacing = 1.sp)
            }
            if (!authorized) {
                Text("El permiso permite acceso a notificaciones del teléfono; MOTUS sólo consulta las sesiones multimedia.",
                    color = white.copy(alpha = .86f), fontSize = 12.sp)
                TextButton(onClick = { MotusMedia.askAccess(context) }) {
                    Text("Permitir controles multimedia →", color = white)
                }
            } else if (playing == null) {
                Text("Abre Spotify, YouTube Music u otro reproductor compatible.",
                    color = white.copy(alpha = .82f), fontSize = 12.sp)
            } else {
                Text(playing!!.title, color = white, fontSize = 16.sp, maxLines = 1)
                Text(playing!!.artist, color = white.copy(alpha = .74f), fontSize = 12.sp, maxLines = 1)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { haptic(MotusHapticEvent.TICK); MotusMedia.previous(context) }) {
                        Icon(Icons.Default.SkipPrevious, "Anterior", tint = white)
                    }
                    Surface(shape = CircleShape, color = white) {
                        IconButton(onClick = { haptic(MotusHapticEvent.SELECT); MotusMedia.toggle(context) }) {
                            Icon(if (playing!!.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                "Reproducir o pausar", tint = Color(0xFF111318))
                        }
                    }
                    IconButton(onClick = { haptic(MotusHapticEvent.TICK); MotusMedia.next(context) }) {
                        Icon(Icons.Default.SkipNext, "Siguiente", tint = white)
                    }
                }
            }
        }
        }
    }
}

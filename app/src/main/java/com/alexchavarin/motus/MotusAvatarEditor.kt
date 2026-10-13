package com.alexchavarin.motus

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.graphics.ImageDecoder
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.io.File
import kotlin.math.max

/** Editable square portrait. Preserves the original source for future re-framing. */
object MotusAvatarEditor {
    fun loadSource(file: File): Bitmap? {
        if (!file.exists()) return null
        return runCatching {
            if (Build.VERSION.SDK_INT >= 28) {
                val source = ImageDecoder.createSource(file)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val sample = (max(info.size.width, info.size.height) / 2048).coerceAtLeast(1)
                    decoder.setTargetSampleSize(sample)
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.path, opts)
                val sample = (max(opts.outWidth, opts.outHeight) / 2048).coerceAtLeast(1)
                BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply {
                    inSampleSize = sample
                })
            }
        }.getOrNull()
    }

    fun crop(source: Bitmap, zoom: Float, pan: Offset, viewportPx: Float): Bitmap {
        val edge = 640
        val target = Bitmap.createBitmap(edge, edge, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(target)
        canvas.drawColor(android.graphics.Color.WHITE)
        val scale = max(edge.toFloat() / source.width, edge.toFloat() / source.height) * zoom
        val x = edge / 2f - source.width * scale / 2f +
            pan.x * (edge / viewportPx.coerceAtLeast(1f))
        val y = edge / 2f - source.height * scale / 2f +
            pan.y * (edge / viewportPx.coerceAtLeast(1f))
        val bounds = RectF(x, y, x + source.width * scale, y + source.height * scale)
        canvas.drawBitmap(source, null, bounds, Paint(Paint.FILTER_BITMAP_FLAG))
        return target
    }
}

@Composable
fun MotusAvatarCropDialog(bitmap: Bitmap, onDismiss: () -> Unit, onSave: (Bitmap) -> Unit) {
    val pal = MotusStyle.current
    var zoom by remember(bitmap) { mutableFloatStateOf(1f) }
    var pan by remember(bitmap) { mutableStateOf(Offset.Zero) }
    var previewPx by remember { mutableFloatStateOf(1f) }
    val haptic = rememberMotusHaptic()
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp),
            color = if (pal.lightStatusIcons) Color.White else pal.middle,
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Text("Encuadra tu fotografía", color = pal.text,
                    fontWeight = FontWeight.Bold, fontSize = 21.sp)
                Text("Desliza para centrar el rostro. Pellizca para acercar o alejar.",
                    color = pal.text.copy(alpha = .68f), fontSize = 12.sp)
                BoxWithConstraints(
                    Modifier.fillMaxWidth().aspectRatio(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(MotusVisual.SoftMist)
                ) {
                    val density = LocalDensity.current
                    val side = with(density) { maxWidth.toPx() }
                    previewPx = side
                    val baseScale = max(side / bitmap.width, side / bitmap.height)
                    val maxX = ((bitmap.width * baseScale * zoom - side) / 2f).coerceAtLeast(0f)
                    val maxY = ((bitmap.height * baseScale * zoom - side) / 2f).coerceAtLeast(0f)
                    androidx.compose.foundation.Image(
                        bitmap = bitmap.asImageBitmap(), contentDescription = "Vista previa del recorte",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoom; scaleY = zoom
                                translationX = pan.x; translationY = pan.y
                            }
                    )
                    Box(Modifier.fillMaxSize().pointerInput(bitmap, side) {
                        detectTransformGestures { _, drag, pinch, _ ->
                            val newZoom = (zoom * pinch).coerceIn(1f, 4f)
                            zoom = newZoom
                            val limX = ((bitmap.width * baseScale * newZoom - side) / 2f)
                                .coerceAtLeast(0f)
                            val limY = ((bitmap.height * baseScale * newZoom - side) / 2f)
                                .coerceAtLeast(0f)
                            pan = Offset(
                                (pan.x + drag.x).coerceIn(-limX, limX),
                                (pan.y + drag.y).coerceIn(-limY, limY)
                            )
                        }
                    })
                }
                Text("Zoom: " + (zoom * 100).toInt() + "%",
                    color = pal.text.copy(alpha = .7f), fontSize = 12.sp)
                Slider(value = zoom, onValueChange = {
                    zoom = it
                    pan = Offset.Zero
                }, valueRange = 1f..4f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = {
                        haptic(MotusHapticEvent.TICK); zoom = 1f; pan = Offset.Zero
                    }, modifier = Modifier.weight(1f)) {
                        Text("Centrar", color = pal.text)
                    }
                    Button(onClick = {
                        haptic(MotusHapticEvent.CONFIRM)
                        onSave(MotusAvatarEditor.crop(bitmap, zoom, pan, previewPx))
                    }, modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = pal.action)) {
                        Text("Guardar encuadre", color = Color.White, fontSize = 12.sp)
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text("Cancelar", color = pal.text.copy(alpha = .7f))
                }
            }
        }
    }
}

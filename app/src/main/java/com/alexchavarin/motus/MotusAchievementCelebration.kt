package com.alexchavarin.motus

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.ByteArrayOutputStream

/** User-controlled story export. No health records or photographs are auto-published. */
internal object MotusAchievementStory {
    fun png(medal: MotusDisciplineMedal): ByteArray {
        val w = 1080
        val h = 1920
        val image = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val colors = intArrayOf(
            android.graphics.Color.rgb(44, 27, 75),
            android.graphics.Color.rgb(110, 58, 150),
            android.graphics.Color.rgb(241, 140, 194),
            android.graphics.Color.rgb(255, 219, 192)
        )
        p.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(),
            colors, null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null
        p.color = android.graphics.Color.argb(35, 255, 255, 255)
        canvas.drawCircle(1010f, 255f, 360f, p)
        canvas.drawCircle(80f, 1450f, 400f, p)
        canvas.drawCircle(900f, 1730f, 420f, p)
        p.color = android.graphics.Color.argb(75, 255, 255, 255)
        p.strokeWidth = 3f
        p.style = Paint.Style.STROKE
        canvas.drawCircle(540f, 735f, 225f, p)
        canvas.drawCircle(540f, 735f, 239f, p)
        p.style = Paint.Style.FILL

        fun text(message: String, x: Float, y: Float, size: Float,
                 color: Int = android.graphics.Color.WHITE, bold: Boolean = false) {
            p.shader = null
            p.color = color
            p.typeface = if (bold) Typeface.create("sans-serif", Typeface.BOLD)
                else Typeface.create("sans-serif", Typeface.NORMAL)
            p.textSize = size
            p.textAlign = Paint.Align.CENTER
            canvas.drawText(message, x, y, p)
        }
        text("M O T U S", 540f, 160f, 72f, bold = true)
        text("NUEVO LOGRO DESBLOQUEADO", 540f, 365f, 39f)
        // EmojiEvents is not required to render on the export target: the
        // Android emoji font provides a full-color trophy.
        text("🏆", 540f, 820f, 290f)
        val title = medal.title.uppercase()
        val compact = if (title.length > 21) 58f else 75f
        val parts = title.split(" ")
        val line1 = if (title.length > 21 && parts.size > 1) {
            parts.take((parts.size + 1) / 2).joinToString(" ")
        } else title
        val line2 = if (line1 != title) parts.drop((parts.size + 1) / 2)
            .joinToString(" ") else ""
        text(line1.take(27), 540f, 1120f, compact, bold = true)
        if (line2.isNotBlank()) text(line2.take(27), 540f, 1195f, compact, bold = true)

        text(medal.sport.label.uppercase(), 540f, 1308f, 45f, bold = true)
        text("Conseguido por completar:", 540f, 1405f, 40f)
        text(medal.requirement, 540f, 1472f, 53f, bold = true)
        text("CELEBRA CADA PASO", 540f, 1680f, 40f)
        text("#MOTUS", 540f, 1800f, 88f, bold = true)
        val output = ByteArrayOutputStream()
        image.compress(Bitmap.CompressFormat.PNG, 100, output)
        image.recycle()
        return output.toByteArray()
    }

    fun share(context: Context, bytes: ByteArray) {
        val directory = File(context.cacheDir, "achievements").apply { mkdirs() }
        val file = File(directory, "motus_logro_${System.currentTimeMillis()}.png")
        file.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("Historia de logro MOTUS", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Comparte tu logro #MOTUS"))
    }
}

@Composable
internal fun MotusAchievementCelebration(
    medal: MotusDisciplineMedal,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf("") }
    var cachedStory by remember { mutableStateOf<ByteArray?>(null) }
    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri: Uri? ->
        val bytes = cachedStory
        if (uri != null && bytes != null) {
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use {
                            it.write(bytes)
                        } ?: error("No se pudo guardar la imagen.")
                    }
                }
                failure = if (result.isFailure) "No fue posible guardar la historia." else ""
            }
        }
    }
    Dialog(onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(.91f),
            color = Color(0xFFFCF8FF),
            shape = RoundedCornerShape(31.dp),
            border = BorderStroke(1.dp, Color(0xFFF4D5F5))
        ) {
            Column(
                modifier = Modifier.padding(21.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("MOTUS · CELEBRACIÓN", color = Color(0xFF8E4DAA),
                        fontSize = 11.sp, letterSpacing = 1.6.sp,
                        modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Cerrar",
                            tint = Color(0xFF473252))
                    }
                }
                Box(Modifier.size(144.dp)
                    .background(Brush.linearGradient(listOf(
                        Color(0xFFE9B8F8), Color(0xFFAFE5FE),
                        Color(0xFFFFDAAE))), CircleShape),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.EmojiEvents, null,
                        tint = Color(0xFFFFF6D2), modifier = Modifier.size(87.dp))
                }
                Text("¡Nuevo logro!", color = Color(0xFF352343),
                    fontWeight = FontWeight.Bold, fontSize = 27.sp)
                Text(medal.title, color = Color(0xFF7C3C9E),
                    fontWeight = FontWeight.Bold, fontSize = 22.sp,
                    textAlign = TextAlign.Center)
                Text("${medal.sport.label}: lo conseguiste por completar " +
                    medal.requirement + ".", color = Color(0xFF5B5260),
                    fontSize = 14.sp, lineHeight = 19.sp,
                    textAlign = TextAlign.Center)
                Text("¡Celebra tu esfuerzo compartiendo una historia con #MOTUS!",
                    color = Color(0xFF65556C), fontSize = 12.sp,
                    textAlign = TextAlign.Center)
                if (failure.isNotBlank()) Text(failure,
                    color = Color(0xFFA82043), fontSize = 12.sp)
                Button(
                    onClick = {
                        if (busy) return@Button
                        busy = true
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.Default) {
                                    MotusAchievementStory.png(medal)
                                }
                            }.onSuccess { bytes ->
                                runCatching { MotusAchievementStory.share(ctx, bytes) }
                                    .onFailure { failure = "No se pudo abrir el menú de compartir." }
                            }.onFailure { failure = "No se pudo crear la historia." }
                            busy = false
                        }
                    },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF7E4EBC)),
                    shape = RoundedCornerShape(17.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.IosShare, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Compartir historia", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = {
                        if (busy) return@OutlinedButton
                        busy = true
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.Default) {
                                    MotusAchievementStory.png(medal)
                                }
                            }.onSuccess {
                                cachedStory = it
                                saveLauncher.launch("MOTUS_${medal.sport.id}_logro.png")
                            }.onFailure { failure = "No se pudo crear la imagen." }
                            busy = false
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(17.dp)
                ) {
                    Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Guardar historia")
                }
                TextButton(onClick = onDismiss) {
                    Text("Seguir con MOTUS", color = Color(0xFF675276))
                }
            }
        }
    }
}

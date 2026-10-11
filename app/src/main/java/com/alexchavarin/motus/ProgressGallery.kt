package com.alexchavarin.motus

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Camera pictures are private files in the app's sandbox; no automatic cloud upload. */
@Composable
fun ProgressGallery(onBack: () -> Unit) {
    val context = LocalContext.current
    val folder = remember { File(context.filesDir, "progress").apply { mkdirs() } }
    var revision by remember { mutableIntStateOf(0) }
    val photos = remember(revision) {
        folder.listFiles()?.filter { it.extension == "jpg" }?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<File?>(null) }
    var failure by remember { mutableStateOf("") }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val pending = pendingPath?.let(::File)
        if (ok && (pending?.length() ?: 0L) > 0L) revision++
        else { pending?.delete(); failure = "No se tomó la fotografía." }
        pendingPath = null
    }
    val columns = if (LocalConfiguration.current.screenWidthDp >= 700) 4 else 2
    Column(Modifier.fillMaxSize().systemBarsPadding().padding(18.dp)) {
        TextButton(onClick = onBack) { Text("← Volver", color = MotusStyle.current.text) }
        Text("Resultados visibles", color = MotusStyle.current.text, fontSize = 28.sp,
            fontWeight = FontWeight.Light)
        Text("Tu galería privada de evolución. Usa una iluminación y postura similares en cada foto.",
            color = MotusStyle.current.text.copy(alpha=.78f), fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))
        Button(onClick = {
            try {
                val photo = File(folder, "motus_${System.currentTimeMillis()}.jpg")
                pendingPath = photo.absolutePath
                val uri: Uri = FileProvider.getUriForFile(context,
                    "${context.packageName}.fileprovider", photo)
                camera.launch(uri)
            } catch (e: Exception) {
                failure = "No se pudo abrir la cámara: ${e.message.orEmpty().take(80)}"
            }
        }, colors = ButtonDefaults.buttonColors(containerColor = MotusStyle.current.action),
            modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.AddAPhoto, null, tint = MotusStyle.current.onLight)
            Spacer(Modifier.width(10.dp))
            Text("Tomar foto del progreso", color = MotusStyle.current.onLight)
        }
        if (failure.isNotBlank()) Text(failure, color = MotusStyle.current.text)
        Spacer(Modifier.height(12.dp))
        if (photos.isEmpty()) Text("Todavía no hay fotografías guardadas.", color=MotusStyle.current.text)
        LazyVerticalGrid(columns = GridCells.Fixed(columns),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(photos, key={ it.name }) { file ->
                val bitmap = remember(file.name, revision) {
                    BitmapFactory.Options().also { it.inSampleSize = 4 }.let {
                        runCatching { BitmapFactory.decodeFile(file.path, it) }.getOrNull()
                    }
                }
                Column(Modifier.clip(RoundedCornerShape(16.dp)).background(MotusStyle.current.glass.copy(alpha=.22f))
                    .clickable { selected = file }.padding(5.dp)) {
                    if (bitmap != null) Image(bitmap.asImageBitmap(), "Foto de progreso",
                        Modifier.fillMaxWidth().aspectRatio(.8f).clip(RoundedCornerShape(13.dp)),
                        contentScale = ContentScale.Crop)
                    else Box(Modifier.fillMaxWidth().aspectRatio(.8f))
                    Text(SimpleDateFormat("dd/MM/yyyy",Locale.getDefault()).format(Date(file.lastModified())),
                        Modifier.padding(6.dp),color=MotusStyle.current.text,fontSize=12.sp)
                }
            }
        }
        Text("Las fotos permanecen en este teléfono y se eliminan al desinstalar MOTUS.",
            color=MotusStyle.current.text.copy(alpha=.67f),fontSize=11.sp)
    }
    selected?.let { file ->
        var confirm by remember(file.name) { mutableStateOf(false) }
        AlertDialog(onDismissRequest = { selected = null },
            title = { Text(if(confirm) "¿Eliminar definitivamente esta foto?" else "Foto de progreso") },
            text = {
                val bitmap = remember(file.name) {
                    runCatching { BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply {
                        inSampleSize = 2
                    }) }.getOrNull()
                }
                if(bitmap != null) Image(bitmap.asImageBitmap(), "Foto seleccionada",
                    Modifier.fillMaxWidth().heightIn(max=430.dp), contentScale=ContentScale.Fit)
            },
            confirmButton = { TextButton(onClick = {
                if(confirm) { file.delete(); revision++; selected=null }
                else confirm = true
            }) { Text(if(confirm) "Eliminar" else "Eliminar foto") } },
            dismissButton = { TextButton(onClick={ selected=null }) { Text("Cerrar") } })
    }
}

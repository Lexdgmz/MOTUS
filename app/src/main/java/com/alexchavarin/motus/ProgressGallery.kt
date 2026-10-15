package com.alexchavarin.motus

import android.app.DatePickerDialog
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val GalleryInk = Color(0xFF111B2D)
private val GalleryBlue = Color(0xFF1D59BB)
private val GalleryPastel = Color(0xFFE7F4FF)

private fun MotusProgressPhoto.formatDate(): String =
    date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale("es", "MX")))

@Composable
private fun ProgressPhotoImage(photo: MotusProgressPhoto, modifier: Modifier = Modifier,
    maxSide: Int = 640, cropped: Boolean = true) {
    val image = remember(photo.file.path, photo.file.lastModified(), maxSide) {
        MotusProgressPhotos.thumbnail(photo.file, maxSide)
    }
    if (image != null) Image(
        bitmap = image.asImageBitmap(),
        contentDescription = "Fotografía de progreso del ${photo.formatDate()}",
        contentScale = if (cropped) ContentScale.Crop else ContentScale.Fit,
        modifier = modifier
    ) else Box(modifier.background(GalleryPastel),
        contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.BrokenImage, "Imagen no disponible",
            tint = GalleryBlue.copy(alpha = .6f))
    }
}

/** Native image picker, private camera files and metadata compatible with legacy gallery. */
@Composable
fun ProgressGallery(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val pal = MotusStyle.current
    val columns = if (LocalConfiguration.current.screenWidthDp >= 700) 4 else 2
    val surface = if (pal.lightStatusIcons) Color.White else pal.middle
    var revision by remember { mutableIntStateOf(0) }
    val photos = remember(revision) { MotusProgressPhotos.all(ctx) }
    var selectedZone by remember { mutableStateOf("Todas") }
    val visible = remember(photos, selectedZone) {
        if (selectedZone == "Todas") photos
        else photos.filter { it.zone == selectedZone }
    }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf("") }
    var pendingFile by rememberSaveable { mutableStateOf<String?>(null) }
    var viewed by remember { mutableStateOf<String?>(null) }
    var editor by remember { mutableStateOf<String?>(null) }
    var deleteConfirmation by remember { mutableStateOf<String?>(null) }
    var pickingCompare by remember { mutableStateOf(false) }
    var chosenIds by remember { mutableStateOf<List<String>>(emptyList()) }

    fun createEntry(file: File, source: String) {
        if (MotusProgressPhotos.save(ctx, MotusProgressPhoto(
                file = file, date = LocalDate.now(), source = source))) {
            revision++
            editor = file.name
            failure = ""
        } else {
            file.delete()
            failure = "No se pudo guardar la foto en la galería privada."
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val file = pendingFile?.let(::File)
        if (ok && file != null && file.length() > 0) {
            createEntry(file, "Cámara")
        } else {
            file?.delete()
            failure = "No se pudo guardar la fotografía tomada."
        }
        pendingFile = null
    }
    val fromGallery = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            busy = true
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) { MotusProgressPhotos.importImage(ctx, uri) }
                }.onSuccess {
                    createEntry(it, "Galería del teléfono")
                }.onFailure { cause ->
                    Log.e("MotusProgress", "Fallo al importar fotografía seleccionada", cause)
                    failure = when (cause) {
                        is SecurityException ->
                            "No se pudo leer la foto. Vuelve a seleccionarla para conceder acceso."
                        is java.io.IOException ->
                            "No se pudo leer la imagen: " +
                                (cause.message?.take(95) ?: "comprueba la conexión.")
                        else -> "Android no pudo procesar esta imagen. " +
                            "Prueba una foto JPG, PNG, WebP o HEIC."
                    }
                }
                busy = false
            }
        }
    }
    fun capture() {
        try {
            val file = MotusProgressPhotos.newCameraFile(ctx)
            pendingFile = file.absolutePath
            camera.launch(FileProvider.getUriForFile(
                ctx, "${ctx.packageName}.fileprovider", file))
        } catch (e: Exception) {
            pendingFile?.let(::File)?.delete()
            pendingFile = null
            failure = "No se pudo abrir la cámara del teléfono."
        }
    }

    val oldest = photos.lastOrNull()
    val latest = photos.firstOrNull()
    val comparison = if (chosenIds.size == 2) {
        chosenIds.mapNotNull { id -> photos.find { it.file.name == id } }
            .sortedWith(compareBy<MotusProgressPhoto> { it.date }
                .thenBy { it.file.lastModified() })
    } else listOfNotNull(oldest, latest).distinctBy { it.file.name }
    val avatar = remember {
        runCatching { BitmapFactory.decodeFile(File(ctx.filesDir, "avatar.jpg").path) }
            .getOrNull()
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = Modifier.fillMaxSize().background(pal.top).systemBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp,
            top = 15.dp, bottom = 35.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, "Volver", tint = pal.text)
                }
                Box(Modifier.size(42.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(
                        Color(0xFFFFC5E9), Color(0xFFC8F0FF)))),
                    contentAlignment = Alignment.Center) {
                    if (avatar == null) Icon(Icons.Rounded.Person, "Avatar",
                        tint = GalleryBlue)
                    else Image(avatar.asImageBitmap(), "Avatar personal",
                        Modifier.fillMaxSize()
                            .graphicsLayer {
                                compositingStrategy = CompositingStrategy.Offscreen
                            }.drawWithContent {
                                drawContent()
                                drawRect(brush = Brush.radialGradient(
                                    .66f to Color.Black,
                                    1f to Color.Transparent,
                                    radius = size.minDimension * .57f
                                ), blendMode = BlendMode.DstIn)
                            }, contentScale = ContentScale.Crop)
                }
                Column(Modifier.weight(1f)) {
                    Text("MOTUS · TU PROGRESO", fontSize = 10.sp,
                        letterSpacing = 1.8.sp, color = GalleryBlue)
                    Text("Resultados\nvisibles", fontWeight = FontWeight.Bold,
                        fontSize = 24.sp, lineHeight = 27.sp,
                        color = pal.text, maxLines = 2)
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text("Tu cambio, en imágenes", fontSize = 14.sp,
                color = pal.text.copy(alpha = .65f))
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Surface(color = surface, shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, pal.text.copy(alpha = .09f))) {
                Column(Modifier.padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Tu última fotografía", fontSize = 19.sp,
                            fontWeight = FontWeight.Bold, color = pal.text,
                            modifier = Modifier.weight(1f))
                        Text(latest?.formatDate() ?: "Sin registros",
                            fontSize = 11.sp, color = pal.text.copy(alpha = .62f))
                    }
                    if (latest == null) {
                        Box(Modifier.fillMaxWidth().height(170.dp)
                            .background(GalleryPastel, RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                Icon(Icons.Rounded.AddPhotoAlternate, null,
                                    tint = GalleryBlue, modifier = Modifier.size(39.dp))
                                Text("Tu primera foto de progreso comienza aquí",
                                    color = GalleryInk, fontSize = 13.sp,
                                    textAlign = TextAlign.Center)
                            }
                        }
                    } else {
                        Box(Modifier.fillMaxWidth().height(220.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { viewed = latest.file.name }) {
                            ProgressPhotoImage(latest, Modifier.fillMaxSize(),
                                maxSide = 1100)
                            Box(Modifier.align(Alignment.BottomStart)
                                .padding(12.dp)
                                .background(Color(0xB8000000), RoundedCornerShape(12.dp))
                                .padding(horizontal = 11.dp, vertical = 7.dp)) {
                                Text(latest.zone, color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Button(onClick = { capture() }, enabled = !busy,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = GalleryBlue),
                            shape = RoundedCornerShape(16.dp)) {
                            Icon(Icons.Rounded.PhotoCamera, null,
                                modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tomar foto", fontSize = 12.sp, maxLines = 1)
                        }
                        Button(onClick = {
                            fromGallery.launch(PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }, enabled = !busy,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFDDEEFF), contentColor = GalleryBlue),
                            shape = RoundedCornerShape(16.dp)) {
                            Icon(Icons.Rounded.PhotoLibrary, null,
                                modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Galería", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (failure.isNotBlank()) Text(failure,
                        color = Color(0xFFB32440), fontSize = 12.sp)
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Comparar evolución", fontSize = 20.sp,
                    fontWeight = FontWeight.Bold, color = pal.text,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    pickingCompare = !pickingCompare
                    chosenIds = emptyList()
                }, enabled = photos.size >= 2) {
                    Icon(Icons.Rounded.CompareArrows, null,
                        modifier = Modifier.size(17.dp))
                    Text(if (pickingCompare) "Cancelar" else "Elegir fotos",
                        fontSize = 12.sp)
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Surface(color = surface, shape = RoundedCornerShape(23.dp),
                border = BorderStroke(1.dp, pal.text.copy(alpha = .1f))) {
                Column(Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        listOf(0, 1).forEach { idx ->
                            val p = comparison.getOrNull(idx)
                            Column(Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.fillMaxWidth().height(154.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(GalleryPastel),
                                    contentAlignment = Alignment.Center) {
                                    if (p != null) ProgressPhotoImage(p, Modifier.fillMaxSize())
                                    else Icon(Icons.Rounded.Image, null,
                                        tint = GalleryBlue.copy(alpha = .35f))
                                }
                                Text(if (idx == 0) "Primera foto" else "Más reciente",
                                    fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
                                    color = pal.text)
                                Text(p?.formatDate() ?: "Sin foto",
                                    color = pal.text.copy(alpha = .64f), fontSize = 10.sp)
                            }
                        }
                    }
                    val before = comparison.getOrNull(0)
                    val after = comparison.getOrNull(1)
                    if (before != null && after != null) {
                        val changes = listOfNotNull(
                            if (before.weight != null && after.weight != null)
                                "Peso: %+.1f kg".format(Locale.getDefault(), after.weight - before.weight)
                            else null,
                            if (before.waist != null && after.waist != null)
                                "Cintura: %+.1f cm".format(Locale.getDefault(), after.waist - before.waist)
                            else null
                        )
                        if (changes.isNotEmpty()) {
                            Text(changes.joinToString(" · "),
                                color = GalleryBlue, fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Text(
                        if (pickingCompare) "Toca dos fotos de la biblioteca para compararlas (${chosenIds.size}/2)."
                        else if (photos.size < 2) "Añade dos fotografías para ver tu evolución."
                        else "Primera y última foto según sus fechas. Los cambios son descriptivos, no diagnósticos.",
                        color = pal.text.copy(alpha = .67f), fontSize = 11.sp
                    )
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Biblioteca de progreso", fontSize = 20.sp,
                    color = pal.text, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                Text("${visible.size} fotos", fontSize = 12.sp,
                    color = pal.text.copy(alpha = .64f))
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MotusProgressPhotos.zones.forEach { zone ->
                    FilterChip(selected = selectedZone == zone,
                        onClick = { selectedZone = zone }, label = { Text(zone) })
                }
            }
        }
        if (visible.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(if (photos.isEmpty()) "Todavía no hay fotografías guardadas."
                    else "No hay fotografías con este filtro.",
                    modifier = Modifier.padding(14.dp),
                    color = pal.text.copy(alpha = .7f))
            }
        }
        items(visible, key = { it.file.name }) { photo ->
            val active = photo.file.name in chosenIds
            Surface(
                onClick = {
                    if (pickingCompare) {
                        chosenIds = if (active) chosenIds - photo.file.name
                            else (chosenIds + photo.file.name).takeLast(2)
                    } else viewed = photo.file.name
                },
                color = surface,
                border = BorderStroke(if (active) 2.dp else 1.dp,
                    if (active) GalleryBlue else pal.text.copy(alpha = .08f)),
                shape = RoundedCornerShape(19.dp)
            ) {
                Column(Modifier.padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.fillMaxWidth().aspectRatio(.83f)
                        .clip(RoundedCornerShape(15.dp))) {
                        ProgressPhotoImage(photo, Modifier.fillMaxSize())
                        if (photo.favorite) {
                            Icon(Icons.Rounded.Star, "Favorita",
                                tint = MotusSicily.Gold,
                                modifier = Modifier.align(Alignment.TopEnd)
                                    .padding(8.dp).size(23.dp))
                        }
                        if (active) {
                            Icon(Icons.Rounded.CheckCircle, "Seleccionada",
                                tint = GalleryBlue,
                                modifier = Modifier.align(Alignment.TopStart)
                                    .padding(8.dp).size(24.dp))
                        }
                    }
                    Text(photo.formatDate(), color = pal.text,
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(photo.zone, fontSize = 11.sp,
                        color = pal.text.copy(alpha = .61f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text("Fotografías y medidas guardadas únicamente en este dispositivo. " +
                "No se envían a Gemini ni se publican en internet.",
                color = pal.text.copy(alpha = .64f), fontSize = 11.sp,
                modifier = Modifier.padding(top = 10.dp))
        }
    }

    val viewedPhoto = photos.firstOrNull { it.file.name == viewed }
    if (viewedPhoto != null) {
        Dialog(onDismissRequest = { viewed = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(modifier = Modifier.fillMaxWidth(.94f)
                .heightIn(max = 760.dp), shape = RoundedCornerShape(25.dp),
                color = surface) {
                Column(Modifier.verticalScroll(rememberScrollState())
                    .padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Fotografía de progreso", modifier = Modifier.weight(1f),
                            color = pal.text, fontSize = 20.sp,
                            fontWeight = FontWeight.Bold)
                        IconButton(onClick = { viewed = null }) {
                            Icon(Icons.Rounded.Close, "Cerrar", tint = pal.text)
                        }
                    }
                    ProgressPhotoImage(viewedPhoto, Modifier.fillMaxWidth()
                        .heightIn(min = 210.dp, max = 420.dp),
                        maxSide = 2048, cropped = false)
                    Text("${viewedPhoto.formatDate()} · ${viewedPhoto.zone}",
                        color = pal.text, fontWeight = FontWeight.SemiBold)
                    if (viewedPhoto.note.isNotBlank()) Text(viewedPhoto.note,
                        color = pal.text.copy(alpha = .75f), fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { editor = viewedPhoto.file.name; viewed = null },
                            modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Edit, null, Modifier.size(18.dp))
                            Text("Editar", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = {
                            MotusProgressPhotos.save(ctx, viewedPhoto.copy(
                                favorite = !viewedPhoto.favorite))
                            revision++
                        }, modifier = Modifier.weight(1f)) {
                            Icon(if (viewedPhoto.favorite) Icons.Rounded.Star
                                else Icons.Rounded.StarBorder, null, Modifier.size(18.dp))
                            Text("Favorita", fontSize = 12.sp)
                        }
                        IconButton(onClick = {
                            deleteConfirmation = viewedPhoto.file.name
                            viewed = null
                        }) {
                            Icon(Icons.Rounded.DeleteOutline, "Eliminar foto",
                                tint = Color(0xFFB42336))
                        }
                    }
                }
            }
        }
    }
    if (deleteConfirmation != null) {
        val photo = photos.firstOrNull { it.file.name == deleteConfirmation }
        AlertDialog(onDismissRequest = { deleteConfirmation = null },
            title = { Text("¿Eliminar fotografía?") },
            text = { Text("Esta foto y sus datos asociados se borrarán del teléfono. No se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    if (photo != null && MotusProgressPhotos.remove(ctx, photo)) {
                        revision++
                        chosenIds = chosenIds - photo.file.name
                    } else failure = "No se pudo eliminar la fotografía."
                    deleteConfirmation = null
                }) { Text("Eliminar", color = Color(0xFFB42336)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmation = null }) { Text("Cancelar") }
            })
    }
    val editorPhoto = photos.firstOrNull { it.file.name == editor }
    if (editorPhoto != null) {
        ProgressPhotoEditor(editorPhoto, onClose = { editor = null },
            onSave = { revised ->
                if (MotusProgressPhotos.save(ctx, revised)) {
                    revision++
                    editor = null
                } else failure = "No pudimos guardar los detalles de esta fotografía."
            })
    }
}

@Composable
private fun ProgressPhotoEditor(
    photo: MotusProgressPhoto,
    onClose: () -> Unit,
    onSave: (MotusProgressPhoto) -> Unit
) {
    val ctx = LocalContext.current
    var date by remember(photo.file.name) { mutableStateOf(photo.date) }
    var zone by remember(photo.file.name) { mutableStateOf(photo.zone) }
    var note by remember(photo.file.name) { mutableStateOf(photo.note) }
    var weight by remember(photo.file.name) { mutableStateOf(photo.weight?.toString() ?: "") }
    var waist by remember(photo.file.name) { mutableStateOf(photo.waist?.toString() ?: "") }
    var hip by remember(photo.file.name) { mutableStateOf(photo.hip?.toString() ?: "") }
    var chest by remember(photo.file.name) { mutableStateOf(photo.chest?.toString() ?: "") }
    var arm by remember(photo.file.name) { mutableStateOf(photo.arm?.toString() ?: "") }
    var thigh by remember(photo.file.name) { mutableStateOf(photo.thigh?.toString() ?: "") }
    var calf by remember(photo.file.name) { mutableStateOf(photo.calf?.toString() ?: "") }
    var fat by remember(photo.file.name) { mutableStateOf(photo.bodyFat?.toString() ?: "") }
    var validation by remember(photo.file.name) { mutableStateOf("") }

    fun number(s: String): Double? = s.replace(',', '.').toDoubleOrNull()
    fun valid(s: String): Boolean = s.isBlank() ||
        (number(s)?.let { it.isFinite() && it > 0 && it <= 500 } == true)
    Dialog(onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth(.94f).fillMaxHeight(.85f),
            color = Color.White, shape = RoundedCornerShape(26.dp)) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.padding(start = 18.dp, top = 12.dp, end = 9.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("Detalles de tu foto", color = GalleryInk,
                        fontSize = 21.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f))
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, "Cerrar", tint = GalleryInk)
                    }
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Text("Asocia información opcional a la fecha de la fotografía.",
                        color = Color(0xFF617187), fontSize = 12.sp)
                    OutlinedButton(onClick = {
                        val picker = DatePickerDialog(ctx, { _, year, month, day ->
                            date = LocalDate.of(year, month + 1, day)
                        }, date.year, date.monthValue - 1, date.dayOfMonth)
                        picker.datePicker.maxDate = System.currentTimeMillis()
                        picker.show()
                    }) {
                        Icon(Icons.Rounded.DateRange, null)
                        Spacer(Modifier.width(8.dp))
                        Text(date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                    }
                    Text("Zona corporal", color = GalleryInk,
                        fontWeight = FontWeight.SemiBold)
                    MotusProgressPhotos.zones.drop(1).chunked(3).forEach { group ->
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            group.forEach { item ->
                                FilterChip(selected = zone == item,
                                    onClick = { zone = item },
                                    label = { Text(item, fontSize = 11.sp) })
                            }
                        }
                    }
                    OutlinedTextField(note, { note = it.take(600) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Notas (opcional)") }, minLines = 2, maxLines = 3)
                    Text("Medidas de este día (opcionales)", color = GalleryInk,
                        fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Útiles para comparativas reales en Evolución. No se calculan a partir de la imagen.",
                        color = Color(0xFF617187), fontSize = 12.sp)
                    listOf(
                        listOf("Peso (kg)" to weight, "Cintura (cm)" to waist),
                        listOf("Cadera (cm)" to hip, "Pecho (cm)" to chest),
                        listOf("Brazo (cm)" to arm, "Muslo (cm)" to thigh),
                        listOf("Pantorrilla (cm)" to calf, "Grasa (%)" to fat)
                    ).forEachIndexed { index, pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            pair.forEachIndexed { column, field ->
                                val callback: (String) -> Unit = when (index * 2 + column) {
                                    0 -> { value -> weight = value }
                                    1 -> { value -> waist = value }
                                    2 -> { value -> hip = value }
                                    3 -> { value -> chest = value }
                                    4 -> { value -> arm = value }
                                    5 -> { value -> thigh = value }
                                    6 -> { value -> calf = value }
                                    else -> { value -> fat = value }
                                }
                                OutlinedTextField(value = field.second,
                                    onValueChange = { callback(it.take(12)) },
                                    label = { Text(field.first, fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal))
                            }
                        }
                    }
                    if (validation.isNotBlank()) Text(validation,
                        color = Color(0xFFB42336), fontSize = 12.sp)
                }
                Row(Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onClose, modifier = Modifier.weight(1f)) {
                        Text("Cancelar")
                    }
                    Button(onClick = {
                        val values = listOf(weight, waist, hip, chest, arm, thigh, calf, fat)
                        if (!values.all(::valid) || (fat.isNotBlank() &&
                                (number(fat) ?: 0.0) > 100.0)) {
                            validation = "Revisa las medidas; usa solo números positivos y valores válidos."
                        } else onSave(photo.copy(
                            date = date, zone = zone, note = note.trim(),
                            weight = number(weight), waist = number(waist),
                            hip = number(hip), chest = number(chest),
                            arm = number(arm), thigh = number(thigh),
                            calf = number(calf), bodyFat = number(fat)
                        ))
                    }, modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = GalleryBlue)) {
                        Text("Guardar")
                    }
                }
            }
        }
    }
}

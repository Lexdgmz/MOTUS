package com.alexchavarin.motus

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs

/**
 * Extracts multi-column nutrition plans without network access or a Gemini key.
 * Selectable-text PDFs use exact PDF text coordinates; photos and scanned PDFs
 * use the bundled Latin ML Kit model. All files remain ephemeral.
 */
internal object MotusV6LocalDiet {
    private data class Fragment(val text: String, val x: Float, val y: Float, val right: Float)
    private data class Row(val left: String, val right: String)
    private val amount = Regex(
        """^(.+?)\s+(\d+(?:[.,]\d+)?(?:\s*[-–]\s*\d+(?:[.,]\d+)?)?)\s*(kg|g|ml|l|pzas?|piezas?|rebanadas?|unidades?)(?:\s+(mediana|mediano|grande|chica|chico))?$""",
        RegexOption.IGNORE_CASE
    )

    suspend fun tryRead(context: Context, uri: Uri, mime: String, filename: String,
        progress: suspend (String) -> Unit
    ): MotusImportedDocument? = withContext(Dispatchers.IO) {
        if (mime == "application/pdf") {
            progress("Leyendo el texto original del PDF en el teléfono…")
            val native = runCatching { pdfText(context, uri) }.getOrNull()
            if (!native.isNullOrEmpty()) {
                parse(native, filename)?.let { return@withContext it }
            }
            progress("Reconociendo páginas escaneadas en el teléfono…")
            return@withContext runCatching { ocrPdf(context, uri) }
                .getOrNull()?.let { parse(it, filename) }
        }
        if (mime.startsWith("image/")) {
            progress("Reconociendo la fotografía sin enviarla a internet…")
            val results = runCatching {
                val reader = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                try {
                    val image = InputImage.fromFilePath(context, uri)
                    listOf(ocrFragments(recognize(reader, image),
                        image.width.toFloat(), image.height.toFloat()))
                } finally { reader.close() }
            }.getOrNull()
            return@withContext results?.let { parse(it, filename) }
        }
        null
    }

    private fun pdfText(context: Context, uri: Uri): List<List<Fragment>> {
        PDFBoxResourceLoader.init(context.applicationContext)
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("No se pudo abrir el PDF.")
        input.use {
            PDDocument.load(it).use { doc ->
                val pages = mutableListOf<List<Fragment>>()
                for (index in 0 until minOf(doc.numberOfPages, 5)) {
                    val page = doc.getPage(index)
                    val width = page.cropBox.width.coerceAtLeast(1f)
                    val height = page.cropBox.height.coerceAtLeast(1f)
                    val fragments = mutableListOf<Fragment>()
                    val stripper = object : PDFTextStripper() {
                        override fun writeString(text: String,
                            textPositions: MutableList<TextPosition>
                        ) {
                            textPositions.forEach { glyph ->
                                val value = glyph.unicode ?: ""
                                if (value.isNotEmpty()) fragments.add(Fragment(
                                    value, glyph.xDirAdj / width,
                                    glyph.yDirAdj / height,
                                    (glyph.xDirAdj + glyph.widthDirAdj) / width
                                ))
                            }
                        }
                    }
                    stripper.sortByPosition = true
                    stripper.startPage = index + 1
                    stripper.endPage = index + 1
                    stripper.getText(doc)
                    pages.add(fragments)
                }
                return pages
            }
        }
    }

    private suspend fun ocrPdf(context: Context, uri: Uri): List<List<Fragment>> {
        val reader = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val fd = context.contentResolver.openFileDescriptor(uri, "r")
                ?: throw IllegalArgumentException("No se pudo abrir el PDF.")
            fd.use {
                PdfRenderer(it).use { document ->
                    val output = mutableListOf<List<Fragment>>()
                    for (index in 0 until minOf(document.pageCount, 5)) {
                        document.openPage(index).use { page ->
                            val scale = (2200f / page.width).coerceIn(1f, 3f)
                            val width = (page.width * scale).toInt().coerceAtLeast(1)
                            val height = (page.height * scale).toInt().coerceAtLeast(1)
                            val bitmap = Bitmap.createBitmap(
                                width, height, Bitmap.Config.ARGB_8888)
                            try {
                                bitmap.eraseColor(Color.WHITE)
                                page.render(bitmap, null, null,
                                    PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                output.add(ocrFragments(
                                    recognize(reader, InputImage.fromBitmap(bitmap, 0)),
                                    width.toFloat(), height.toFloat()))
                            } finally { bitmap.recycle() }
                        }
                    }
                    return output
                }
            }
        } finally { reader.close() }
    }

    private suspend fun recognize(reader: com.google.mlkit.vision.text.TextRecognizer,
        image: InputImage
    ): Text = suspendCancellableCoroutine { waiter ->
        reader.process(image)
            .addOnSuccessListener { if (waiter.isActive) waiter.resume(it) }
            .addOnFailureListener {
                if (waiter.isActive) waiter.resumeWithException(it)
            }
    }

    private fun ocrFragments(text: Text, width: Float, height: Float): List<Fragment> {
        val result = mutableListOf<Fragment>()
        text.textBlocks.forEach { block ->
            block.lines.forEach { line ->
                line.elements.forEach { word ->
                    val rect = word.boundingBox
                    if (rect != null && word.text.isNotBlank()) {
                        result.add(Fragment(word.text, rect.left / width,
                            rect.centerY() / height, rect.right / width))
                    }
                }
            }
        }
        return result
    }

    private fun rows(raw: List<Fragment>): List<Row> {
        val items = raw.filter { it.text.isNotEmpty() && it.x in 0f..1f }
            .sortedBy { it.y }
        val groups = mutableListOf<MutableList<Fragment>>()
        for (fragment in items) {
            val current = groups.lastOrNull()
            if (current != null && abs(current.first().y - fragment.y) < .011f)
                current.add(fragment)
            else groups.add(mutableListOf(fragment))
        }
        return groups.map { group ->
            Row(merge(group.filter { it.x < .50f }),
                merge(group.filter { it.x >= .50f }))
        }
    }

    private fun merge(fragments: List<Fragment>): String {
        val sorted = fragments.sortedBy { it.x }
        val result = StringBuilder()
        var edge = sorted.firstOrNull()?.x ?: return ""
        sorted.forEach { fragment ->
            if (result.isNotEmpty() && fragment.x - edge > .0042f &&
                result.last() != ' ' && !fragment.text.startsWith(' '))
                result.append(' ')
            result.append(fragment.text)
            edge = maxOf(edge, fragment.right)
        }
        return result.toString().replace(Regex("\\s+"), " ").trim()
    }

    private fun normalize(raw: String): String =
        Normalizer.normalize(raw.uppercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "").replace(Regex("\\s+"), " ").trim()

    private fun category(text: String): String? = when (normalize(text)) {
        "DESAYUNO" -> "Desayuno"
        "COLACION 1" -> "Colación 1"
        "COMIDA" -> "Comida"
        "COLACION 2" -> "Colación 2"
        "CENA" -> "Cena"
        else -> null
    }

    private fun food(text: String): String? {
        val match = amount.matchEntire(text.trim()) ?: return null
        val food = match.groupValues[1].trim().take(100)
        if (food.length < 2) return null
        val quantity = match.groupValues[2].replace(",", ".")
        val units = match.groupValues[3].lowercase(Locale.ROOT)
        val qualifier = match.groupValues[4].trim()
        return "$food: $quantity $units" +
            if (qualifier.isBlank()) "" else " $qualifier"
    }

    private fun parse(pages: List<List<Fragment>>,
        filename: String): MotusImportedDocument? {
        val groups = linkedMapOf<Pair<String, Int>, MutableList<String>>()
        var active: String? = null
        pages.forEach { page ->
            for (row in rows(page)) {
                val section = category(row.left)
                if (section != null) {
                    active = section
                    groups.getOrPut(section to 1) { mutableListOf() }
                    groups.getOrPut(section to 2) { mutableListOf() }
                    continue
                }
                val current = active ?: continue
                if (normalize(row.left).startsWith("OPCION") ||
                    normalize(row.right).startsWith("OPCION")) continue
                food(row.left)?.let {
                    groups.getOrPut(current to 1) { mutableListOf() }.add(it)
                }
                food(row.right)?.let {
                    groups.getOrPut(current to 2) { mutableListOf() }.add(it)
                }
            }
        }
        val slots = groups.keys.map { it.first }.distinct()
        if (slots.size < 4 || groups.values.sumOf { it.size } < 22 ||
            groups.values.count { it.size >= 2 } < 8) return null

        val meals = groups.filterValues { it.size >= 2 }.map { (key, ingredients) ->
            MotusPlannedMeal(
                key = UUID.nameUUIDFromBytes(
                    ("motus-plan:" + filename + ":" + key.first + ":" + key.second)
                        .toByteArray(Charsets.UTF_8)
                ).toString(),
                day = -1, category = key.first,
                title = "Opción ${key.second}",
                ingredients = ingredients.joinToString("\n").take(3000),
                option = key.second
            )
        }
        return MotusImportedDocument(
            meals = meals, sourceName = filename,
            notes = "Lectura local: ${meals.size} opciones en ${slots.size} " +
                "tiempos de comida. Este documento no indica días de la semana, " +
                "por eso ninguna alternativa se ha asignado automáticamente. " +
                "Revisa las cantidades. No se envió el archivo a Gemini."
        )
    }
}

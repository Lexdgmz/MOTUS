package com.alexchavarin.motus

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import java.io.IOException
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlin.math.max

/**
 * Progress gallery data is stored only in MOTUS private app files/preferences.
 * Existing jpg files are discovered automatically: never move or rename legacy pictures.
 */
internal data class MotusProgressPhoto(
    val file: File,
    val date: LocalDate,
    val zone: String = "Sin categoría",
    val note: String = "",
    val favorite: Boolean = false,
    val source: String = "Cámara",
    val weight: Double? = null,
    val waist: Double? = null,
    val hip: Double? = null,
    val chest: Double? = null,
    val arm: Double? = null,
    val thigh: Double? = null,
    val calf: Double? = null,
    val bodyFat: Double? = null
)

internal object MotusProgressPhotos {
    private const val PREF = "motus_progress_gallery_v2"
    private const val KEY = "photo_meta"
    val zones = listOf("Todas", "Frente", "Perfil", "Espalda", "Piernas", "Torso", "Otras")
    private fun folder(ctx: Context) = File(ctx.filesDir, "progress").apply { mkdirs() }
    private fun oldDate(file: File): LocalDate =
        Instant.ofEpochMilli(file.lastModified()).atZone(ZoneId.systemDefault()).toLocalDate()
    private fun database(ctx: Context) = runCatching {
        JSONObject(ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, "{}") ?: "{}")
    }.getOrDefault(JSONObject())

    private fun optional(obj: JSONObject, name: String): Double? =
        if (obj.has(name) && !obj.isNull(name)) obj.optDouble(name).takeIf { it.isFinite() } else null

    fun all(ctx: Context): List<MotusProgressPhoto> {
        val data = database(ctx)
        val photos = folder(ctx).listFiles().orEmpty()
            .filter { it.isFile && it.extension.equals("jpg", ignoreCase = true) }
        return photos.map { file ->
            val obj = data.optJSONObject(file.name) ?: JSONObject()
            val date = runCatching { LocalDate.parse(obj.optString("date")) }
                .getOrDefault(oldDate(file))
            MotusProgressPhoto(
                file = file, date = date,
                zone = obj.optString("zone", "Sin categoría"),
                note = obj.optString("note", ""),
                favorite = obj.optBoolean("favorite", false),
                source = obj.optString("source", "Cámara"),
                weight = optional(obj, "weight"),
                waist = optional(obj, "waist"),
                hip = optional(obj, "hip"),
                chest = optional(obj, "chest"),
                arm = optional(obj, "arm"),
                thigh = optional(obj, "thigh"),
                calf = optional(obj, "calf"),
                bodyFat = optional(obj, "bodyFat")
            )
        }.sortedWith(compareByDescending<MotusProgressPhoto> { it.date }
            .thenByDescending { it.file.lastModified() })
    }

    @Synchronized fun save(ctx: Context, photo: MotusProgressPhoto): Boolean {
        if (photo.file.parentFile?.canonicalPath != folder(ctx).canonicalPath ||
            !photo.file.isFile || photo.date.isAfter(LocalDate.now()) ||
            photo.note.length > 600 || photo.zone !in zones.drop(1) + "Sin categoría"
        ) return false
        val data = database(ctx)
        val row = JSONObject().apply {
            put("date", photo.date.toString())
            put("zone", photo.zone)
            put("note", photo.note)
            put("favorite", photo.favorite)
            put("source", photo.source)
            fun metric(name: String, number: Double?) {
                put(name, number?.takeIf { it.isFinite() && it in 0.0..500.0 } ?: JSONObject.NULL)
            }
            metric("weight", photo.weight)
            metric("waist", photo.waist)
            metric("hip", photo.hip)
            metric("chest", photo.chest)
            metric("arm", photo.arm)
            metric("thigh", photo.thigh)
            metric("calf", photo.calf)
            metric("bodyFat", photo.bodyFat)
        }
        data.put(photo.file.name, row)
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString(KEY, data.toString()).commit()
    }

    @Synchronized fun remove(ctx: Context, photo: MotusProgressPhoto): Boolean {
        if (photo.file.parentFile?.canonicalPath != folder(ctx).canonicalPath) return false
        if (photo.file.exists() && !photo.file.delete()) return false
        val data = database(ctx)
        data.remove(photo.file.name)
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString(KEY, data.toString()).commit()
    }

    fun newCameraFile(ctx: Context): File =
        File(folder(ctx), "motus_${System.currentTimeMillis()}_${UUID.randomUUID()}.jpg")

    /**
     * Android's system photo selector grants scoped access to the chosen image.
     * Decode with sample size, normalize orientation, and write a private JPEG.
     * No broad media permission; URI isn't stored or shared.
     */
    fun importImage(ctx: Context, uri: Uri): File {
        val resolver = ctx.contentResolver
        // A remote/cloud photo provider may hand out a one-shot stream.
        // Use ONE scoped read and decode subsequent passes from a temporary file.
        val temp = File.createTempFile("motus_import_", ".source", ctx.cacheDir)
        try {
            resolver.openInputStream(uri)?.use { source ->
                temp.outputStream().use { output ->
                    val buffer = ByteArray(32 * 1024)
                    var size = 0L
                    while (true) {
                        val n = source.read(buffer)
                        if (n < 0) break
                        size += n
                        if (size > 80L * 1024 * 1024)
                            throw IOException("La imagen supera 80 MB.")
                        output.write(buffer, 0, n)
                    }
                    if (size == 0L) throw IOException("La imagen está vacía.")
                }
            } ?: throw IOException("No se pudo leer la fotografía del selector.")

            // With inJustDecodeBounds, decodeFile() ALWAYS returns null.
            // The old code treated that expected null as an import failure.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(temp.path, bounds)
            val bitmapSupported = bounds.outWidth > 0 && bounds.outHeight > 0
            var bitmap: Bitmap? = null
            var decoderCorrectsOrientation = false

            // ImageDecoder handles HEIF/HEIC and EXIF rotation on Android 9+.
            // Also provides a fallback when BitmapFactory cannot decode a format.
            if (Build.VERSION.SDK_INT >= 28) {
                bitmap = runCatching {
                    val src = ImageDecoder.createSource(temp)
                    ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                        val longest = max(info.size.width, info.size.height)
                        if (longest > 2200) {
                            val scale = 2200f / longest
                            decoder.setTargetSize(
                                (info.size.width * scale).toInt().coerceAtLeast(1),
                                (info.size.height * scale).toInt().coerceAtLeast(1)
                            )
                        }
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                }.getOrNull()
                decoderCorrectsOrientation = bitmap != null
            }

            if (bitmap == null && bitmapSupported) {
                var sampling = 1
                while (max(bounds.outWidth, bounds.outHeight) / sampling > 2200)
                    sampling *= 2
                bitmap = BitmapFactory.decodeFile(temp.path, BitmapFactory.Options().apply {
                    inSampleSize = sampling
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                })
            }
            val original = bitmap ?: throw IOException(
                "Android no puede interpretar este formato de imagen."
            )
            var oriented: Bitmap = original
            try {
                if (!decoderCorrectsOrientation) {
                    val orientation = runCatching {
                        ExifInterface(temp.path).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
                        )
                    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
                    val transform = Matrix().apply {
                        when (orientation) {
                            ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                            ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                            ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                            ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                            ExifInterface.ORIENTATION_TRANSPOSE -> {
                                postRotate(90f); postScale(-1f, 1f)
                            }
                            ExifInterface.ORIENTATION_TRANSVERSE -> {
                                postRotate(270f); postScale(-1f, 1f)
                            }
                        }
                    }
                    if (!transform.isIdentity) {
                        oriented = Bitmap.createBitmap(original, 0, 0,
                            original.width, original.height, transform, true)
                    }
                }
                val dest = newCameraFile(ctx)
                try {
                    dest.outputStream().use {
                        if (!oriented.compress(Bitmap.CompressFormat.JPEG, 91, it))
                            throw IOException("No se pudo guardar el archivo JPEG.")
                    }
                } catch (e: Exception) {
                    dest.delete()
                    throw e
                }
                return dest
            } finally {
                if (oriented !== original) oriented.recycle()
                original.recycle()
            }
        } finally {
            temp.delete()
        }
    }

    fun thumbnail(file: File, longestSide: Int = 640): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > longestSide * 2)
            sample *= 2
        BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        })
    }.getOrNull()
}

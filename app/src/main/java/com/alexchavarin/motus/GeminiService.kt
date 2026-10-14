package com.alexchavarin.motus

import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Personal BYOK mode: the user types their own API key; it is never compiled into the APK.
 * A public deployment should route calls through Firebase AI Logic + App Check or an authenticated backend.
 * MUST be called on Dispatchers.IO.
 */
object GeminiService {
    private const val ROOT = "https://generativelanguage.googleapis.com/v1beta/"

    private fun http(path: String, key: String, body: JSONObject? = null): Pair<Int, String> {
        val url = URL(ROOT + path)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = if (body == null) "GET" else "POST"
            setRequestProperty("x-goog-api-key", key.trim())
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connectTimeout = 15000
            readTimeout = 45000
            if (body != null) doOutput = true
        }
        return try {
            if (body != null) conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = conn.responseCode
            val content = (if (status in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            status to content
        } finally { conn.disconnect() }
    }

    private fun apiMessage(raw: String): String = runCatching {
        JSONObject(raw).optJSONObject("error")?.optString("message")?.take(240)
            .orEmpty()
    }.getOrDefault("")

    /** Discover exactly which models the key can call, instead of guessing an obsolete model ID. */
    private fun availableModels(key: String): List<String> {
        val all = mutableListOf<String>()
        var page = ""
        var pages = 0
        do {
            val path = "models?pageSize=100" + if (page.isEmpty()) "" else
                "&pageToken=${URLEncoder.encode(page, "UTF-8")}"
            val (status, text) = http(path, key)
            if (status !in 200..299) {
                val reason = apiMessage(text)
                throw IllegalStateException(when (status) {
                    400, 401, 403 -> "Google rechazó la clave o sus permisos. Comprueba tu proyecto de AI Studio. $reason"
                    429 -> "Gemini superó la cuota disponible. Prueba de nuevo más tarde."
                    else -> "No fue posible consultar los modelos de Gemini (HTTP $status). $reason"
                }.trim())
            }
            val j = JSONObject(text)
            val models = j.optJSONArray("models") ?: JSONArray()
            for (i in 0 until models.length()) {
                val model = models.optJSONObject(i) ?: continue
                val name = model.optString("name")
                val methods = model.optJSONArray("supportedGenerationMethods") ?: JSONArray()
                if (name.startsWith("models/gemini-") &&
                    (0 until methods.length()).any { methods.optString(it) == "generateContent" } &&
                    !name.contains("image") && !name.contains("audio") &&
                    !name.contains("tts")) all.add(name)
            }
            page = j.optString("nextPageToken")
            pages++
        } while (page.isNotEmpty() && pages < 5)
        // Models shown in ListModels can still fail generation with 404 in some API projects;
        // retry the next model automatically if that happens.
        val preferences = listOf("models/gemini-2.5-flash-lite", "models/gemini-2.5-flash",
            "models/gemini-3-flash-preview", "models/gemini-2.0-flash")
        return all.distinct().sortedWith(compareBy<String> {
            val i = preferences.indexOf(it)
            if (i < 0) 100 else i
        }.thenBy { it })
    }

    fun generate(p: FitnessProfile, minutes: Int, rest: Int, key: String): List<WorkoutExercise> {
        require(key.trim().isNotEmpty()) { "Guarda tu clave de Gemini en Configuración." }
        val catalogue = ExerciseCatalog.items.entries.joinToString("\n") { "${it.key}: ${it.value.first}" }
        val prompt = """
            Eres un entrenador de actividad física general para usuarios adultos de MOTUS.
            Genera una sesión conservadora de gimnasio adecuada al tiempo indicado.
            No diagnostiques, no prescribas cargas extremas; respeta lesiones/limitaciones.
            NO envíes consejos médicos ni inventes ejercicios. Emplea SOLO IDs exactos del catálogo.
            Datos SIN nombre ni foto: edad=${p.age}, altura=${p.heightCm}cm,
            peso=${p.weightKg}kg, grasa=${p.bodyFat ?: "no indicada"}%,
            meta=${p.goal}, experiencia=${p.experience},
            días por semana=${p.daysPerWeek}, limitaciones=${p.limitations.ifBlank { "ninguna indicada" }}.
            Tiempo disponible hasta=${minutes}min (NO llenarlo todo si es innecesario), descanso entre series=${rest}s; se admiten pausas entre ejercicios de 60–300s.
            Elige 3-8 ejercicios; 1-4 series por ejercicio; workSec 25-240 segundos.
            Incluye calentamiento razonable; respeta tiempo y seguridad.
            CATÁLOGO:\n$catalogue
            Devuelve SOLAMENTE JSON: {"exercises":[{"id":"goblet_squat","sets":2,
            "reps":"8-12","workSec":45,"restSec":60}]}
        """.trimIndent()
        val body = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            put("generationConfig", JSONObject().put("responseMimeType", "application/json")
                .put("temperature", 0.25).put("maxOutputTokens", 3072))
        }
        val choices = availableModels(key)
        if (choices.isEmpty()) throw IllegalStateException(
            "No hay modelos de texto disponibles para esta clave de Gemini. Revisa Google AI Studio.")
        var lastError = ""
        for (name in choices.take(8)) {
            val (status, response) = http("$name:generateContent", key, body)
            if (status == 404) { lastError = apiMessage(response); continue }
            if (status !in 200..299) {
                val reason = apiMessage(response)
                throw IllegalStateException(when (status) {
                    400 -> "Gemini rechazó la solicitud. $reason"
                    401, 403 -> "Clave sin permiso para generar rutinas. $reason"
                    429 -> "Gemini alcanzó la cuota de tu clave. Conservamos tu rutina local."
                    else -> "Gemini no respondió (HTTP $status). $reason"
                }.trim())
            }
            val output = try {
                val text = JSONObject(response).getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
                JSONObject(text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim())
                    .getJSONArray("exercises")
            } catch (_: Exception) {
                throw IllegalStateException("Gemini devolvió un formato incorrecto. Conservamos la rutina local.")
            }
            val exercises = (0 until output.length()).mapNotNull { i ->
                val j = output.optJSONObject(i) ?: return@mapNotNull null
                val id = j.optString("id")
                if (id !in ExerciseCatalog.items) return@mapNotNull null
                WorkoutExercise(id, j.optInt("sets", 2).coerceIn(1, 4),
                    j.optString("reps", "8-12").take(24),
                    j.optInt("workSec", 45).coerceIn(25, 240),
                    j.optInt("restSec", rest).coerceIn(60, 300))
            }.distinctBy { it.id }.take(8)
            if (exercises.size >= 3) return exercises
            throw IllegalStateException("La rutina de Gemini llegó incompleta. Conservamos la rutina local.")
        }
        throw IllegalStateException("Google devolvió 404 para los modelos disponibles. $lastError".take(270))
    }
    /**
     * Document-to-JSON interpretation. Called only after a user chooses a PDF
     * or image and explicitly asks to analyze it. The account's BYOK key is
     * never embedded in the APK. Do not send any profile or medical records.
     *
     * Keep raw media ephemeral: bounded retries and no local file persistence.
     */
    internal suspend fun interpretDocument(
        prompt: String,
        mimeType: String,
        media: ByteArray,
        key: String,
        onProgress: suspend (String) -> Unit = {}
    ): JSONObject {
        require(key.isNotBlank()) { "Configura primero tu clave de Gemini en MotusAI." }
        require(mimeType in setOf("application/pdf", "image/jpeg", "image/png", "image/webp")) {
            "Tipo de documento no compatible con Gemini."
        }
        require(media.isNotEmpty() && media.size <= 8 * 1024 * 1024) {
            "El documento debe ocupar como máximo 8 MB."
        }
        val parts = JSONArray()
            .put(JSONObject().put("text", prompt))
            .put(JSONObject().put("inline_data", JSONObject()
                .put("mime_type", mimeType)
                .put("data", android.util.Base64.encodeToString(media, android.util.Base64.NO_WRAP))))
        val body = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject()
                .put("role", "user").put("parts", parts)))
            put("generationConfig", JSONObject()
                .put("responseMimeType", "application/json")
                .put("temperature", 0.1)
                .put("maxOutputTokens", 8192))
        }

        val choices = availableModels(key).filter {
            // Exclude experimental preview/image/audio-specific or unrelated models.
            !it.contains("image") && !it.contains("audio") && !it.contains("tts")
        }.sortedWith(compareBy<String> {
            when {
                it.contains("2.5-flash") && !it.contains("lite") -> 0
                it.contains("3-flash") -> 1
                it.contains("2.5-pro") -> 2
                it.contains("flash-lite") -> 3
                else -> 4
            }
        }.thenBy { it })
        require(choices.isNotEmpty()) {
            "No hay modelos compatibles disponibles para esta clave de Gemini."
        }

        // A temporary 503 means overload, not a malformed coach document.
        // Retry once on the first model; then try up to two other models from
        // the SAME user-selected Gemini provider. Cap requests to four.
        var lastStatus = 0
        var lastError = ""
        val retryable = setOf(408, 500, 502, 503, 504)
        for ((index, model) in choices.take(3).withIndex()) {
            if (index > 0) {
                onProgress("Probando otro modelo de Gemini…")
                delay(800L)
            }
            val attempts = if (index == 0) 2 else 1
            for (attempt in 0 until attempts) {
                val (status, response) = http("$model:generateContent", key, body)
                if (status == 404) {
                    lastStatus = status
                    lastError = apiMessage(response)
                    break
                }
                if (status in retryable) {
                    lastStatus = status
                    lastError = apiMessage(response)
                    if (attempt + 1 < attempts) {
                        onProgress("Gemini ocupado. Reintentando…")
                        delay(1600L)
                        continue
                    }
                    break
                }
                if (status !in 200..299) {
                    val reason = apiMessage(response)
                    throw IllegalStateException(when (status) {
                        400 -> "Gemini rechazó este archivo o solicitud. $reason"
                        401, 403 -> "Clave sin autorización para analizar documentos. $reason"
                        413 -> "El archivo es demasiado grande para esta solicitud."
                        429 -> "Se alcanzó el límite de consultas de tu clave Gemini. " +
                            "No se harán reintentos automáticos."
                        else -> "No se pudo analizar el documento (HTTP $status). $reason"
                    }.trim().take(360))
                }
                val json = JSONObject(response)
                val candidate = json.optJSONArray("candidates")?.optJSONObject(0)
                    ?: throw IllegalStateException(
                        "Gemini no devolvió una interpretación. Revisa el contenido del archivo."
                    )
                val fragments = candidate.optJSONObject("content")
                    ?.optJSONArray("parts") ?: JSONArray()
                val value = (0 until fragments.length()).joinToString("") { i ->
                    fragments.optJSONObject(i)?.optString("text").orEmpty()
                }.trim().removePrefix("```json")
                    .removePrefix("```")
                    .removeSuffix("```").trim()
                if (value.isBlank()) throw IllegalStateException(
                    "Gemini no encontró texto legible. Prueba otra fotografía."
                )
                return try {
                    JSONObject(value)
                } catch (_: org.json.JSONException) {
                    throw IllegalStateException(
                        "Gemini no devolvió un formato válido. No se guardó ningún dato."
                    )
                }
            }
        }
        if (lastStatus in retryable) throw IllegalStateException(
            "Gemini no responde temporalmente (HTTP $lastStatus). " +
                "Tu archivo sigue seleccionado. Prueba de nuevo en unos minutos; " +
                "no se guardó ningún dato."
        )
        throw IllegalStateException(
            "Gemini no dispone de un modelo compatible con esta clave. $lastError".take(300)
        )

    }

}

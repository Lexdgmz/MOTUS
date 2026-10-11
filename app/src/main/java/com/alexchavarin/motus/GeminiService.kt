package com.alexchavarin.motus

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
}

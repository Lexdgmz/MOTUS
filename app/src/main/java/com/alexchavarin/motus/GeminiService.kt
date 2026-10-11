package com.alexchavarin.motus

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Prototype BYOK integration. Call only on Dispatchers.IO.
 * For a publicly distributed app, replace direct BYOK with Firebase AI Logic/App Check or a protected backend.
 */
object GeminiService {
    fun generate(p: FitnessProfile, minutes: Int, rest: Int, key: String): List<WorkoutExercise> {
        require(key.isNotBlank()) { "Agrega tu clave en Configuración." }
        val catalogue = ExerciseCatalog.items.entries.joinToString("\n") { "${it.key}: ${it.value.first}" }
        val prompt = """
            Eres un planificador de actividad física general para adultos en una app llamada MOTUS.
            Diseña UNA sesión prudente para gimnasio. No prescribas tratamientos, ejercicio extremo,
            cargas máximas ni diagnostiques. Si hay limitaciones, evita movimientos potencialmente
            incompatibles y sugiere consultar a un profesional cuando corresponda.
            SOLO puedes elegir ejercicios del catálogo y devolver IDs exactos, sin inventar IDs.
            Perfil sin nombre/foto: edad=${p.age}; alturaCm=${p.heightCm}; pesoKg=${p.weightKg};
            porcentajeGrasa=${p.bodyFat?.toString() ?: "no informado"}; meta=${p.goal};
            nivel=${p.experience}; díasPorSemana=${p.daysPerWeek};
            limitaciones=${p.limitations.ifBlank { "ninguna indicada" }}.
            Duración disponible=$minutes minutos; descanso preferido=$rest segundos.
            Usa intensidad moderada, técnica segura, calentamiento y recuperación adecuada.
            Escoge entre 3 y 8 ejercicios, 1 a 4 series cada uno, workSec entre 25 y 240.
            La suma aproximada de trabajos y descansos debe caber en la duración solicitada.
            CATÁLOGO:
            $catalogue
            Devuelve EXCLUSIVAMENTE este JSON sin markdown:
            {"exercises":[{"id":"goblet_squat","sets":2,"reps":"8-12","workSec":45,"restSec":60}]}
        """.trimIndent()
        val payload = JSONObject().apply {
            put("contents", JSONArray().put(JSONObject().put("parts",
                JSONArray().put(JSONObject().put("text", prompt)))))
            put("generationConfig", JSONObject().put("responseMimeType", "application/json")
                .put("temperature", 0.3))
        }
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("x-goog-api-key", key)
            connectTimeout = 15000
            readTimeout = 30000
            doOutput = true
        }
        try {
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw IllegalStateException("Gemini devolvió HTTP $code. Revisa clave, modelo y cuota.")
            val text = JSONObject(body).getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
            val json = JSONObject(text)
            val exercises = json.getJSONArray("exercises")
            val list = (0 until exercises.length()).mapNotNull { i ->
                val j = exercises.optJSONObject(i) ?: return@mapNotNull null
                val id = j.optString("id")
                if (id !in ExerciseCatalog.items) return@mapNotNull null
                WorkoutExercise(
                    id = id,
                    sets = j.optInt("sets", 2).coerceIn(1, 4),
                    reps = j.optString("reps", "8-12").take(30),
                    workSec = j.optInt("workSec", 45).coerceIn(25, 240),
                    restSec = j.optInt("restSec", rest).coerceIn(15, 240)
                )
            }.distinctBy { it.id }.take(8)
            if (list.size < 3) throw IllegalStateException("Gemini devolvió una rutina incompleta.")
            return list
        } finally { conn.disconnect() }
    }
}

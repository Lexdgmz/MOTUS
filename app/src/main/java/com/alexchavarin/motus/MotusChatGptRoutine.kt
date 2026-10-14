package com.alexchavarin.motus

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Locally initiated and user-authorized ChatGPT plan use through SIWC OAuth.
 * Uses public Responses API only; store=false and stream=true are mandatory.
 * Never requests the user's ChatGPT password, session cookies or API key.
 */
internal object MotusChatGptRoutine {
    private const val ROOT = "https://api.openai.com/v1"

    private fun availableModel(token: String): String {
        val conn = (URL(ROOT + "/models").openConnection() as HttpURLConnection).apply {
            setRequestProperty("Authorization", "Bearer " + token)
            connectTimeout = 15000
            readTimeout = 30000
        }
        return try {
            if (conn.responseCode !in 200..299) error(
                "No se pudieron consultar los modelos de esta cuenta de ChatGPT."
            )
            val data = JSONObject(
                conn.inputStream.bufferedReader().use { it.readText() }
            ).optJSONArray("models") ?: JSONArray()
            (0 until data.length()).mapNotNull { i ->
                val item = data.optJSONObject(i) ?: return@mapNotNull null
                if (item.optString("visibility") == "list")
                    item.optString("slug").takeIf { it.isNotBlank() }
                else null
            }.firstOrNull() ?: error(
                "ChatGPT no presenta modelos disponibles para este plan."
            )
        } finally { conn.disconnect() }
    }

    private fun streamResponse(token: String, model: String, prompt: String): String {
        val body = JSONObject().apply {
            put("model", model)
            put("store", false)
            put("stream", true)
            put("max_output_tokens", 3500)
            put("input", JSONArray().put(
                JSONObject().put("role", "user").put(
                    "content", JSONArray().put(
                        JSONObject().put("type", "input_text").put("text", prompt)
                    )
                )
            ))
        }
        val conn = (URL(ROOT + "/responses").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Authorization", "Bearer " + token)
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "text/event-stream")
            doOutput = true
            connectTimeout = 15000
            readTimeout = 90000
        }
        try {
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = conn.responseCode
            if (status !in 200..299) throw IllegalStateException(
                when (status) {
                    401, 403 -> "ChatGPT rechazó el acceso. Reconecta tu cuenta."
                    429 -> "Límite de uso del plan de ChatGPT alcanzado."
                    else -> "ChatGPT no respondió (HTTP " + status + ")."
                }
            )
            val output = StringBuilder()
            var finished = false
            conn.inputStream.bufferedReader().use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data: ")) continue
                    val data = line.substringAfter("data: ").trim()
                    if (data == "[DONE]") break
                    val event = runCatching { JSONObject(data) }.getOrNull() ?: continue
                    when (event.optString("type")) {
                        "response.output_text.delta" ->
                            output.append(event.optString("delta"))
                        "response.completed" -> {
                            finished = true
                            if (output.isEmpty()) {
                                val pieces = event.optJSONObject("response")
                                    ?.optJSONArray("output")
                                if (pieces != null) for (i in 0 until pieces.length()) {
                                    val content = pieces.optJSONObject(i)
                                        ?.optJSONArray("content") ?: continue
                                    for (j in 0 until content.length()) {
                                        val p = content.optJSONObject(j) ?: continue
                                        if (p.optString("type") == "output_text") {
                                            output.append(p.optString("text"))
                                        }
                                    }
                                }
                            }
                            break
                        }
                        "response.failed", "error" -> break
                    }
                }
            }
            check(finished && output.isNotBlank()) {
                "ChatGPT no terminó la respuesta. La rutina local se conserva."
            }
            return output.toString()
        } finally { conn.disconnect() }
    }

    suspend fun generate(
        ctx: Context, profile: FitnessProfile,
        minutes: Int, rest: Int
    ): List<WorkoutExercise> {
        val token = MotusChatGptAuth.accessToken(ctx)
        val model = availableModel(token)
        val catalogue = ExerciseCatalog.items.entries.joinToString("\n") {
            it.key + ": " + it.value.first
        }
        val prompt = """
Eres un entrenador de actividad física no médico para personas adultas de MOTUS.
El usuario pidió expresamente personalizar una rutina de gimnasio.
Evita cargas extremas. Respeta lesiones y limitaciones declaradas.
Utiliza SOLAMENTE identificadores EXACTOS de este catálogo.
NO solicites ni uses nombres, fotos o datos no proporcionados.
Edad: @@age@@; altura: @@height@@ cm; peso: @@weight@@ kg.
Meta: @@goal@@; nivel: @@experience@@;
días por semana: @@days@@; limitaciones: @@limitations@@.
Tiempo disponible: @@minutes@@ minutos; descansos: @@rest@@ segundos.
Selecciona 3-8 ejercicios, 1-4 series, 25-240s de trabajo,
60-300s de descanso y calentamiento razonable.
Devuelve únicamente JSON, sin Markdown ni introducción:
{"exercises":[{"id":"goblet_squat","sets":2,
"reps":"8-12","workSec":45,"restSec":60}]}
CATÁLOGO:
@@catalogue@@
        """.trimIndent()
            .replace("@@age@@", profile.age.toString())
            .replace("@@height@@", profile.heightCm.toString())
            .replace("@@weight@@", profile.weightKg.toString())
            .replace("@@goal@@", profile.goal)
            .replace("@@experience@@", profile.experience)
            .replace("@@days@@", profile.daysPerWeek.toString())
            .replace("@@limitations@@", profile.limitations.ifBlank { "ninguna" })
            .replace("@@minutes@@", minutes.toString())
            .replace("@@rest@@", rest.toString())
            .replace("@@catalogue@@", catalogue)
        val raw = streamResponse(token, model, prompt)
        val json = try {
            JSONObject(raw.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```").trim())
        } catch (_: Exception) {
            throw IllegalStateException(
                "ChatGPT no devolvió JSON válido. Se conservó la rutina local."
            )
        }
        val exercises = json.optJSONArray("exercises") ?: JSONArray()
        val valid = (0 until exercises.length()).mapNotNull { index ->
            val row = exercises.optJSONObject(index) ?: return@mapNotNull null
            val id = row.optString("id")
            if (id !in ExerciseCatalog.items) return@mapNotNull null
            WorkoutExercise(
                id,
                row.optInt("sets", 2).coerceIn(1, 4),
                row.optString("reps", "8-12").take(24),
                row.optInt("workSec", 45).coerceIn(25, 240),
                row.optInt("restSec", rest).coerceIn(60, 300)
            )
        }.distinctBy { it.id }.take(8)
        require(valid.size >= 3) {
            "ChatGPT devolvió una rutina incompleta. Se conservó la rutina local."
        }
        return valid
    }
}

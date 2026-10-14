package com.alexchavarin.motus

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * User-owned provider keys, fixed HTTPS endpoints and explicit AI action.
 * Shares no data unless the user selected and consented to that provider.
 */
internal object MotusRemoteAiRoutine {
    private fun request(
        ctx: Context, provider: MotusAiChoice,
        profile: FitnessProfile, minutes: Int, rest: Int
    ): List<WorkoutExercise> {
        require(MotusRemoteAiKeys.isRemote(provider))
        require(MotusRemoteAiKeys.consent(ctx, provider)) {
            "Autoriza el envío de datos a " +
                MotusRemoteAiKeys.label(provider) + " en Configuración."
        }
        val apiKey = MotusRemoteAiKeys.read(ctx, provider)
        require(apiKey.isNotBlank()) {
            "Guarda tu clave de " + MotusRemoteAiKeys.label(provider) + "."
        }
        val catalogue = ExerciseCatalog.items.entries.joinToString("\n") {
            it.key + ": " + it.value.first
        }
        val prompt = buildString {
            appendLine("Eres un entrenador de actividad física general para adultos.")
            appendLine("El usuario solicita personalizar su rutina de gimnasio.")
            appendLine("Respeta limitaciones, propone cargas conservadoras y calentamiento.")
            appendLine("Emplea solamente los identificadores EXACTOS del catálogo.")
            appendLine("No inventes ejercicios ni sugieras tratamientos médicos.")
            appendLine("Edad: " + profile.age + "; altura: " + profile.heightCm +
                " cm; peso: " + profile.weightKg + " kg.")
            appendLine("Meta: " + profile.goal + "; experiencia: " + profile.experience)
            appendLine("Días/semana: " + profile.daysPerWeek)
            appendLine("Limitaciones: " +
                profile.limitations.ifBlank { "no indicadas" })
            appendLine("Tiempo disponible: " + minutes.coerceIn(30, 240) + " minutos.")
            appendLine("Descanso preferido: " + rest + " segundos.")
            appendLine("Devuelve entre 3 y 8 ejercicios, 1-4 series, workSec 25-240,")
            appendLine("restSec 60-300. Sólo JSON, sin markdown, formato:")
            appendLine("{\"exercises\":[{\"id\":\"goblet_squat\",\"sets\":2," +
                "\"reps\":\"8-12\",\"workSec\":45,\"restSec\":60}]}")
            appendLine("CATÁLOGO PERMITIDO:")
            append(catalogue)
        }
        val body = JSONObject().apply {
            put("model", MotusRemoteAiKeys.model(ctx, provider))
            put("messages", JSONArray()
                .put(JSONObject().put("role", "system").put(
                    "content", "Genera únicamente JSON de rutina conservadora."
                ))
                .put(JSONObject().put("role", "user").put("content", prompt)))
            put("stream", false)
            put("max_tokens", 3200)
        }
        val conn = (URL(MotusRemoteAiKeys.endpoint(provider))
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Authorization", "Bearer " + apiKey)
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connectTimeout = 15000
            readTimeout = 75000
            doOutput = true
        }
        try {
            conn.outputStream.use {
                it.write(body.toString().toByteArray(Charsets.UTF_8))
            }
            val status = conn.responseCode
            val responseBody = (if (status in 200..299) conn.inputStream
                else conn.errorStream)?.bufferedReader()?.use {
                it.readText().take(1_000_000)
            }.orEmpty()
            if (status !in 200..299) {
                val message = when (status) {
                    400 -> "El proveedor rechazó la solicitud o el modelo seleccionado."
                    401, 403 -> "La clave API no tiene acceso al modelo solicitado."
                    402 -> "Este proveedor exige saldo o facturación activa."
                    404 -> "El modelo solicitado no está disponible."
                    429 -> "Has alcanzado el límite de uso del proveedor."
                    in 500..599 -> "El servicio de IA no está disponible temporalmente."
                    else -> "Solicitud rechazada (HTTP " + status + ")."
                }
                // Do not show raw response bodies: they can contain private data.
                throw IllegalStateException(
                    MotusRemoteAiKeys.label(provider) + ": " + message
                )
            }
            val content = runCatching {
                JSONObject(responseBody)
                    .getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getString("content")
            }.getOrElse {
                throw IllegalStateException(
                    "El proveedor no devolvió texto de rutina. " +
                        "Se conserva tu rutina local."
                )
            }
            val fence = Char(96).toString().repeat(3)
            val clean = content.trim()
                .removePrefix(fence + "json")
                .removePrefix(fence)
                .removeSuffix(fence)
                .trim()
            val output = runCatching {
                JSONObject(clean).getJSONArray("exercises")
            }.getOrElse {
                throw IllegalStateException(
                    "La IA no devolvió el formato de rutina esperado. " +
                        "Se conserva tu rutina local."
                )
            }
            val exercises = (0 until output.length()).mapNotNull { index ->
                val line = output.optJSONObject(index) ?: return@mapNotNull null
                val id = line.optString("id")
                if (id !in ExerciseCatalog.items) return@mapNotNull null
                WorkoutExercise(
                    id,
                    line.optInt("sets", 2).coerceIn(1, 4),
                    line.optString("reps", "8-12").take(24),
                    line.optInt("workSec", 45).coerceIn(25, 240),
                    line.optInt("restSec", rest).coerceIn(60, 300)
                )
            }.distinctBy { it.id }.take(8)
            check(exercises.size >= 3) {
                "La IA devolvió una rutina incompleta. " +
                    "Se conserva tu rutina local."
            }
            return exercises
        } finally {
            conn.disconnect()
        }
    }

    suspend fun generate(
        context: Context, provider: MotusAiChoice,
        profile: FitnessProfile, minutes: Int, rest: Int
    ): List<WorkoutExercise> = withContext(Dispatchers.IO) {
        request(context, provider, profile, minutes, rest)
    }
}

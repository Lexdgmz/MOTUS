package com.alexchavarin.motus

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.LocalDate

/** Only logged workouts are counted. Never infer old calories or favorite activities. */
data class MotusProfileMetrics(
    val sessions: Int,
    val days: Int,
    val totalMinutes: Int,
    val weekSessions: Int,
    val estimatedCalories: Int?,
    val favorites: List<String>
)

data class MotusEarnedTrophy(val title: String, val detail: String, val kind: String)

object MotusProfileStats {
    private const val FILE = "motus_profile_metrics_v1"
    private fun prefs(c: Context) = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    @Synchronized
    fun recordSession(c: Context, mode: String, durationMinutes: Int,
        weightKg: Float, exercises: List<String>, startedEpochMs: Long = 0L): Boolean {
        val p = prefs(c)
        val previous = runCatching { JSONArray(p.getString("workout_details", "[]")) }
            .getOrDefault(JSONArray())
        if (startedEpochMs > 0L && (0 until previous.length()).any { index ->
                previous.optJSONObject(index)?.optLong("startedAt", 0L) == startedEpochMs
            }) return true
        // MET-based, deliberately approximate and never presented as measured energy.
        val energy = MotusCalories.estimate(
            MotusSport.fromId(mode), weightKg, durationMinutes.toDouble()
        )
        val exerciseArray = JSONArray()
        exercises.distinct().forEach { exerciseArray.put(it) }
        previous.put(JSONObject().apply {
            put("date", System.currentTimeMillis())
            if (startedEpochMs > 0L) put("startedAt", startedEpochMs)
            put("sport", mode)
            put("minutes", durationMinutes)
            put("estimateKcal", energy)
            put("exercises", exerciseArray)
        })
        return p.edit().putString("workout_details", previous.toString()).commit()
    }

    fun read(c: Context): MotusProfileMetrics {
        val details = runCatching {
            JSONArray(prefs(c).getString("workout_details", "[]"))
        }.getOrDefault(JSONArray())
        val hits = mutableMapOf<String, Int>()
        var energy = 0
        for (i in 0 until details.length()) {
            val obj = details.optJSONObject(i) ?: continue
            energy += obj.optInt("estimateKcal", 0).coerceAtLeast(0)
            val exerciseList = obj.optJSONArray("exercises")
            if (exerciseList != null && exerciseList.length() > 0) {
                for (index in 0 until exerciseList.length()) {
                    val id = exerciseList.optString(index)
                    val name = ExerciseCatalog.items[id]?.first ?: continue
                    hits[name] = (hits[name] ?: 0) + 1
                }
            } else {
                val mode = obj.optString("sport")
                val label = when (mode) {
                    "walk" -> "Caminar"
                    "run" -> "Correr"
                    "cycle" -> "Ciclismo"
                    "swim" -> "Natación"
                    "hike" -> "Senderismo"
                    "box" -> "Boxeo"
                    "tennis" -> "Tenis"
                    "golf" -> "Golf"
                    "dance" -> "Baile"
                    "aerobics" -> "Aeróbics"
                    "gym" -> "Gimnasio"
                    else -> "Actividad libre"
                }
                hits[label] = (hits[label] ?: 0) + 1
            }
        }
        val legacy = c.getSharedPreferences("motus_settings", Context.MODE_PRIVATE)
        val history = runCatching {
            JSONArray(legacy.getString("session_history", "[]"))
        }.getOrDefault(JSONArray())
        val dates = mutableSetOf<LocalDate>()
        for (i in 0 until history.length()) {
            val ts = history.optLong(i, 0L)
            if (ts > 0L) dates.add(Instant.ofEpochMilli(ts)
                .atZone(ZoneId.systemDefault()).toLocalDate())
        }
        return MotusProfileMetrics(
            sessions = MotusStore.sessions(c),
            days = dates.size,
            totalMinutes = MotusStore.minutes(c),
            weekSessions = MotusStore.sessionsThisWeek(c),
            estimatedCalories = if (details.length() > 0) energy else null,
            favorites = hits.entries.sortedByDescending { it.value }
                .take(4).map { it.key }
        )
    }

    fun trophies(data: MotusProfileMetrics): List<MotusEarnedTrophy> {
        val earned = mutableListOf<MotusEarnedTrophy>()
        if (data.sessions >= 1) earned.add(
            MotusEarnedTrophy("Primer paso", "Primera sesión", "start"))
        if (data.sessions >= 5) earned.add(
            MotusEarnedTrophy("En movimiento", "5 sesiones", "sessions"))
        if (data.days >= 7) earned.add(
            MotusEarnedTrophy("Constancia", "7 días activos", "days"))
        if (data.totalMinutes >= 600) earned.add(
            MotusEarnedTrophy("10 horas", "Entrenamiento", "time"))
        return earned
    }

    /** True goal progress if a baseline and target exist; otherwise weekly training adherence. */
    fun goalProgress(profile: FitnessProfile, stats: MotusProfileMetrics): Pair<Float, String> {
        val start = profile.initialWeightKg
        val target = profile.targetWeightKg
        if (target != null && start > 0f && kotlin.math.abs(start - target) > .01f) {
            val fraction = ((profile.weightKg - start) / (target - start)).coerceIn(0f,1f)
            return fraction to "Progreso hacia tu peso objetivo"
        }
        val fatStart = profile.initialBodyFat
        val fatGoal = profile.targetBodyFat
        val fatCurrent = profile.bodyFat
        if (fatGoal != null && fatStart != null && fatCurrent != null &&
            kotlin.math.abs(fatStart - fatGoal) > .01f) {
            return ((fatCurrent-fatStart)/(fatGoal-fatStart)).coerceIn(0f,1f) to
                "Progreso hacia tu objetivo corporal"
        }
        return (stats.weekSessions.toFloat() / profile.daysPerWeek.coerceAtLeast(1))
            .coerceIn(0f,1f) to "Sesiones de esta semana"
    }
}

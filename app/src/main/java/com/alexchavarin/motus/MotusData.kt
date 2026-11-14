package com.alexchavarin.motus

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Only an age and body metrics are sent to Gemini when the user opts in. */
data class FitnessProfile(
    val name: String = "",
    val age: Int = 25,
    val heightCm: Int = 170,
    val weightKg: Float = 70f,
    val bodyFat: Float? = null,
    val goal: String = "Aumentar músculo",
    val experience: String = "Principiante",
    val daysPerWeek: Int = 3,
    val limitations: String = "",
    val targetWeightKg: Float? = null,
    val targetBodyFat: Float? = null,
    val initialWeightKg: Float = 0f,
    val initialBodyFat: Float? = null,
    val genderIdentity: String = ""
)

data class WorkoutExercise(
    val id: String,
    val sets: Int,
    val reps: String,
    val workSec: Int,
    val restSec: Int = 60,
    val seriesIds: List<String> = emptyList()
) {
    fun exerciseIdForSet(index: Int): String =
        seriesIds.getOrNull(index)?.takeIf { it in ExerciseCatalog.items } ?: id
    fun titleForSet(index: Int): String =
        ExerciseCatalog.items[exerciseIdForSet(index)]?.first ?: title
    val title get() = ExerciseCatalog.items[id]?.first ?: id
    val tip get() = ExerciseCatalog.items[id]?.second ?: "Haz cada repetición de forma controlada."
}

object ExerciseCatalog {
    // Fixed catalogue: the model only chooses identifiers from this list.
    val items = linkedMapOf(
        "squat" to ("Sentadilla" to "Rodillas alineadas y espalda neutra."),
        "goblet_squat" to ("Sentadilla goblet" to "Mantén la mancuerna cerca del pecho."),
        "leg_press" to ("Prensa de piernas" to "Evita bloquear completamente las rodillas."),
        "lunge" to ("Zancadas" to "Paso estable y tronco erguido."),
        "hip_bridge" to ("Puente de glúteos" to "Aprieta los glúteos arriba sin arquear la espalda."),
        "leg_curl" to ("Curl femoral" to "Sin rebotes; controla el regreso."),
        "lat_pulldown" to ("Jalón al pecho" to "Lleva la barra al frente sin tirar del cuello."),
        "cable_row" to ("Remo sentado" to "Espalda neutra y omóplatos hacia atrás."),
        "dumbbell_row" to ("Remo con mancuerna" to "Espalda estable y codo cercano al tronco."),
        "chest_press" to ("Press de pecho" to "Hombros estables; usa una carga cómoda."),
        "incline_pushup" to ("Flexiones inclinadas" to "Cuerpo firme y codos controlados."),
        "shoulder_press" to ("Press de hombro" to "Evita compensar arqueando la espalda."),
        "lateral_raise" to ("Elevaciones laterales" to "Sube hasta donde controles sin balancearte."),
        "biceps_curl" to ("Curl de bíceps" to "Mantén los codos cerca del torso."),
        "hammer_curl" to ("Curl martillo" to "Muñecas neutras y tronco quieto."),
        "triceps_pushdown" to ("Extensión de tríceps" to "No muevas los hombros al extender."),
        "overhead_triceps" to ("Extensión por encima de la cabeza" to "Codos estables y movimiento controlado."),
        "plank" to ("Plancha" to "Activa abdomen y respira de forma normal."),
        "dead_bug" to ("Dead bug" to "Mantén la zona lumbar estable."),
        "bike" to ("Bicicleta estática" to "Ritmo moderado que permita hablar."),
        "treadmill" to ("Caminadora" to "Empieza con velocidad cómoda y aumenta gradualmente."),
        "elliptical" to ("Elíptica" to "Movimiento fluido y hombros relajados."),
        "walk_warm" to ("Caminar · calentamiento" to "Comienza con pasos cómodos y respiración natural."),
        "walk_main" to ("Caminar · ritmo sostenido" to "Mantén un paso que te permita conversar."),
        "walk_cool" to ("Caminar · vuelta a la calma" to "Reduce poco a poco la velocidad."),
        "run_warm" to ("Correr · calentamiento" to "Empieza caminando rápido o trotando muy suave."),
        "run_main" to ("Correr · ritmo cómodo" to "Corre a un ritmo sostenible, evitando forzar la respiración."),
        "run_cool" to ("Correr · vuelta a la calma" to "Baja el ritmo y termina caminando."),
        "cycle_warm" to ("Ciclismo · calentamiento" to "Pedalea en una marcha ligera."),
        "cycle_main" to ("Ciclismo · ritmo sostenido" to "Mantén una cadencia cómoda y respeta la seguridad vial."),
        "cycle_cool" to ("Ciclismo · vuelta a la calma" to "Disminuye gradualmente el esfuerzo."),
        "swim_warm" to ("Natación · adaptación al agua" to "Comienza con largos suaves. Nada acompañado si es necesario."),
        "swim_main" to ("Natación · ritmo sostenido" to "Respeta tus pausas y mantén una técnica segura."),
        "swim_cool" to ("Natación · vuelta a la calma" to "Termina con largos tranquilos."),
        "free_warm" to ("Libre · preparación" to "Realiza movilidad suave para preparar el cuerpo."),
        "free_main" to ("Libre · entrenamiento" to "Adapta la intensidad a tu condición física."),
        "free_cool" to ("Libre · recuperación" to "Reduce el esfuerzo de forma gradual."),
        "box_track" to ("Boxeo · seguimiento" to "Entrena a tu ritmo. MOTUS registra tiempo y datos disponibles, sin imponer series."),
        "hike_track" to ("Senderismo · seguimiento" to "Entrena a tu ritmo. MOTUS registra tiempo y datos disponibles, sin imponer series."),
        "tennis_track" to ("Tenis · seguimiento" to "Entrena a tu ritmo. MOTUS registra tiempo y datos disponibles, sin imponer series."),
        "golf_track" to ("Golf · seguimiento" to "Entrena a tu ritmo. MOTUS registra tiempo y datos disponibles, sin imponer series."),
        "aerobics_track" to ("Aeróbics · seguimiento" to "Entrena a tu ritmo. MOTUS registra tiempo y datos disponibles, sin imponer series."),
        "dance_track" to ("Baile · seguimiento" to "Entrena a tu ritmo. MOTUS registra tiempo y datos disponibles, sin imponer series."),
        "free_track" to ("Libre · seguimiento" to "Entrena a tu ritmo. MOTUS registra tiempo y datos disponibles, sin imponer series.")
    )
}


/** Serialized active workout checkpoint. Kept separate from the user's saved routine. */
data class ActiveWorkoutState(
    val exerciseIndex: Int,
    val setIndex: Int,
    val segment: String,
    val remainingSec: Int,
    val totalSec: Int,
    val deadlineEpochMs: Long,
    val running: Boolean,
    val startedEpochMs: Long
)

object MotusStore {
    private const val PREFS = "motus_settings"
    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun hasProfile(c: Context): Boolean = prefs(c).contains("profile")
    fun saveProfile(c: Context, p: FitnessProfile) {
        prefs(c).edit().putString("profile", JSONObject().apply {
            put("name", p.name); put("age", p.age); put("height", p.heightCm)
            put("weight", p.weightKg.toDouble()); put("bodyFat", p.bodyFat?.toDouble() ?: JSONObject.NULL)
            put("goal", p.goal); put("experience", p.experience)
            put("days", p.daysPerWeek); put("limitations", p.limitations)
            put("targetWeight", p.targetWeightKg?.toDouble() ?: JSONObject.NULL)
            put("targetFat", p.targetBodyFat?.toDouble() ?: JSONObject.NULL)
            put("startWeight", p.initialWeightKg.toDouble())
            put("startFat", p.initialBodyFat?.toDouble() ?: JSONObject.NULL)
            put("genderIdentity", p.genderIdentity)
        }.toString()).apply()
    }
    fun getProfile(c: Context): FitnessProfile {
        val j = JSONObject(prefs(c).getString("profile", "{}") ?: "{}")
        return FitnessProfile(
            name = j.optString("name", ""), age = j.optInt("age", 25),
            heightCm = j.optInt("height", 170), weightKg = j.optDouble("weight", 70.0).toFloat(),
            bodyFat = if (j.isNull("bodyFat") || !j.has("bodyFat")) null else j.optDouble("bodyFat").toFloat(),
            goal = j.optString("goal", "Aumentar músculo"), experience = j.optString("experience", "Principiante"),
            daysPerWeek = j.optInt("days", 3), limitations = j.optString("limitations", ""),
            targetWeightKg = if (!j.has("targetWeight") || j.isNull("targetWeight")) null else j.optDouble("targetWeight").toFloat(),
            targetBodyFat = if (!j.has("targetFat") || j.isNull("targetFat")) null else j.optDouble("targetFat").toFloat(),
            initialWeightKg = j.optDouble("startWeight", j.optDouble("weight", 70.0)).toFloat(),
            initialBodyFat = if (j.has("startFat") && !j.isNull("startFat")) j.optDouble("startFat").toFloat()
                else if (j.has("bodyFat") && !j.isNull("bodyFat")) j.optDouble("bodyFat").toFloat() else null,
            genderIdentity = j.optString("genderIdentity", "")
        )
    }
    fun uiSoundsEnabled(c: Context) = prefs(c).getBoolean("ui_sounds_v1", true)
    fun setUiSoundsEnabled(c: Context, enabled: Boolean) =
        prefs(c).edit().putBoolean("ui_sounds_v1", enabled).apply()
    fun restSoundEnabled(c: Context) = prefs(c).getBoolean("rest_sound_v1", true)
    fun setRestSoundEnabled(c: Context, enabled: Boolean) =
        prefs(c).edit().putBoolean("rest_sound_v1", enabled).apply()
    fun restMotivationEnabled(c: Context) = prefs(c).getBoolean("rest_motivation_v1", true)
    fun setRestMotivationEnabled(c: Context, enabled: Boolean) =
        prefs(c).edit().putBoolean("rest_motivation_v1", enabled).apply()
    fun trophyPopupsEnabled(c: Context) = prefs(c).getBoolean("trophy_popups_v1", true)
    fun setTrophyPopupsEnabled(c: Context, enabled: Boolean) =
        prefs(c).edit().putBoolean("trophy_popups_v1", enabled).apply()
    fun notificationsEnabled(c: Context) = prefs(c).getBoolean("notifications", true)
    fun setNotificationsEnabled(c: Context, enabled: Boolean) = prefs(c).edit().putBoolean("notifications", enabled).apply()
    fun vibrateEnabled(c: Context) = prefs(c).getBoolean("vibrate", true)
    fun setVibrateEnabled(c: Context, enabled: Boolean) = prefs(c).edit().putBoolean("vibrate", enabled).apply()
    fun restSeconds(c: Context) = prefs(c).getInt("rest", 60).coerceIn(60, 300)
    fun saveRest(c: Context, value: Int) = prefs(c).edit().putInt("rest", value.coerceIn(60, 300)).apply()
    fun exerciseRestSeconds(c: Context) = prefs(c).getInt("rest_exercises", 90).coerceIn(60, 300)
    fun saveExerciseRest(c: Context, value: Int) = prefs(c).edit().putInt("rest_exercises", value.coerceIn(60, 300)).apply()
    fun sportId(c: Context) = prefs(c).getString("sport_mode", "gym") ?: "gym"
    fun saveSport(c: Context, id: String) = prefs(c).edit().putString("sport_mode", id).apply()
    fun gymMinutes(c: Context) = prefs(c).getInt("gym_minutes", 45).coerceIn(30, 240)
    fun saveGymMinutes(c: Context, value: Int) = prefs(c).edit().putInt("gym_minutes", value.coerceIn(30, 240)).apply()
    fun themeId(c: Context) = prefs(c).getString("motus_theme", "viola") ?: "viola"
    fun saveTheme(c: Context, id: String) = prefs(c).edit().putString("motus_theme", id).apply()
    fun oledEnabled(c: Context) = prefs(c).getBoolean("motus_oled", false)
    fun saveOled(c: Context, enabled: Boolean) =
        prefs(c).edit().putBoolean("motus_oled", enabled).apply()
    fun voiceEnabled(c: Context) = prefs(c).getBoolean("motus_voice_enabled", false)
    fun saveVoiceEnabled(c: Context, enabled: Boolean) =
        prefs(c).edit().putBoolean("motus_voice_enabled", enabled).apply()
    fun hasConsent(c: Context) = prefs(c).getBoolean("gemini_consent", false)
    fun saveConsent(c: Context, agree: Boolean) = prefs(c).edit().putBoolean("gemini_consent", agree).apply()
    fun saveWorkout(c: Context, list: List<WorkoutExercise>) {
        val arr = JSONArray()
        list.forEach { e -> arr.put(JSONObject().apply {
            put("id", e.id); put("sets", e.sets); put("reps", e.reps)
            put("work", e.workSec); put("rest", e.restSec)
            put("seriesIds", JSONArray().apply {
                e.seriesIds.forEach { seriesId -> put(seriesId) }
            })
        }) }
        prefs(c).edit().putString("last_workout", arr.toString()).apply()
    }
    fun getWorkout(c: Context): List<WorkoutExercise> {
        val arr = JSONArray(prefs(c).getString("last_workout", "[]"))
        return (0 until arr.length()).mapNotNull { i ->
            val j = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = j.optString("id")
            // Saved personal workouts may contain custom coach exercises.
            // Keep a bounded non-empty label without requiring catalog membership.
            if (id.isBlank() || id.length > 90) return@mapNotNull null
            val ids = j.optJSONArray("seriesIds")
            val sets = j.optInt("sets", 2).coerceIn(1, 5)
            WorkoutExercise(id, sets, j.optString("reps", "10"),
                j.optInt("work", 45).coerceIn(20, 14400), j.optInt("rest", 60).coerceIn(60, 300),
                (0 until (ids?.length() ?: 0).coerceAtMost(sets)).map { set ->
                    ids?.optString(set)?.takeIf { it in ExerciseCatalog.items } ?: id
                })
        }
    }
    fun saveActiveSession(c: Context, s: ActiveWorkoutState, durable: Boolean = false): Boolean {
        return prefs(c).edit().putString("active_workout", JSONObject().apply {
            put("exercise", s.exerciseIndex); put("set", s.setIndex)
            put("segment", s.segment); put("seconds", s.remainingSec)
            put("total", s.totalSec); put("deadline", s.deadlineEpochMs)
            put("running", s.running); put("started", s.startedEpochMs)
        }.toString()).let { editor ->
            if (durable) editor.commit() else { editor.apply(); true }
        }
    }
    fun getActiveSession(c: Context): ActiveWorkoutState? {
        val saved = prefs(c).getString("active_workout", null) ?: return null
        return runCatching {
            val j = JSONObject(saved)
            ActiveWorkoutState(
                j.getInt("exercise"), j.getInt("set"), j.getString("segment"),
                j.getInt("seconds"), j.getInt("total"), j.getLong("deadline"),
                j.getBoolean("running"), j.getLong("started")
            ).takeIf { it.exerciseIndex in getWorkout(c).indices }
        }.getOrNull()
    }
    fun clearActiveSession(c: Context) {
        prefs(c).edit().remove("active_workout").commit()
    }
    fun sessions(c: Context) = prefs(c).getInt("session_count", 0)
    fun minutes(c: Context) = prefs(c).getInt("total_minutes", 0)
    fun lastDate(c: Context) = prefs(c).getString("last_session", "") ?: ""
    fun sessionsThisWeek(c: Context): Int {
        val since = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val history = runCatching { JSONArray(prefs(c).getString("session_history", "[]")) }.getOrDefault(JSONArray())
        return (0 until history.length()).count { i ->
            val whenDone = Instant.ofEpochMilli(history.optLong(i))
                .atZone(ZoneId.systemDefault()).toLocalDate()
            !whenDone.isBefore(since)
        }
    }
    /** One successful completion per session, including retries after a crash. */
    @Synchronized
    fun logSession(c: Context, duration: Int, startedEpochMs: Long = 0L): Boolean {
        val p = prefs(c)
        if (startedEpochMs > 0L &&
            p.getLong("last_logged_workout_start", 0L) == startedEpochMs) return true
        val history = runCatching {
            JSONArray(p.getString("session_history", "[]"))
        }.getOrDefault(JSONArray())
        history.put(System.currentTimeMillis())
        val editor = p.edit()
            .putInt("session_count", p.getInt("session_count", 0) + 1)
            .putInt("total_minutes", p.getInt("total_minutes", 0) + duration.coerceAtLeast(1))
            .putString("last_session", LocalDate.now().toString())
            .putString("session_history", history.toString())
        if (startedEpochMs > 0L) editor.putLong("last_logged_workout_start", startedEpochMs)
        return editor.commit()
    }
}

/** Prototype's BYOK key is encrypted with a non-exportable Android Keystore key.
 *  Never commit a Gemini API key or add it to BuildConfig: APK secrets are extractable.
 */
object LocalKeyVault {
    private const val ALIAS = "motus-gemini-key"
    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).build())
        return generator.generateKey()
    }
    fun save(c: Context, value: String) {
        if (value.isBlank()) { c.getSharedPreferences("motus_key", 0).edit().remove("encrypted").apply(); return }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val bytes = cipher.iv + cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        c.getSharedPreferences("motus_key", 0).edit().putString("encrypted", Base64.encodeToString(bytes, Base64.NO_WRAP)).apply()
    }
    fun read(c: Context): String {
        return try {
            val value = c.getSharedPreferences("motus_key", 0).getString("encrypted", "") ?: ""
            if (value.isEmpty()) return ""
            val bytes = Base64.decode(value, Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
            String(cipher.doFinal(bytes.copyOfRange(12, bytes.size)), Charsets.UTF_8)
        } catch (_: Exception) { "" }
    }
}

/** Deterministic offline routine when Gemini isn't configured or unavailable. */
fun buildOfflineWorkout(p: FitnessProfile, minutes: Int, rest: Int): List<WorkoutExercise> {
    val cardio = p.goal == "Bajar de peso" || p.goal == "Mejorar resistencia"
    val ids = if (cardio) listOf("treadmill", "goblet_squat", "lat_pulldown", "chest_press", "bike", "dead_bug", "leg_press", "cable_row")
              else listOf("goblet_squat", "chest_press", "lat_pulldown", "leg_press", "shoulder_press", "cable_row", "biceps_curl", "plank")
    val beginner = p.experience == "Principiante"
    val sets = if (beginner) 2 else 3
    val limit = when {
        minutes <= 30 -> 4
        minutes <= 45 -> 5
        minutes <= 60 -> 6
        minutes <= 90 -> 7
        else -> 8 // A longer stay does not require excessive exercise volume.
    }
    return ids.take(limit).map { id ->
        val continuous = id in setOf("bike", "treadmill", "elliptical")
        WorkoutExercise(id, if (continuous) 1 else sets,
            if (continuous) "Ritmo suave" else if (id == "plank") "30 s" else "8–12",
            if (continuous) (minutes * 60 / 6).coerceIn(120, 900) else 45, rest)
    }
}

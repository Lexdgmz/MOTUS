package com.alexchavarin.motus

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * MOTUS Sync contract, local-only in Alpha 4.3.
 *
 * No credentials, network API, Firebase client or background uploader exist in this version.
 * All categories have explicit scopes; access to sensitive collections defaults to OFF.
 */
data class MotusSyncPolicy(
    val profile: Boolean = true,
    val routines: Boolean = true,
    val preferences: Boolean = true,
    val trainingHistory: Boolean = true,
    val bodyMeasurements: Boolean = false,
    val progressPhotos: Boolean = false,
    val heartRate: Boolean = false,
    val gpsRoutes: Boolean = false
) {
    fun selected(): List<String> = buildList {
        if (profile) add("profile")
        if (routines) add("routines")
        if (preferences) add("preferences")
        if (trainingHistory) add("training_history")
        if (bodyMeasurements) add("body_measurements")
        if (progressPhotos) add("progress_photos")
        if (heartRate) add("heart_rate")
        if (gpsRoutes) add("gps_routes")
    }
}

/**
 * Local preference store independent from the future account identity.
 * Changing a scope DOES NOT enable an upload. Revoke should cause remote
 * category erasure when a future authenticated backend is configured.
 */
object MotusSyncSettings {
    private const val NAME = "motus_sync_policy_v1"
    private fun prefs(context: Context) = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun read(context: Context): MotusSyncPolicy {
        val p = prefs(context)
        return MotusSyncPolicy(
            profile = p.getBoolean("profile", true),
            routines = p.getBoolean("routines", true),
            preferences = p.getBoolean("preferences", true),
            trainingHistory = p.getBoolean("trainingHistory", true),
            bodyMeasurements = p.getBoolean("bodyMeasurements", false),
            progressPhotos = p.getBoolean("progressPhotos", false),
            heartRate = p.getBoolean("heartRate", false),
            gpsRoutes = p.getBoolean("gpsRoutes", false)
        )
    }

    fun save(context: Context, value: MotusSyncPolicy) {
        prefs(context).edit()
            .putBoolean("profile", value.profile)
            .putBoolean("routines", value.routines)
            .putBoolean("preferences", value.preferences)
            .putBoolean("trainingHistory", value.trainingHistory)
            .putBoolean("bodyMeasurements", value.bodyMeasurements)
            .putBoolean("progressPhotos", value.progressPhotos)
            .putBoolean("heartRate", value.heartRate)
            .putBoolean("gpsRoutes", value.gpsRoutes)
            .apply()
    }

    /** Random device identifier, not an advertising ID or a serial number. */
    fun deviceId(context: Context): String {
        val p = prefs(context)
        p.getString("device_id", null)?.takeIf { it.isNotBlank() }?.let { return it }
        val id = UUID.randomUUID().toString()
        p.edit().putString("device_id", id).apply()
        return id
    }

    // No real identity provider configured. Do not invent signed-in state.
    const val cloudConfigured: Boolean = false
}

/**
 * Whitelisted, schema-versioned draft of NON-SENSITIVE local sync data.
 *
 * No active timer, API keys, permissions, health records, photos, GPS coordinates,
 * Wear OS pairing secrets, or raw cache paths are ever included.
 *
 * Sensitive scopes are consent preferences only in Alpha 4.3. Their actual data
 * serializers and backend storage will be added after explicit account setup.
 */
object MotusSyncDraft {
    const val SCHEMA_VERSION: Int = 1

    fun build(context: Context, policy: MotusSyncPolicy = MotusSyncSettings.read(context)): JSONObject {
        val categories = JSONObject()
        val profile = MotusStore.getProfile(context)

        if (policy.profile && MotusStore.hasProfile(context)) {
            categories.put("profile", JSONObject()
                .put("name", profile.name)
                .put("experience", profile.experience)
                .put("daysPerWeek", profile.daysPerWeek))
        }

        if (policy.bodyMeasurements && MotusStore.hasProfile(context)) {
            categories.put("body_measurements", JSONObject()
                .put("age", profile.age)
                .put("heightCm", profile.heightCm)
                .put("weightKg", profile.weightKg.toDouble())
                .put("bodyFat", profile.bodyFat ?: JSONObject.NULL)
                .put("goal", profile.goal)
                .put("limitations", profile.limitations)
                .put("targetWeightKg", profile.targetWeightKg ?: JSONObject.NULL)
                .put("targetBodyFat", profile.targetBodyFat ?: JSONObject.NULL)
                .put("initialWeightKg", profile.initialWeightKg.toDouble())
                .put("initialBodyFat", profile.initialBodyFat ?: JSONObject.NULL))
        }

        if (policy.routines) {
            val exercises = JSONArray()
            MotusStore.getWorkout(context).forEach { e ->
                exercises.put(JSONObject()
                    .put("id", e.id)
                    .put("sets", e.sets)
                    .put("reps", e.reps)
                    .put("workSec", e.workSec)
                    .put("restSec", e.restSec))
            }
            categories.put("routines", JSONObject().put("exercises", exercises))
        }

        if (policy.preferences) {
            categories.put("preferences", JSONObject()
                .put("theme", MotusStore.themeId(context))
                .put("oled", MotusStore.oledEnabled(context))
                .put("sport", MotusStore.sportId(context))
                .put("gymMinutes", MotusStore.gymMinutes(context))
                .put("restSeconds", MotusStore.restSeconds(context))
                .put("exerciseRestSeconds", MotusStore.exerciseRestSeconds(context))
                .put("voiceEnabled", MotusStore.voiceEnabled(context))
                .put("notificationsEnabled", MotusStore.notificationsEnabled(context))
                .put("vibrateEnabled", MotusStore.vibrateEnabled(context)))
        }

        if (policy.trainingHistory) {
            // An initial compatibility snapshot of legacy totals. Future cloud
            // merging must NOT add these aggregates across devices.
            categories.put("training_history", JSONObject()
                .put("legacySessions", MotusStore.sessions(context))
                .put("legacyMinutes", MotusStore.minutes(context))
                .put("lastSessionDate", MotusStore.lastDate(context)))
        }

        return JSONObject()
            .put("schemaVersion", SCHEMA_VERSION)
            .put("sourceDeviceId", MotusSyncSettings.deviceId(context))
            .put("draftCreatedAtMs", System.currentTimeMillis())
            .put("categories", categories)
            .put("sensitiveMediaTransferImplemented", false)
    }
}

/**
 * Explicitly unimplemented cloud boundary.
 * A later adapter must provide authenticated per-user reads/writes and server-side
 * access control, and must recheck MotusSyncSettings before EVERY upload.
 */
interface MotusSyncTransport {
    suspend fun fetchChanges(accountId: String, cursor: String?): MotusSyncBatch
    suspend fun pushChanges(accountId: String, changes: MotusSyncBatch): MotusSyncReceipt
    suspend fun revokeScope(accountId: String, scope: String): MotusSyncReceipt
}

data class MotusSyncRecord(
    val id: String,
    val scope: String,
    val revision: Long,
    val updatedAtMs: Long,
    val deleted: Boolean,
    val payload: String
)
data class MotusSyncBatch(val schemaVersion: Int, val cursor: String?, val records: List<MotusSyncRecord>)
data class MotusSyncReceipt(val acceptedIds: List<String>, val cursor: String?, val error: String? = null)

/**
 * Future reconciliation rules:
 * - Stable IDs for each completed workout to deduplicate between devices.
 * - Server-assigned revisions. Never merge session counts by summing snapshots.
 * - A deletion is a tombstone that must propagate to all connected clients.
 * - Profile/settings conflicts resolve by server revisions, not phone clock.
 * - Active workout timers stay local to their originating device until proper
 *   ownership/lease semantics are implemented.
 * - Credential/API keys are never part of a sync record.
 */
object MotusSyncCapabilities {
    fun status(): String = "Preparación local · sin cuenta conectada ni sincronización activa"
    fun automaticSyncAvailable(): Boolean = MotusSyncSettings.cloudConfigured
}

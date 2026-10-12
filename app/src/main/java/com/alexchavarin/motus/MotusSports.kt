package com.alexchavarin.motus

/** Mode chosen by user. Tracking-only sports do not invent sets or repetitions. */
enum class MotusSport(
    val id: String, val label: String, val description: String,
    val met: Double, val trackingOnly: Boolean = false, val outdoors: Boolean = false
) {
    GYM("gym", "Gimnasio", "Fuerza y máquinas, con posibilidad de personalizar mediante Gemini.", 4.5),
    WALK("walk", "Caminar", "Calentamiento, caminata sostenida y recuperación.", 3.5, outdoors = true),
    RUN("run", "Correr", "Calentamiento, carrera y vuelta a la calma.", 8.0, outdoors = true),
    CYCLE("cycle", "Ciclismo", "Pedaleo suave, tramo principal y recuperación.", 6.8, outdoors = true),
    SWIM("swim", "Natación", "Sesión por tiempo. Los largos con reloj están pendientes.", 6.0),
    FREE("free", "Actividad libre", "Seguimiento general adaptado al tiempo disponible.", 3.5, trackingOnly = true),
    BOX("box", "Boxeo", "Registra tiempo y pulso de entrenamiento de boxeo, sin imponer rounds.", 7.8, trackingOnly = true),
    HIKE("hike", "Senderismo", "Tiempo, ruta GPS opcional, distancia y elevación.", 6.0, trackingOnly = true, outdoors = true),
    TENNIS("tennis", "Tenis", "Partido libre: duración y pulso, sin series inventadas.", 7.3, trackingOnly = true, outdoors = true),
    GOLF("golf", "Golf", "Recorrido libre: duración y seguimiento estimado.", 4.3, trackingOnly = true, outdoors = true),
    AEROBICS("aerobics", "Aeróbics", "Sesión libre con tiempo y gasto energético orientativo.", 6.5, trackingOnly = true),
    DANCE("dance", "Baile", "Sigue la duración y tu pulso mientras bailas.", 5.0, trackingOnly = true);
    companion object {
        fun fromId(id: String) = values().firstOrNull { it.id == id } ?: GYM
    }
}

/** MET estimates are NOT measured calories. Exercise intensity varies per person. */
object MotusCalories {
    fun estimate(sport: MotusSport, bodyKg: Float, activeMinutes: Double): Int =
        (sport.met * 3.5 * bodyKg.coerceIn(25f, 300f) / 200.0 *
            activeMinutes.coerceAtLeast(0.0)).toInt().coerceAtLeast(0)
}

/** A single duration-based tracker for free activities, not a fabricated routine. */
object SportRoutines {
    fun create(sport: MotusSport, minutes: Int, restSeconds: Int): List<WorkoutExercise> {
        require(sport != MotusSport.GYM)
        val totalSec = minutes.coerceIn(30, 240) * 60
        if (sport.trackingOnly) {
            return listOf(WorkoutExercise(sport.id + "_track", 1, "Seguimiento libre",
                totalSec, restSeconds))
        }
        val prefix = sport.id
        val startSec = (totalSec / 8).coerceIn(180, 420)
        val result = mutableListOf<WorkoutExercise>()
        fun blocks(id: String, duration: Int) {
            var remain = duration
            while (remain > 0) {
                val durationPart = minOf(remain, 840)
                result += WorkoutExercise(id, 1, "por tiempo", durationPart, restSeconds)
                remain -= durationPart
            }
        }
        blocks(prefix + "_warm", startSec)
        blocks(prefix + "_main", totalSec - 2 * startSec)
        blocks(prefix + "_cool", startSec)
        return result
    }
}

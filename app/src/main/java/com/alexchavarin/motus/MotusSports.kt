package com.alexchavarin.motus

/** Alpha 2 uses time-based plans. GPS tracks and wearable metrics are NOT yet implemented. */
enum class MotusSport(val id: String, val label: String, val description: String) {
    GYM("gym", "Gimnasio", "Fuerza y máquinas, con posibilidad de personalizar mediante Gemini."),
    WALK("walk", "Caminar", "Bloques de caminata por tiempo, desde ritmo suave hasta vuelta a la calma."),
    RUN("run", "Correr", "Calentamiento, carrera a ritmo cómodo y recuperación."),
    CYCLE("cycle", "Ciclismo", "Pedaleo suave, segmento principal y vuelta a la calma."),
    SWIM("swim", "Natación", "Sesión de piscina por tiempo. El conteo de largos con reloj está pendiente."),
    FREE("free", "Actividad libre", "Actividad general adaptada al tiempo disponible.");
    companion object {
        fun fromId(id: String) = values().firstOrNull { it.id == id } ?: GYM
    }
}

object SportRoutines {
    fun create(sport: MotusSport, minutes: Int, restSeconds: Int): List<WorkoutExercise> {
        require(sport != MotusSport.GYM)
        val prefix = sport.id
        val totalSec = minutes.coerceIn(30, 240) * 60
        val startSec = (totalSec / 8).coerceIn(180, 420)
        val endSec = startSec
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
        blocks(prefix + "_main", totalSec - startSec - endSec)
        blocks(prefix + "_cool", endSec)
        return result
    }
}

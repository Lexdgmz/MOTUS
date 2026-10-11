package com.alexchavarin.motus

/** Alternatives stay in the same broad movement group. */
object ExerciseAlternatives {
    private val groups = listOf(
        listOf("treadmill", "bike", "elliptical"),
        listOf("goblet_squat", "squat", "leg_press", "lunge"),
        listOf("hip_bridge", "leg_curl", "lunge", "leg_press"),
        listOf("lat_pulldown", "cable_row", "dumbbell_row"),
        listOf("chest_press", "incline_pushup"),
        listOf("shoulder_press", "lateral_raise"),
        listOf("biceps_curl", "hammer_curl"),
        listOf("triceps_pushdown", "overhead_triceps"),
        listOf("plank", "dead_bug")
    )
    fun forExercise(id: String): List<String> =
        (groups.firstOrNull { id in it } ?: ExerciseCatalog.items.keys.toList())
            .filter { it != id && it in ExerciseCatalog.items }
}

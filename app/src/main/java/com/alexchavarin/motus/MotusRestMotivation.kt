package com.alexchavarin.motus

/** Positive, specific and non-shaming rest messages; repeatable, not random spam. */
internal object MotusRestMotivation {
    private val acknowledgements = listOf(
        "¡Gran serie! Lo que acabas de completar también cuenta.",
        "Buen trabajo. Recupera el aliento, vas construyendo constancia.",
        "Una serie más conseguida. Date este tiempo para descansar.",
        "Tu esfuerzo de hoy merece reconocimiento.",
        "Cada bloque terminado es progreso. Aprovecha la recuperación.",
        "¡Bien hecho! Tu siguiente paso empieza cuando tú decidas."
    )
    private val halves = listOf(
        "Respira con calma. No necesitas apresurarte.",
        "Recuperar energía también forma parte del entrenamiento.",
        "Un pequeño descanso para continuar a tu propio ritmo.",
        "Tómate unos segundos para hidratarte, si lo necesitas."
    )
    private val finished = listOf(
        "¡Descanso completo! Toca Seguir cuando estés preparado.",
        "Ya recuperaste tu tiempo de descanso. Tú decides cuándo continuar.",
        "¡Listo para el próximo bloque! Pulsa Seguir cuando quieras.",
        "Tu próxima serie te espera. Pulsa Seguir para empezar."
    )

    fun onStart(exerciseIndex: Int, setIndex: Int, completed: Int, total: Int): String =
        if (total > 0 && completed >= total / 2 && completed > 1)
            "¡Ya superaste la mitad! ${acknowledgements[(exerciseIndex + setIndex) % acknowledgements.size]}"
        else acknowledgements[(exerciseIndex * 3 + setIndex) % acknowledgements.size]

    fun during(exerciseIndex: Int, setIndex: Int): String =
        halves[(exerciseIndex + setIndex) % halves.size]

    fun onFinished(exerciseIndex: Int, setIndex: Int): String =
        finished[(exerciseIndex + setIndex) % finished.size]
}

package com.alexchavarin.motus

import android.content.Context

data class MotusAward(val title: String, val condition: String, val unlocked: Boolean)

object MotusAwards {
    /** Derived from locally saved completed training sessions. No speculative distance medals. */
    fun all(context: Context): List<MotusAward> {
        val count = MotusStore.sessions(context)
        val time = MotusStore.minutes(context)
        val training = listOf(1, 5, 10, 20, 50, 100).map {
            MotusAward("Entrenamiento ×$it", "$it sesiones", count >= it)
        }
        val duration = listOf(30, 60, 300, 600, 1500).map {
            MotusAward("Movimiento ×$it", "$it minutos acumulados", time >= it)
        }
        return training + duration
    }
}

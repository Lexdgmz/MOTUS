package com.alexchavarin.motus

import android.content.Context
import org.json.JSONArray
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.time.DayOfWeek
import java.util.Locale

/** Only recorded sessions drive the evolution charts. No synthetic performance scores. */
internal data class MotusEvolutionSession(
    val day: LocalDate, val sport: MotusSport, val minutes: Int
)

internal object MotusEvolutionHistory {
    fun sessions(ctx: Context): List<MotusEvolutionSession> {
        val raw = ctx.getSharedPreferences("motus_profile_metrics_v1",
            Context.MODE_PRIVATE).getString("workout_details", "[]") ?: "[]"
        val entries = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
        val zone = ZoneId.systemDefault()
        return (0 until entries.length()).mapNotNull { i ->
            val row = entries.optJSONObject(i) ?: return@mapNotNull null
            val timestamp = row.optLong("date", 0L)
            val sport = MotusSport.values().firstOrNull { it.id == row.optString("sport") }
                ?: return@mapNotNull null
            if (timestamp <= 0L || timestamp > System.currentTimeMillis() + 86400000L)
                return@mapNotNull null
            MotusEvolutionSession(
                Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate(),
                sport, row.optInt("minutes").coerceIn(0, 1440)
            )
        }.sortedBy { it.day }
    }

    fun months(all: List<MotusEvolutionSession>, count: Int): List<Pair<String, Int>> {
        val current = YearMonth.now()
        return (count - 1 downTo 0).map { offset ->
            val month = current.minusMonths(offset.toLong())
            val total = all.filter { YearMonth.from(it.day) == month }.sumOf { it.minutes }
            month.month.getDisplayName(java.time.format.TextStyle.SHORT,
                Locale("es", "MX")).replaceFirstChar { it.uppercase() } to total
        }
    }

    fun weeks(all: List<MotusEvolutionSession>, count: Int = 8): List<Pair<String, Int>> {
        val monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return (count - 1 downTo 0).map { offset ->
            val start = monday.minusWeeks(offset.toLong())
            val end = start.plusDays(7)
            "${start.dayOfMonth}/${start.monthValue}" to
                all.count { !it.day.isBefore(start) && it.day.isBefore(end) }
        }
    }

    /** Four completed weeks only, ignoring the partial current week. */
    fun adherence(all: List<MotusEvolutionSession>, weeklyGoal: Int): Int? {
        if (all.isEmpty()) return null
        val todayMonday = LocalDate.now().with(
            TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val counts = (1..4).map { back ->
            val start = todayMonday.minusWeeks(back.toLong())
            all.count { !it.day.isBefore(start) && it.day.isBefore(start.plusDays(7)) }
        }
        // No invented 0% if every completed week predates the first tracked session.
        val first = all.first().day
        if (first.isAfter(todayMonday.minusWeeks(4))) return null
        return ((counts.count { it >= weeklyGoal.coerceAtLeast(1) } / 4f) * 100).toInt()
    }

    fun weekChange(all: List<MotusEvolutionSession>): Int? {
        val monday = LocalDate.now().with(
            TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val recentStart = monday.minusWeeks(4)
        val previousStart = recentStart.minusWeeks(4)
        val recent = all.count { !it.day.isBefore(recentStart) && it.day.isBefore(monday) }
        val previous = all.count { !it.day.isBefore(previousStart) && it.day.isBefore(recentStart) }
        return if (previous > 0) ((recent - previous) * 100f / previous).toInt() else null
    }
}

package com.alexchavarin.motus

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

/**
 * MOTUS 6.0 Alpha 1: local-first, private personal routine and meal-plan
 * database. AI is never required for CRUD, workout execution or groceries.
 * Saved separately from the active-session checkpoint and legacy settings.
 */
internal data class MotusPersonalRoutine(
    val key: String = UUID.randomUUID().toString(),
    val title: String,
    val coach: String = "",
    val day: String = "Cualquier día",
    val exercises: List<WorkoutExercise>,
    val source: String = "Creada en MOTUS"
)

internal data class MotusPlannedMeal(
    val key: String = UUID.randomUUID().toString(),
    val day: Int,
    val category: String,
    val title: String,
    // One ingredient per line. Example: "Arroz: 90 g".
    val ingredients: String,
    // 0 = one scheduled meal; 1/2 = alternative from an undated coach plan.
    val option: Int = 0
)

internal data class MotusGrocery(
    val key: String,
    val name: String,
    val quantity: Double,
    val unit: String
) {
    val amountLabel: String get() = if (quantity <= 0.0) "Cantidad por definir"
        else {
            val printed = if (quantity == quantity.toLong().toDouble())
                quantity.toLong().toString()
            else ((quantity * 10).roundToInt() / 10.0).toString()
            printed + " " + unit
        }
}

internal object MotusV6Store {
    private const val PREF = "motus_v6_personal_library"
    private fun p(ctx: Context) = ctx.applicationContext.getSharedPreferences(
        PREF, Context.MODE_PRIVATE
    )
    val dayLabels = listOf(
        "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"
    )
    val mealLabels = listOf("Desayuno", "Colación 1", "Comida",
        "Colación 2", "Cena", "Colación")

    fun routines(ctx: Context): List<MotusPersonalRoutine> = runCatching {
        val arr = JSONArray(p(ctx).getString("routines", "[]") ?: "[]")
        (0 until arr.length()).mapNotNull { index ->
            val item = arr.optJSONObject(index) ?: return@mapNotNull null
            val entries = item.optJSONArray("exercises") ?: JSONArray()
            val exercises = (0 until entries.length()).mapNotNull { n ->
                val e = entries.optJSONObject(n) ?: return@mapNotNull null
                val name = e.optString("id").trim().take(90)
                if (name.isBlank()) return@mapNotNull null
                WorkoutExercise(
                    name,
                    e.optInt("sets", 3).coerceIn(1, 8),
                    e.optString("reps", "10").take(40),
                    e.optInt("work", 45).coerceIn(15, 7200),
                    e.optInt("rest", 60).coerceIn(15, 900)
                )
            }
            val title = item.optString("title").trim().take(80)
            if (title.isBlank() || exercises.isEmpty()) null else MotusPersonalRoutine(
                key = item.optString("key").ifBlank { UUID.randomUUID().toString() },
                title = title,
                coach = item.optString("coach").take(80),
                day = item.optString("day", "Cualquier día").take(25),
                exercises = exercises,
                source = item.optString("source", "Creada en MOTUS").take(90)
            )
        }
    }.getOrDefault(emptyList())

    fun saveRoutine(ctx: Context, routine: MotusPersonalRoutine): Boolean {
        require(routine.title.isNotBlank() && routine.exercises.isNotEmpty())
        require(routine.exercises.size <= 60)
        val next = routines(ctx).toMutableList()
        val index = next.indexOfFirst { it.key == routine.key }
        if (index >= 0) next[index] = routine else next.add(0, routine)
        val arr = JSONArray()
        next.take(80).forEach { r ->
            val items = JSONArray()
            r.exercises.forEach { e ->
                items.put(JSONObject().apply {
                    put("id", e.id); put("sets", e.sets); put("reps", e.reps)
                    put("work", e.workSec); put("rest", e.restSec)
                })
            }
            arr.put(JSONObject().apply {
                put("key", r.key); put("title", r.title)
                put("coach", r.coach); put("day", r.day)
                put("source", r.source); put("exercises", items)
            })
        }
        return p(ctx).edit().putString("routines", arr.toString()).commit()
    }


    /** Atomic import: existing routines survive if a batch cannot be saved. */
    fun saveImportedRoutines(ctx: Context, incoming: List<MotusPersonalRoutine>): Boolean {
        if (incoming.isEmpty()) return false
        val previous = routines(ctx)
        if (previous.size + incoming.size > 80) return false
        if (incoming.any { item ->
                item.title.isBlank() || item.exercises.isEmpty() ||
                    item.exercises.size > 60 ||
                    item.exercises.any { ex ->
                        ex.id.isBlank() || ex.reps.isBlank() ||
                            ex.sets !in 1..8 || ex.workSec !in 15..7200 ||
                            ex.restSec !in 15..900
                    }
            }) return false
        val array = JSONArray()
        (incoming + previous).forEach { r ->
            val lines = JSONArray()
            r.exercises.forEach { e ->
                lines.put(JSONObject().apply {
                    put("id", e.id); put("sets", e.sets); put("reps", e.reps)
                    put("work", e.workSec); put("rest", e.restSec)
                })
            }
            array.put(JSONObject().apply {
                put("key", r.key); put("title", r.title)
                put("coach", r.coach); put("day", r.day)
                put("source", r.source); put("exercises", lines)
            })
        }
        return p(ctx).edit().putString("routines", array.toString()).commit()
    }

    fun removeRoutine(ctx: Context, key: String): Boolean {
        val next = routines(ctx).filterNot { it.key == key }
        val arr = JSONArray()
        next.forEach { r ->
            val exercises = JSONArray()
            r.exercises.forEach { e ->
                exercises.put(JSONObject().apply {
                    put("id", e.id); put("sets", e.sets); put("reps", e.reps)
                    put("work", e.workSec); put("rest", e.restSec)
                })
            }
            arr.put(JSONObject().apply {
                put("key", r.key); put("title", r.title)
                put("coach", r.coach); put("day", r.day)
                put("source", r.source); put("exercises", exercises)
            })
        }
        return p(ctx).edit().putString("routines", arr.toString()).commit()
    }

    fun meals(ctx: Context): List<MotusPlannedMeal> = runCatching {
        val arr = JSONArray(p(ctx).getString("meals", "[]") ?: "[]")
        (0 until arr.length()).mapNotNull { i ->
            val e = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = e.optString("title").trim()
            if (title.isBlank()) null else MotusPlannedMeal(
                key = e.optString("key").ifBlank { UUID.randomUUID().toString() },
                day = e.optInt("day", 0).coerceIn(0, 6),
                category = e.optString("category", "Comida").take(30),
                title = title.take(100),
                ingredients = e.optString("ingredients").take(3000),
                option = e.optInt("option", 0).coerceIn(0, 2)
            )
        }
    }.getOrDefault(emptyList())

    private fun persistMeals(ctx: Context, values: List<MotusPlannedMeal>): Boolean {
        val arr = JSONArray()
        values.take(200).forEach { e ->
            arr.put(JSONObject().apply {
                put("key", e.key); put("day", e.day)
                put("category", e.category); put("title", e.title)
                put("ingredients", e.ingredients)
                put("option", e.option)
            })
        }
        return p(ctx).edit().putString("meals", arr.toString()).commit()
    }

    fun saveMeal(ctx: Context, meal: MotusPlannedMeal): Boolean {
        require(meal.title.isNotBlank() && meal.day in -1..6)
        val next = meals(ctx).toMutableList()
        val index = next.indexOfFirst { it.key == meal.key }
        if (index >= 0) next[index] = meal else next.add(meal)
        return persistMeals(ctx, next)
    }

    /** Atomic meal-plan import; grocery list updates from stored meals. */
    fun saveImportedMeals(ctx: Context, incoming: List<MotusPlannedMeal>): Boolean {
        if (incoming.isEmpty()) return false
        val previous = meals(ctx)
        if (previous.size + incoming.size > 200) return false
        if (incoming.any { it.title.isBlank() || it.day !in -1..6 ||
                it.option !in 0..2 }) return false
        val keys = incoming.map { it.key }.toSet()
        // Reimporting the same document updates its draft options instead
        // of silently duplicating them in the library.
        return persistMeals(ctx, previous.filterNot { it.key in keys } + incoming)
    }

    fun removeMeal(ctx: Context, key: String): Boolean =
        persistMeals(ctx, meals(ctx).filterNot { it.key == key })

    /** Deterministic import from structured coach text, no AI/hallucination. */
    fun importRoutineText(text: String): List<WorkoutExercise> {
        return text.lineSequence().take(60).mapNotNull { line ->
            val parts = line.trim().split("|").map { it.trim() }
            if (parts.size < 3) return@mapNotNull null
            val label = parts[0].take(90)
            val sets = parts[1].toIntOrNull() ?: return@mapNotNull null
            if (label.isBlank() || sets !in 1..8 || parts[2].isBlank())
                return@mapNotNull null
            val catalogueId = ExerciseCatalog.items.entries.firstOrNull {
                comparable(it.key) == comparable(label) ||
                    comparable(it.value.first) == comparable(label)
            }?.key
            WorkoutExercise(
                catalogueId ?: label,
                sets,
                parts[2].take(40),
                (parts.getOrNull(3)?.toIntOrNull() ?: 45).coerceIn(15, 7200),
                (parts.getOrNull(4)?.toIntOrNull() ?: 60).coerceIn(15, 900)
            )
        }.toList()
    }

    /** DAY | MEAL TYPE | MEAL TITLE | ingredient: amount unit, ... */
    fun importMealText(text: String): List<MotusPlannedMeal> =
        text.lineSequence().take(150).mapNotNull { line ->
            val fields = line.split("|", limit = 4).map { it.trim() }
            if (fields.size < 3) return@mapNotNull null
            val day = dayLabels.indexOfFirst { comparable(it) == comparable(fields[0]) }
            if (day < 0 || fields[2].isBlank()) return@mapNotNull null
            MotusPlannedMeal(
                day = day,
                category = fields[1].ifBlank { "Comida" },
                title = fields[2].take(100),
                ingredients = fields.getOrNull(3)?.replace(", ", "\n") ?: ""
            )
        }.toList()

    private fun comparable(input: String): String =
        Normalizer.normalize(input.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("\\s+"), " ")

    /** Shopping totals follow the recorded diet only; no invented ingredients. */
    fun groceries(ctx: Context): List<MotusGrocery> {
        val amounts = linkedMapOf<String, MotusGrocery>()
        val expression = Regex(
            """^\s*(.+?)\s*(?:[:;|])\s*(\d+(?:[.,]\d+)?)\s*(g|kg|ml|l|pzas?|piezas?|unidades?|uds?)\s*$""",
            RegexOption.IGNORE_CASE
        )
        meals(ctx).filter { it.day in 0..6 && it.option == 0 }
            .forEach { meal ->
            // Undated coach alternatives are not seven meals each, and
            // option 1 + option 2 cannot be added together as groceries.
            meal.ingredients.lineSequence().forEach { row ->
                val line = row.trim().take(130)
                if (line.isBlank()) return@forEach
                val match = expression.matchEntire(line)
                val title = (match?.groupValues?.get(1) ?: line).trim().take(85)
                if (title.isBlank()) return@forEach
                val amount = match?.groupValues?.get(2)?.replace(",", ".")
                    ?.toDoubleOrNull()?.coerceIn(0.0, 1_000_000.0) ?: 0.0
                val unit = match?.groupValues?.get(3)?.lowercase(Locale.ROOT)
                    ?.let { when(it) {
                        "pieza", "piezas", "pza", "pzas", "unidad", "unidades", "ud", "uds" -> "piezas"
                        else -> it
                    } } ?: ""
                // Unknown amounts stay flagged for user review.
                val key = comparable(title) + "|" + unit
                val old = amounts[key]
                amounts[key] = MotusGrocery(
                    key, if (old == null) title else old.name,
                    (old?.quantity ?: 0.0) + amount, unit
                )
            }
        }
        return amounts.values.sortedBy { comparable(it.name) }
    }

    private fun weekKey(): String =
        LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()

    fun isBought(ctx: Context, key: String): Boolean =
        p(ctx).getStringSet("bought_" + weekKey(), emptySet())?.contains(key) == true

    fun setBought(ctx: Context, key: String, bought: Boolean): Boolean {
        val pref = p(ctx)
        val name = "bought_" + weekKey()
        val values = pref.getStringSet(name, emptySet()).orEmpty().toMutableSet()
        if (bought) values.add(key) else values.remove(key)
        return pref.edit().putStringSet(name, values).commit()
    }
}

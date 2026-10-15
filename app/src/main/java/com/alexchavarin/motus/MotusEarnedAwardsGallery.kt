package com.alexchavarin.motus

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import java.text.NumberFormat
import java.util.Locale

/** Fifteen evidence-backed milestones for each of the twelve MOTUS activities. */
internal data class MotusDisciplineMedal(
    val sport: MotusSport, val title: String, val requirement: String,
    val earned: Boolean, val tier: Int
)

internal object MotusDisciplineAwards {
    private val sessionMilestones = listOf(1, 2, 3, 5, 7, 10, 15, 20, 30)
    private val minuteMilestones = listOf(30, 60, 120, 240, 450, 900)
    private val titles = listOf("Primer paso", "El segundo impulso", "En marcha",
        "Cinco sesiones", "Semana de esfuerzo", "Diez entrenamientos",
        "Quince conquistas", "Veinte sesiones", "Treinta entrenamientos")

    fun all(ctx: Context): List<MotusDisciplineMedal> {
        val raw = runCatching {
            JSONArray(ctx.getSharedPreferences("motus_profile_metrics_v1",
                Context.MODE_PRIVATE).getString("workout_details", "[]"))
        }.getOrDefault(JSONArray())
        val sessions = mutableMapOf<String, Int>()
        val minutes = mutableMapOf<String, Int>()
        for (i in 0 until raw.length()) {
            val entry = raw.optJSONObject(i) ?: continue
            val key = entry.optString("sport")
            if (MotusSport.values().none { it.id == key }) continue
            sessions[key] = (sessions[key] ?: 0) + 1
            minutes[key] = (minutes[key] ?: 0) + entry.optInt("minutes").coerceAtLeast(0)
        }
        return MotusSport.values().flatMap { sport ->
            val count = sessions[sport.id] ?: 0
            val duration = minutes[sport.id] ?: 0
            val trainings = sessionMilestones.mapIndexed { index, threshold ->
                MotusDisciplineMedal(sport, titles[index],
                    "$threshold ${if (threshold == 1) "sesión" else "sesiones"}",
                    count >= threshold, index % 4)
            }
            val totalTime = minuteMilestones.mapIndexed { index, threshold ->
                MotusDisciplineMedal(sport,
                    listOf("Media hora", "Primera hora", "Dos horas",
                        "Cuatro horas", "Constancia brillante", "Quince horas")[index],
                    "$threshold minutos acumulados", duration >= threshold, (index + 1) % 4)
            }
            trainings + totalTime
        }
    }
}

@Composable
internal fun MotusEarnedAwardsGallery(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val pal = MotusStyle.current
    val awards = remember { MotusDisciplineAwards.all(ctx) }
    val earned = awards.filter { it.earned }
    val surface = if (pal.lightStatusIcons) Color.White else pal.middle
    Column(
        Modifier.fillMaxSize().background(pal.top)
            .systemBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp).padding(bottom = 144.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, "Volver", tint = pal.text)
            }
            Column(Modifier.weight(1f)) {
                Text("MOTUS · TU COLECCIÓN", color = MotusSicily.Deep,
                    letterSpacing = 1.7.sp, fontSize = 11.sp)
                Text("Mis logros", color = pal.text, fontSize = 33.sp,
                    fontWeight = FontWeight.Bold)
            }
            Icon(Icons.Rounded.EmojiEvents, null,
                tint = MotusSicily.Gold, modifier = Modifier.size(31.dp))
        }
        Surface(shape = RoundedCornerShape(26.dp),
            color = surface,
            border = BorderStroke(1.dp, pal.text.copy(alpha = .09f))) {
            Column(Modifier.fillMaxWidth().padding(19.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("MEDALLAS DESBLOQUEADAS", color = MotusSicily.Deep,
                    fontSize = 11.sp, letterSpacing = 1.6.sp)
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(earned.size.toString(), fontSize = 44.sp,
                        fontWeight = FontWeight.Bold, color = pal.text)
                    Text(" / ${awards.size}", fontSize = 18.sp,
                        modifier = Modifier.padding(bottom = 7.dp),
                        color = pal.text.copy(alpha = .55f))
                }
                Text("Cada medalla corresponde a entrenamientos reales que has completado. " +
                    "Cada disciplina tiene 15 desafíos.",
                    color = pal.text.copy(alpha = .72f), fontSize = 13.sp)
            }
        }
        if (earned.isEmpty()) {
            Surface(shape = RoundedCornerShape(23.dp), color = surface) {
                Column(Modifier.padding(21.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.EmojiEvents, null,
                        tint = MotusSicily.Sky, modifier = Modifier.size(41.dp))
                    Text("Tu primera medalla está esperando",
                        fontWeight = FontWeight.Bold, color = pal.text, fontSize = 19.sp)
                    Text("Completa una actividad en Entrenar y aparecerá aquí. " +
                        "Las sesiones antiguas sin disciplina identificable no se asignan automáticamente.",
                        color = pal.text.copy(alpha = .7f), fontSize = 13.sp)
                }
            }
        }
        MotusSport.values().forEach { sport ->
            val group = earned.filter { it.sport == sport }
            if (group.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp)
                        .background(MotusSicily.Sky.copy(alpha = .15f),
                            RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center) {
                        Icon(MotusSportSymbol.forSport(sport), null,
                            tint = MotusSicily.Deep, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(sport.label, color = pal.text,
                            fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("${group.size} de 15 conseguidos",
                            color = pal.text.copy(alpha = .65f), fontSize = 12.sp)
                    }
                }
                group.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { medal ->
                            MotusMedalTile(medal, Modifier.weight(1f))
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        Text("Insignias basadas en sesiones y minutos registrados en MOTUS. " +
            "Sin promesas sobre resultados físicos o rendimiento.",
            fontSize = 11.sp, color = pal.text.copy(alpha = .60f))
    }
}

/** Pastel medal/trophy/crown-inspired glass art, in the approved achievement palette. */
@Composable
private fun MotusMedalTile(medal: MotusDisciplineMedal, modifier: Modifier) {
    val pal = MotusStyle.current
    val first = listOf(Color(0xFFF275CE), Color(0xFF76B9FF),
        Color(0xFFBE9CFF), Color(0xFFFFAE66))[medal.tier]
    val second = listOf(Color(0xFF87D8FF), Color(0xFFF0B9FC),
        Color(0xFFFCE4A1), Color(0xFFFEBD19))[medal.tier]
    val symbol = when (medal.tier) {
        0 -> Icons.Rounded.MilitaryTech
        1 -> Icons.Rounded.EmojiEvents
        2 -> Icons.Rounded.Stars
        else -> Icons.Rounded.WorkspacePremium
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = if (pal.lightStatusIcons) Color.White else pal.middle,
        border = BorderStroke(1.dp, pal.text.copy(alpha = .08f))
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(Modifier.size(74.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(
                    first.copy(alpha = .9f), Color(0xFFF8F3FF),
                    second.copy(alpha = .94f)))),
                contentAlignment = Alignment.Center) {
                Icon(symbol, null, tint = Color.White,
                    modifier = Modifier.size(43.dp))
            }
            Text(medal.title, color = pal.text, fontSize = 13.sp,
                fontWeight = FontWeight.Bold, maxLines = 2)
            Text(medal.requirement, color = pal.text.copy(alpha = .64f),
                fontSize = 11.sp, maxLines = 2)
        }
    }
}

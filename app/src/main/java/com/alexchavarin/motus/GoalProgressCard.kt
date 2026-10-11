package com.alexchavarin.motus

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs


private data class GoalMetric(
    val current: Float, val baseline: Float, val target: Float,
    val unit: String, val label: String
) {
    val progress: Float get() = if (abs(target - baseline) < 0.0001f) {
        if (abs(current - target) < 0.0001f) 1f else 0f
    } else ((current - baseline) / (target - baseline)).coerceIn(0f, 1f)
}

@Composable
fun GoalProgressGraphic(profile: FitnessProfile, weeklySessions: Int) {
    val warm = MotusStyle.current.action
    val mint = MotusStyle.current.success
    val snow = MotusStyle.current.text
    val metric: GoalMetric? = when (profile.goal) {
        "Bajar de peso", "Aumentar músculo" -> profile.targetWeightKg?.let { t ->
            GoalMetric(profile.weightKg, profile.initialWeightKg.takeIf { it > 0 } ?: profile.weightKg,
                t, "kg", "Peso corporal")
        }
        "Tonificar" -> if (profile.bodyFat != null && profile.targetBodyFat != null) {
            GoalMetric(profile.bodyFat, profile.initialBodyFat ?: profile.bodyFat,
                profile.targetBodyFat, "%", "Grasa corporal")
        } else null
        "Mejorar resistencia" -> GoalMetric(weeklySessions.toFloat(), 0f,
            profile.daysPerWeek.toFloat(), "sesiones", "Actividad esta semana")
        else -> null
    }
    Text("OBJETIVO · ${profile.goal.uppercase()}", color = snow.copy(alpha = .88f),
        fontSize = 12.sp, letterSpacing = 1.sp)
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(17.dp)) {
        Box(Modifier.size(144.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(snow.copy(alpha = .18f), style = Stroke(12.dp.toPx()))
                val progress = metric?.progress ?: 0f
                drawArc(if (progress >= .999f) mint else warm, -90f,
                    360f * progress.coerceIn(0f, 1f), false,
                    style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (metric == null) "—" else "${(metric.progress * 100).toInt()}%",
                    color = snow, fontSize = 31.sp, fontWeight = FontWeight.Light)
                Text("completado", color = snow.copy(alpha = .75f), fontSize = 11.sp)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            if (metric == null) {
                Text("Define tu meta", color = snow, fontSize = 19.sp, fontWeight = FontWeight.Medium)
                Text("Añade el valor objetivo en Tu perfil para comenzar a medir tus cambios.",
                    color = snow.copy(alpha = .83f), fontSize = 12.sp, lineHeight = 17.sp)
            } else {
                Text(metric.label, color = snow.copy(alpha = .85f), fontSize = 13.sp)
                Text("Actual: ${metric.current.format()} ${metric.unit}", color = snow,
                    fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text("Meta: ${metric.target.format()} ${metric.unit}", color = snow,
                    fontSize = 15.sp)
                Text("Inicio: ${metric.baseline.format()} ${metric.unit}",
                    color = snow.copy(alpha = .72f), fontSize = 12.sp)
            }
        }
    }
    Text("El progreso usa tus mediciones registradas; no es una estimación de la IA.",
        color = snow.copy(alpha = .72f), fontSize = 11.sp)
}

private fun Float.format(): String = if (this % 1f == 0f) toInt().toString() else "%.1f".format(this)

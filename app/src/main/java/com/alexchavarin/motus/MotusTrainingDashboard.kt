package com.alexchavarin.motus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Polished, real-data training editor; no full-height photograph or decorative overlays. */
@Composable
fun MotusTrainingDashboard(
    minutes: Int, sport: MotusSport, onSport: (MotusSport) -> Unit,
    onMinutes: (Int) -> Unit, error: String,
    onBack: () -> Unit, onNext: () -> Unit, onWeather: () -> Unit,
    tablet: Boolean
) {
    val pal = MotusStyle.current
    val spacing = if (tablet) 24.dp else 18.dp
    val durationRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = spacing, vertical = 20.dp)
            .padding(bottom = if (tablet) 42.dp else 146.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("MOTUS / ENTRENAR", color = MotusVisual.Exercise,
            fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        Text("Entrenar", color = pal.text, fontSize = 33.sp,
            fontWeight = FontWeight.Bold, lineHeight = 37.sp)
        Text("Elige tu actividad y prepara una sesión a tu ritmo.",
            color = pal.text.copy(alpha = .62f), fontSize = 14.sp)

        // Keep weather advice in the first viewport, before the long sports list.
        MotusWeatherWidget(sport = sport, compact = true, onDetails = onWeather)

        // The single hero card is genuinely functional: it describes the selected sport.
        Surface(shape = RoundedCornerShape(26.dp),
            color = if (pal.lightStatusIcons) Color.White else pal.middle,
            border = BorderStroke(1.dp, if (pal.lightStatusIcons) Color(0xFFE9EDF2)
                else pal.glassEdge.copy(alpha = .2f))) {
            Row(Modifier.fillMaxWidth().padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(60.dp).background(
                    MotusVisual.Exercise.copy(alpha = .10f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center) {
                    Icon(MotusSportSymbol.forSport(sport), "Actividad seleccionada",
                        tint = MotusVisual.Exercise, modifier = Modifier.size(33.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Actividad seleccionada", color = pal.text.copy(alpha = .62f),
                        fontSize = 12.sp)
                    Text(sport.label, color = pal.text, fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold)
                    Text(sport.description, color = pal.text.copy(alpha = .76f),
                        fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
        }

        Text("Actividades", color = pal.text, fontSize = 20.sp,
            fontWeight = FontWeight.Bold)
        MotusSport.values().toList().chunked(if (tablet) 3 else 2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { option ->
                    MotusSportPill(option, option == sport, Modifier.weight(1f)) {
                        onSport(option)
                        scope.launch {
                            delay(120)
                            durationRequester.bringIntoView()
                        }
                    }
                }
                repeat((if (tablet) 3 else 2) - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
        Glass(Modifier.fillMaxWidth().bringIntoViewRequester(durationRequester)) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Timer, contentDescription = null,
                    tint = MotusVisual.Exercise, modifier = Modifier.size(21.dp))
                Text("Duración", color = pal.text, fontSize = 20.sp,
                    fontWeight = FontWeight.Bold)
            }
            MotusTimePicker(minutes, onMinutes,
                title = "TIEMPO DE ENTRENAMIENTO", compact = tablet)
            Text("De 30 minutos a 4 horas, con intervalos de 15 minutos.",
                color = pal.text.copy(alpha = .62f), fontSize = 12.sp)
        }
        if (sport.trackingOnly) {
            Text("Seguimiento libre con tiempo, lecturas disponibles del reloj y calorías estimadas.",
                color = pal.text.copy(alpha = .72f), fontSize = 12.sp)
        }
        if (error.isNotEmpty()) Text(error, color = pal.danger, fontSize = 13.sp)
        Button(onClick = onNext, modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MotusVisual.Exercise,
                contentColor = Color.White)) {
            Text(if (sport.trackingOnly) "Comenzar seguimiento" else "Ver mi rutina de hoy",
                fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Rounded.ArrowForward, contentDescription = null)
        }
        Glass(Modifier.fillMaxWidth()) {
            Text("Tu música", color = pal.text, fontSize = 17.sp,
                fontWeight = FontWeight.Bold)
            MotusMusicPlayer(compact = true)
        }
    }
}

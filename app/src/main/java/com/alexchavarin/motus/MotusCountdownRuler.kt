package com.alexchavarin.motus

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Passive version of the same 4.4.7 time selector track. The marker moves
 * with the persisted session timer; no gesture can alter a running workout.
 */
@Composable
fun MotusCountdownRuler(
    remainingSeconds: Int, durationSeconds: Int, isRest: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val pal = MotusStyle.current
    val progress = (1f - remainingSeconds.toFloat() /
        durationSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animated by animateFloatAsState(progress, tween(700),
        label = "Selector de tiempo en cuenta regresiva")
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (isRest) "DESCANSO · TIEMPO RESTANTE" else "TIEMPO RESTANTE",
            color = pal.text.copy(alpha = .65f), fontSize = 11.sp,
            letterSpacing = 1.1.sp, textAlign = TextAlign.Center)
        Text("%02d:%02d".format(remainingSeconds / 60, remainingSeconds % 60),
            color = pal.text, fontSize = if (compact) 36.sp else 55.sp, fontWeight = FontWeight.Light)
        Canvas(Modifier.fillMaxWidth().height(if (compact) 48.dp else 70.dp)) {
            val cy = size.height * .54f
            val segmentHeight = (if (compact) 26.dp else 34.dp).toPx()
            val padding = 16.dp.toPx()
            val width = (size.width - padding*2).coerceAtLeast(1f)
            val marker = padding + width * animated
            drawRoundRect(brush = Brush.horizontalGradient(listOf(
                pal.secondary.copy(alpha = .08f), MotusVisual.Time.copy(alpha = .17f),
                pal.secondary.copy(alpha = .08f))),
                topLeft = Offset(0f,cy-segmentHeight/2f),
                size = Size(size.width,segmentHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(17.dp.toPx()))
            val count = 17
            for (i in 0..count) {
                val x = padding + width * i/count
                val active = kotlin.math.abs(x-marker) < width/count * .8f
                val h = (if (compact) (if (i % 2 == 0) 20 else 13)
                    else (if (i % 2 == 0) 28 else 18)).dp.toPx()
                drawLine(
                    if (active) MotusVisual.Time else pal.text.copy(
                        alpha = if (x < marker) .46f else .24f),
                    Offset(x,cy-h/2f),Offset(x,cy+h/2f),
                    strokeWidth = (if(active) 3.5.dp else 1.5.dp).toPx(),
                    cap = StrokeCap.Round)
            }
            drawCircle(Brush.radialGradient(
                listOf(MotusVisual.Time.copy(alpha=.24f),MotusVisual.Time.copy(alpha=0f)),
                center=Offset(marker,cy),radius=20.dp.toPx()),
                radius=20.dp.toPx(),center=Offset(marker,cy))
            drawRoundRect(color=MotusVisual.Time,
                topLeft=Offset(marker-2.5.dp.toPx(),cy-(if (compact) 18.dp else 27.dp).toPx()),
                size=Size(5.dp.toPx(),(if (compact) 36.dp else 54.dp).toPx()),
                cornerRadius=androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()))
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            Text("INICIO",color=pal.text.copy(alpha=.56f),fontSize=10.sp)
            Text("${(animated * 100).toInt()}% TRANSCURRIDO",
                color=pal.text.copy(alpha=.65f),fontSize=10.sp)
            Text("FIN",color=pal.text.copy(alpha=.56f),fontSize=10.sp)
        }
    }
}

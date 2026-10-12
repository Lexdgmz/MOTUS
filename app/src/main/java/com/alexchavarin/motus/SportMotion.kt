package com.alexchavarin.motus

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/** Lightweight animated pictograms made of moving vector stick figures. */
@Composable
fun SportGlyph(sport: MotusSport, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "Deporte en movimiento")
    val phase by transition.animateFloat(0f, (2 * PI).toFloat(),
        infiniteRepeatable(tween(if (sport == MotusSport.BOX) 900 else 1600),
            RepeatMode.Restart), label = "Silueta")
    val wave = sin(phase).toFloat()
    val tint = MotusStyle.current.action
    Canvas(modifier.size(38.dp)) {
        val unit = size.minDimension / 100f
        fun line(x: Float, y: Float, xx: Float, yy: Float, stroke: Float = 5f) {
            drawLine(tint, Offset(x*unit,y*unit), Offset(xx*unit,yy*unit),
                strokeWidth=stroke*unit, cap=StrokeCap.Round)
        }
        drawCircle(tint, radius=8*unit, center=Offset(50*unit,22*unit))
        when (sport) {
            MotusSport.CYCLE -> {
                drawCircle(tint, 12*unit, Offset(22*unit,77*unit),style=Stroke(3*unit))
                drawCircle(tint, 12*unit, Offset(78*unit,77*unit),style=Stroke(3*unit))
                line(22f,77f,54f,68f);line(54f,68f,78f,77f)
                line(50f,31f,43f,49f);line(43f,49f,34f,65f+6*wave)
                line(43f,49f,57f,65f-6*wave)
                line(48f,38f,68f,46f);line(68f,46f,76f,42f)
            }
            MotusSport.SWIM -> {
                line(15f,78f,85f,78f,2f);line(25f,57f,75f,57f)
                line(50f,52f,69f,31f+8*wave)
                line(48f,60f,72f,70f-6*wave)
            }
            MotusSport.BOX -> {
                line(50f,32f,50f,65f)
                line(50f,41f,28f,30f-8*wave);line(28f,30f-8*wave,30f,18f-8*wave,8f)
                line(50f,41f,70f,29f+8*wave);line(70f,29f+8*wave,77f,20f+7*wave,8f)
                line(50f,65f,30f,87f);line(50f,65f,72f,87f)
            }
            MotusSport.TENNIS, MotusSport.GOLF -> {
                line(50f,32f,50f,63f);line(50f,42f,71f,52f+7*wave)
                line(50f,42f,29f,52f-6*wave)
                line(50f,63f,34f,87f);line(50f,63f,69f,87f)
                if (sport == MotusSport.TENNIS) {
                    drawCircle(tint, 13*unit, Offset(78*unit,(39+8*wave)*unit),style=Stroke(3*unit))
                    drawCircle(tint, 3*unit, Offset(93*unit,66*unit))
                } else {
                    line(71f,52f+7*wave,83f,78f+4*wave,2.5f)
                    line(80f,78f+4*wave,90f,78f+4*wave,3f)
                }
            }
            MotusSport.DANCE, MotusSport.AEROBICS -> {
                line(50f,32f,50f,63f)
                line(50f,39f,25f,25f+13*wave);line(50f,39f,75f,25f-13*wave)
                line(50f,63f,28f,81f-10*wave);line(50f,63f,77f,81f+8*wave)
            }
            else -> {
                line(50f,32f,50f,62f)
                line(50f,40f,28f,50f+9*wave);line(50f,40f,72f,50f-9*wave)
                line(50f,62f,32f,85f+7*wave);line(50f,62f,68f,85f-7*wave)
            }
        }
    }
}

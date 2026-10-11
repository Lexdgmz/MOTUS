package com.alexchavarin.motus

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Native animated frosted-glass mannequin; simplified guide, not an anatomy tutorial. */
@Composable
fun GlassExerciseVisual(exerciseId: String) {
    val motion = rememberInfiniteTransition(label = "training mannequin")
    val phase by motion.animateFloat(0f, 1f,
        infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "exercise repetition")
    val palette = MotusStyle.current
    Box(Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(27.dp))
        .background(Brush.verticalGradient(listOf(palette.glow.copy(alpha = .34f),
            palette.bottom.copy(alpha = .47f))))) {
        Canvas(Modifier.fillMaxSize()) {
            val unit = size.minDimension
            fun point(x: Float, y: Float) = Offset(size.width*x,size.height*y)
            fun glassLine(start: Offset, end: Offset, thick: Float = .022f) {
                drawLine(palette.glow.copy(alpha = .32f), start, end,
                    strokeWidth = unit * (thick * 2.15f), cap = StrokeCap.Round)
                drawLine(Color.White.copy(alpha = .56f), start, end,
                    strokeWidth = unit * thick, cap = StrokeCap.Round)
                drawLine(Color.White.copy(alpha = .85f), start, end,
                    strokeWidth = unit * thick * .20f, cap = StrokeCap.Round)
            }
            fun joint(o: Offset, radius: Float=.028f) {
                drawCircle(palette.glow.copy(alpha=.5f), radius=unit*radius*1.35f,center=o)
                drawCircle(Color.White.copy(alpha=.72f), radius=unit*radius,center=o)
                drawCircle(Color.White.copy(alpha=.30f),radius=unit*radius*.5f,center=o,
                    style=Stroke(1.dp.toPx()))
            }
            val squat = exerciseId in setOf("squat", "goblet_squat", "leg_press", "lunge", "hip_bridge", "leg_curl")
            val pull = exerciseId in setOf("lat_pulldown", "cable_row", "triceps_pushdown")
            val cardio = exerciseId in setOf("treadmill", "elliptical", "bike")
            val press = exerciseId in setOf("chest_press", "incline_pushup", "shoulder_press")
            val cy = if (squat) .46f + .13f*phase else .47f + if (cardio) .025f*phase else 0f
            val head = point(.5f,cy-.28f)
            val neck = point(.5f,cy-.18f)
            val shoulder = point(.5f,cy-.15f)
            val hip = point(.5f, cy+.05f)
            // translucent layered body and articulated joints
            glassLine(neck,hip,.045f)
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha=.87f),
                palette.glow.copy(alpha=.28f),Color.White.copy(alpha=.12f))),
                radius = unit*.067f, center=head)
            val lShoulder = point(.43f,cy-.14f)
            val rShoulder = point(.57f,cy-.14f)
            glassLine(lShoulder,rShoulder,.035f)
            val elbowY = if(pull) cy-.09f-.09f*phase else if(press) cy-.03f-.06f*phase else cy+.005f
            val lElbow = point(.36f,elbowY)
            val rElbow = point(.64f,elbowY)
            val wristY = if(pull) cy-.27f+.14f*phase else if(press) cy-.25f+.19f*phase else cy+.11f-.07f*phase
            val lWrist = point(if(cardio) .43f else .33f,wristY)
            val rWrist = point(if(cardio) .57f else .67f,wristY)
            glassLine(lShoulder,lElbow,.029f); glassLine(rShoulder,rElbow,.029f)
            glassLine(lElbow,lWrist,.027f); glassLine(rElbow,rWrist,.027f)
            if (pull || press || exerciseId=="biceps_curl") {
                val barY = if (pull) wristY else wristY-.015f
                glassLine(point(.29f,barY), point(.71f,barY),.016f)
                joint(lWrist,.018f); joint(rWrist,.018f)
            }
            val kneesY = if(squat) cy+.17f+.06f*phase else if(cardio) cy+.19f else cy+.24f
            val lk = point(.41f + if(cardio) .07f*phase else -.065f*phase, kneesY)
            val rk = point(.59f - if(cardio) .07f*phase else .065f*phase, kneesY)
            val lf = point(.35f + if(cardio) .15f*phase else 0f, .88f)
            val rf = point(.65f - if(cardio) .15f*phase else 0f, .88f)
            glassLine(hip,lk,.035f); glassLine(hip,rk,.035f)
            glassLine(lk,lf,.029f); glassLine(rk,rf,.029f)
            joint(hip,.038f); joint(lk); joint(rk); joint(lElbow,.023f); joint(rElbow,.023f)
            if (cardio) {
                drawLine(Color.White.copy(alpha=.48f),point(.16f,.91f),point(.83f,.91f),
                    unit*.01f,cap=StrokeCap.Round)
                if (exerciseId == "bike") {
                    drawCircle(Color.White.copy(alpha=.45f),unit*.16f,point(.53f,.78f),
                        style=Stroke(3.dp.toPx()))
                }
            }
        }
    }
}

package com.alexchavarin.motus

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

/** Realistic glass athlete illustrations with subtle looping motion.
 * These images are pose references, NOT biomechanical movement tutorials.
 */
@Composable
fun GlassExerciseVisual(exerciseId: String) {
    val image = when (exerciseId) {
        "treadmill", "elliptical" -> R.drawable.glass_treadmill
        "squat", "goblet_squat", "leg_press", "lunge", "hip_bridge", "leg_curl", "plank" -> R.drawable.glass_squat
        "lat_pulldown", "cable_row" -> R.drawable.glass_lat_pulldown
        "chest_press", "incline_pushup", "shoulder_press", "triceps_pushdown" -> R.drawable.glass_chest_press
        "bike" -> R.drawable.glass_bike
        else -> R.drawable.glass_biceps_curl
    }
    val motion = rememberInfiniteTransition(label = "glass athlete")
    val drift by motion.animateFloat(initialValue = -5f, targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "subtle pose movement")
    Box(Modifier.fillMaxWidth().height(260.dp)
        .clip(RoundedCornerShape(26.dp))
        .background(Brush.verticalGradient(listOf(MotusStyle.current.glow.copy(alpha = .50f), MotusStyle.current.bottom.copy(alpha = .42f))))) {
        Image(painterResource(image), "Figura atlética translúcida para el ejercicio",
            modifier = Modifier.fillMaxWidth().height(270.dp)
                .graphicsLayer {
                    translationY = drift
                    scaleX = 1.035f
                    scaleY = 1.035f
                }, contentScale = ContentScale.Crop,
            colorFilter = if (MotusStyle.current.id == "sunset") null else
                ColorFilter.tint(MotusStyle.current.glow, BlendMode.Modulate))
    }
}

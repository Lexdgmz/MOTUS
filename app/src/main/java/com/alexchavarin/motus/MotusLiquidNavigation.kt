package com.alexchavarin.motus

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Liquid Glass 2.0 on the phone. A predominantly transparent capsule allows
 * the backing gradient to transmit, while the optical highlight and lens
 * smoothly respond to the active category. Do not mistake this chromatic
 * optical simulation for pixel-sampling/backdrop refraction.
 */
@Composable
fun MotusLiquidNavigation(
    selected: String,
    onHome: () -> Unit,
    onGym: () -> Unit,
    onProgress: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit
) {
    val pal = MotusStyle.current
    val items = listOf(
        MotusNavElement("home", "Resumen", Icons.Rounded.FavoriteBorder, MotusVisual.Heart, onHome),
        MotusNavElement("gym", "Entrenar", Icons.Rounded.FitnessCenter, MotusVisual.Exercise, onGym),
        MotusNavElement("progress", "Evolución", Icons.Rounded.Insights, MotusVisual.Insight, onProgress),
        MotusNavElement("history", "Historial", Icons.Rounded.History, MotusVisual.Route, onHistory),
        MotusNavElement("settings", "Ajustes", Icons.Rounded.Settings, pal.text, onSettings)
    )
    val activeIndex = items.indexOfFirst { it.id == selected }.coerceAtLeast(0)
    val targetAccent = items[activeIndex].accent
    val animatedAccent by animateColorAsState(targetAccent,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "Tinte de reflejo ambiental")
    val lensPosition by animateFloatAsState(activeIndex.toFloat(),
        animationSpec = spring(dampingRatio = .73f, stiffness = Spring.StiffnessLow),
        label = "Lente flotante")
    val outline = RoundedCornerShape(35.dp)

    BoxWithConstraints(
        Modifier.fillMaxWidth().height(75.dp)
    ) {
        val widthPerTab = (maxWidth - 10.dp) / 5
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = outline,
            color = if (pal.lightStatusIcons) Color.White.copy(alpha = .105f)
                else pal.middle.copy(alpha = .20f),
            shadowElevation = if (pal.lightStatusIcons) 4.dp else 2.dp,
            border = BorderStroke(1.1.dp, Brush.sweepGradient(listOf(
                Color.White.copy(alpha = .88f),
                MotusVisual.Route.copy(alpha = .30f),
                Color.White.copy(alpha = .28f),
                animatedAccent.copy(alpha = .40f),
                Color.White.copy(alpha = .88f)
            )))
        ) {
            Box(Modifier.fillMaxSize().clip(outline)) {
                Canvas(Modifier.fillMaxSize()) {
                    val x = size.width * (lensPosition + .5f) / 5f
                    val span = size.width * .22f
                    drawRect(brush = Brush.horizontalGradient(
                        listOf(Color.Transparent,
                            animatedAccent.copy(alpha = .036f),
                            Color.White.copy(alpha = .16f),
                            animatedAccent.copy(alpha = .045f),
                            Color.Transparent),
                        startX = x - span,
                        endX = x + span))
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = .77f),
                            animatedAccent.copy(alpha = .37f),
                            Color.White.copy(alpha = .72f),
                            Color.Transparent)),
                        start = Offset(18.dp.toPx(), 1.2.dp.toPx()),
                        end = Offset(size.width - 18.dp.toPx(), 1.2.dp.toPx()),
                        strokeWidth = 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = .26f),
                            animatedAccent.copy(alpha = .26f),
                            Color.White.copy(alpha = .26f),
                            Color.Transparent)),
                        start = Offset(22.dp.toPx(), size.height - 1.4.dp.toPx()),
                        end = Offset(size.width - 22.dp.toPx(), size.height - 1.4.dp.toPx()),
                        strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round
                    )
                }
                // Optical lens moves independently from buttons and remains transparent.
                Surface(
                    modifier = Modifier.offset(x = 5.dp + widthPerTab * lensPosition)
                        .width(widthPerTab).fillMaxHeight().padding(3.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = animatedAccent.copy(alpha = if (pal.lightStatusIcons) .11f else .20f),
                    border = BorderStroke(1.dp, Brush.sweepGradient(listOf(
                        Color.White.copy(alpha = .78f),
                        animatedAccent.copy(alpha = .48f),
                        Color.White.copy(alpha = .26f),
                        Color.White.copy(alpha = .80f)
                    )))
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawRoundRect(brush = Brush.verticalGradient(listOf(
                            Color.White.copy(alpha = .25f),
                            Color.White.copy(alpha = .065f), Color.Transparent
                        )), cornerRadius = androidx.compose.ui.geometry.CornerRadius(27.dp.toPx()))
                    }
                }
                Row(Modifier.fillMaxSize().padding(horizontal = 5.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    items.forEach { item ->
                        val chosen = item.id == selected
                        val ink by animateColorAsState(
                            if (chosen) item.accent else pal.text.copy(alpha = .73f),
                            label = "Color de ${item.label}")
                        val scale by animateFloatAsState(
                            if (chosen) 1.055f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium),
                            label = "Presión de ${item.label}")
                        Column(Modifier.weight(1f).fillMaxHeight()
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            .liquidClickable(item.action),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(item.icon, contentDescription = item.label,
                                tint = ink, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.height(3.dp))
                            Text(item.label, fontSize = 10.sp, color = ink,
                                maxLines = 1, textAlign = TextAlign.Center,
                                fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
}

private data class MotusNavElement(
    val id: String, val label: String, val icon: ImageVector,
    val accent: Color, val action: () -> Unit
)

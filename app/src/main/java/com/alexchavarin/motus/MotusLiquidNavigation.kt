package com.alexchavarin.motus

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class MotusNavTab(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val action: () -> Unit
)

/**
 * MOTUS 5.1.7. Light-responsive floating optical dock.
 * The original navigation wiring and haptics stay untouched; only its
 * composition changes. No old theme-colored grey base remains behind it.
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
    val palette = MotusStyle.current
    val light = palette.lightStatusIcons
    val tabs = listOf(
        MotusNavTab("home", "Resumen", Icons.Rounded.Favorite, Color(0xFFFF315F), onHome),
        MotusNavTab("gym", "Entrenar", Icons.Rounded.FitnessCenter, Color(0xFF009CDF), onGym),
        MotusNavTab("progress", "Evolución", Icons.Rounded.Insights, Color(0xFF973999), onProgress),
        MotusNavTab("history", "Historial", Icons.Rounded.History, Color(0xFF268C81), onHistory),
        MotusNavTab("settings", "Ajustes", Icons.Rounded.Settings, Color(0xFF384258), onSettings)
    )
    val index = tabs.indexOfFirst { it.id == selected }.coerceAtLeast(0)
    val color by animateColorAsState(
        tabs[index].accent, animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "MOTUS navigation color"
    )
    val position by animateFloatAsState(
        index.toFloat(), animationSpec = spring(
            dampingRatio = .83f, stiffness = Spring.StiffnessMediumLow
        ), label = "MOTUS navigation floating lens"
    )
    val ink = if (light) Color(0xFF333B4B) else Color.White

    val glassMotion = rememberInfiniteTransition(label = "Reflejo MOTUS")
    val glimmer by glassMotion.animateFloat(
        initialValue = .12f, targetValue = .86f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6900),
            repeatMode = RepeatMode.Reverse
        ), label = "Reflejo de lente"
    )
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(79.dp)
            .padding(horizontal = 11.dp, vertical = 3.dp)
    ) {
        val cell = maxWidth / 5
        val glassShape = RoundedCornerShape(35.dp)
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = glassShape,
            color = if (light) Color.White.copy(alpha = .27f)
                else Color(0xFFC8E0F4).copy(alpha = .18f),
            border = BorderStroke(1.dp, Brush.linearGradient(listOf(
                Color.White.copy(alpha = .98f),
                Color.White.copy(alpha = .43f),
                Color(0xFFD5EEFF).copy(alpha = .83f),
                Color.White.copy(alpha = .96f)
            ))),
            shadowElevation = 8.dp
        ) {
            Box(Modifier.fillMaxSize().clip(glassShape)) {
                Canvas(Modifier.fillMaxSize()) {
                    // Translucent refracted highlights, rather than an opaque
                    // white/grey backing plate. The light slides slowly.
                    drawRect(Brush.verticalGradient(listOf(
                        Color.White.copy(alpha = .42f),
                        Color.White.copy(alpha = .13f),
                        Color(0xFFB3CDE5).copy(alpha = .07f)
                    )))
                    val center = Offset(size.width * glimmer, size.height * .06f)
                    drawCircle(Brush.radialGradient(
                        listOf(
                            Color.White.copy(alpha = .49f),
                            Color.White.copy(alpha = .09f),
                            Color.Transparent
                        ), center = center, radius = size.width * .52f
                    ), center = center, radius = size.width * .52f)
                    val edgePadding = 14.dp.toPx()
                    drawLine(
                        Brush.horizontalGradient(listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = .98f),
                            Color.White.copy(alpha = .39f),
                            Color.Transparent
                        )),
                        Offset(edgePadding, 1.dp.toPx()),
                        Offset(size.width - edgePadding, 1.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        Color.White.copy(alpha = .42f),
                        Offset(edgePadding, size.height - 1.dp.toPx()),
                        Offset(size.width - edgePadding, size.height - 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                // A restrained lens instead of the large pastel block that
                // protruded from the navigation bar on previous builds.
                Surface(
                    modifier = Modifier
                        .offset(x = cell * position)
                        .width(cell).fillMaxHeight().padding(5.dp),
                    color = color.copy(alpha = .115f),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.25.dp, Brush.verticalGradient(listOf(
                        Color.White.copy(alpha = .98f),
                        color.copy(alpha = .48f),
                        Color.White.copy(alpha = .66f)
                    ))),
                    shadowElevation = 2.dp
                ) {
                    Box(Modifier.fillMaxSize()) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawRect(Brush.verticalGradient(listOf(
                                Color.White.copy(alpha = .57f),
                                Color.White.copy(alpha = .07f),
                                color.copy(alpha = .025f)
                            )))
                            drawCircle(
                                Brush.radialGradient(listOf(
                                    Color.White.copy(alpha = .31f),
                                    Color.Transparent
                                ), center = Offset(size.width * .27f, 0f),
                                    radius = size.width * .86f),
                                center = Offset(size.width * .27f, 0f),
                                radius = size.width * .86f
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    tabs.forEach { tab ->
                        val chosen = tab.id == selected
                        val labelColor by animateColorAsState(
                            if (chosen) tab.accent else ink.copy(alpha = .83f),
                            label = "Nav label"
                        )
                        val haptic = rememberMotusHaptic()
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight()
                                .liquidClickable {
                                    haptic(MotusHapticEvent.NAVIGATE)
                                    tab.action()
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(tab.icon, contentDescription = tab.label,
                                tint = labelColor,
                                modifier = Modifier.size(if (chosen) 24.dp else 22.dp))
                            Spacer(Modifier.height(4.dp))
                            Text(tab.label, fontSize = 10.sp,
                                color = labelColor, maxLines = 1,
                                textAlign = TextAlign.Center,
                                fontWeight = if (chosen) FontWeight.Bold
                                    else FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

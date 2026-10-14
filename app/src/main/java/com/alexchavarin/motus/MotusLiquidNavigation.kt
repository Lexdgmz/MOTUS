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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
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


    // One continuous optical surface. Avoid strokes or child layers at
    // icon/text baseline; the previous white lines were visible through
    // an excessively transparent dock.
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(82.dp)
            .padding(horizontal = 11.dp, vertical = 3.dp)
    ) {
        val cell = maxWidth / 5
        val glassShape = RoundedCornerShape(34.dp)
        Box(
            Modifier.fillMaxSize()
                .shadow(8.dp, glassShape, clip = false)
                .clip(glassShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            if (light) Color(0xFFF7FAFC).copy(alpha = .92f)
                            else Color(0xFF24334B).copy(alpha = .88f),
                            if (light) Color(0xFFEBF5FB).copy(alpha = .86f)
                            else Color(0xFF34435D).copy(alpha = .86f),
                            if (light) Color(0xFFE5F0FA).copy(alpha = .92f)
                            else Color(0xFF1D2C42).copy(alpha = .90f)
                        )
                    )
                )
                .border(
                    BorderStroke(1.dp, Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = .95f),
                            Color.White.copy(alpha = .30f),
                            Color.White.copy(alpha = .81f)
                        )
                    )),
                    glassShape
                )
        ) {
            // Constrain the selection lens to ONE slot and draw no internal
            // rectangular Canvas that could create the small white square.
            val lensShape = RoundedCornerShape(28.dp)
            Box(
                Modifier.offset(x = cell * position)
                    .width(cell).fillMaxHeight()
                    .padding(horizontal = 3.dp, vertical = 4.dp)
                    .clip(lensShape)
                    .background(Brush.verticalGradient(listOf(
                        color.copy(alpha = .18f),
                        color.copy(alpha = .09f),
                        color.copy(alpha = .04f)
                    )))
                    .border(
                        BorderStroke(1.dp, color.copy(alpha = .33f)),
                        lensShape
                    )
            )
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                tabs.forEach { tab ->
                    val chosen = tab.id == selected
                    val tint by animateColorAsState(
                        if (chosen) tab.accent else ink.copy(alpha = .79f),
                        label = "Tinta navegación"
                    )
                    val haptic = rememberMotusHaptic()
                    Box(
                        Modifier.weight(1f).fillMaxHeight()
                            .liquidClickable {
                                haptic(MotusHapticEvent.NAVIGATE)
                                tab.action()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                tab.icon, contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(23.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                tab.label,
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                color = tint,
                                maxLines = 1,
                                softWrap = false,
                                textAlign = TextAlign.Center,
                                fontWeight = if (chosen) FontWeight.SemiBold
                                    else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

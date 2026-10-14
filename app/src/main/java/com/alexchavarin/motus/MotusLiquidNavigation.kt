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
 * MOTUS 5.1.5. Floating frosted optical dock.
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

    BoxWithConstraints(Modifier.fillMaxWidth().height(82.dp)
        .padding(horizontal = 10.dp)) {
        val cell = maxWidth / 5
        val glassShape = RoundedCornerShape(35.dp)
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = glassShape,
            color = if (light) Color.White.copy(alpha = .36f)
                else Color(0xFFB5CBED).copy(alpha = .22f),
            border = BorderStroke(1.2.dp, Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = .97f),
                    Color(0xFFCAE5FA).copy(alpha = .77f),
                    Color.White.copy(alpha = .90f)
                )
            )),
            shadowElevation = 12.dp
        ) {
            Box(Modifier.fillMaxSize().clip(glassShape)) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(Brush.horizontalGradient(listOf(
                        Color(0xFFFF315F).copy(alpha = .055f),
                        Color.White.copy(alpha = .10f),
                        Color(0xFF009CDF).copy(alpha = .075f)
                    )))
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(
                            Color.Transparent, Color.White.copy(alpha = .97f),
                            Color.White.copy(alpha = .27f), Color.Transparent)),
                        start = Offset(14.dp.toPx(), 1.3.dp.toPx()),
                        end = Offset(size.width - 14.dp.toPx(), 1.3.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                Surface(
                    modifier = Modifier.offset(x = cell * position)
                        .width(cell).fillMaxHeight().padding(3.dp),
                    color = if (light) Color.White.copy(alpha = .38f)
                        else color.copy(alpha = .35f),
                    shape = RoundedCornerShape(31.dp),
                    border = BorderStroke(1.2.dp, Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = .97f),
                            color.copy(alpha = .49f),
                            Color.White.copy(alpha = .84f)
                        )
                    )),
                    shadowElevation = 5.dp
                ) {
                    Box(Modifier.fillMaxSize()) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawRect(Brush.verticalGradient(listOf(
                                Color.White.copy(alpha = .57f),
                                color.copy(alpha = .075f),
                                Color.Transparent
                            )))
                        }
                    }
                }
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    tabs.forEach { tab ->
                        val chosen = tab.id == selected
                        val labelColor by animateColorAsState(
                            if (chosen) tab.accent else ink.copy(alpha = .80f),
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
                                modifier = Modifier.size(if (chosen) 25.dp else 23.dp))
                            Spacer(Modifier.height(5.dp))
                            Text(tab.label, fontSize = 10.sp,
                                color = labelColor, maxLines = 1,
                                textAlign = TextAlign.Center,
                                fontWeight = if (chosen)
                                    FontWeight.SemiBold else FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

package com.alexchavarin.motus

import android.os.Build
import com.kyant.backdrop.backdrops.LayerBackdrop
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
    onSettings: () -> Unit,
    backdrop: LayerBackdrop? = null,
    glassLabMode: String = "lens",
    labRefractionStrength: Float? = null,
    labOpacityStrength: Float? = null,
    labSampleYOffsetDp: Float = 0f
) {
    val palette = MotusStyle.current
    val light = palette.lightStatusIcons
    val reactive = backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    // Real refraction remains on the entire capsule. A second refraction
    // shader on the moving tab made each frame unnecessarily expensive.
    // Keep both independent layers only inside the opt-in diagnostics.
    val diagnostics = labRefractionStrength != null ||
        labOpacityStrength != null || glassLabMode != "lens" ||
        labSampleYOffsetDp != 0f
    val liveRefraction = labRefractionStrength?.coerceIn(0f, 1f)
    val liveOpacity = labOpacityStrength?.coerceIn(0f, 1f)
    val dockRefractionHeight = if (liveRefraction == null) 26.dp
        else (12f + 24f * liveRefraction).dp
    val dockRefractionAmount = if (liveRefraction == null) 43.dp
        else (14f + 48f * liveRefraction).dp
    val dockPearlOpacity = if (liveOpacity == null) {
        if (light) .34f else .32f
    } else (.10f + .60f * liveOpacity)
    val tabs = listOf(
        MotusNavTab("home", "Resumen", Icons.Rounded.Favorite, palette.action, onHome),
        MotusNavTab("gym", "Entrenar", Icons.Rounded.FitnessCenter, palette.action, onGym),
        MotusNavTab("progress", "Evolución", Icons.Rounded.Insights, palette.action, onProgress),
        MotusNavTab("history", "Historial", Icons.Rounded.History, palette.action, onHistory),
        MotusNavTab("settings", "Ajustes", Icons.Rounded.Settings, palette.action, onSettings)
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
    val ink = if (light) palette.text else Color.White

    BoxWithConstraints(
        Modifier.fillMaxWidth().height(72.dp)
            .padding(horizontal = 11.dp, vertical = 3.dp)
    ) {
        val cell = maxWidth / 5
        val glassShape = RoundedCornerShape(35.dp)
        Box(
            modifier = Modifier.fillMaxSize()
                // Backdrop already clips its own material. An extra
                // Compose shadow+clip pair creates redundant offscreen layers
                // and can interfere with sampling on some GPU drivers.
                .then(if (reactive) Modifier else
                    Modifier.shadow(9.dp, glassShape, clip = false).clip(glassShape))
                // Sample the page's real graphics layer BEFORE drawing the
                // navigation overlay. This makes the content behind the dock
                // move, blur and refract through opaque pearlescent glass.
                .then(
                    if (reactive) {
                        Modifier.motusReactiveGlass(
                            backdrop = backdrop,
                            shape = glassShape,
                            palette = palette,
                            tintAlpha = dockPearlOpacity,
                            blurRadius = 8.dp,
                            lensHeight = dockRefractionHeight,
                            lensAmount = dockRefractionAmount,
                            chromaticAberration = true,
                            labMode = glassLabMode,
                            labSampleYOffsetDp = labSampleYOffsetDp
                        )
                    } else {
                        // Android 8-11 and no-recording views keep our existing
                        // premium tint instead of displaying a broken shader.
                        Modifier.background(Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (light) .60f else .31f),
                                Color.White.copy(alpha = if (light) .30f else .17f),
                                Color(0xFFCAEBF8).copy(alpha = .18f)
                            )
                        ))
                    }
                )
                .border(
                    BorderStroke(1.dp, Brush.linearGradient(listOf(
                        Color.White.copy(alpha = .96f),
                        Color.White.copy(alpha = .39f),
                        Color(0xFFD5EEFF).copy(alpha = .85f)
                    ))),
                    glassShape
                )
        ) {
            // Lens is clipped by its OWN shape and never creates
            // a white rectangular layer at the label baseline.
            val lensShape = RoundedCornerShape(28.dp)
            Box(
                modifier = Modifier
                    .offset(x = cell * position)
                    .width(cell).fillMaxHeight()
                    .padding(5.dp)
                    .then(if (reactive) Modifier else Modifier.clip(lensShape))
                    .then(
                        if (reactive && !diagnostics) {
                            // The production bar already refracts the live
                            // page. This floating colored-glass highlight
                            // reuses that pass rather than launching another
                            // RenderEffect on each animated selection frame.
                            Modifier.background(
                                Brush.verticalGradient(listOf(
                                    Color.White.copy(alpha = .33f),
                                    color.copy(alpha = .18f),
                                    Color.White.copy(alpha = .07f)
                                )), lensShape
                            )
                        } else if (reactive && glassLabMode in listOf("raw", "clear")) {
                            Modifier.background(color.copy(alpha = .05f), lensShape)
                        } else if (reactive) {
                            // Retain double-layer diagnostic inspection.
                            Modifier.motusReactiveGlass(
                                backdrop = backdrop,
                                shape = lensShape,
                                palette = palette,
                                tintAlpha = .15f,
                                blurRadius = 3.dp,
                                lensHeight = if (liveRefraction == null) 19.dp
                                    else (8f + 20f * liveRefraction).dp,
                                lensAmount = if (liveRefraction == null) 30.dp
                                    else (8f + 34f * liveRefraction).dp,
                                chromaticAberration = true,
                                labMode = glassLabMode,
                                labSampleYOffsetDp = labSampleYOffsetDp
                            )
                        } else {
                            Modifier.background(Brush.verticalGradient(listOf(
                                Color.White.copy(alpha = .45f),
                                color.copy(alpha = .16f),
                                color.copy(alpha = .08f)
                            )))
                        }
                    )
                    // Accent remains extremely faint so actual background movement
                    // is not buried beneath a solid selection pill.
                    .background(color.copy(alpha =
                        if (reactive) .055f else .02f), lensShape)
                    .border(
                        BorderStroke(1.dp, Brush.linearGradient(listOf(
                            Color.White.copy(alpha = .97f),
                            color.copy(alpha = .42f),
                            Color.White.copy(alpha = .58f)
                        ))), lensShape
                    )
            )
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
                                modifier = Modifier.size(if (chosen) 32.dp else 28.dp))
                        }
                    }
                }
        }
    }
}

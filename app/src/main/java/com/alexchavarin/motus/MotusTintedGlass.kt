package com.alexchavarin.motus

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop

/**
 * Shared page capture for a small number of hero actions.
 * Other controls intentionally use the same lightweight pearlescent material
 * without allocating a separate RenderEffect for every tile or chip.
 */
internal val LocalMotusGlassBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/**
 * Colored MOTUS glass, independent of any screen's theme.
 *
 * Sampling (opt-in): low-cost 4dp backdrop blur, NOT a second AGSL lens.
 * The global nav already owns the expensive optical refraction pass.
 * Non-sampling controls retain a translucent glass gradient, highlight and
 * border; they never create an additional GPU offscreen layer.
 */
@Composable
internal fun Modifier.motusTintedGlass(
    tint: Color,
    shape: Shape,
    sampleBackdrop: Boolean = false,
    intensity: Float = .72f
): Modifier {
    val palette = MotusStyle.current
    val backdrop = LocalMotusGlassBackdrop.current
    val live = sampleBackdrop && backdrop != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val depth = intensity.coerceIn(.30f, .95f)
    // The shaded edges are deliberately not solid: photos and gradients can
    // remain perceptible through large buttons while keeping text legible.
    val surface = Brush.verticalGradient(
        listOf(
            Color.White.copy(alpha = if (palette.oled) .13f else .29f),
            tint.copy(alpha = if (live) depth * .78f else depth * .92f),
            tint.copy(alpha = if (live) depth * .66f else depth * .83f)
        )
    )
    val sheen = Brush.linearGradient(
        listOf(Color.White.copy(alpha = .76f),
            Color.White.copy(alpha = .15f),
            tint.copy(alpha = .62f),
            Color.White.copy(alpha = .60f))
    )
    return this
        .clip(shape)
        .then(if (live) Modifier.motusReactiveGlass(
            backdrop = backdrop,
            shape = shape,
            palette = palette,
            tintAlpha = if (palette.oled) .11f else .16f,
            blurRadius = 4.dp,
            labMode = "blur"
        ) else Modifier)
        .background(surface, shape)
        .border(BorderStroke(1.15.dp, sheen), shape)
}

@Composable
internal fun MotusTintedGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MotusStyle.current.action,
    enabled: Boolean = true,
    sampleBackdrop: Boolean = false,
    shape: RoundedCornerShape = RoundedCornerShape(22.dp),
    content: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val pressedScale by animateFloatAsState(
        targetValue = if (pressed && enabled) .975f else 1f,
        animationSpec = spring(dampingRatio = .75f,
            stiffness = Spring.StiffnessMedium),
        label = "MOTUS tinted glass button press"
    )
    Box(
        modifier = modifier
            // Only animate a tiny scale on press. No infinite animation.
            .graphicsLayer {
                scaleX = pressedScale
                scaleY = pressedScale
            }
            .motusTintedGlass(
                tint = if (enabled) tint else tint.copy(alpha = .52f),
                shape = shape,
                sampleBackdrop = sampleBackdrop && enabled
            )
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier.fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            content = content
        )
    }
}

/** Contrast-aware foreground for strongly colored glass buttons. */
internal fun motusTintedGlassInk(tint: Color): Color =
    if (tint.luminance() > .53f) Color(0xFF172239) else Color.White

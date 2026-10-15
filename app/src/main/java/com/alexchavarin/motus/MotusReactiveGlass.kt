package com.alexchavarin.motus

import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight

/**
 * MOTUS Reactive Glass alpha.
 *
 * This is an actual backdrop-based optical surface, not a translucent
 * rectangle: the backdrop layer captures the page BEFORE this modifier
 * paints the dock, so animated cards, photos and maps deform behind it.
 *
 * Backdrop 1.0.0 is Apache-2.0; MOTUS owns all of its UI and interactions.
 * Android 12/12L: live blur. Android 13+: blur and GPU refraction/dispersion.
 * Android 8-11: no layer allocation; callers retain their existing material.
 */
internal fun Modifier.motusReactiveGlass(
    backdrop: LayerBackdrop?,
    shape: Shape,
    palette: MotusPalette,
    tintAlpha: Float = if (palette.lightStatusIcons) .67f else .44f,
    blurRadius: Dp = 13.dp,
    lensHeight: Dp = 12.dp,
    lensAmount: Dp = 16.dp,
    chromaticAberration: Boolean = false
): Modifier {
    if (backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this

    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            blur(blurRadius.toPx())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lens(lensHeight.toPx(), lensAmount.toPx(),
                    chromaticAberration = chromaticAberration)
            }
        },
        highlight = { Highlight.Plain.copy(alpha = .67f) },
        shadow = null,
        onDrawSurface = {
            // Keep the pearl body noticeably opaque while preserving
            // legible movement and color from the actual content underneath.
            drawRect(palette.glass.copy(alpha = tintAlpha))
            drawRect(palette.glow.copy(alpha = .06f))
        }
    )
}

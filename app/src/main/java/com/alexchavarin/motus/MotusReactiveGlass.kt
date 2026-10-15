package com.alexchavarin.motus

import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.withTransform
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
    tintAlpha: Float = if (palette.lightStatusIcons) .34f else .32f,
    blurRadius: Dp = 8.dp,
    lensHeight: Dp = 26.dp,
    lensAmount: Dp = 43.dp,
    chromaticAberration: Boolean = false,
    // Glass Lab only. Production stays in "lens" for all other screens.
    labMode: String = "lens",
    labSampleYOffsetDp: Float = 0f
): Modifier {
    // Fully unobstructed control: establishes whether the original page
    // is actually located beneath the dock, independently from Backdrop.
    if (labMode == "clear") return this
    if (backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this

    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            if (labMode != "raw") {
                blur(if (labMode == "blur") 6.dp.toPx() else blurRadius.toPx())
            }
            if (labMode == "lens" &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                lens(
                    refractionHeight = lensHeight.toPx(),
                    refractionAmount = lensAmount.toPx(),
                    depthEffect = true,
                    chromaticAberration = chromaticAberration
                )
            }
        },
        highlight = if (labMode == "raw") null
            else { { Highlight.Default.copy(alpha = .91f) } },
        shadow = null,
        // A wrongly aligned sample can appear as a uniform pearl panel even
        // when the source layer itself contains vibrant pixels. This optional
        // translation is exposed ONLY by the diagnostics, never production.
        onDrawBackdrop = { drawBackdrop ->
            if (labSampleYOffsetDp == 0f) {
                drawBackdrop()
            } else {
                // Resolve Density while DrawScope is the implicit receiver,
                // before entering the nested DrawTransform scope.
                val verticalShiftPx = labSampleYOffsetDp.dp.toPx()
                withTransform({
                    translate(0f, verticalShiftPx)
                }) {
                    drawBackdrop()
                }
            }
        },
        onDrawSurface = {
            // Keep the pearl body noticeably opaque while preserving
            // legible movement and color from the actual content underneath.
            val glassAlpha = when (labMode) {
                "raw" -> .035f
                "blur" -> .13f
                else -> tintAlpha
            }
            drawRect(palette.glass.copy(alpha = glassAlpha))
            if (labMode == "lens") {
                drawRect(palette.glow.copy(alpha = .025f))
            }
        }
    )
}

package com.alexchavarin.motus

/**
 * A cover display is exposed as a compact app window by many Flip devices.
 *
 * The Android framework doesn't provide one consistent cross-vendor flag for
 * "this activity is on the outer screen". Using the current window dimensions
 * therefore supports different OEM cover launchers without hardcoding model
 * names. It also gives a useful compact layout in small freeform windows.
 *
 * Both dimensions must be compact. Normal portrait phone screens and unfolded
 * tablet screens keep the full experience.
 */
internal object MotusCoverWindow {
    private const val MAX_COVER_EDGE_DP = 600

    fun isCoverSized(widthDp: Int, heightDp: Int): Boolean =
        widthDp > 0 && heightDp > 0 &&
            widthDp <= MAX_COVER_EDGE_DP &&
            heightDp <= MAX_COVER_EDGE_DP
}

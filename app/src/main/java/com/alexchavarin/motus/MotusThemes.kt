package com.alexchavarin.motus

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** Fully independent palettes: changing theme affects every MOTUS screen immediately. */
data class MotusPalette(
    val id: String,
    val title: String,
    val subtitle: String,
    val top: Color,
    val middle: Color,
    val bottom: Color,
    val glow: Color,
    val action: Color,
    val secondary: Color,
    val info: Color,
    val warning: Color,
    val success: Color,
    val danger: Color,
    val text: Color = Color.White,
    val onLight: Color = Color(0xFF1E1720)
)

object MotusStyle {
    val themes = listOf(
        MotusPalette("sunset", "Solar", "Naranja y terracota",
            Color(0xFFAF2D19), Color(0xFFEB6324), Color(0xFF54201D),
            Color(0xFFFFC27E), Color(0xFFFD9426), Color(0xFFFC3158),
            Color(0xFF5FC9F8), Color(0xFFFECB2E), Color(0xFF53D769), Color(0xFFFC3D39)),
        MotusPalette("cosmos", "Cósmico", "Índigo, violeta y azul neón",
            Color(0xFF0C153E), Color(0xFF48338A), Color(0xFF10112F),
            Color(0xFFA58AFF), Color(0xFF7367F0), Color(0xFFEF6DDA),
            Color(0xFF64D1FF), Color(0xFFF5BE70), Color(0xFF54DBAB), Color(0xFFFF667E)),
        MotusPalette("forest", "Aurora", "Verde bosque, menta y turquesa",
            Color(0xFF093A3B), Color(0xFF147A69), Color(0xFF102A32),
            Color(0xFF89F8D3), Color(0xFF27C9A7), Color(0xFFA3E16D),
            Color(0xFF5FC9F8), Color(0xFFFAD36E), Color(0xFF77E49C), Color(0xFFFF7979)),
        MotusPalette("rose", "Atardecer", "Borgoña, rosa y coral",
            Color(0xFF571637), Color(0xFFC14B71), Color(0xFF31162F),
            Color(0xFFFFAEC5), Color(0xFFFF618F), Color(0xFFFFAD82),
            Color(0xFF9CD9FF), Color(0xFFFFCD79), Color(0xFF72E1B0), Color(0xFFFF5757))
    )
    var current by mutableStateOf(themes.first())
        private set
    fun select(id: String) { current = themes.firstOrNull { it.id == id } ?: themes.first() }
}

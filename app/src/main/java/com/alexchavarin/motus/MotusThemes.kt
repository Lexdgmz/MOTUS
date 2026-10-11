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
    val onLight: Color = Color(0xFF1E1720),
    val glass: Color = Color.White,
    val glassEdge: Color = Color.White,
    val glassText: Color = text,
    val lightStatusIcons: Boolean = false
)

object MotusStyle {
    val themes = listOf(
        MotusPalette("sunset", "Solar", "Crema, naranja y coral · claro",
            Color(0xFFFFF7EF), Color(0xFFFAD4B4), Color(0xFFF5E5D9),
            Color(0xFFFFA66F), Color(0xFFE76D27), Color(0xFFED6572),
            Color(0xFF398EBA), Color(0xFFD59D20), Color(0xFF2E9B69), Color(0xFFC34B55),
            text=Color(0xFF35241F), onLight=Color.White, glass=Color.White,
            glassEdge=Color.White, lightStatusIcons=true),
        MotusPalette("cosmos", "Cósmico", "Índigo, violeta y azul neón · oscuro",
            Color(0xFF0C153E), Color(0xFF48338A), Color(0xFF10112F),
            Color(0xFFA58AFF), Color(0xFF7367F0), Color(0xFFEF6DDA),
            Color(0xFF64D1FF), Color(0xFFF5BE70), Color(0xFF54DBAB), Color(0xFFFF667E),
            text=Color.White, onLight=Color(0xFF10112F)),
        MotusPalette("forest", "Aurora", "Marfil, menta y turquesa · claro",
            Color(0xFFF1FFFA), Color(0xFFCEEEE3), Color(0xFFDCF4E8),
            Color(0xFF7AE7CD), Color(0xFF168E83), Color(0xFF49A9B8),
            Color(0xFF237CC0), Color(0xFFB7852A), Color(0xFF23845B), Color(0xFFB8435B),
            text=Color(0xFF163C3A), onLight=Color.White, glass=Color.White,
            glassEdge=Color.White, lightStatusIcons=true),
        MotusPalette("rose", "Atardecer", "Borgoña, rosa y coral · oscuro",
            Color(0xFF571637), Color(0xFFC14B71), Color(0xFF31162F),
            Color(0xFFFFAEC5), Color(0xFFFF618F), Color(0xFFFFAD82),
            Color(0xFF9CD9FF), Color(0xFFFFCD79), Color(0xFF72E1B0), Color(0xFFFF5757),
            text=Color.White, onLight=Color(0xFF31162F))
    )
    var current by mutableStateOf(themes.first())
        private set
    fun select(id: String) { current = themes.firstOrNull { it.id == id } ?: themes.first() }
}

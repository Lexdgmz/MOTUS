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
    val lightStatusIcons: Boolean = false,
    val oled: Boolean = false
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
            text=Color.White, onLight=Color(0xFF31162F)),
        MotusPalette("pastel", "Aurora pastel", "Blanco, amarillo suave, azul cielo y rosa claro",
            Color(0xFFFBFCFF), Color(0xFFFFF1CC), Color(0xFFF8DCEB),
            Color(0xFF91D8FD), Color(0xFF3886BA), Color(0xFFEB9EC4),
            Color(0xFF4B9AC4), Color(0xFFCB9A27), Color(0xFF298872), Color(0xFFB94F6B),
            text=Color(0xFF273850), onLight=Color.White, glass=Color.White,
            glassEdge=Color.White, lightStatusIcons=true),
        MotusPalette("inferno", "Eclipse", "Negro, rojo, naranja y amarillo · oscuro",
            Color(0xFF050507), Color(0xFF2E090B), Color(0xFF100406),
            Color(0xFFFF652B), Color(0xFFFF8435), Color(0xFFEA3038),
            Color(0xFFFFBE54), Color(0xFFFFD36A), Color(0xFF8FDB85), Color(0xFFFF5B58),
            text=Color(0xFFFFF5E9), onLight=Color(0xFF14090A))
    )
    private var selectedTheme by mutableStateOf(themes.first { it.id == "pastel" })
    var oledEnabled by mutableStateOf(false)
        private set

    // OLED is independent of the selected color palette. The saved theme
    // supplies the accent while backgrounds are real black and text is ivory.
    val current: MotusPalette
        get() {
            val base = selectedTheme
            if (!oledEnabled) return base
            val accessibleAccent = when (base.id) {
                "sunset" -> Color(0xFFFFB077)
                "cosmos" -> Color(0xFFC5B5FF)
                "forest" -> Color(0xFF75E8C7)
                "rose" -> Color(0xFFFFAAC6)
                "pastel" -> Color(0xFFABDFFF)
                "inferno" -> Color(0xFFFFA141)
                else -> Color(0xFFFFC48F)
            }
            return base.copy(
                top = Color.Black, middle = Color.Black, bottom = Color.Black,
                glow = accessibleAccent, action = accessibleAccent,
                text = Color(0xFFFFF8ED), onLight = Color(0xFF17120F),
                glass = Color(0xFFFFF8ED), glassEdge = Color(0xFFFFE6C9),
                glassText = Color(0xFFFFF8ED),
                lightStatusIcons = false, oled = true
            )
        }
    fun select(id: String) {
        selectedTheme = themes.firstOrNull { it.id == id }
            ?: themes.first { it.id == "pastel" }
    }
    fun setOled(enabled: Boolean) { oledEnabled = enabled }
}

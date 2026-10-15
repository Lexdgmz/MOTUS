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
        MotusPalette("viola", "Viola", "Violeta, rosa y crema · predeterminado",
            Color(0xFF20112D), Color(0xFF4A245B), Color(0xFF271833),
            Color(0xFFC592F1), Color(0xFF9E60DE), Color(0xFFF08BC6),
            Color(0xFFB1CDFF), Color(0xFFF8C184), Color(0xFF89D8BE),
            Color(0xFFFF8E9C), text = Color.White,
            onLight = Color(0xFF22142C), glass = Color(0xFFF6E7FD),
            glassEdge = Color(0xFFF8DEFA)),
        MotusPalette("luigi", "Luigi", "Crema, lima y verdes naturales",
            Color(0xFFF8F9E9), Color(0xFFE1F3D2), Color(0xFFCDECC7),
            Color(0xFFC4E991), Color(0xFF267A49), Color(0xFF86B64C),
            Color(0xFF317C75), Color(0xFFE0AD51), Color(0xFF237A58),
            Color(0xFFB04854), text = Color(0xFF183B27),
            onLight = Color.White, lightStatusIcons = true),
        MotusPalette("sicily", "Sicily", "Azul cielo, vainilla y dorado",
            Color(0xFFFCFAE9), Color(0xFFD5EDFC), Color(0xFFF5E9C5),
            Color(0xFF9CD9FF), Color(0xFF1463B3), Color(0xFFF0BD44),
            Color(0xFF48A6CF), Color(0xFFF2B849), Color(0xFF3F9970),
            Color(0xFFBC545D), text = Color(0xFF183049),
            onLight = Color.White, lightStatusIcons = true),
        MotusPalette("ocean", "Ocean Blue", "Marino, azul profundo y hielo",
            Color(0xFF0B1930), Color(0xFF1A4269), Color(0xFF071322),
            Color(0xFF6FC9EF), Color(0xFF2C9BCD), Color(0xFF98D9F4),
            Color(0xFF6ECDF1), Color(0xFFF3C983), Color(0xFF80CFB1),
            Color(0xFFFF8799), text = Color.White,
            onLight = Color(0xFF0C203A)),
        MotusPalette("blush", "Blush", "Frambuesa, coral y durazno",
            Color(0xFFFFF2F0), Color(0xFFFBD3D8), Color(0xFFF8E4D5),
            Color(0xFFFF9BB2), Color(0xFFD84978), Color(0xFFF58B65),
            Color(0xFFD8669C), Color(0xFFE5A251), Color(0xFF409B75),
            Color(0xFFB93E63), text = Color(0xFF472338),
            onLight = Color.White, lightStatusIcons = true),
        MotusPalette("sunset", "Sunset", "Naranja, amarillo y crema",
            Color(0xFFFFF4DD), Color(0xFFFFCF8F), Color(0xFFFBE6CD),
            Color(0xFFFFBD61), Color(0xFFE16A21), Color(0xFFFFA22F),
            Color(0xFFDC8A39), Color(0xFFBC782B), Color(0xFF39855C),
            Color(0xFFC44952), text = Color(0xFF4A2E20),
            onLight = Color.White, lightStatusIcons = true)
    )
    private var selectedTheme by mutableStateOf(themes.first { it.id == "viola" })
    var oledEnabled by mutableStateOf(false)
        private set

    // OLED is independent of the selected color palette. The saved theme
    // supplies the accent while backgrounds are real black and text is ivory.
    val current: MotusPalette
        get() {
            val base = selectedTheme
            if (!oledEnabled) return base
            val accessibleAccent = when (base.id) {
                "viola" -> Color(0xFFD9B5FB)
                "luigi" -> Color(0xFF91E3AD)
                "sicily" -> Color(0xFFA1DBFF)
                "ocean" -> Color(0xFF9CDCF9)
                "blush" -> Color(0xFFFFB2C3)
                "sunset" -> Color(0xFFFFC285)
                else -> Color(0xFFD9B5FB)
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
        val normalized = when (id) {
            "pastel", "cosmos" -> "viola"
            "forest" -> "luigi"
            "rose" -> "blush"
            "inferno" -> "sunset"
            else -> id
        }
        selectedTheme = themes.firstOrNull { it.id == normalized }
            ?: themes.first { it.id == "viola" }
    }
    fun setOled(enabled: Boolean) { oledEnabled = enabled }
}

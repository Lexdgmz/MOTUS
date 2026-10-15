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
        // Reference palette 3552.jpg: night blue, steel blue,
        // porcelain and amber. One palette, no 6.8.1 tinted controls.
        MotusPalette(
            "smartglass", "MOTUS SmartGlass",
            "Azul noche, acero, porcelana y ámbar",
            top = Color(0xFF1D2D4E),
            middle = Color(0xFF3D6094),
            bottom = Color(0xFF1B3356),
            glow = Color(0xFF7297C9),
            action = Color(0xFFFDA311),
            secondary = Color(0xFFD1D2CD),
            info = Color(0xFF7BA3D1),
            warning = Color(0xFFFDA311),
            success = Color(0xFF82C0AA),
            danger = Color(0xFFE97579),
            text = Color(0xFFF4F5F4),
            onLight = Color(0xFF1A2942),
            glass = Color(0xFFD9DFE7),
            glassEdge = Color(0xFF9DB6D1),
            glassText = Color(0xFFF6F9FF),
            lightStatusIcons = false
        ),
        MotusPalette("viola", "Viola", "Orquídea, lavanda y rosa",
            Color(0xFF241334), Color(0xFF4E285E), Color(0xFF352045), Color(0xFFCB9DF0), Color(0xFFA46BE4), Color(0xFFEF9AC8), Color(0xFFB3D6F4), Color(0xFFF4BF85), Color(0xFF80D4B4), Color(0xFFF38DA0),
            text = Color(0xFFFFFFFF), onLight = Color(0xFF22152B),
            lightStatusIcons = false),
        MotusPalette("luigi", "Luigi", "Verde salvia, lima y crema",
            Color(0xFFF4F6E9), Color(0xFFD9EBC9), Color(0xFFB4D8AE), Color(0xFFB7E4A1), Color(0xFF397E58), Color(0xFF9AC35C), Color(0xFF4E9D8E), Color(0xFFDBAD59), Color(0xFF378A69), Color(0xFFB75A61),
            text = Color(0xFF24432D), onLight = Color.White,
            lightStatusIcons = true),
        MotusPalette("sicily", "Sicily", "Celeste, mantequilla y vainilla",
            Color(0xFFFCFAEF), Color(0xFFD7ECFA), Color(0xFFF5E8C8), Color(0xFFA6D7EF), Color(0xFF287BB9), Color(0xFFD9AC50), Color(0xFF53A5CC), Color(0xFFE9B655), Color(0xFF4B9A76), Color(0xFFBB606D),
            text = Color(0xFF253C54), onLight = Color.White,
            lightStatusIcons = true),
        MotusPalette("ocean", "Ocean Blue", "Azul petróleo, índigo y espuma",
            Color(0xFF071B33), Color(0xFF153B61), Color(0xFF0A213B), Color(0xFF70C4EB), Color(0xFF4C9ED4), Color(0xFF9BD8ED), Color(0xFF68D3E8), Color(0xFFF1C77C), Color(0xFF70CBAA), Color(0xFFF58C98),
            text = Color(0xFFFFFFFF), onLight = Color(0xFF22152B),
            lightStatusIcons = false),
        MotusPalette("blush", "Blush", "Rosa empolvado, fresa y melocotón",
            Color(0xFFFFF4F0), Color(0xFFF9D4D8), Color(0xFFF4E0D7), Color(0xFFF4A3BA), Color(0xFFC94778), Color(0xFFEC8F77), Color(0xFFD979A3), Color(0xFFDDA65A), Color(0xFF499B7C), Color(0xFFB84968),
            text = Color(0xFF4B293A), onLight = Color.White,
            lightStatusIcons = true),
        MotusPalette("sunset", "Sunset", "Mandarina, ámbar y melón",
            Color(0xFFFFF5E6), Color(0xFFFFD8AB), Color(0xFFF9B99B), Color(0xFFFFC06E), Color(0xFFD96830), Color(0xFFF0A33E), Color(0xFFDA8C55), Color(0xFFC68B42), Color(0xFF4D9975), Color(0xFFB95559),
            text = Color(0xFF563522), onLight = Color.White,
            lightStatusIcons = true),
        MotusPalette("aurora", "Aurora", "Rosa, lavanda, menta y cielo",
            Color(0xFFFFF5FA), Color(0xFFDCD9F9), Color(0xFFBEE9E4), Color(0xFFF5B8DD), Color(0xFF9068D2), Color(0xFF6ABEB8), Color(0xFF89B8EA), Color(0xFFF2B26E), Color(0xFF50A987), Color(0xFFD86C8B),
            text = Color(0xFF372D55), onLight = Color.White,
            lightStatusIcons = true),
        MotusPalette("jade", "Jade", "Verde jade, agua y oliva",
            Color(0xFFEFF8EF), Color(0xFFB8E5D3), Color(0xFF8AC8B6), Color(0xFF90DFC4), Color(0xFF218E79), Color(0xFF73AD6B), Color(0xFF2A9E9D), Color(0xFFD9B76C), Color(0xFF288C72), Color(0xFFBB6970),
            text = Color(0xFF193F39), onLight = Color.White,
            lightStatusIcons = true),
        MotusPalette("nocturno", "Nocturno", "Ciruela, azul tinta y magenta",
            Color(0xFF160F28), Color(0xFF302050), Color(0xFF14182F), Color(0xFF9C7CE2), Color(0xFFC084EF), Color(0xFF6DABF2), Color(0xFF88C8E5), Color(0xFFE5AC7E), Color(0xFF79C5A8), Color(0xFFEF8DAA),
            text = Color(0xFFFFFFFF), onLight = Color(0xFF22152B),
            lightStatusIcons = false)
    )
    private var selectedTheme by mutableStateOf(themes.first { it.id == "smartglass" })
    var oledEnabled by mutableStateOf(false)
        private set

    // OLED is independent of the selected color palette. The saved theme
    // supplies the accent while backgrounds are real black and text is ivory.
    val current: MotusPalette
        get() {
            val base = selectedTheme
            if (!oledEnabled) return base
            val accessibleAccent = when (base.id) {
                "smartglass" -> Color(0xFFFFC166)
                "viola" -> Color(0xFFD9B5FB)
                "luigi" -> Color(0xFF91E3AD)
                "sicily" -> Color(0xFFA1DBFF)
                "ocean" -> Color(0xFF9CDCF9)
                "blush" -> Color(0xFFFFB2C3)
                "sunset" -> Color(0xFFFFC285)
                "aurora" -> Color(0xFFCAA9FF)
                "jade" -> Color(0xFF86E6C6)
                "nocturno" -> Color(0xFFD2A6FF)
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
            ?: themes.first { it.id == "smartglass" }
    }
    fun setOled(enabled: Boolean) { oledEnabled = enabled }
}

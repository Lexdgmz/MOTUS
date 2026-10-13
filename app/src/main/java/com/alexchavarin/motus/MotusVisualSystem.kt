package com.alexchavarin.motus

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Central MOTUS 1.0 design tokens.
 * Aurora Pastel stays the default. Other saved themes and OLED remain available.
 * Use these values for clean information surfaces and category indicators;
 * use glass only for navigation and transient controls.
 */
object MotusVisual {
    val White = Color(0xFFFFFFFF)
    val SoftMist = Color(0xFFF7F8FA)
    val CloudGray = Color(0xFFEEF1F4)
    val Ink = Color(0xFF111318)
    val Graphite = Color(0xFF5F6673)
    val Muted = Color(0xFF97A0AD)
    val Orange = Color(0xFFFF6A1A)
    val Apricot = Color(0xFFFFA24C)
    val SoftAmber = Color(0xFFFFD3A8)
    val AuroraPink = Color(0xFFF8C6D8)
    val AuroraLilac = Color(0xFFD8D2FF)
    val AuroraSky = Color(0xFFCFE8FF)
    val AuroraMint = Color(0xFFD8F3E8)

    val Activity = Orange
    val Sleep = Color(0xFF6C63FF)
    val Mood = Color(0xFF2ED3C6)
    val Route = Color(0xFF2A84FF)
    val Nutrition = Color(0xFF52B36A)
    val Warning = Color(0xFFFFB84D)
    val Error = Color(0xFFE85D75)

    val CardShape = RoundedCornerShape(24.dp)
    val PillShape = RoundedCornerShape(100.dp)
    val CardPadding = 18.dp
    val ScreenPadding = 20.dp
    val TabletPadding = 32.dp
}

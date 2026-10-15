package com.alexchavarin.motus

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Central MOTUS 1.0 design tokens.
 * Viola is the default. Other palettes and OLED remain selectable.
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
    val Orange = Color(0xFFF5821F)
    val Apricot = Color(0xFFFDB827)
    val SoftAmber = Color(0xFFFFD3A8)
    val AuroraPink = Color(0xFFF8C6D8)
    val AuroraLilac = Color(0xFFD8D2FF)
    val AuroraSky = Color(0xFFCFE8FF)
    val AuroraMint = Color(0xFFD8F3E8)

    val Activity = Orange
    val Sleep = Color(0xFF963D97)
    val Mood = Color(0xFF2ED3C6)
    val Route = Color(0xFF009DDC)
    val Nutrition = Color(0xFF61BB46)
    val Warning = Color(0xFFFDB827)
    val Error = Color(0xFFE03A3E)

    val Heart = Color(0xFFFF2D55)
    val Time get() = MotusStyle.current.secondary
    val Exercise get() = MotusStyle.current.info
    val Ready get() = MotusStyle.current.success
    val Caution = Color(0xFFFDB827)
    val Destructive = Color(0xFFE03A3E)
    val Insight get() = MotusStyle.current.action

    val CardShape = RoundedCornerShape(24.dp)
    val PillShape = RoundedCornerShape(100.dp)
    val CardPadding = 18.dp
    val ScreenPadding = 20.dp
    val TabletPadding = 32.dp
}

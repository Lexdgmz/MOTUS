package com.alexchavarin.motus

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Alpha 6.1: same full-page dashboard structure used by My Health and My Steps. */
@Composable
fun MotusWellnessShell(
    title: String,
    date: String,
    symbol: ImageVector,
    accent: Color,
    secondary: Color,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val pal = MotusStyle.current
    Column(Modifier.fillMaxSize().background(pal.top)
        .systemBarsPadding().verticalScroll(rememberScrollState())
        .padding(horizontal = 18.dp).padding(bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.ArrowBack, "Volver", tint = pal.text)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("MOTUS · BIENESTAR",
                    color = MotusSicily.Deep, fontSize = 11.sp,
                    letterSpacing = 1.9.sp, fontWeight = FontWeight.SemiBold)
                Text(title, fontSize = 34.sp,
                    color = pal.text, fontWeight = FontWeight.Bold)
            }
            Icon(symbol, null, tint = accent, modifier = Modifier.size(29.dp))
        }
        Text(date, color = pal.text.copy(alpha = .66f), fontSize = 12.sp)
        content()
        Text("Datos personales almacenados en este dispositivo.",
            color = pal.text.copy(alpha = .52f), fontSize = 10.sp)
    }
}

/** Preserves the three module identifiers without requiring decorative artwork. */
enum class MotusWellnessArtwork { WATER, SUPPLEMENTS, CYCLE }

/** Same large summary card + progress pattern as Mis pasos / Mi salud. */
@Composable
fun MotusWellnessHero(
    eyebrow: String,
    value: String,
    unit: String,
    description: String,
    progress: Float,
    accent: Color,
    secondary: Color,
    trailing: String = "",
    artwork: MotusWellnessArtwork = MotusWellnessArtwork.WATER
) {
    val pal = MotusStyle.current
    val animation by animateFloatAsState(
        progress.coerceIn(0f, 1f), animationSpec = tween(650),
        label = "Progreso bienestar")
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (pal.lightStatusIcons) Color.White else pal.middle,
        shape = RoundedCornerShape(27.dp),
        border = BorderStroke(1.dp, pal.text.copy(alpha = .09f))
    ) {
        Column(Modifier.fillMaxWidth().padding(19.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(eyebrow.uppercase(), color = accent, fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold, letterSpacing = 1.8.sp)
            Row(verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(value, color = pal.text, fontSize = when {
                    value.length > 10 -> 30.sp
                    value.length > 6 -> 36.sp
                    else -> 43.sp
                }, fontWeight = FontWeight.Bold, maxLines = 1)
                if (trailing.isNotBlank()) {
                    Text(trailing, color = accent,
                        fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp))
                }
            }
            Text(unit, color = pal.text.copy(alpha = .68f), fontSize = 12.sp)
            LinearProgressIndicator(progress = { animation },
                modifier = Modifier.fillMaxWidth().height(10.dp),
                color = accent,
                trackColor = secondary.copy(alpha = .24f))
            Text(description, color = pal.text.copy(alpha = .71f),
                fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
fun MotusWellnessGlassCard(content: @Composable ColumnScope.() -> Unit) {
    val pal = MotusStyle.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (pal.lightStatusIcons) Color.White else pal.middle,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, pal.text.copy(alpha = .1f))
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content)
    }
}

/** Consistent pill interaction with the rest of MOTUS and precise haptics. */
@Composable
fun MotusWellnessAction(
    label: String,
    accent: Color,
    foreground: Color = Color.White,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val haptic = rememberMotusHaptic()
    Surface(
        onClick = { haptic(MotusHapticEvent.SELECT); onClick() },
        enabled = enabled,
        modifier = modifier.heightIn(min = 51.dp),
        color = accent, shape = RoundedCornerShape(17.dp)
    ) {
        Box(Modifier.padding(horizontal = 7.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                color = foreground, textAlign = TextAlign.Center,
                lineHeight = 16.sp, maxLines = 2)
        }
    }
}

@Composable
fun MotusWellnessSectionTitle(title: String, trailing: String = "") {
    val pal = MotusStyle.current
    Row(Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, color = pal.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        if (trailing.isNotBlank()) Text(trailing,
            color = pal.text.copy(alpha = .58f), fontSize = 11.sp)
    }
}

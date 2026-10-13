package com.alexchavarin.motus

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Every sport is one complete, animated capsule: pictogram + title + selection state.
 * Layout is shared between phones and tablets, removing the old floating icon.
 */
@Composable
fun MotusSportPill(
    sport: MotusSport,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = MotusStyle.current
    val haptic = rememberMotusHaptic()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .955f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium),
        label = "Deporte: rebote de cristal")
    Surface(
        modifier = modifier.scale(scale).heightIn(min = 70.dp),
        onClick = { haptic(MotusHapticEvent.SELECT); onClick() },
        interactionSource = interaction,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) MotusVisual.Exercise.copy(alpha = if (palette.oled) .23f else .12f)
            else if (palette.lightStatusIcons) androidx.compose.ui.graphics.Color.White
                else palette.glass.copy(alpha = .11f),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp,
            if (selected) MotusVisual.Exercise.copy(alpha = .72f)
            else if (palette.lightStatusIcons) androidx.compose.ui.graphics.Color(0xFFE8EAF0)
            else palette.glassEdge.copy(alpha = .28f))
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) MotusVisual.Exercise.copy(alpha = .13f)
                    else MotusVisual.Exercise.copy(alpha = .065f)
            ) {
                Box(Modifier.size(37.dp), contentAlignment = Alignment.Center) {
                    Icon(MotusSportSymbol.forSport(sport), contentDescription = null,
                        tint = if (selected) MotusVisual.Exercise
                            else MotusVisual.Exercise.copy(alpha = .84f),
                        modifier = Modifier.size(22.dp))
                }
            }
            Text(sport.label, modifier = Modifier.weight(1f),
                fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp, color = palette.text,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

/** Consistent rounded vector family shared by exercise selector and session. */
internal object MotusSportSymbol {
    fun forSport(sport: MotusSport): ImageVector = when (sport) {
        MotusSport.GYM -> Icons.Rounded.FitnessCenter
        MotusSport.WALK -> Icons.Rounded.DirectionsWalk
        MotusSport.RUN -> Icons.Rounded.DirectionsRun
        MotusSport.CYCLE -> Icons.Rounded.DirectionsBike
        MotusSport.SWIM -> Icons.Rounded.Pool
        MotusSport.FREE -> Icons.Rounded.AutoAwesome
        MotusSport.BOX -> Icons.Rounded.SportsMma
        MotusSport.HIKE -> Icons.Rounded.Terrain
        MotusSport.TENNIS -> Icons.Rounded.SportsTennis
        MotusSport.GOLF -> Icons.Rounded.GolfCourse
        MotusSport.AEROBICS -> Icons.Rounded.AccessibilityNew
        MotusSport.DANCE -> Icons.Rounded.MusicNote
    }
}

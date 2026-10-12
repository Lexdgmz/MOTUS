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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .955f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumHigh),
        label = "Deporte: rebote de cristal")
    Surface(
        modifier = modifier.scale(scale).heightIn(min = 67.dp),
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(24.dp),
        color = if (selected) palette.action.copy(alpha = if (palette.oled) .23f else .17f)
            else palette.glass.copy(alpha = if (palette.oled) .07f else .26f),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp,
            if (selected) palette.action.copy(alpha = .85f)
            else palette.glassEdge.copy(alpha = .58f))
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            SportGlyph(sport, Modifier.size(32.dp))
            Text(sport.label, modifier = Modifier.weight(1f),
                fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp, color = palette.text,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

package com.alexchavarin.motus

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Weather-style progressive-disclosure cards; small at rest, readable expanded. */
@Composable
fun MotusFoldCard(
    title: String, summary: String, icon: ImageVector, accent: Color,
    modifier: Modifier = Modifier,
    details: @Composable ColumnScope.() -> Unit
) {
    val pal = MotusStyle.current
    val haptic = rememberMotusHaptic()
    var expanded by rememberSaveable { mutableStateOf(false) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        onClick = { haptic(MotusHapticEvent.SELECT); expanded = !expanded },
        shape = RoundedCornerShape(24.dp),
        color = if (pal.lightStatusIcons) Color.White else pal.middle,
        shadowElevation = if (pal.lightStatusIcons) 2.dp else 0.dp,
        border = BorderStroke(1.dp, if (pal.lightStatusIcons) Color(0xFFE9EDF2)
            else pal.glassEdge.copy(alpha = .28f))
    ) {
        Column(Modifier.fillMaxWidth().animateContentSize()
            .padding(horizontal = 18.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                Box(Modifier.size(42.dp).background(accent.copy(alpha = .11f),
                    RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent,
                        modifier = Modifier.size(24.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(title, color = pal.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    if (!expanded) Text(summary, color = pal.text.copy(alpha = .72f),
                        fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Contraer "+title else "Expandir "+title,
                    tint = pal.text.copy(alpha = .52f), modifier = Modifier.size(22.dp))
            }
            AnimatedVisibility(visible = expanded,
                enter = fadeIn(tween(170)) + expandVertically(tween(230)),
                exit = fadeOut(tween(110)) + shrinkVertically(tween(180))) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = pal.text.copy(alpha = .10f))
                    details()
                }
            }
        }
    }
}

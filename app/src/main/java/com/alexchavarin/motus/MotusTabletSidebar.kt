package com.alexchavarin.motus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Persistent navigation for tablet and unfolded large windows, shared by every screen. */
@Composable
fun MotusTabletSidebar(
    selected: String,
    onHome: () -> Unit,
    onGym: () -> Unit,
    onProgress: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onProfile: () -> Unit
) {
    val pal = MotusStyle.current
    Surface(
        modifier = Modifier.width(224.dp).fillMaxHeight()
            .statusBarsPadding().navigationBarsPadding()
            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp),
        shape = RoundedCornerShape(26.dp),
        color = if (pal.lightStatusIcons) Color.White else pal.middle,
        border = BorderStroke(1.dp,
            if (pal.lightStatusIcons) Color(0xFFE9EDF2) else pal.glassEdge.copy(alpha = .20f)),
        shadowElevation = if (pal.lightStatusIcons) 2.dp else 0.dp
    ) {
        Column(Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.padding(start = 10.dp, top = 22.dp, bottom = 22.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).background(
                    Color(0xFFFF6A1A).copy(alpha = .13f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center) {
                    Image(painter = painterResource(R.drawable.motus_brand_mark),
                        contentDescription = "MOTUS",
                        modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text("MOTUS", color = pal.text, fontSize = 21.sp,
                    letterSpacing = 1.3.sp, fontWeight = FontWeight.Bold)
            }
            Text("NAVEGACIÓN", modifier = Modifier.padding(start = 14.dp, bottom = 6.dp),
                color = pal.text.copy(alpha = .44f), fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp, letterSpacing = 1.2.sp)
            NavSidebarItem("home", "Resumen", Icons.Rounded.FavoriteBorder,
                selected, onHome)
            NavSidebarItem("gym", "Entrenar", Icons.Rounded.FitnessCenter,
                selected, onGym)
            NavSidebarItem("progress", "Evolución", Icons.Rounded.Insights,
                selected, onProgress)
            NavSidebarItem("history", "Historial", Icons.Rounded.History,
                selected, onHistory)
            NavSidebarItem("settings", "Ajustes", Icons.Rounded.Tune,
                selected, onSettings)
            Spacer(Modifier.weight(1f))
            HorizontalDivider(color = pal.text.copy(alpha = .10f))
            NavSidebarItem("profile", "Mi perfil", Icons.Rounded.AccountCircle,
                selected, onProfile)
        }
    }
}

@Composable
private fun NavSidebarItem(
    id: String, label: String, symbol: ImageVector, selected: String,
    onClick: () -> Unit
) {
    val active = selected == id
    val pal = MotusStyle.current
    val haptic = rememberMotusHaptic()
    Surface(
        modifier = Modifier.fillMaxWidth().height(49.dp),
        onClick = { haptic(MotusHapticEvent.NAVIGATE); onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (active) pal.action.copy(alpha = .12f) else Color.Transparent
    ) {
        Row(Modifier.padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            Icon(symbol, contentDescription = null,
                tint = if (active) pal.action else pal.text.copy(alpha = .62f),
                modifier = Modifier.size(21.dp))
            Text(label, color = if (active) pal.action else pal.text,
                fontSize = 14.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium)
        }
    }
}

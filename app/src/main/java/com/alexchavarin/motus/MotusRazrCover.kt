package com.alexchavarin.motus

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Dedicated Razr exterior with MOTUS's same surfaces, sport icons, time ruler
 * and brand spectrum. Compact layout respects Android safe-display regions.
 */
@Composable
fun MotusRazrCoverScreen(
    destination: String,
    selectedSport: MotusSport,
    minutes: Int,
    activeSession: Boolean,
    running: Boolean,
    remainingSeconds: Int,
    durationSeconds: Int,
    isRest: Boolean,
    onSport: (MotusSport) -> Unit,
    onMinutes: (Int) -> Unit,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onNext: () -> Unit,
    onShowHome: () -> Unit
) {
    val pal = MotusStyle.current
    val ctx = LocalContext.current
    val haptic = rememberMotusHaptic()
    var tab by rememberSaveable(destination) {
        mutableIntStateOf(when (destination) {
            "gym" -> 1
            "session" -> 3
            else -> 0
        })
    }
    var sportChosen by rememberSaveable { mutableStateOf(false) }
    var lastTab by rememberSaveable { mutableIntStateOf(0) }

    BackHandler(enabled = tab == 2 || sportChosen || tab != 0) {
        when {
            tab == 2 -> tab = lastTab.coerceIn(0, 1)
            tab == 1 && sportChosen -> sportChosen = false
            else -> { tab = 0; onShowHome() }
        }
    }
    if (tab == 2) {
        MotusCoverMusicFullScreen(onBack = { tab = lastTab.coerceIn(0, 1) })
        return
    }
    val tabs = if (activeSession)
        listOf("Resumen", "Entrenar", "Música", "Sesión")
        else listOf("Resumen", "Entrenar", "Música")
    Column(
        Modifier.fillMaxSize()
            .background(if (pal.lightStatusIcons) MotusVisual.SoftMist else pal.top)
            .safeDrawingPadding()
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("MOTUS", color = pal.action,
                fontSize = 18.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
            Spacer(Modifier.weight(1f))
            if (activeSession)
                Text("● EN CURSO", color = MotusVisual.Ready, fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold)
            else Text("Razr 60 Ultra", color = pal.text.copy(alpha = .48f), fontSize = 10.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            tabs.forEachIndexed { index, name ->
                val chosen = tab == index
                Surface(
                    onClick = {
                        haptic(MotusHapticEvent.NAVIGATE)
                        if (index == 2) lastTab = tab.coerceIn(0, 1)
                        tab = index
                    },
                    modifier = Modifier.weight(1f).height(37.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = if (chosen) pal.action.copy(alpha = .15f)
                        else if (pal.lightStatusIcons) Color.White else pal.middle,
                    border = BorderStroke(1.dp, if (chosen) pal.action.copy(alpha = .50f)
                        else pal.text.copy(alpha = .08f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(name, fontSize = 11.sp, maxLines = 1,
                            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                            color = if (chosen) pal.action else pal.text)
                    }
                }
            }
        }
        AnimatedContent(
            targetState = tab,
            modifier = Modifier.fillMaxWidth().weight(1f),
            transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(140))) },
            label = "Panel del Razr"
        ) { page ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (page) {
                    0 -> {
                        MotusWeatherWidget(sport = selectedSport, compact = true,
                            showDetailsButton = false, onDetails = {})
                        CoverTile {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.DirectionsWalk, null,
                                    tint = pal.action, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(11.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Actividad", color = pal.text,
                                        fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                    Text(MotusStore.sessions(ctx).toString() + " sesiones completadas",
                                        color = pal.text.copy(alpha = .67f), fontSize = 12.sp)
                                }
                            }
                        }
                        if (activeSession) {
                            CoverTile {
                                MotusCountdownRuler(remainingSeconds, durationSeconds,
                                    isRest, compact = true)
                                TextButton(onClick = {
                                    haptic(MotusHapticEvent.SELECT); tab = 3
                                }) {
                                    Text("Volver a la sesión →", color = pal.action)
                                }
                            }
                        } else {
                            Button(onClick = {
                                haptic(MotusHapticEvent.NAVIGATE); tab = 1
                            }, modifier = Modifier.fillMaxWidth().height(44.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = pal.action),
                                shape = RoundedCornerShape(16.dp)) {
                                Icon(Icons.Rounded.FitnessCenter, null,
                                    modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("Elegir entrenamiento")
                            }
                        }
                    }
                    1 -> {
                        if (!sportChosen) {
                            Text("Elige tu actividad", color = pal.text,
                                fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            MotusSport.values().toList().chunked(3).forEach { group ->
                                Row(horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.fillMaxWidth()) {
                                    group.forEach { candidate ->
                                        val chosen = selectedSport == candidate
                                        Surface(onClick = {
                                            haptic(MotusHapticEvent.SELECT)
                                            onSport(candidate)
                                            sportChosen = true
                                        }, modifier = Modifier.weight(1f).height(66.dp),
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (chosen) pal.action.copy(alpha = .12f)
                                                else if (pal.lightStatusIcons) Color.White else pal.middle,
                                            border = BorderStroke(1.dp, if (chosen)
                                                pal.action.copy(alpha=.5f) else pal.text.copy(alpha=.10f))) {
                                            Column(verticalArrangement = Arrangement.Center,
                                                horizontalAlignment = Alignment.CenterHorizontally) {
                                                Icon(MotusSportSymbol.forSport(candidate),
                                                    contentDescription = null,
                                                    tint = if (chosen) pal.action else pal.text,
                                                    modifier = Modifier.size(22.dp))
                                                Spacer(Modifier.height(3.dp))
                                                Text(candidate.label, color = pal.text,
                                                    fontSize = 10.sp, maxLines = 1)
                                            }
                                        }
                                    }
                                    repeat(3-group.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        } else {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Icon(MotusSportSymbol.forSport(selectedSport), null,
                                    tint = pal.action, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(selectedSport.label, color = pal.text, fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f))
                                TextButton(onClick = { sportChosen = false }) {
                                    Text("Cambiar", color = pal.action)
                                }
                            }
                            CoverTile {
                                MotusTimePicker(
                                    minutes = minutes, onMinutesChange = onMinutes,
                                    title = "DURACIÓN DEL ENTRENAMIENTO",
                                    compact = true
                                )
                            }
                            Button(onClick = {
                                haptic(MotusHapticEvent.CONFIRM)
                                if (activeSession) tab = 3 else onStart()
                            }, modifier = Modifier.fillMaxWidth().height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MotusVisual.Ready),
                                shape = RoundedCornerShape(19.dp)) {
                                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (activeSession) "Volver a sesión" else "¡Listo!",
                                    fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    else -> {
                        if (!activeSession) {
                            CoverTile {
                                Text("No hay una sesión activa.", color = pal.text)
                            }
                        } else {
                            CoverTile {
                                Text(if (running) "EN MOVIMIENTO" else "EN PAUSA",
                                    color = if (running) MotusVisual.Ready else MotusVisual.Caution,
                                    fontSize = 11.sp, letterSpacing = 1.sp)
                                MotusCountdownRuler(remainingSeconds, durationSeconds,
                                    isRest, compact = true)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        haptic(MotusHapticEvent.SELECT); onPause()
                                    }, modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = pal.action),
                                        shape = RoundedCornerShape(15.dp)) {
                                        Icon(if (running) Icons.Rounded.Pause
                                            else Icons.Rounded.PlayArrow, null,
                                            modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(if (running) "Pausar" else "Seguir", fontSize = 12.sp)
                                    }
                                    OutlinedButton(onClick = {
                                        haptic(MotusHapticEvent.CONFIRM); onNext()
                                    }, modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(15.dp)) {
                                        Text(if (selectedSport.trackingOnly) "Finalizar"
                                            else "Siguiente", fontSize = 12.sp,
                                            color = pal.text)
                                    }
                                }
                                TextButton(onClick = { onShowHome(); tab = 0 }) {
                                    Text("Ir a Resumen · sesión continua", fontSize = 12.sp,
                                        color = pal.action)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverTile(content: @Composable ColumnScope.() -> Unit) {
    val p = MotusStyle.current
    Surface(shape = RoundedCornerShape(21.dp),
        color = if (p.lightStatusIcons) Color.White else p.middle,
        shadowElevation = if (p.lightStatusIcons) 2.dp else 0.dp,
        border = BorderStroke(1.dp, p.text.copy(alpha = .08f))) {
        Column(Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp), content = content)
    }
}

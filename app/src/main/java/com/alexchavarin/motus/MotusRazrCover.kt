package com.alexchavarin.motus

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Compact-window UI designed for the Motorola Razr external display.
 * Uses safeDrawingPadding to respect system bars and display cutouts. No enormous
 * cards, no WebView or map tiles, no fullscreen gestures overlapping the cameras.
 * Whether third-party apps can launch externally is controlled by Motorola.
 */
@Composable
fun MotusRazrCoverScreen(
    destination: String,
    selectedSport: MotusSport,
    minutes: Int,
    activeSession: Boolean,
    running: Boolean,
    remainingSeconds: Int,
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
        mutableIntStateOf(when(destination) {
            "gym" -> 1
            "session" -> 3
            "weather" -> 0
            else -> 0
        })
    }
    BackHandler(enabled = tab != 0 && destination != "session") {
        tab = 0
    }
    val tabs = if (activeSession) listOf("Resumen", "Entrenar", "Música", "Sesión")
        else listOf("Resumen", "Entrenar", "Música")
    Column(
        Modifier.fillMaxSize()
            .background(if (pal.lightStatusIcons) MotusVisual.SoftMist else pal.top)
            .safeDrawingPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("MOTUS", color = pal.action, fontSize = 17.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.weight(1f))
            if (activeSession) {
                Text("● EN CURSO", color = pal.success,
                    fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
            } else {
                Text("Razr", color = pal.text.copy(alpha = .50f), fontSize = 11.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            tabs.forEachIndexed { index, name ->
                val selected = tab == index
                Surface(
                    onClick = {
                        haptic(MotusHapticEvent.NAVIGATE)
                        tab = index
                    },
                    modifier = Modifier.weight(1f).height(38.dp),
                    color = if (selected) pal.action.copy(alpha = .13f)
                            else if (pal.lightStatusIcons) Color.White else pal.middle,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (selected) pal.action.copy(alpha = .25f)
                        else pal.text.copy(alpha = .08f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(name, fontSize = 11.sp, maxLines = 1,
                            color = if (selected) pal.action else pal.text,
                            fontWeight = if (selected) FontWeight.Bold
                                else FontWeight.Medium)
                    }
                }
            }
        }
        AnimatedContent(targetState = tab,
            modifier = Modifier.fillMaxWidth().weight(1f),
            transitionSpec = { fadeIn(tween(160)).togetherWith(fadeOut(tween(120))) },
            label = "Panel externo") { page ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    // Avoid tappable controls in the lower camera/cutout region.
                    .padding(bottom = 68.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                when (page) {
                    0 -> {
                        MotusWeatherWidget(
                            sport = selectedSport, compact = true, onDetails = {
                                // The same card expands for details, no fullscreen route.
                            }
                        )
                        val sessionCount = remember(destination) { MotusStore.sessions(ctx) }
                        CoverSurface {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.DirectionsWalk, null,
                                    tint = pal.action, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Actividad", fontWeight = FontWeight.SemiBold,
                                        color = pal.text, fontSize = 14.sp)
                                    Text("${sessionCount} sesiones completadas",
                                        color = pal.text.copy(alpha = .65f), fontSize = 12.sp)
                                }
                                Icon(Icons.Rounded.ChevronRight, null,
                                    tint = pal.text.copy(alpha = .35f))
                            }
                        }
                        if (activeSession) {
                            Button(onClick = {
                                haptic(MotusHapticEvent.NAVIGATE); tab = 3
                            }, modifier = Modifier.fillMaxWidth().height(44.dp),
                                shape = RoundedCornerShape(15.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = pal.action)) {
                                Icon(Icons.Rounded.Timer, null, Modifier.size(17.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("Volver al entrenamiento")
                            }
                        }
                    }
                    1 -> {
                        Text("Entrenamiento rápido", color = pal.text,
                            fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        val modes = listOf(MotusSport.WALK, MotusSport.RUN,
                            MotusSport.CYCLE, MotusSport.GYM)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            modes.forEach { mode ->
                                val chosen = mode == selectedSport
                                Surface(onClick = {
                                    haptic(MotusHapticEvent.SELECT); onSport(mode)
                                }, modifier = Modifier.weight(1f).height(58.dp),
                                    shape = RoundedCornerShape(13.dp),
                                    color = if (chosen) pal.action.copy(alpha = .12f)
                                        else if (pal.lightStatusIcons) Color.White else pal.middle,
                                    border = BorderStroke(1.dp, if (chosen)
                                        pal.action else pal.text.copy(alpha = .10f))) {
                                    Column(verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(MotusSportSymbol.forSport(mode), null,
                                            tint = if (chosen) pal.action else pal.text,
                                            modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.height(3.dp))
                                        Text(when(mode) {
                                            MotusSport.WALK -> "Caminar"
                                            MotusSport.RUN -> "Correr"
                                            MotusSport.CYCLE -> "Bici"
                                            else -> "Gym"
                                        }, color = if (chosen) pal.action else pal.text,
                                            maxLines = 1, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Tiempo", color = pal.text, fontSize = 12.sp)
                            listOf(30,45,60).forEach { value ->
                                Surface(onClick = {
                                    haptic(MotusHapticEvent.TICK); onMinutes(value)
                                }, modifier = Modifier.weight(1f).height(34.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (minutes == value)
                                        pal.action.copy(alpha = .14f)
                                        else if (pal.lightStatusIcons) Color.White else pal.middle) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("${value}m", color = if (minutes == value)
                                            pal.action else pal.text, fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                        Button(onClick = {
                            haptic(MotusHapticEvent.CONFIRM)
                            if (activeSession) tab = 3 else onStart()
                        }, modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = pal.action)) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(19.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (activeSession) "Ir a sesión" else "Comenzar")
                        }
                    }
                    2 -> {
                        CoverSurface {
                            Text("Tu música", color = pal.text,
                                fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            MotusMusicPlayer(compact = true)
                        }
                    }
                    else -> {
                        if (activeSession) {
                            CoverSurface {
                                Text(if (running) "EN MOVIMIENTO" else "EN PAUSA",
                                    color = pal.action, fontSize = 11.sp,
                                    letterSpacing = 1.2.sp)
                                Text("%02d:%02d".format(
                                    remainingSeconds / 60, remainingSeconds % 60),
                                    color = pal.text, fontWeight = FontWeight.Bold,
                                    fontSize = 37.sp)
                                Text(selectedSport.label, color = pal.text.copy(alpha = .7f),
                                    fontSize = 13.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        haptic(MotusHapticEvent.SELECT); onPause()
                                    }, modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(15.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = pal.action)) {
                                        Icon(if (running) Icons.Rounded.Pause
                                            else Icons.Rounded.PlayArrow, null,
                                            modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (running) "Pausar" else "Seguir",
                                            fontSize = 12.sp)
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
                            }
                            TextButton(onClick = { onShowHome(); tab = 0 }) {
                                Text("Ir a Resumen (la sesión continúa)",
                                    color = pal.action, fontSize = 12.sp)
                            }
                        } else {
                            Text("No hay una sesión activa.", color = pal.text)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverSurface(content: @Composable ColumnScope.() -> Unit) {
    val p = MotusStyle.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (p.lightStatusIcons) Color.White else p.middle,
        border = BorderStroke(1.dp, p.text.copy(alpha = .09f))) {
        Column(Modifier.fillMaxWidth().padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

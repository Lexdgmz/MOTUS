package com.alexchavarin.motus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalConfiguration

/**
 * Step 04/04. The timer, workout foreground service, and activity recording
 * begin only when the user explicitly presses "Estoy listo".
 *
 * The background is the user-approved white studio training photo included
 * as res/drawable-nodpi/motus_ready_training.webp.
 */
@Composable
internal fun MotusReadyToTrainScreen(
    sport: MotusSport,
    minutes: Int,
    routine: List<WorkoutExercise>,
    onBack: () -> Unit,
    onReady: () -> Unit
) {
    val tablet = LocalConfiguration.current.screenWidthDp >= 840
    val haptic = rememberMotusHaptic()
    val context = androidx.compose.ui.platform.LocalContext.current
    var committed by remember { mutableStateOf(false) }
    BackHandler { onBack() }
    Box(Modifier.fillMaxSize()
        .background(Color(0xFFFCFCFC))
        .systemBarsPadding()
        .padding(bottom = if (tablet) 20.dp else 116.dp)) {
        Image(
            painter = painterResource(R.drawable.motus_ready_training),
            contentDescription = "Grupo de personas preparándose para entrenar en un estudio blanco",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(
                Color.White.copy(alpha = .82f),
                Color.White.copy(alpha = .08f),
                Color.White.copy(alpha = .04f),
                Color.White.copy(alpha = .77f),
                Color.White.copy(alpha = .99f)
            ))
        ))
        Column(Modifier.fillMaxWidth()
            .align(Alignment.TopCenter)
            .padding(start = if (tablet) 30.dp else 18.dp,
                end = if (tablet) 30.dp else 18.dp, top = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, "Volver a la rutina",
                        tint = Color(0xFF161A20))
                }
                Text("PREPÁRATE", modifier = Modifier.weight(1f),
                    color = MotusVisual.Exercise,
                    letterSpacing = 1.5.sp,
                    fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Surface(color = MotusVisual.Exercise.copy(alpha = .10f),
                    shape = RoundedCornerShape(17.dp)) {
                    Text("04 / 04", modifier = Modifier.padding(
                        horizontal = 14.dp, vertical = 10.dp),
                        color = MotusVisual.Exercise,
                        fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Tu momento empieza ahora.",
                fontSize = if (tablet) 38.sp else 29.sp,
                lineHeight = if (tablet) 43.sp else 34.sp,
                fontWeight = FontWeight.Bold, color = Color(0xFF13161D))
            Text("Todo está preparado. Comienza cuando tú decidas.",
                color = Color(0xFF626B78), fontSize = 13.sp, lineHeight = 19.sp)
        }
        Column(Modifier.fillMaxWidth()
            .align(Alignment.BottomCenter)
            .padding(horizontal = if (tablet) 30.dp else 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                color = Color.White.copy(alpha = .94f),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(0xFFDCE8F4)),
                shadowElevation = 4.dp
            ) {
                Column(Modifier.fillMaxWidth().padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(color = MotusVisual.Exercise.copy(alpha = .12f),
                            shape = RoundedCornerShape(15.dp)) {
                            Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                                Icon(MotusSportSymbol.forSport(sport), null,
                                    modifier = Modifier.size(26.dp),
                                    tint = MotusVisual.Exercise)
                            }
                        }
                        Column(Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(sport.label,
                                fontWeight = FontWeight.Bold, fontSize = 17.sp,
                                color = Color(0xFF111C2C))
                            Text("$minutes min · ${routine.size} " +
                                if (routine.size == 1) "bloque" else "bloques",
                                color = Color(0xFF697584), fontSize = 12.sp)
                        }
                        TextButton(onClick = onBack) {
                            Text("Ver rutina", fontSize = 12.sp,
                                color = MotusVisual.Exercise)
                        }
                    }
                    if (routine.isNotEmpty()) {
                        val first = routine.first()
                        Text("Comenzarás con: ${first.title}",
                            color = Color(0xFF596674),
                            fontSize = 12.sp, maxLines = 2,
                            overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Button(
                onClick = {
                    if (!committed) {
                        committed = true
                        haptic(MotusHapticEvent.START_WORKOUT)
                        MotusUISounds.confirm(context)
                        onReady()
                    }
                },
                enabled = routine.isNotEmpty() && !committed,
                modifier = Modifier.fillMaxWidth().heightIn(min = 66.dp),
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MotusVisual.Exercise,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null,
                    modifier = Modifier.size(27.dp))
                Spacer(Modifier.width(10.dp))
                Text("Estoy listo", fontSize = 21.sp,
                    fontWeight = FontWeight.Bold)
            }
        }
    }
}

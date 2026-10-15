package com.alexchavarin.motus

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Training journey 5.0.3 blocks A+B:
 * (1) curved sports orbit, (2) independent radial duration carousel.
 * Block C uses blue confirmation and solid expandable routine cards.
 */
@Composable
fun MotusTrainingDashboard(
    minutes: Int, sport: MotusSport, onSport: (MotusSport) -> Unit,
    onMinutes: (Int) -> Unit, error: String,
    onBack: () -> Unit, onNext: () -> Unit, onWeather: () -> Unit,
    onMyRoutine: () -> Unit, tablet: Boolean,
    startAtDuration: Boolean = false
) {
    val pal = MotusStyle.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val pad = if (tablet) 24.dp else 19.dp
    var stage by rememberSaveable(startAtDuration) {
        mutableIntStateOf(if (startAtDuration) 1 else 0)
    }
    BackHandler(enabled = stage == 1) { stage = 0 }
    Column(Modifier.fillMaxSize().systemBarsPadding()
        .padding(horizontal = pad, vertical = 14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                if (stage == 1) stage = 0 else onBack()
            }) {
                Icon(Icons.Rounded.ArrowBack,
                    contentDescription = if (stage == 1) "Volver a elegir actividad"
                        else "Volver a Resumen",
                    tint = pal.text)
            }
            Spacer(Modifier.width(4.dp))
            Text(if (stage == 0) "ELIGE TU ACTIVIDAD" else "TU ENTRENAMIENTO",
                modifier = Modifier.weight(1f),
                color = MotusVisual.Exercise, letterSpacing = 1.6.sp,
                fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Surface(shape = RoundedCornerShape(15.dp),
                color = MotusVisual.Exercise.copy(alpha = .09f)) {
                Text(if (stage == 0) "01 / 04" else "02 / 04",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    color = MotusVisual.Exercise, fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold)
            }
        }
        AnimatedContent(
            targetState = stage, modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                (slideInHorizontally(tween(230)) { it / 3 } + fadeIn(tween(190)))
                    .togetherWith(slideOutHorizontally(tween(180)) { -it / 3 } +
                        fadeOut(tween(130)))
            },
            label = "Deporte a duración"
        ) { currentStage ->
            if (currentStage == 0) {
                Column(Modifier.fillMaxSize().padding(bottom = if (tablet) 12.dp else 115.dp)) {
                    Spacer(Modifier.height(if (tablet) 10.dp else 18.dp))
                    Text("¿Qué vas a practicar?",
                        color = pal.text, fontSize = if (tablet) 30.sp else 27.sp,
                        fontWeight = FontWeight.Bold)
                    Text("Desliza la órbita y toca el deporte elegido.",
                        modifier = Modifier.padding(top = 7.dp),
                        color = pal.text.copy(alpha = .62f),
                        fontSize = 13.sp)
                    TextButton(onClick = onMyRoutine) {
                        Icon(Icons.Rounded.Bookmark, null,
                            tint = MotusVisual.Exercise,
                            modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Mi propia rutina", color = MotusVisual.Exercise,
                            fontWeight = FontWeight.Bold)
                    }
                    MotusOrbitSportSelector(
                        current = sport,
                        onChoose = { chosen ->
                            onSport(chosen)
                            stage = 1
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Text("DESLIZA PARA EXPLORAR · TOCA PARA ELEGIR",
                        modifier = Modifier.fillMaxWidth().padding(bottom = 13.dp),
                        fontSize = 11.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        letterSpacing = .8.sp,
                        color = pal.text.copy(alpha = .63f))
                }
            } else if (currentStage == 1) {
                // The duration picker has its own gesture surface.
                // Put CTA in a separate vertical slot, NEVER as an overlay.
                Column(Modifier.fillMaxSize()
                    .padding(bottom = if (tablet) 10.dp else 118.dp)) {
                    Column(
                        Modifier.weight(1f).fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 17.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(17.dp)
                    ) {
                    Text("¿Cuánto tiempo quieres entrenar?",
                        color = pal.text, fontSize = if (tablet) 30.sp else 26.sp,
                        fontWeight = FontWeight.Bold, lineHeight = 34.sp)
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (pal.lightStatusIcons) Color.White else pal.middle,
                        border = BorderStroke(1.dp, pal.glassEdge.copy(alpha = .27f))
                    ) {
                        Row(Modifier.fillMaxWidth().padding(17.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MotusVisual.Exercise.copy(alpha = .12f)
                            ) {
                                Box(Modifier.size(49.dp), contentAlignment = Alignment.Center) {
                                    Icon(MotusSportSymbol.forSport(sport), null,
                                        tint = MotusVisual.Exercise,
                                        modifier = Modifier.size(27.dp))
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(sport.label, fontSize = 18.sp,
                                    color = pal.text, fontWeight = FontWeight.SemiBold)
                                Text(sport.description, maxLines = 2,
                                    fontSize = 12.sp, color = pal.text.copy(alpha = .65f))
                            }
                            TextButton(onClick = { stage = 0 }) {
                                Text("Cambiar", color = MotusVisual.Exercise,
                                    fontSize = 12.sp)
                            }
                        }
                    }
                    MotusOrbitDurationPicker(
                        minutes = minutes,
                        onMinutesChange = onMinutes,
                        onTimeTapped = { },
                        tablet = tablet
                    )
                    if (error.isNotEmpty()) {
                        Text(error, color = pal.danger, fontSize = 13.sp)
                    }
                    MotusWeatherWidget(sport = sport, compact = true, onDetails = onWeather)
                    MotusMusicPlayer(compact = true)
                    }
                    Spacer(Modifier.height(9.dp))
                    Button(
                        onClick = {
                            MotusUISounds.confirm(context)
                            onNext()
                        },
                        modifier = Modifier.fillMaxWidth()
                            .heightIn(min = 58.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MotusVisual.Exercise,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null,
                            modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(9.dp))
                        Text("Confirmar tiempo y continuar",
                            fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

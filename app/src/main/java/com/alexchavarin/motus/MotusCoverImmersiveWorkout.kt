package com.alexchavarin.motus

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Alpha 5.1.14. Dedicated full-bleed cover-screen workout scene.
 * Visual only: all timing, pausing, advancement and sport selection are
 * still owned by the existing MainActivity session engine.
 */
@Composable
internal fun MotusCoverImmersiveWorkout(
    sport: MotusSport,
    running: Boolean,
    remainingSeconds: Int,
    durationSeconds: Int,
    isRest: Boolean,
    onSelectTab: (Int) -> Unit,
    onPause: () -> Unit,
    onNext: () -> Unit
) {
    val ctx = LocalContext.current
    val photoId = remember(sport, ctx) {
        @Suppress("DEPRECATION")
        val result = ctx.resources.getIdentifier(
            motusActivityPhotoName(sport), "drawable", ctx.packageName
        )
        if (result != 0) result else R.drawable.motus_bg_gym
    }
    val white = Color.White
    val mint = Color(0xFFB0FFD6)
    val ink = Color(0xFF111C32)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // The sports photograph is now the PAGE, not just a small card.
        Image(
            painter = painterResource(photoId),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = when (sport) {
                MotusSport.SWIM -> BiasAlignment(-.13f, .08f)
                MotusSport.BOX -> BiasAlignment(.10f, 0f)
                MotusSport.FREE -> BiasAlignment(0f, -.09f)
                else -> Alignment.Center
            }
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0xFF061223).copy(alpha = .62f),
                    .23f to Color(0xFF0B1E34).copy(alpha = .38f),
                    .52f to Color(0xFF0C1A36).copy(alpha = .21f),
                    .79f to Color(0xFF071B32).copy(alpha = .31f),
                    1f to Color(0xFF061222).copy(alpha = .66f)
                )
            )
        )

        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val tight = maxHeight < 385.dp
            val horizontal = if (maxWidth < 365.dp) 12.dp else 17.dp
            val gap = if (tight) 8.dp else 13.dp

            Column(
                Modifier.fillMaxSize().padding(horizontal = horizontal, vertical = 7.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().height(if (tight) 33.dp else 41.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "MOTUS",
                        fontSize = if (tight) 24.sp else 29.sp,
                        letterSpacing = 2.4.sp,
                        fontWeight = FontWeight.Black,
                        color = white
                    )
                    Spacer(Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(40.dp),
                        color = white.copy(alpha = .16f),
                        border = BorderStroke(1.dp, white.copy(alpha = .54f))
                    ) {
                        Row(
                            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(7.dp)
                                    .background(
                                        if (running) Color(0xFF59ED52)
                                        else Color(0xFFFFC476),
                                        CircleShape
                                    )
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (running) "EN CURSO" else "EN PAUSA",
                                color = white, fontSize = 10.sp,
                                letterSpacing = .8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(gap))

                // One continuous floating optical bar, inspired by the
                // already working full-screen music view.
                val rail = RoundedCornerShape(22.dp)
                Row(
                    Modifier.fillMaxWidth()
                        .clip(rail)
                        .background(white.copy(alpha = .18f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf("Resumen", "Entrenar", "Música", "Sesión")
                        .forEachIndexed { i, label ->
                            val selected = i == 3
                            Box(
                                Modifier.weight(1f)
                                    .height(if (tight) 35.dp else 43.dp)
                                    .clip(RoundedCornerShape(19.dp))
                                    .background(
                                        if (selected) Color(0xFF163251).copy(alpha = .87f)
                                        else Color.Transparent
                                    )
                                    .clickable { onSelectTab(i) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label, color = white.copy(
                                        alpha = if (selected) 1f else .80f
                                    ),
                                    fontSize = if (tight) 10.sp else 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold
                                        else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                }

                Spacer(Modifier.height(if (tight) 12.dp else 21.dp))
                Text(
                    "MOTUS / EN MOVIMIENTO",
                    color = white.copy(alpha = .80f),
                    fontSize = if (tight) 10.sp else 12.sp,
                    letterSpacing = 1.4.sp,
                    maxLines = 1
                )
                Spacer(Modifier.height(if (tight) 4.dp else 9.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        sport.label,
                        modifier = Modifier.weight(1f),
                        color = white,
                        fontSize = if (tight) 24.sp else 30.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(6.dp)
                                .background(
                                    if (running) mint else Color(0xFFFFD28B),
                                    CircleShape
                                )
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (running) "En curso" else "En pausa",
                            color = if (running) mint else Color(0xFFFFD28B),
                            fontSize = if (tight) 11.sp else 13.sp
                        )
                    }
                }

                // The clock has real flexible space, but remains entirely
                // visible even on the Razr's smaller outer viewport.
                Spacer(Modifier.weight(1f))
                CoverWideArcTimer(
                    remainingSeconds = remainingSeconds,
                    durationSeconds = durationSeconds,
                    isRest = isRest,
                    tight = tight
                )
                Spacer(Modifier.weight(1f))

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onPause,
                        modifier = Modifier.weight(1f)
                            .height(if (tight) 48.dp else 55.dp),
                        color = white.copy(alpha = .20f),
                        border = BorderStroke(1.dp, white.copy(alpha = .55f)),
                        shape = RoundedCornerShape(21.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                if (running) Icons.Rounded.Pause
                                else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = white, modifier = Modifier.size(21.dp)
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                if (running) "Pausar" else "Continuar",
                                color = white, fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        onClick = onNext,
                        modifier = Modifier.weight(1f)
                            .height(if (tight) 48.dp else 55.dp),
                        color = Color(0xFF48B97B).copy(alpha = .85f),
                        border = BorderStroke(1.dp, mint.copy(alpha = .9f)),
                        shape = RoundedCornerShape(21.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                if (sport.trackingOnly) "Finalizar" else "Siguiente",
                                color = white, fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                Icons.Rounded.ArrowForward, contentDescription = null,
                                tint = white, modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverWideArcTimer(
    remainingSeconds: Int,
    durationSeconds: Int,
    isRest: Boolean,
    tight: Boolean
) {
    val progress by animateFloatAsState(
        targetValue = (
            1f - remainingSeconds.toFloat() / durationSeconds.coerceAtLeast(1)
        ).coerceIn(0f, 1f),
        animationSpec = tween(750), label = "Progreso inmersivo externo"
    )
    val label = coverWideClock(remainingSeconds)
    val totalLabel = coverWideClock(durationSeconds)
    Box(
        Modifier.fillMaxWidth().height(if (tight) 111.dp else 151.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val origin = Offset(size.width * .06f, size.height * -.31f)
            val ellipse = Size(size.width * .88f, size.height * 1.27f)
            val thickness = (if (tight) 2.4.dp else 3.0.dp).toPx()
            drawArc(
                color = Color.White.copy(alpha = .55f),
                startAngle = 180f, sweepAngle = -180f, useCenter = false,
                topLeft = origin, size = ellipse,
                style = Stroke(thickness, cap = StrokeCap.Round)
            )
            if (progress > .001f) {
                drawArc(
                    brush = Brush.linearGradient(
                        listOf(
                            Color(0xFF70F3FF),
                            Color(0xFFB4EDFF),
                            Color.White
                        )
                    ),
                    startAngle = 180f, sweepAngle = -180f * progress,
                    useCenter = false, topLeft = origin, size = ellipse,
                    style = Stroke(thickness * 1.9f, cap = StrokeCap.Round)
                )
            }
        }
        Column(
            Modifier.fillMaxWidth()
                .padding(top = if (tight) 9.dp else 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                AnimatedContent(
                    targetState = label,
                    transitionSpec = {
                        fadeIn(tween(260)).togetherWith(fadeOut(tween(260)))
                    }, label = "Segundos en pantalla externa"
                ) { clock ->
                    Text(
                        clock, color = Color.White,
                        fontSize = if (tight) 43.sp else 57.sp,
                        fontWeight = FontWeight.ExtraLight,
                        lineHeight = if (tight) 51.sp else 66.sp,
                        maxLines = 1
                    )
                }
                Text(
                    " / " + totalLabel,
                    color = Color.White.copy(alpha = .80f),
                    fontSize = if (tight) 17.sp else 21.sp,
                    fontWeight = FontWeight.Light,
                    modifier = Modifier.padding(bottom = if (tight) 7.dp else 10.dp),
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(if (tight) 5.dp else 10.dp))
            Text(
                if (isRest) "Descanso restante" else "Tiempo restante",
                color = Color.White.copy(alpha = .91f),
                fontSize = if (tight) 12.sp else 14.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun coverWideClock(seconds: Int): String {
    val positive = seconds.coerceAtLeast(0)
    val hours = positive / 3600
    val mins = (positive % 3600) / 60
    val secs = (positive % 60).toString().padStart(2, '0')
    return if (hours > 0) {
        hours.toString() + ":" + mins.toString().padStart(2, '0') + ":" + secs
    } else mins.toString() + ":" + secs
}

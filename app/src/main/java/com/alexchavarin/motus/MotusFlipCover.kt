package com.alexchavarin.motus

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Dedicated Flip cover interface with MOTUS's same surfaces, sport icons, time ruler
 * and brand spectrum. Compact layout respects Android safe-display regions.
 */
@Composable
fun MotusFlipCoverScreen(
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
    val ctx = LocalContext.current
    val haptic = rememberMotusHaptic()
    var tab by rememberSaveable { mutableIntStateOf(
        when(destination) { "gym" -> 1; "session" -> 3; else -> 0 }
    ) }
    var sportChosen by rememberSaveable { mutableStateOf(false) }
    var lastTab by rememberSaveable { mutableIntStateOf(0) }
    val ink = Color(0xFF172032)
    val white = Color.White
    val azure = Color(0xFF009CDF)
    val yellow = Color(0xFFFFB900)
    val green = Color(0xFF5EBD3E)
    val violet = Color(0xFF973999)
    val sports = MotusSport.values().toList()
    val sportColors = listOf(green, yellow, Color(0xFFF78200),
        Color(0xFFE23838), violet, azure)
    val sessions = remember(activeSession) { MotusStore.sessions(ctx) }
    val cachedWeather = remember { MotusWeatherCache.last(ctx) }
    val temperature = if (MotusWeatherCache.enabled(ctx) && cachedWeather != null)
        cachedWeather.temp.toInt().toString() + "°" else "—°"
    val tabs = if(activeSession) listOf("Resumen","Entrenar","Música","Sesión")
        else listOf("Resumen","Entrenar","Música")

    LaunchedEffect(destination, activeSession) {
        if(destination == "session" && activeSession) tab = 3
        if(!activeSession && tab == 3) tab = 0
    }
    BackHandler(enabled = tab != 0 || sportChosen) {
        when {
            tab == 2 -> tab = if(activeSession && lastTab == 3) 3
                else lastTab.coerceIn(0, 1)
            sportChosen && tab == 1 -> sportChosen = false
            else -> { tab = 0; onShowHome() }
        }
    }
    if(tab == 2) {
        MotusCoverMusicFullScreen(onBack = {
            tab = if(activeSession && lastTab == 3) 3 else lastTab.coerceIn(0, 1)
        })
        return
    }
    // Dedicated photographic scene on the external display.
    // The internal workout engine and phone-size active screen remain unchanged.
    if (tab == 3 && activeSession) {
        MotusCoverImmersiveWorkout(
            sport = selectedSport,
            running = running,
            remainingSeconds = remainingSeconds,
            durationSeconds = durationSeconds,
            isRest = isRest,
            onSelectTab = { target ->
                haptic(MotusHapticEvent.NAVIGATE)
                if (target == 2) lastTab = 3
                tab = target
                if (target == 0) onShowHome()
            },
            onPause = {
                haptic(MotusHapticEvent.SELECT)
                onPause()
            },
            onNext = {
                haptic(MotusHapticEvent.CONFIRM)
                onNext()
            }
        )
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val short = maxHeight < 370.dp
        val motion = rememberInfiniteTransition(label = "Cover Aurora")
        val drift by motion.animateFloat(
            initialValue = .29f, targetValue = .74f,
            animationSpec = infiniteRepeatable(tween(11000), RepeatMode.Reverse),
            label = "Luz de cubierta"
        )
        Canvas(Modifier.fillMaxSize().background(Color(0xFFF7F9FD))) {
            drawRect(Brush.verticalGradient(listOf(
                Color(0xFFF9FBFF), Color(0xFFF5FAFF), Color(0xFFF9F6FF))))
            val p = Offset(size.width*.17f, size.height*.32f)
            drawCircle(Brush.radialGradient(listOf(
                azure.copy(alpha=.16f), Color.Transparent),
                center=p,radius=size.width*.80f), size.width*.80f,p)
            val q = Offset(size.width*.86f, size.height*drift)
            drawCircle(Brush.radialGradient(listOf(
                violet.copy(alpha=.12f), Color.Transparent),
                center=q,radius=size.width*.68f), size.width*.68f,q)
        }
        Column(
            Modifier.fillMaxSize().safeDrawingPadding()
                .padding(horizontal = if(maxWidth<370.dp) 12.dp else 17.dp,
                    vertical = if(short) 5.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(if(short) 7.dp else 10.dp)
        ) {
            Row(Modifier.fillMaxWidth().height(32.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("MOTUS", color = ink, fontSize=23.sp,
                    letterSpacing=3.sp, fontWeight=FontWeight.Black)
                Spacer(Modifier.weight(1f))
                Surface(shape=RoundedCornerShape(50.dp),
                    color=white.copy(alpha=.71f),
                    border=BorderStroke(1.dp,white.copy(alpha=.96f))) {
                    Row(Modifier.padding(horizontal=9.dp,vertical=5.dp),
                        verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.size(6.dp).background(
                            if(activeSession) green else azure,CircleShape))
                        Spacer(Modifier.width(6.dp))
                        Text(if(activeSession) "EN CURSO" else "TU ESPACIO",
                            color=ink,fontSize=9.sp,fontWeight=FontWeight.Bold)
                    }
                }
            }
            // One optical rail, with common icon/caption baseline.
            Row(
                Modifier.fillMaxWidth()
                    .shadow(6.dp,RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(white.copy(alpha=.84f))
                    .padding(4.dp),
                horizontalArrangement=Arrangement.spacedBy(3.dp)
            ) {
                tabs.forEachIndexed { i,label ->
                    Box(
                        Modifier.weight(1f).height(34.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if(tab==i) ink else Color.Transparent)
                            .clickable {
                                haptic(MotusHapticEvent.NAVIGATE)
                                if(i==2) lastTab=tab.coerceIn(0,1)
                                tab=i
                            },
                        contentAlignment=Alignment.Center
                    ) {
                        Text(label,maxLines=1,fontSize=if(tabs.size==4)10.sp else 12.sp,
                            fontWeight=if(tab==i)FontWeight.Bold else FontWeight.Medium,
                            color=if(tab==i)white else Color(0xFF647184))
                    }
                }
            }
            AnimatedContent(
                targetState=tab,
                modifier=Modifier.fillMaxWidth().weight(1f),
                transitionSpec={
                    fadeIn(tween(220)).togetherWith(fadeOut(tween(140)))
                },
                label="Nueva pantalla externa MOTUS"
            ) { page ->
                Column(Modifier.fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom=12.dp),
                    verticalArrangement=Arrangement.spacedBy(9.dp)
                ) {
                    when(page) {
                        0 -> {
                            CoverImmersiveCard {
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(if(activeSession) "SESIÓN ACTIVA" else "TU MOVIMIENTO",
                                            color=white.copy(alpha=.74f),fontSize=9.sp,
                                            letterSpacing=2.sp,fontWeight=FontWeight.Bold)
                                        Spacer(Modifier.height(7.dp))
                                        Text(if(activeSession)
                                                coverTime(remainingSeconds)
                                             else "Hoy es un buen día.",
                                            color=white,fontWeight=FontWeight.Bold,
                                            fontSize=if(activeSession)37.sp else
                                                if(short)21.sp else 24.sp,
                                            lineHeight=27.sp,maxLines=2)
                                        Text(if(activeSession) selectedSport.label +
                                                (if(running) " · En curso" else " · En pausa")
                                             else "Muévete a tu ritmo.",
                                            color=white.copy(alpha=.8f),fontSize=11.sp)
                                    }
                                    Icon(if(activeSession) Icons.Rounded.Timer
                                        else Icons.Rounded.AutoAwesome,null,
                                        tint=white,modifier=Modifier.size(38.dp))
                                }
                                Surface(onClick={
                                    haptic(MotusHapticEvent.NAVIGATE)
                                    tab=if(activeSession)3 else 1
                                },color=white,shape=RoundedCornerShape(16.dp),
                                    modifier=Modifier.fillMaxWidth().height(39.dp)) {
                                    Row(Modifier.padding(horizontal=14.dp),
                                        verticalAlignment=Alignment.CenterVertically) {
                                        Text(if(activeSession) "Volver a la sesión"
                                            else "Elegir entrenamiento",
                                            modifier=Modifier.weight(1f),color=ink,
                                            fontSize=12.sp,fontWeight=FontWeight.Bold)
                                        Icon(Icons.Rounded.ArrowForward,null,tint=ink,
                                            modifier=Modifier.size(18.dp))
                                    }
                                }
                            }
                            Row(horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                                CoverVividMetric(Modifier.weight(1f),yellow,
                                    Icons.Rounded.WbSunny,"CLIMA",temperature,"Tiempo actual")
                                CoverVividMetric(Modifier.weight(1f),green,
                                    Icons.Rounded.FitnessCenter,"ENTRENOS",
                                    sessions.toString(),"Completados")
                            }
                        }
                        1 -> {
                            if(!sportChosen) {
                                Text("Elige tu movimiento",color=ink,
                                    fontSize=20.sp,fontWeight=FontWeight.Bold)
                                Text("DOCE FORMAS DE EMPEZAR",
                                    color=Color(0xFF7B8290),fontSize=10.sp,
                                    letterSpacing=1.sp,fontWeight=FontWeight.Bold)
                                sports.chunked(2).forEach { group ->
                                    Row(horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                                        group.forEach { sport ->
                                            val i=sports.indexOf(sport)
                                            val c=sportColors[i%sportColors.size]
                                            val fg=if(i%6==0 || i%6==1)ink else white
                                            Box(
                                                Modifier.weight(1f).height(75.dp)
                                                    .clip(RoundedCornerShape(20.dp))
                                                    .background(c)
                                                    .clickable {
                                                        haptic(MotusHapticEvent.SELECT)
                                                        onSport(sport)
                                                        sportChosen=true
                                                    }
                                            ) {
                                                Canvas(Modifier.matchParentSize()) {
                                                    drawCircle(white.copy(alpha=.14f),
                                                        radius=size.width*.42f,
                                                        center=Offset(size.width*.98f,
                                                            size.height*.95f))
                                                }
                                                Row(
                                                    Modifier.fillMaxSize().padding(11.dp),
                                                    verticalAlignment=Alignment.CenterVertically,
                                                    horizontalArrangement=Arrangement.spacedBy(7.dp)
                                                ) {
                                                    Icon(MotusSportSymbol.forSport(sport),null,
                                                        tint=fg,modifier=Modifier.size(25.dp))
                                                    Text(sport.label,color=fg,fontSize=12.sp,
                                                        maxLines=2,lineHeight=14.sp,
                                                        fontWeight=FontWeight.Bold,
                                                        overflow=TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                        repeat(2-group.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                CoverImmersiveCard {
                                    Row(verticalAlignment=Alignment.CenterVertically) {
                                        Icon(MotusSportSymbol.forSport(selectedSport),null,
                                            tint=white,modifier=Modifier.size(28.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text("ENTRENAMIENTO",
                                                color=white.copy(alpha=.7f),fontSize=9.sp)
                                            Text(selectedSport.label,color=white,
                                                fontSize=18.sp,fontWeight=FontWeight.Bold)
                                        }
                                        TextButton(onClick={sportChosen=false}) {
                                            Text("Cambiar",color=white,fontSize=11.sp)
                                        }
                                    }
                                }
                                Surface(color=white.copy(alpha=.80f),
                                    shape=RoundedCornerShape(23.dp),
                                    modifier=Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(14.dp),
                                        horizontalAlignment=Alignment.CenterHorizontally) {
                                        Text("TU TIEMPO",fontSize=10.sp,
                                            letterSpacing=1.3.sp,color=ink)
                                        Row(Modifier.fillMaxWidth(),
                                            verticalAlignment=Alignment.CenterVertically,
                                            horizontalArrangement=Arrangement.SpaceBetween) {
                                            CoverTimeButton(Icons.Rounded.Remove) {
                                                haptic(MotusHapticEvent.TICK)
                                                onMinutes((minutes-15).coerceAtLeast(30))
                                            }
                                            Column(horizontalAlignment=Alignment.CenterHorizontally) {
                                                Text(minutes.toString(),fontSize=43.sp,
                                                    color=ink,fontWeight=FontWeight.Light,
                                                    lineHeight=47.sp)
                                                Text("MINUTOS",fontSize=10.sp,color=ink)
                                            }
                                            CoverTimeButton(Icons.Rounded.Add) {
                                                haptic(MotusHapticEvent.TICK)
                                                onMinutes((minutes+15).coerceAtMost(240))
                                            }
                                        }
                                    }
                                }
                                Surface(onClick={
                                    haptic(MotusHapticEvent.CONFIRM)
                                    if(activeSession)tab=3 else onStart()
                                },modifier=Modifier.fillMaxWidth().height(44.dp),
                                    shape=RoundedCornerShape(18.dp),color=azure) {
                                    Box(contentAlignment=Alignment.Center) {
                                        Text(if(activeSession)"Volver al entrenamiento"
                                            else "Comenzar · "+minutes+" min",
                                            color=white,fontSize=13.sp,
                                            fontWeight=FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        3 -> {
                            CoverImmersiveCard(photoSport = selectedSport) {
                                Text("MOTUS / EN MOVIMIENTO",
                                    color=white.copy(alpha=.72f),fontSize=10.sp,
                                    letterSpacing=1.sp)
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Text(selectedSport.label,
                                        color=white,fontSize=19.sp,
                                        fontWeight=FontWeight.Bold,
                                        modifier=Modifier.weight(1f))
                                    Text(if(running)"● En curso" else "● En pausa",
                                        color=if(running)Color(0xFFAEFFD6)
                                            else Color(0xFFFFD47F),fontSize=10.sp)
                                }
                                CoverTimerIndicator(
                                    remainingSeconds = remainingSeconds,
                                    durationSeconds = durationSeconds,
                                    isRest = isRest
                                )
                            }
                            Row(horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                                Surface(onClick={
                                    haptic(MotusHapticEvent.SELECT);onPause()
                                },modifier=Modifier.weight(1f).height(46.dp),
                                    color=white,shape=RoundedCornerShape(17.dp)) {
                                    Row(verticalAlignment=Alignment.CenterVertically,
                                        horizontalArrangement=Arrangement.Center) {
                                        Icon(if(running)Icons.Rounded.Pause
                                            else Icons.Rounded.PlayArrow,null,
                                            tint=ink,modifier=Modifier.size(20.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(if(running)"Pausar" else "Continuar",
                                            color=ink,fontWeight=FontWeight.Bold,
                                            fontSize=12.sp)
                                    }
                                }
                                Surface(onClick={
                                    haptic(MotusHapticEvent.CONFIRM);onNext()
                                },modifier=Modifier.weight(1f).height(46.dp),
                                    color=green,shape=RoundedCornerShape(17.dp)) {
                                    Box(contentAlignment=Alignment.Center) {
                                        Text(if(selectedSport.trackingOnly)"Finalizar"
                                            else "Siguiente",color=ink,
                                            fontWeight=FontWeight.Bold,fontSize=12.sp)
                                    }
                                }
                            }
                            TextButton(onClick={onShowHome();tab=0},
                                modifier=Modifier.align(Alignment.CenterHorizontally)) {
                                Text("Volver a Resumen · sesión continua",
                                    color=ink,fontSize=11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverImmersiveCard(
    photoSport: MotusSport? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(25.dp)
    Box(
        Modifier.fillMaxWidth()
            .shadow(8.dp, shape)
            .clip(shape)
            .background(Color(0xFF091A2E))
    ) {
        if (photoSport != null) {
            // Reuse the EXACT sporting photos installed by the existing
            // GitHub build workflow, identical to the internal timer.
            val ctx = LocalContext.current
            val resource = remember(photoSport, ctx) {
                @Suppress("DEPRECATION")
                val id = ctx.resources.getIdentifier(
                    motusActivityPhotoName(photoSport), "drawable", ctx.packageName
                )
                if (id != 0) id else R.drawable.motus_bg_gym
            }
            Image(
                painter = painterResource(resource),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = when (photoSport) {
                    MotusSport.SWIM -> BiasAlignment(-.12f, .08f)
                    MotusSport.BOX -> BiasAlignment(.10f, .02f)
                    MotusSport.FREE -> BiasAlignment(0f, -.12f)
                    else -> Alignment.Center
                },
                modifier = Modifier.matchParentSize()
            )
            // A real photographic overlay, NOT a replacement gradient.
            // Text remains readable against bright and dark photo scenes.
            Box(
                Modifier.matchParentSize()
                    .background(Brush.verticalGradient(listOf(
                        Color(0xFF081725).copy(alpha = .59f),
                        Color(0xFF0C1831).copy(alpha = .30f),
                        Color(0xFF091525).copy(alpha = .38f),
                        Color(0xFF07121E).copy(alpha = .73f)
                    )))
            )
        } else {
            Box(
                Modifier.matchParentSize()
                    .background(Brush.linearGradient(listOf(
                        Color(0xFF08192D),
                        Color(0xFF123E61),
                        Color(0xFF0B2038)
                    )))
            )
            Canvas(Modifier.matchParentSize()) {
                val point = Offset(size.width * .88f, size.height * .18f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFF009CDF).copy(alpha = .47f), Color.Transparent),
                        center = point, radius = size.width * .5f
                    ), size.width * .5f, point
                )
                val low = Offset(size.width * .06f, size.height * .94f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFF973999).copy(alpha = .20f), Color.Transparent),
                        center = low, radius = size.width * .55f
                    ), size.width * .55f, low
                )
            }
        }
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
private fun CoverTimerIndicator(
    remainingSeconds: Int,
    durationSeconds: Int,
    isRest: Boolean
) {
    val progress = (
        1f - remainingSeconds.toFloat() / durationSeconds.coerceAtLeast(1)
    ).coerceIn(0f, 1f)
    // External screen needs a broad *elliptical* 180° bowl.
    // Older build measured radius from only 80dp of height, making
    // the entire ring smaller than the clock's text.
    Box(
        Modifier.fillMaxWidth().height(126.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val x = size.width * .105f
            val y = size.height * -.14f
            val ellipse = androidx.compose.ui.geometry.Size(
                size.width * .79f,
                size.height * 1.11f
            )
            drawArc(
                color = Color.White.copy(alpha = .53f),
                startAngle = 180f,
                sweepAngle = -180f,
                useCenter = false,
                topLeft = Offset(x, y),
                size = ellipse,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )
            if (progress > 0f) {
                drawArc(
                    brush = Brush.linearGradient(listOf(
                        Color(0xFF71F1F9),
                        Color(0xFFBBF7FF),
                        Color.White
                    )),
                    startAngle = 180f,
                    sweepAngle = -180f * progress,
                    useCenter = false,
                    topLeft = Offset(x, y),
                    size = ellipse,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(top = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    coverTime(remainingSeconds),
                    color = Color.White,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.ExtraLight,
                    lineHeight = 52.sp,
                    maxLines = 1
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    "/ " + coverTime(durationSeconds),
                    color = Color.White.copy(alpha = .78f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Light,
                    modifier = Modifier.padding(bottom = 5.dp),
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(5.dp))
            Text(
                if (isRest) "DESCANSO" else "Tiempo restante",
                color = Color.White.copy(alpha = .88f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun CoverVividMetric(
    modifier: Modifier,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    caption: String
) {
    val fg=Color(0xFF142032)
    Box(modifier.heightIn(min=93.dp)
        .clip(RoundedCornerShape(20.dp))
        .background(color)) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(Color.White.copy(alpha=.13f),
                size.width*.39f,
                Offset(size.width*.99f,size.height*.92f))
        }
        Column(Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text(title,color=fg,fontSize=9.sp,fontWeight=FontWeight.Bold,
                    modifier=Modifier.weight(1f),maxLines=1)
                Icon(icon,null,tint=fg,modifier=Modifier.size(16.dp))
            }
            Text(value,color=fg,fontSize=28.sp,
                fontWeight=FontWeight.ExtraBold,lineHeight=30.sp)
            Text(caption,color=fg.copy(alpha=.78f),fontSize=10.sp)
        }
    }
}

@Composable
private fun CoverTimeButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(onClick=onClick,
        shape=CircleShape,
        color=Color(0xFFF4F8FF),
        modifier=Modifier.size(43.dp)) {
        Box(contentAlignment=Alignment.Center) {
            Icon(icon,null,tint=Color(0xFF142032),modifier=Modifier.size(22.dp))
        }
    }
}

private fun coverTime(seconds: Int): String {
    val s=seconds.coerceAtLeast(0)
    return (s/60).toString()+":"+(s%60).toString().padStart(2,'0')
}

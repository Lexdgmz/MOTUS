package com.alexchavarin.motus

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlin.math.roundToInt

/**
 * Large-screen MOTUS layout within the SAME Android APK.
 * Left: private avatar (only on the Home/Train scenes); Right: functional training panel.
 * No device detection is used; decision is based on available viewport width.
 */
@Composable
fun WideGymScreen(
    minutes: Int, sport: MotusSport, onSport: (MotusSport) -> Unit,
    onMinutes: (Int) -> Unit, error: String,
    onBack: () -> Unit, onNext: () -> Unit, onWeather: () -> Unit
) {
    val context = LocalContext.current
    val photo = File(context.filesDir, "avatar.jpg")
    val bitmap = remember(photo.lastModified()) {
        runCatching { BitmapFactory.decodeFile(photo.path) }.getOrNull()
    }
    val palette = MotusStyle.current
    Row(Modifier.fillMaxSize().systemBarsPadding()
        .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.weight(.90f).fillMaxHeight().clip(RoundedCornerShape(29.dp))) {
            if (bitmap != null)
                Image(bitmap.asImageBitmap(), "Foto de perfil, solo en Inicio y Entrenar",
                    Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                listOf(palette.top, palette.middle, palette.bottom))))
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
                Color.Black.copy(alpha=.37f), Color.Transparent,
                Color.Black.copy(alpha=.46f)))))
            Text("M O T U S", Modifier.align(Alignment.TopStart).padding(24.dp),
                color = Color.White, fontSize = 25.sp, letterSpacing = 3.sp)
            Text("Cada movimiento cuenta.",
                Modifier.align(Alignment.BottomStart).padding(start=25.dp,bottom=32.dp),
                color = Color.White, fontSize = 20.sp)
        }
        Glass(Modifier.weight(1.12f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(bottom = 115.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick=onBack) { Text("← Inicio", color=palette.text) }
                Text("Listo para entrenar", fontSize=29.sp,
                    fontWeight=FontWeight.Light, color=palette.text)
                Text("Elige una actividad y tu tiempo",
                    color=palette.text.copy(alpha=.75f), fontSize=13.sp)
                Text("¿Qué vas a practicar?", fontSize=17.sp, color=palette.text)
                MotusSport.values().toList().chunked(3).forEach { trio ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        trio.forEach { item ->
                            Surface(
                                onClick={onSport(item)}, modifier=Modifier.weight(1f),
                                shape=RoundedCornerShape(16.dp),
                                color=if(item==sport) palette.action.copy(alpha=.3f)
                                    else palette.glass.copy(alpha=.12f),
                                border=BorderStroke(1.dp, if(item==sport) palette.action
                                    else palette.glassEdge.copy(alpha=.42f))
                            ) {
                                Column(Modifier.heightIn(min=76.dp).padding(5.dp),
                                    horizontalAlignment=Alignment.CenterHorizontally,
                                    verticalArrangement=Arrangement.Center) {
                                    SportGlyph(item, Modifier.size(33.dp))
                                    Text(item.label, color=palette.text, fontSize=11.sp,
                                        maxLines=1, textAlign=TextAlign.Center)
                                }
                            }
                        }
                        repeat(3-trio.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Text(sport.description, color=palette.text.copy(alpha=.79f), fontSize=12.sp)
                if (sport.trackingOnly)
                    Text("Seguimiento libre: tiempo, pulso y calorías estimadas sin rutina impuesta.",
                        color=palette.action, fontSize=12.sp)
                Text("¿Cuánto tiempo tienes hoy?", fontSize=18.sp, color=palette.text)
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(minutes.toString()+" min", fontSize=39.sp,
                        color=palette.text, fontWeight=FontWeight.Light,
                        modifier=Modifier.weight(1f))
                    listOf(30,60,120,240).forEach { value ->
                        TextButton(onClick={onMinutes(value)}) {
                            Text(value.toString()+"m", color=palette.text, fontSize=12.sp)
                        }
                    }
                }
                Slider(value=minutes.toFloat(), onValueChange={
                    onMinutes(((it/15f).roundToInt()*15).coerceIn(30,240))
                }, valueRange=30f..240f, steps=13,
                    colors=SliderDefaults.colors(activeTrackColor=palette.action,
                        thumbColor=palette.text))
                Text("De 30 minutos a 4 horas · intervalos de 15 min.",
                    color=palette.text.copy(alpha=.73f), fontSize=11.sp)
                TextButton(onClick=onWeather) {
                    Icon(Icons.Default.Cloud,null,tint=palette.info)
                    Spacer(Modifier.width(6.dp))
                    Text("Clima y actividades al aire libre",color=palette.text)
                }
                if(error.isNotBlank()) Text(error,color=palette.warning)
                Button(onClick=onNext, modifier=Modifier.fillMaxWidth().height(52.dp),
                    colors=ButtonDefaults.buttonColors(containerColor=palette.action,
                        contentColor=palette.onLight),shape=RoundedCornerShape(35.dp)) {
                    Text(if(sport.trackingOnly) "Comenzar seguimiento →" else
                        "Ver mi rutina de hoy →")
                }
            }
        }
    }
}

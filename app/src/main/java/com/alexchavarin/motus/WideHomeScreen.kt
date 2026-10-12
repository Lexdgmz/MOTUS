package com.alexchavarin.motus

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/** Tablet, unfolded devices and large-screen wide Home, sharing the phone's live data state. */
@Composable
fun WideHomeScreen(
    profile: FitnessProfile, bitmap: Bitmap?, sessions: Int, activity: DayActivity?,
    healthAuthorized: Boolean, healthAvailable: Boolean, sensorsGranted: Boolean,
    onProfile: () -> Unit, onProgress: () -> Unit, onHistory: () -> Unit,
    onRefresh: () -> Unit, onConnectHealth: () -> Unit,
    onSensorPermission: () -> Unit
) {
    val pal = MotusStyle.current
    Row(Modifier.fillMaxSize().systemBarsPadding()
        .padding(horizontal=18.dp, vertical=12.dp),
        horizontalArrangement=Arrangement.spacedBy(16.dp)) {
        Box(Modifier.weight(.88f).fillMaxHeight().clip(RoundedCornerShape(28.dp))) {
            if(bitmap != null) Image(bitmap.asImageBitmap(), "Foto de perfil",
                Modifier.fillMaxSize(), contentScale=ContentScale.Crop)
            else Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                listOf(pal.top,pal.middle,pal.bottom))))
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                listOf(Color.Black.copy(alpha=.33f), Color.Transparent,
                    Color.Black.copy(alpha=.50f)))))
            Text("M O T U S", Modifier.align(Alignment.TopStart).padding(25.dp),
                color=Color.White,fontSize=26.sp,letterSpacing=4.sp)
            IconButton(onClick=onProfile, modifier=Modifier.align(Alignment.TopEnd).padding(15.dp)) {
                Icon(Icons.Default.Edit, "Editar perfil",tint=Color.White)
            }
            Text("Tu movimiento, tu historia.",
                Modifier.align(Alignment.BottomStart).padding(start = 27.dp, bottom = 112.dp),
                color=Color.White,fontSize=21.sp)
        }
        Glass(Modifier.weight(1.12f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(bottom=110.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text("RESUMEN GENERAL",color=pal.text,fontSize=22.sp,letterSpacing=2.sp)
                Text("¡Hola, " + profile.name + "!",
                    color=pal.text.copy(alpha=.9f),fontSize=17.sp)
                MotusWearPanel(compact=true)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Glass(Modifier.weight(1f)) {
                        Text("PASOS HOY",color=pal.text.copy(alpha=.8f),fontSize=11.sp)
                        Text(activity?.steps?.toString() ?: "—",
                            color=pal.text,fontSize=29.sp)
                    }
                    Glass(Modifier.weight(1f)) {
                        Text("DISTANCIA",color=pal.text.copy(alpha=.8f),fontSize=11.sp)
                        Text(activity?.km?.let {
                            String.format(Locale.getDefault(),"%.2f km",it)
                        } ?: "—",color=pal.text,fontSize=27.sp)
                    }
                }
                Text(activity?.let {
                    "Fuente: " + it.source +
                        if(it.estimatedDistance) " · distancia estimada" else ""
                } ?: "Conecta Health Connect o autoriza pasos.",
                    color=pal.text.copy(alpha=.8f),fontSize=11.sp)
                if(!healthAuthorized && healthAvailable)
                    TextButton(onClick=onConnectHealth) {
                        Text("Conectar Health Connect",color=pal.action)
                    }
                if(activity==null && !sensorsGranted)
                    TextButton(onClick=onSensorPermission) {
                        Text("Permitir contador de pasos",color=pal.action)
                    }
                TextButton(onClick=onRefresh) {
                    Icon(Icons.Default.Refresh,null,tint=pal.action)
                    Text("Actualizar actividad",color=pal.text)
                }
                HorizontalDivider(color=pal.text.copy(alpha=.2f))
                Text("OBJETIVO",color=pal.text.copy(alpha=.8f),fontSize=12.sp)
                Text(profile.goal.uppercase(),color=pal.text,fontSize=22.sp)
                Text(sessions.toString() + " entrenamientos completados",
                    color=pal.text,fontSize=17.sp)
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick=onProgress) {
                        Text("Ver evolución →",color=pal.action)
                    }
                    TextButton(onClick=onHistory) {
                        Text("Historial →",color=pal.text)
                    }
                }
                HorizontalDivider(color = pal.text.copy(alpha = .16f))
                Text("TU MÚSICA", color = pal.text.copy(alpha = .78f),
                    fontSize = 11.sp, letterSpacing = 1.2.sp)
                MotusMusicPlayer(compact = true)
                Spacer(Modifier.height(85.dp))
            }
        }
    }
}

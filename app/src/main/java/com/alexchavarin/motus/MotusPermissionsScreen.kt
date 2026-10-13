package com.alexchavarin.motus

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.health.connect.client.permission.PermissionController
import kotlinx.coroutines.delay

/** First-start permission guide; never blocks use when an optional access is denied. */
@Composable
fun MotusPermissionsScreen(onContinue: () -> Unit) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var healthGranted by remember { mutableStateOf(false) }
    var mediaGranted by remember { mutableStateOf(MotusMedia.granted(context)) }
    var locationGranted by remember { mutableStateOf(MotusGpsService.hasPermission(context)) }
    var sensorGranted by remember { mutableStateOf(
        Build.VERSION.SDK_INT < 29 || ContextCompat.checkSelfPermission(context,
            Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
    ) }
    var noticeGranted by remember { mutableStateOf(
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context,
            Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    ) }

    val basicLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { tick++ }
    val healthLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { tick++ }
    LaunchedEffect(tick) {
        while (true) {
            healthGranted = MotusHealth.available(context) && MotusHealth.granted(context)
            mediaGranted = MotusMedia.granted(context)
            locationGranted = MotusGpsService.hasPermission(context)
            sensorGranted = Build.VERSION.SDK_INT < 29 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) ==
                PackageManager.PERMISSION_GRANTED
            noticeGranted = Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            delay(1600)
        }
    }

    Column(Modifier.fillMaxSize().background(MotusVisual.SoftMist)
        .systemBarsPadding().verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp).padding(top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Configura MOTUS", fontSize = 30.sp, fontWeight = FontWeight.Bold,
            color = MotusVisual.Ink)
        Text("Antes de comenzar, elige qué funciones autorizas. Puedes cambiarlo después en Ajustes.",
            fontSize = 14.sp, color = MotusVisual.Graphite)
        PermissionRow("Actividad física", "Contar pasos con el sensor de tu dispositivo.",
            sensorGranted, MotusVisual.Orange) {
            if (Build.VERSION.SDK_INT >= 29)
                basicLauncher.launch(arrayOf(Manifest.permission.ACTIVITY_RECOGNITION))
        }
        PermissionRow("Ubicación GPS", "Dibujar tus recorridos de caminata, carrera y bicicleta. Solo se graba al iniciar GPS.",
            locationGranted, MotusVisual.Route) {
            basicLauncher.launch(arrayOf(
                Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        }
        PermissionRow("Notificaciones", "Mostrar avisos del entrenamiento y el servicio de seguimiento.",
            noticeGranted, MotusVisual.Warning) {
            if (Build.VERSION.SDK_INT >= 33)
                basicLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
        }
        PermissionRow("Health Connect", "Leer pasos y distancia después de tu autorización explícita.",
            healthGranted, MotusVisual.Nutrition, enabled = MotusHealth.available(context)) {
            healthLauncher.launch(MotusHealth.permissions)
        }
        PermissionRow("Controles de música", "Acceso especial a notificaciones para controlar tu reproductor autorizado.",
            mediaGranted, MotusVisual.Sleep) {
            MotusMedia.askAccess(context)
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = {
            val needed = buildList {
                if (Build.VERSION.SDK_INT >= 29 && !sensorGranted)
                    add(Manifest.permission.ACTIVITY_RECOGNITION)
                if (!locationGranted) {
                    add(Manifest.permission.ACCESS_COARSE_LOCATION)
                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                }
                if (Build.VERSION.SDK_INT >= 33 && !noticeGranted)
                    add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (needed.isNotEmpty()) basicLauncher.launch(needed.toTypedArray()) else tick++
        }, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MotusVisual.Orange)) {
            Text("Solicitar permisos básicos", color = Color.White)
        }
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White)) {
            Text("Continuar a MOTUS", color = MotusVisual.Ink)
        }
        Text("MOTUS funciona sin autorizar GPS, Health Connect o música. Los permisos especiales " +
            "se conceden por separado mediante sus pantallas del sistema.",
            color = MotusVisual.Graphite, fontSize = 12.sp)
    }
}

@Composable
private fun PermissionRow(title: String, detail: String, granted: Boolean, accent: Color,
    enabled: Boolean = true, onRequest: () -> Unit) {
    Surface(shape = RoundedCornerShape(23.dp), color = Color.White,
        modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(10.dp).background(accent, RoundedCornerShape(8.dp)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = MotusVisual.Ink, fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold)
                Text(detail, color = MotusVisual.Graphite, fontSize = 12.sp)
            }
            if (granted) Icon(Icons.Default.CheckCircle, contentDescription = "Concedido",
                tint = MotusVisual.Nutrition)
            else TextButton(onClick = onRequest, enabled = enabled) {
                Text(if (enabled) "Permitir" else "No disponible",
                    color = if (enabled) MotusVisual.Orange else MotusVisual.Muted,
                    fontSize = 12.sp)
            }
        }
    }
}

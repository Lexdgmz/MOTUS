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
import androidx.health.connect.client.PermissionController
import kotlinx.coroutines.delay

/** First-start permission guide; never blocks use when an optional access is denied. */
@Composable
fun MotusPermissionsScreen(onContinue: () -> Unit) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var healthGranted by remember { mutableStateOf(false) }
    var mediaGranted by remember { mutableStateOf(MotusMedia.granted(context)) }
    var overlayGranted by remember { mutableStateOf(MotusFloatingWorkoutService.allowed(context)) }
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
            overlayGranted = MotusFloatingWorkoutService.allowed(context)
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

    Column(Modifier.fillMaxSize().background(MotusStyle.current.top)
        .systemBarsPadding().verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp).padding(top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Configura MOTUS", fontSize = 30.sp, fontWeight = FontWeight.Bold,
            color = MotusStyle.current.text)
        Text("Antes de comenzar, elige qué funciones autorizas. Puedes cambiarlo después en Ajustes.",
            fontSize = 14.sp, color = MotusStyle.current.text.copy(alpha = .82f))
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
        PermissionRow(
            "Cápsula flotante",
            "Permite mostrar el temporizador de tu entrenamiento sobre otras apps. Android necesita una autorización especial.",
            overlayGranted, MotusStyle.current.action
        ) {
            runCatching {
                context.startActivity(MotusFloatingWorkoutService.permissionIntent(context))
            }
        }
        val grantedCount = listOf(sensorGranted, locationGranted, noticeGranted,
            healthGranted, mediaGranted, overlayGranted).count { it }
        Text(
            "Permisos habilitados: $grantedCount de 6",
            color = MotusStyle.current.text,
            fontSize = 14.sp, fontWeight = FontWeight.SemiBold
        )
        Text(
            "Puedes activar aquí todos los accesos disponibles. Android pedirá " +
                "confirmación por separado para Salud, Música y Cápsula flotante. " +
                "Ningún permiso se concede automáticamente.",
            color = MotusStyle.current.text.copy(alpha = .77f),
            fontSize = 12.sp
        )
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
            colors = ButtonDefaults.buttonColors(containerColor = MotusStyle.current.action)) {
            Text("Solicitar permisos básicos", color = MotusStyle.current.onLight)
        }
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MotusStyle.current.secondary)) {
            Text("Continuar a MOTUS", color = MotusStyle.current.onLight)
        }
        Text("Puedes continuar sin permisos opcionales. MOTUS solicitará nuevamente un acceso solo cuando actives una función que lo necesite.",
            color = MotusStyle.current.text.copy(alpha = .76f), fontSize = 12.sp)
    }
}

@Composable
private fun PermissionRow(title: String, detail: String, granted: Boolean, accent: Color,
    enabled: Boolean = true, onRequest: () -> Unit) {
    Surface(shape = RoundedCornerShape(23.dp),
        color = MotusStyle.current.middle,
        border = androidx.compose.foundation.BorderStroke(1.dp,
            MotusStyle.current.glassEdge.copy(alpha = .28f)),
        modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(10.dp).background(accent, RoundedCornerShape(8.dp)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = MotusStyle.current.text, fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold)
                Text(detail, color = MotusStyle.current.text.copy(alpha = .79f), fontSize = 12.sp)
            }
            if (granted) Icon(Icons.Default.CheckCircle, contentDescription = "Concedido",
                tint = MotusStyle.current.action)
            else TextButton(onClick = onRequest, enabled = enabled) {
                Text(if (enabled) "Permitir" else "No disponible",
                    color = if (enabled) MotusStyle.current.action else MotusStyle.current.text.copy(alpha = .44f),
                    fontSize = 12.sp)
            }
        }
    }
}

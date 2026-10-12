package com.alexchavarin.motus

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.LockOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Privacy preferences for future MOTUS Sync. No requests, no accounts, no uploads
 * in Alpha 4.3. The distinction is intentional and visible to users.
 */
@Composable
fun MotusSyncPanel() {
    val context = LocalContext.current
    var policy by remember { mutableStateOf(MotusSyncSettings.read(context)) }
    var showPreview by remember { mutableStateOf(false) }
    val colors = MotusStyle.current

    @Composable
    fun scopeRow(title: String, description: String, checked: Boolean,
                 onChanged: (Boolean) -> MotusSyncPolicy) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(description, color = colors.text.copy(alpha = .72f),
                    fontSize = 11.sp, lineHeight = 15.sp)
            }
            Switch(
                checked = checked,
                onCheckedChange = { enabled ->
                    val changed = onChanged(enabled)
                    MotusSyncSettings.save(context, changed)
                    policy = changed
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.onLight,
                    checkedTrackColor = colors.action
                )
            )
        }
    }

    Glass(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.CloudOff, contentDescription = null,
                tint = colors.action, modifier = Modifier.size(27.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("MOTUS Sync", fontSize = 22.sp, color = colors.text)
                Text("Privacidad configurable · Alpha 4.3",
                    fontSize = 11.sp, color = colors.text.copy(alpha = .76f))
            }
        }
        Text("Preparando la sincronización entre teléfono, tableta y otros dispositivos.",
            color = colors.text, fontSize = 13.sp)
        Text("Todavía no hay cuenta conectada ni se envían datos. Estas opciones se guardan solamente en este dispositivo hasta que activemos un servicio de sincronización con tu autorización.",
            color = colors.text.copy(alpha = .8f), fontSize = 12.sp, lineHeight = 17.sp)
        HorizontalDivider(color = colors.text.copy(alpha = .23f))
        Text("DATOS HABITUALES", fontSize = 11.sp, color = colors.text.copy(alpha = .8f),
            letterSpacing = 1.2.sp)

        scopeRow("Perfil básico", "Nombre y nivel; sin fotografías ni medidas corporales.",
            policy.profile) { policy.copy(profile = it) }
        scopeRow("Rutinas", "Ejercicios, series, repeticiones y descansos guardados.",
            policy.routines) { policy.copy(routines = it) }
        scopeRow("Preferencias", "Colores, modo OLED, deporte, tiempos y avisos.",
            policy.preferences) { policy.copy(preferences = it) }
        scopeRow("Historial deportivo", "Entrenamientos completados; sin GPS ni pulso.",
            policy.trainingHistory) { policy.copy(trainingHistory = it) }

        HorizontalDivider(color = colors.text.copy(alpha = .23f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.LockOutline, contentDescription = null,
                tint = colors.action, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(7.dp))
            Text("DATOS PRIVADOS · DESACTIVADOS POR DEFECTO", fontSize = 10.sp,
                color = colors.text.copy(alpha = .85f), letterSpacing = .5.sp)
        }
        scopeRow("Medidas y objetivos", "Edad, peso, estatura, metas y limitaciones físicas.",
            policy.bodyMeasurements) { policy.copy(bodyMeasurements = it) }
        scopeRow("Fotografías", "Avatar y galería de evolución; sin cargar imágenes todavía.",
            policy.progressPhotos) { policy.copy(progressPhotos = it) }
        scopeRow("Frecuencia cardíaca", "Historial del Galaxy Watch; no se exporta todavía.",
            policy.heartRate) { policy.copy(heartRate = it) }
        scopeRow("Rutas GPS", "Recorridos y ubicaciones; no se exportan todavía.",
            policy.gpsRoutes) { policy.copy(gpsRoutes = it) }

        Text("Permitir una categoría sensible solo prepara tu elección: no autoriza subidas inmediatas. Pediremos consentimiento cuando esté disponible la sincronización real. Podrás retirarlo y solicitar la eliminación de copias remotas.",
            color = colors.text.copy(alpha = .77f), fontSize = 11.sp, lineHeight = 16.sp)

        TextButton(onClick = { showPreview = !showPreview }) {
            Text(if (showPreview) "Ocultar categorías seleccionadas" else "Ver categorías seleccionadas",
                color = colors.action, fontSize = 13.sp)
        }
        if (showPreview) {
            Text(policy.selected().joinToString(" · ").ifBlank { "Ninguna categoría seleccionada" },
                color = colors.text, fontSize = 11.sp, lineHeight = 16.sp)
            Text("La vista previa no conecta con ningún servidor.",
                color = colors.text.copy(alpha = .7f), fontSize = 11.sp)
        }

        Text("Estado: " + MotusSyncCapabilities.status(),
            color = colors.action, fontSize = 12.sp)
    }
}

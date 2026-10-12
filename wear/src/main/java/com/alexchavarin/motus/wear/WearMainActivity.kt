package com.alexchavarin.motus.wear

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.nio.charset.StandardCharsets

private val foreground = Color(0xFFFFF8F0)
private val accent = Color(0xFFFFAA65)
private val background = Color(0xFF03060B)

/** Phone must send an acknowledgement, not merely accept the outgoing MessageClient task. */
class WearAckListener : WearableListenerService() {
    override fun onMessageReceived(message: MessageEvent) {
        if (message.path != "/motus/v1/ack" || message.data.size > 512) return
        runCatching {
            val json = JSONObject(String(message.data, StandardCharsets.UTF_8))
            val confirmed = json.optLong("measuredAt")
            if (confirmed <= 0L) return
            WearHeartService.preferences(this).edit()
                .putLong("ack", System.currentTimeMillis())
                .putString("connection", "✓ Teléfono recibió tus pulsaciones")
                .apply()
        }
    }
}

class WearMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val app = applicationContext
            val prefs = remember { WearHeartService.preferences(app) }
            var active by remember { mutableStateOf(prefs.getBoolean("active", false)) }
            var bpm by remember { mutableStateOf<Int?>(null) }
            var status by remember { mutableStateOf(prefs.getString("status", "Presiona Medir pulso") ?: "") }
            var connection by remember { mutableStateOf(prefs.getString("connection", "Esperando al teléfono") ?: "") }
            var nodes by remember { mutableIntStateOf(prefs.getInt("nodes", 0)) }
            var lastAck by remember { mutableLongStateOf(prefs.getLong("ack", 0L)) }
            val permission = if (Build.VERSION.SDK_INT >= 36)
                "android.permission.health.READ_HEART_RATE"
            else Manifest.permission.BODY_SENSORS
            var permitted by remember {
                mutableStateOf(ContextCompat.checkSelfPermission(this, permission) ==
                    PackageManager.PERMISSION_GRANTED)
            }
            val request = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                permitted = granted
                if (granted) runCatching { WearHeartService.start(app) }
                else status = "Permiso de pulso denegado"
            }

            LaunchedEffect(Unit) {
                while (true) {
                    active = prefs.getBoolean("active", false)
                    val stamp = prefs.getLong("measured", 0L)
                    bpm = prefs.getInt("bpm", 0).takeIf {
                        it in 35..230 && stamp > 0 &&
                            System.currentTimeMillis() - stamp in 0L..35_000L
                    }
                    status = prefs.getString("status", "Sin seguimiento") ?: ""
                    connection = prefs.getString("connection", "Esperando al teléfono") ?: ""
                    nodes = prefs.getInt("nodes", 0)
                    lastAck = prefs.getLong("ack", 0L)
                    delay(1000L)
                }
            }
            MaterialTheme {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                    listOf(Color(0xFF112235), background, Color.Black)
                )), contentAlignment = Alignment.Center) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(horizontal = 25.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("MOTUS", fontSize = 19.sp, color = foreground,
                            letterSpacing = 3.sp, fontWeight = FontWeight.Light)
                        Text("WEAR · ALPHA 4.2", fontSize = 9.sp, color = accent,
                            letterSpacing = 1.5.sp)
                        Box(
                            Modifier.padding(top = 2.dp).size(98.dp)
                                .background(Brush.radialGradient(
                                    listOf(Color(0xFF6F3F2E), Color(0xFF193047), Color(0xFF09111C))
                                ), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(bpm?.toString() ?: "—",
                                    fontSize = 42.sp, color = foreground,
                                    fontWeight = FontWeight.Light)
                                Text("LPM ♥", fontSize = 10.sp, color = accent)
                            }
                        }
                        Text(status, fontSize = 10.sp, color = foreground.copy(alpha = .86f),
                            textAlign = TextAlign.Center, lineHeight = 13.sp, maxLines = 2)
                        Button(
                            onClick = {
                                if (active) WearHeartService.stop(app)
                                else if (permitted) runCatching { WearHeartService.start(app) }
                                    .onFailure { status = "Error: " + (it.message ?: "reintenta") }
                                else request.launch(permission)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (active) Color(0xFF45484E) else accent,
                                contentColor = if (active) foreground else Color(0xFF18110E)
                            ),
                            shape = RoundedCornerShape(40.dp),
                            modifier = Modifier.fillMaxWidth().height(38.dp)
                        ) {
                            Text(if (active) "Detener pulso" else "Medir pulso",
                                fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text(if (lastAck > 0L && System.currentTimeMillis() - lastAck < 35_000L)
                                "✓ Sincronizado con teléfono"
                            else if (nodes == 0) "Teléfono no detectado"
                            else connection,
                            color = if (lastAck > 0L &&
                                System.currentTimeMillis() - lastAck < 35_000L)
                                Color(0xFF79E5B5) else foreground.copy(alpha = .76f),
                            fontSize = 9.sp, maxLines = 2, lineHeight = 12.sp,
                            textAlign = TextAlign.Center)
                        Text("Con el seguimiento activo, puedes apagar la pantalla. Usa Detener al acabar.",
                            fontSize = 8.sp, lineHeight = 11.sp, color = foreground.copy(alpha = .59f),
                            textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

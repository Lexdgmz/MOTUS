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
import androidx.compose.foundation.clickable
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
import androidx.health.services.client.HealthServices
import androidx.health.services.client.data.DataPointContainer
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.DeltaDataType
import androidx.health.services.client.data.Availability
import androidx.health.services.client.MeasureCallback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.wearable.Wearable
import org.json.JSONObject
import java.nio.charset.StandardCharsets

private val Foreground = Color(0xFFFFF8F0)
private val Accent = Color(0xFFFFAA65)
private val Background = Color(0xFF03060B)

/** Heart rate while the Wear app is foregrounded, not an all-day workout tracker. */
class WearPulseMonitor(private val context: Context) {
    private val measureClient = HealthServices.getClient(context).measureClient
    var bpm by mutableStateOf<Int?>(null)
        private set
    var listening by mutableStateOf(false)
        private set
    var message by mutableStateOf("Presiona iniciar para medir tu pulso")
        private set
    private var requested = false
    private var lastSentAtMs = 0L
    private val callback = object : MeasureCallback {
        override fun onAvailabilityChanged(dataType: DeltaDataType<*, *>, availability: Availability) {
            // An unavailable sensor returns no reading, rather than an invented value.
        }
        override fun onDataReceived(data: DataPointContainer) {
            if (!listening) return
            val sample = data.getData(DataType.HEART_RATE_BPM).lastOrNull() ?: return
            val value = sample.value.toInt()
            if (value !in 35..230) return
            bpm = value
            message = "Medición en vivo · desde Galaxy Watch"
            val now = System.currentTimeMillis()
            if (now - lastSentAtMs >= 2500L) {
                lastSentAtMs = now
                transmit(value, now)
            }
        }
    }

    fun start() {
        if (requested || listening) return
        requested = true
        message = "Verificando sensor cardíaco..."
        val future = measureClient.getCapabilitiesAsync()
        future.addListener({
            if (!requested) return@addListener
            try {
                val capabilities = future.get()
                if (DataType.HEART_RATE_BPM !in capabilities.supportedDataTypesMeasure) {
                    message = "Este reloj no ofrece medición mediante Health Services."
                    requested = false
                    return@addListener
                }
                measureClient.registerMeasureCallback(DataType.HEART_RATE_BPM, callback)
                listening = true
                message = "Buscando señal... ajusta el reloj a tu muñeca."
            } catch (_: Exception) {
                requested = false
                listening = false
                message = "No se pudo iniciar el sensor. Comprueba los permisos."
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun stop() {
        requested = false
        if (listening) {
            runCatching {
                measureClient.unregisterMeasureCallbackAsync(DataType.HEART_RATE_BPM, callback)
            }
        }
        listening = false
        bpm = null
        message = "Medición detenida"
    }

    private fun transmit(value: Int, timestamp: Long) {
        val payload = JSONObject().put("bpm", value).put("measuredAt", timestamp)
            .toString().toByteArray(StandardCharsets.UTF_8)
        Wearable.getNodeClient(context).connectedNodes.addOnSuccessListener { nodes ->
            if (listening) {
                nodes.forEach { node ->
                    Wearable.getMessageClient(context)
                        .sendMessage(node.id, "/motus/v1/heart_rate", payload)
                }
            }
        }
    }
}

class WearMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        val monitor = WearPulseMonitor(applicationContext)
        setContent {
            val owner = LocalLifecycleOwner.current
            DisposableEffect(owner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP) monitor.stop()
                }
                owner.lifecycle.addObserver(observer)
                onDispose {
                    owner.lifecycle.removeObserver(observer)
                    monitor.stop()
                }
            }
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
                if (granted) monitor.start()
            }

            MaterialTheme {
                Box(
                    Modifier.fillMaxSize().background(Brush.verticalGradient(
                        listOf(Color(0xFF101D2A), Background, Color.Black)
                    )), contentAlignment = Alignment.Center
                ) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                            .padding(horizontal = 28.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("MOTUS", fontSize = 20.sp, color = Foreground,
                            letterSpacing = 3.sp, fontWeight = FontWeight.Light)
                        Text("WEAR · ALPHA 4.1", fontSize = 9.sp, color = Accent,
                            letterSpacing = 2.sp)
                        Box(
                            modifier = Modifier.padding(top = 3.dp)
                                .size(106.dp).background(
                                    Brush.radialGradient(
                                        listOf(Color(0xFF573723), Color(0xFF15212B), Color(0xFF0A101B))
                                    ), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(monitor.bpm?.toString() ?: "—",
                                    fontSize = 43.sp, fontWeight = FontWeight.Light,
                                    color = Foreground, textAlign = TextAlign.Center)
                                Text("LPM ♥", fontSize = 11.sp, color = Accent)
                            }
                        }
                        Text(monitor.message, fontSize = 11.sp,
                            color = Foreground.copy(alpha = .84f),
                            textAlign = TextAlign.Center, lineHeight = 14.sp)
                        Button(
                            onClick = {
                                if (monitor.listening) monitor.stop()
                                else if (permitted) monitor.start()
                                else request.launch(permission)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (monitor.listening) Color(0xFF41444A) else Accent,
                                contentColor = if (monitor.listening) Foreground else Color(0xFF18110E)
                            ), shape = RoundedCornerShape(40.dp),
                            modifier = Modifier.fillMaxWidth().height(40.dp)
                        ) {
                            Text(if (monitor.listening) "Detener" else "Medir pulso",
                                fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text("Envía lecturas al teléfono vinculado. Se detiene al salir de esta pantalla.",
                            fontSize = 9.sp, color = Foreground.copy(alpha = .59f),
                            lineHeight = 12.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

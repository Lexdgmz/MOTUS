package com.alexchavarin.motus

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.nio.charset.StandardCharsets

data class MotusHeartRate(
    val bpm: Int,
    val receivedAtMs: Long,
    val measuredAtMs: Long
) {
    fun fresh(now: Long = System.currentTimeMillis()): Boolean =
        bpm in 35..230 && now >= receivedAtMs && now - receivedAtMs < 35_000L
}

object MotusWearStore {
    private const val PREF = "motus_wear_live_v1"
    private const val PATH = "/motus/v1/heart_rate"
    fun latest(context: Context): MotusHeartRate? {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val bpm = p.getInt("bpm", 0)
        val received = p.getLong("received", 0L)
        val measured = p.getLong("measured", 0L)
        return MotusHeartRate(bpm, received, measured).takeIf { it.fresh() }
    }
    fun accept(context: Context, path: String, bytes: ByteArray) {
        if (path != PATH || bytes.size !in 2..512) return
        runCatching {
            val json = JSONObject(String(bytes, StandardCharsets.UTF_8))
            val bpm = json.getInt("bpm")
            val measured = json.getLong("measuredAt")
            val now = System.currentTimeMillis()
            if (bpm !in 35..230 || measured > now + 15_000L ||
                now - measured !in 0L..60_000L) return
            context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
                .putInt("bpm", bpm).putLong("received", now)
                .putLong("measured", measured).apply()
        }
    }
}

class MotusWearListener : WearableListenerService() {
    override fun onMessageReceived(message: MessageEvent) {
        super.onMessageReceived(message)
        MotusWearStore.accept(applicationContext, message.path, message.data)
    }
}

/** Shows ONLY recent real measurements; it never manufactures pulse readings. */
@Composable
fun MotusWearPanel(compact: Boolean = false) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var latest by remember { mutableStateOf(MotusWearStore.latest(ctx)) }
    var connected by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(ctx) {
        while (true) {
            latest = MotusWearStore.latest(ctx)
            delay(3000L)
        }
    }
    LaunchedEffect(ctx) {
        while (true) {
            runCatching {
                Wearable.getNodeClient(ctx).connectedNodes
                    .addOnSuccessListener { nodes -> connected = nodes.isNotEmpty() }
                    .addOnFailureListener { connected = false }
            }.onFailure { connected = false }
            delay(16_000L)
        }
    }
    // Home and workout screen do not get an empty card when no recent reading exists.
    if (compact && latest == null) return
    val pal = MotusStyle.current
    Glass(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("♥", color = pal.action, fontSize = if (compact) 23.sp else 28.sp)
            Spacer(Modifier.width(8.dp))
            Text("MOTUS Wear", color = pal.text, fontSize = if (compact) 16.sp else 20.sp,
                fontWeight = FontWeight.Medium)
        }
        if (latest != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(latest!!.bpm.toString(), color = pal.text,
                    fontSize = if (compact) 30.sp else 44.sp,
                    fontWeight = FontWeight.Light)
                Spacer(Modifier.width(8.dp))
                Text("lpm · medidos en tu reloj", color = pal.text.copy(alpha = .82f),
                    fontSize = 12.sp)
            }
        } else {
            Text("Pulso: sin lectura reciente", color = pal.text, fontSize = 14.sp)
        }
        if (!compact) {
            Text(
                when (connected) {
                    true -> "Wear OS conectado. Abre MOTUS Wear en el reloj y toca Medir pulso."
                    false -> "No se detecta un reloj conectado en Wear OS. Comprueba Galaxy Wearable."
                    null -> "Comprobando comunicación con Wear OS..."
                }, color = pal.text.copy(alpha = .83f), fontSize = 12.sp
            )
            Text("Lecturas en vivo: al cerrar MOTUS Wear o perder conexión dejan de aparecer. Sin nube ni Firebase.",
                color = pal.text.copy(alpha = .68f), fontSize = 11.sp)
        }
    }
}

package com.alexchavarin.motus

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Tablet welcome: full video using FIT, live media controls and opt-in weather.
 * No permission or network request happens without a tap.
 */
@Composable
internal fun TabletEntranceScreen(videoId: Int, onEnter: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val callback by rememberUpdatedState(onEnter)
    val wave = remember { Animatable(0f) }
    var starting by remember { mutableStateOf(false) }
    val palette = MotusStyle.current
    Box(Modifier.fillMaxSize().background(Color(0xFFF5F6F9))) {
        Row(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(Modifier.weight(1.7f).fillMaxHeight()
                .background(Color(0xFFF4F4F4), RoundedCornerShape(28.dp))) {
                if (videoId == 0) {
                    Image(painterResource(R.drawable.welcome_embossed),
                        contentDescription = "Bienvenida MOTUS",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit)
                } else {
                    AndroidView(
                        factory = { WelcomeVideoView(it, videoId) },
                        modifier = Modifier.fillMaxSize(),
                        onRelease = { it.release() }
                    )
                }
                Text(
                    "MOTUS",
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp),
                    fontSize = 40.sp, letterSpacing = 5.sp,
                    fontWeight = FontWeight.Light,
                    style = TextStyle(
                        brush = Brush.horizontalGradient(listOf(
                            Color(0xFF81511D), Color(0xFFD8A650), Color(0xFFFFE4A4),
                            Color(0xFFC48B38), Color(0xFF83531B)
                        )),
                        shadow = Shadow(Color(0x60FFFFFF), Offset(0f, 2f), 4f)
                    )
                )
                Text("Cada movimiento comienza aquí.",
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .padding(bottom = 22.dp),
                    color = Color(0xFF52545F), fontSize = 13.sp)
            }

            Column(
                Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Column(Modifier.weight(1f).fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("BIENVENIDO", color = Color(0xFF676879), fontSize = 11.sp,
                    letterSpacing = 2.8.sp)
                Text("Tu espacio para moverte.", color = Color(0xFF283044),
                    fontSize = 26.sp, lineHeight = 29.sp, fontWeight = FontWeight.Light)
                TabletWelcomeWeather()
                Box(Modifier.fillMaxWidth().background(
                    if (palette.lightStatusIcons) Color(0xFFE9EDF5)
                    else Color(0xFF1B2230), RoundedCornerShape(24.dp))) {
                    MotusMusicPlayer(compact = true)
                }
                }
                // Keep the primary action visible even on short landscape tablets.
                Surface(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
                    onClick = {
                        if (!starting) {
                            starting = true
                            scope.launch {
                                wave.snapTo(0f)
                                wave.animateTo(1f, tween(540, easing = FastOutSlowInEasing))
                                callback()
                            }
                        }
                    },
                    enabled = !starting,
                    shape = RoundedCornerShape(40.dp),
                    color = Color(0xDFFFFFFF),
                    border = BorderStroke(1.dp, Color(0xFFE5D5BC)),
                    shadowElevation = 5.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            for (i in 0..2) {
                                val t = (wave.value - .16f * i).coerceIn(0f, 1f)
                                if (t > 0f && t < 1f) {
                                    drawCircle(
                                        color = Color(0xFFC79B5B).copy(alpha = .7f * (1f-t)),
                                        radius = t * size.width * .75f,
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        style = Stroke(width = 2.dp.toPx())
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.Default.PlayArrow, null, tint = Color(0xFFA47736))
                            Spacer(Modifier.width(6.dp))
                            Text("Estoy listo para comenzar", color = Color(0xFF4D4539),
                                fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                Text("Tu música permanece en su aplicación. MOTUS sólo utiliza los controles multimedia autorizados.",
                    color = Color(0xFF737681), fontSize = 10.sp, lineHeight = 14.sp)
            }
        }
    }
}

@Composable
private fun TabletWelcomeWeather() {
    val ctx = LocalContext.current
    var requestToken by remember { mutableIntStateOf(0) }
    var weather by remember { mutableStateOf<MotusWeather?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) requestToken += 1
        else error = "Ubicación no autorizada. Puedes entrar sin consultar el clima."
    }
    LaunchedEffect(requestToken) {
        if (requestToken == 0) return@LaunchedEffect
        loading = true
        error = null
        try { weather = MotusForecast.fetch(ctx) }
        catch (e: Exception) { error = e.message ?: "No se pudo consultar el clima." }
        finally { loading = false }
    }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xEFFFFFFF),
        border = BorderStroke(1.dp, Color(0xFFD9DDE6))
    ) {
        Column(Modifier.fillMaxWidth().padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Cloud, null, tint = Color(0xFF498FC0))
                Spacer(Modifier.width(8.dp))
                Text("CLIMA PARA ENTRENAR", color = Color(0xFF3B4963),
                    fontSize = 11.sp, letterSpacing = 1.1.sp)
            }
            weather?.let { w ->
                val status = MotusForecast.advice(w, MotusSport.WALK)
                Text(w.temp.roundToInt().toString() + " °C · " + status.title,
                    color = Color(0xFF222E42), fontSize = 18.sp, maxLines = 2)
                Text("Sensación " + w.feels.roundToInt() + " °C · viento " +
                    w.windKmh.roundToInt() + " km/h",
                    color = Color(0xFF536078), fontSize = 12.sp)
                Text("Fuente: Open-Meteo · " + w.updatedAt,
                    color = Color(0xFF697688), fontSize = 10.sp)
            }
            if (weather == null && error == null) {
                Text("Consulta si el tiempo acompaña tu entrenamiento.",
                    color = Color(0xFF536078), fontSize = 12.sp)
            }
            if (error != null) Text(error!!, color = Color(0xFF9E4358), fontSize = 11.sp)
            TextButton(onClick = {
                if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED) requestToken += 1
                else launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }, enabled = !loading) {
                Text(if (loading) "Consultando…" else if (weather == null)
                    "Consultar condiciones →" else "Actualizar clima ↻",
                    fontSize = 12.sp, color = Color(0xFF367FAD))
            }
            Text("Ubicación aproximada sólo cuando lo solicites.",
                color = Color(0xFF7A7D88), fontSize = 10.sp)
        }
    }
}

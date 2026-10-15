package com.alexchavarin.motus

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Native MOTUS port of ClimaHoy (Lexdgmz/ClimaHoy).
 * Current day only: same palette, typography, measurements and unit controls.
 * The phone already owns the weather permission; never open a second APK.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MotusClimaHoyScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val repo = remember(ctx) { MotusClimaRepository(ctx.applicationContext) }
    val locator = remember(ctx) { MotusClimaLocation(ctx.applicationContext) }
    var permitted by remember { mutableStateOf(locator.hasPermission()) }
    var loading by remember { mutableStateOf(false) }
    var today by remember { mutableStateOf(repo.cachedToday()) }
    var error by remember { mutableStateOf("") }
    var refresh by remember { mutableIntStateOf(0) }
    var unitsShown by remember { mutableStateOf(false) }
    var fahrenheit by remember { mutableStateOf(repo.fahrenheit) }
    var mph by remember { mutableStateOf(repo.mph) }

    val askLocation = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        permitted = permissions.values.any { it }
        if (permitted) {
            error = ""
            refresh++
        } else error = "Concede acceso a la ubicación para consultar el clima local."
    }
    LaunchedEffect(Unit) {
        permitted = locator.hasPermission()
        if (!permitted && !repo.requestedLocationBefore) {
            repo.requestedLocationBefore = true
            askLocation.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION))
        }
    }
    LaunchedEffect(permitted, refresh) {
        if (!permitted) return@LaunchedEffect
        loading = true
        error = ""
        try {
            if (!locator.isEnabled()) {
                error = "La ubicación del teléfono está desactivada."
                return@LaunchedEffect
            }
            val point = locator.locate()
            if (point == null) {
                error = "No se pudo obtener tu ubicación. Comprueba que esté activada."
                return@LaunchedEffect
            }
            val (place, region) = locator.placeName(point)
            // Preserve MOTUS's coarse location disclosure to Open-Meteo.
            val lat = (point.latitude * 100.0).roundToInt() / 100.0
            val lon = (point.longitude * 100.0).roundToInt() / 100.0
            today = repo.fetch(lat, lon, place, region)
        } catch (e: Exception) {
            error = "No se pudo actualizar el clima. Comprueba tu conexión."
        } finally { loading = false }
    }

    val palette = MotusStyle.current
    val ink = palette.text
    val dim = palette.text.copy(alpha = .74f)
    val colors = climaHoyGradient(today)
    val date = LocalDate.now().format(
        DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale("es", "MX"))
    ).replaceFirstChar { it.titlecase(Locale("es", "MX")) }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
        0f to palette.top, .47f to palette.middle,
        .64f to colors[0], .82f to colors[1], 1f to colors[2]
    ))) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 122.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(17.dp)
        ) {
            Box(Modifier.fillMaxWidth().height(78.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart)) {
                    Icon(Icons.Rounded.ArrowBack, "Volver", tint = ink)
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 42.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (today == null) "Mi ubicación"
                        else today!!.locality + today!!.region.substringBefore(",")
                            .let { if (it.isBlank()) "" else ", $it" },
                        fontSize = 23.sp, fontWeight = FontWeight.Normal,
                        color = ink, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(date, fontSize = 13.sp, color = dim,
                        textAlign = TextAlign.Center)
                }
                IconButton(onClick = { unitsShown = true },
                    modifier = Modifier.align(Alignment.TopEnd)) {
                    Icon(Icons.Rounded.Tune, "Cambiar unidades", tint = ink)
                }
            }
            Spacer(Modifier.height(80.dp))
            Text(if (today != null) motusClimaDescription(today!!.weatherCode)
                else if (loading) "Consultando el clima…" else "El clima de hoy",
                color = dim, fontSize = 13.sp, textAlign = TextAlign.Center)
            Text(if (today != null) climaTemp(today!!.temperatureC, fahrenheit) +
                    if (fahrenheit) "F" else "C"
                else "--°" + if (fahrenheit) "F" else "C",
                color = ink, fontSize = 82.sp, lineHeight = 91.sp,
                letterSpacing = (-5).sp, fontWeight = FontWeight.Thin,
                textAlign = TextAlign.Center)
            Text(if (today == null) "Máx. --      Mín. --"
                else "Máx. " + climaTemp(today!!.highC, fahrenheit) +
                    "      Mín. " + climaTemp(today!!.lowC, fahrenheit),
                fontSize = 13.sp, color = dim, textAlign = TextAlign.Center)
            Spacer(Modifier.height(13.dp))
            Surface(
                modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp),
                shape = RoundedCornerShape(23.dp),
                color = palette.glass.copy(alpha = if (palette.lightStatusIcons) .73f else .16f)
            ) {
                if (today != null) {
                    val data = today!!
                    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 18.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically) {
                        ClimaMetric(Icons.Rounded.Grain, "Lluvia",
                            data.rainProbability?.let { "$it%" } ?: "—")
                        ClimaMetric(Icons.Rounded.WaterDrop, "Humedad",
                            data.humidity?.let { "$it%" } ?: "—")
                        ClimaMetric(Icons.Rounded.Air, "Viento",
                            climaWind(data.windKmh, mph))
                    }
                } else {
                    Box(Modifier.fillMaxWidth().height(90.dp),
                        contentAlignment = Alignment.Center) {
                        Text(if (loading) "Actualizando condiciones…"
                            else "Se necesita ubicación para mostrar el clima",
                            fontSize = 13.sp, color = dim, textAlign = TextAlign.Center)
                    }
                }
            }
            Surface(shape = RoundedCornerShape(50),
                color = palette.glass.copy(alpha = if (palette.lightStatusIcons) .65f else .17f)) {
                Text("◷  Condiciones de hoy",
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
                    color = ink, fontSize = 12.sp)
            }
            Spacer(Modifier.height(28.dp))
            if (permitted) {
                Surface(
                    onClick = { refresh++ }, enabled = !loading,
                    color = palette.glass.copy(alpha = if (palette.lightStatusIcons) .37f else .16f),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, palette.action.copy(alpha = .45f))) {
                    Box(Modifier.size(68.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Refresh, "Actualizar clima",
                            modifier = Modifier.size(32.dp), tint = ink)
                    }
                }
                Text(if (loading) "Actualizando…" else "Actualizar clima",
                    color = ink, fontSize = 13.sp)
            } else {
                Button(onClick = {
                    repo.requestedLocationBefore = true
                    askLocation.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.ACCESS_FINE_LOCATION))
                }, colors = ButtonDefaults.buttonColors(containerColor = palette.action,
                    contentColor = palette.onLight)) {
                    Text("Permitir ubicación")
                }
                TextButton(onClick = {
                    ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", ctx.packageName, null)
                    })
                }) { Text("Abrir permisos", color = ink) }
            }
            if (error.isNotBlank()) Text(error, color = palette.danger,
                fontSize = 12.sp, textAlign = TextAlign.Center)
            Text("Fuente: Open-Meteo · Ubicación aproximada al consultar",
                color = dim.copy(alpha = .8f), fontSize = 10.sp,
                textAlign = TextAlign.Center)
        }
    }
    if (unitsShown) {
        ModalBottomSheet(
            onDismissRequest = { unitsShown = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = palette.top,
            contentColor = ink
        ) {
            Column(Modifier.fillMaxWidth()
                .padding(horizontal = 28.dp).padding(bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(17.dp)) {
                Text("Unidades", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("Solo lo esencial para ver tu clima.", color = dim, fontSize = 14.sp)
                ClimaUnitsRow("Temperatura", listOf("°C", "°F"),
                    if (fahrenheit) 1 else 0) {
                    fahrenheit = it == 1
                    repo.fahrenheit = fahrenheit
                }
                ClimaUnitsRow("Velocidad del viento", listOf("km/h", "mph"),
                    if (mph) 1 else 0) {
                    mph = it == 1
                    repo.mph = mph
                }
            }
        }
    }
}

@Composable
private fun ClimaMetric(icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String, value: String) {
    Column(Modifier.widthIn(min = 78.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Icon(icon, contentDescription = label,
            tint = MotusStyle.current.action, modifier = Modifier.size(24.dp))
        Text(value, color = MotusStyle.current.text, fontSize = 14.sp)
        Text(label, color = MotusStyle.current.text.copy(alpha = .74f), fontSize = 10.sp)
    }
}

@Composable
private fun ClimaUnitsRow(label: String, options: List<String>, current: Int,
    onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            options.forEachIndexed { index, option ->
                val selected = index == current
                Surface(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                        .clickable { onSelect(index) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) MotusStyle.current.action else MotusStyle.current.middle
                ) {
                    Text(option, Modifier.padding(vertical = 15.dp),
                        textAlign = TextAlign.Center, fontSize = 16.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MotusStyle.current.onLight else MotusStyle.current.text)
                }
            }
        }
    }
}

private fun climaHoyGradient(w: MotusClimaToday?): List<Color> = when {
    w == null -> listOf(Color(0xFFE9E8E5), Color(0xFFB8C9D4), Color(0xFF7D98B6))
    w.weatherCode in listOf(71, 73, 75, 77, 85, 86) ->
        listOf(Color(0xFFF0FAFF), Color(0xFFB8E5F7), Color(0xFF75B9E4))
    w.weatherCode in listOf(51,53,55,56,57,61,63,65,66,67,80,81,82,95,96,99) ->
        listOf(Color(0xFFE0E2E4), Color(0xFF9BA3AD), Color(0xFF596571))
    w.weatherCode in listOf(45, 48, 3) ->
        listOf(Color(0xFFE2E5E6), Color(0xFFADB8BE), Color(0xFF788C98))
    !w.daylight ->
        listOf(Color(0xFFCFD5E5), Color(0xFF8194BC), Color(0xFF354D83))
    w.temperatureC >= 29.0 ->
        listOf(Color(0xFFFFE1A0), Color(0xFFFF8B29), Color(0xFFD9440B))
    w.temperatureC <= 22.0 ->
        listOf(Color(0xFFE0EEDB), Color(0xFF9ECDA5), Color(0xFF4E9475))
    w.weatherCode in listOf(0, 1) ->
        listOf(Color(0xFFFFF4B8), Color(0xFFFFD34F), Color(0xFFE5AD16))
    else -> listOf(Color(0xFFE0EEDB), Color(0xFF9ECDA5), Color(0xFF4E9475))
}

private fun climaTemp(c: Double?, fahrenheit: Boolean): String =
    c?.let { "${(if (fahrenheit) it * 9 / 5 + 32 else it).roundToInt()}°" } ?: "--"
private fun climaWind(kmh: Double?, mph: Boolean): String =
    kmh?.let { "${(if (mph) it * .621371 else it).roundToInt()} ${if (mph) "mph" else "km/h"}" }
        ?: "--"

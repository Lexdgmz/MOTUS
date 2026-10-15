package com.alexchavarin.motus

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.content.ContextCompat
import android.os.Build
import android.content.pm.PackageManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val snowWhite = Color(0xFFFAFDFF)
private val mistWhite = Color.White.copy(alpha = .77f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MotusClimaHoyScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val urlHandler = LocalUriHandler.current
    val repo = remember { MotusClimaRepository(context.applicationContext) }
    val locator = remember { MotusClimaLocation(context.applicationContext) }
    val alertSettings = remember { HazardAlertSettings(context.applicationContext) }
    var notices by remember { mutableStateOf<List<ForecastNotice>>(emptyList()) }
    var alertsEnabled by remember { mutableStateOf(alertSettings.enabled) }
    var lastKnownPoint by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var granted by remember { mutableStateOf(locator.hasPermission()) }
    var isLoading by remember { mutableStateOf(false) }
    var weather by remember { mutableStateOf(repo.cachedToday()) }
    var error by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var settingsVisible by remember { mutableStateOf(false) }
    var fahrenheit by remember { mutableStateOf(repo.fahrenheit) }
    var mph by remember { mutableStateOf(repo.mph) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { allowed ->
        if (allowed) {
            alertSettings.enabled = true
            alertsEnabled = true
            lastKnownPoint?.let { alertSettings.rememberLocation(it.first, it.second) }
        } else {
            alertSettings.enabled = false
            alertsEnabled = false
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        granted = permissions.values.any { it }
        if (granted) {
            error = null
            refresh++
        } else {
            error = "Activa la ubicación para conocer el clima donde estás."
        }
    }

    // This composable opens whenever the user enters Clima in MOTUS.
    // Android permission stays shared with the parent app.
    LaunchedEffect(Unit) {
        granted = locator.hasPermission()
        if (!granted && !repo.requestedLocationBefore) {
            repo.requestedLocationBefore = true
            locationLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
            )
        }
    }

    LaunchedEffect(granted, refresh) {
        if (!granted) return@LaunchedEffect
        isLoading = true
        error = null
        try {
            if (!locator.isEnabled()) {
                error = "La ubicación del teléfono está desactivada."
                return@LaunchedEffect
            }
            val fix = locator.locate()
            if (fix == null) {
                error = "No pudimos obtener tu ubicación. Comprueba que esté activada."
                return@LaunchedEffect
            }
            val (locality, region) = locator.placeName(fix)
            weather = repo.fetch(fix.latitude, fix.longitude, locality, region)
            lastKnownPoint = fix.latitude to fix.longitude
            alertSettings.rememberLocation(fix.latitude, fix.longitude)
            notices = try {
                HazardForecast().check(fix.latitude, fix.longitude)
            } catch (_: Exception) {
                emptyList()
            }
        } catch (t: Exception) {
            error = "No se pudo actualizar el clima. Revisa tu conexión e inténtalo nuevamente."
        } finally {
            isLoading = false
        }
    }


    val paper = Color(0xFFF8F4F1)
    val typeColor = Color(0xFF292626)
    val secondary = Color(0xFF615D5C)
    val gradient = referencePalette(weather)
    val today = LocalDate.now().format(
        DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale("es", "MX"))
    ).replaceFirstChar { it.titlecase(Locale("es", "MX")) }

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                0.00f to paper,
                0.48f to paper,
                0.62f to gradient[0],
                0.80f to gradient[1],
                1.00f to gradient[2],
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(top = 18.dp,
                    bottom = if (LocalConfiguration.current.screenWidthDp < 840) 106.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().height(77.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(top = 9.dp)
                ) {
                    Text(
                        text = if (weather == null) "Mi ubicación" else
                            weather!!.locality + weather!!.region
                                .substringBefore(",")
                                .let { if (it.isBlank()) "" else ", " + it },
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Normal,
                        color = typeColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = today,
                        fontSize = 13.sp,
                        color = secondary,
                        textAlign = TextAlign.Center
                    )
                }
                // MOTUS navigation retains its existing Back destination.
                TextButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.TopStart).size(48.dp)
                ) { Text("‹", fontSize = 32.sp, color = typeColor) }
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .semantics { contentDescription = "Abrir ajustes" }
                        .clickable { settingsVisible = true },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.78f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp, Color.White.copy(alpha = 0.96f)
                    ),
                    shadowElevation = 7.dp
                ) {
                    Box(
                        modifier = Modifier.background(
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.72f),
                                    Color(0xFFE4EDF4).copy(alpha = 0.38f),
                                    Color.White.copy(alpha = 0.19f)
                                )
                            )
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawCircle(
                                Brush.radialGradient(
                                    listOf(Color.White.copy(alpha = 0.82f), Color.Transparent),
                                    center = Offset(size.width * 0.22f, size.height * 0.17f),
                                    radius = size.width * 0.65f
                                ),
                                radius = size.width * 0.64f,
                                center = Offset(size.width * 0.22f, size.height * 0.17f)
                            )
                        }
                        SettingsGlyph(Modifier.size(22.dp))
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Text(
                text = if (weather != null) motusClimaDescription(weather!!.weatherCode)
                    else if (isLoading) "Consultando el clima..." else "El clima de hoy",
                color = secondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (weather != null) temperature(weather!!.temperatureC, fahrenheit) +
                    if (fahrenheit) "F" else "C"
                    else "--°" + if (fahrenheit) "F" else "C",
                color = typeColor,
                fontSize = 82.sp,
                lineHeight = 90.sp,
                letterSpacing = (-5).sp,
                fontWeight = FontWeight.Thin,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = if (weather == null) "Máx. --      Mín. --" else
                    "Máx. " + temperature(weather!!.highC, fahrenheit) +
                    "      Mín. " + temperature(weather!!.lowC, fahrenheit),
                color = secondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(28.dp))

            if (weather != null) {
                WeatherDetails(weather!!, fahrenheit, mph)
                if (notices.isNotEmpty()) {
                    Spacer(Modifier.height(13.dp))
                    PreventiveNoticeCard(notices.first(), notices.size) {
                        context.startActivity(Intent(
                            Intent.ACTION_VIEW, Uri.parse("https://preparados.gob.mx/SIAT-CT/")
                        ))
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 315.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = .58f)
                ) {
                    Box(Modifier.height(84.dp), contentAlignment = Alignment.Center) {
                        Text(
                            if (isLoading) "Actualizando condiciones..."
                            else "Se necesita la ubicación para consultar el clima",
                            color = secondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(25.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = .58f)
            ) {
                Text(
                    text = "◷  Condiciones de hoy",
                    fontSize = 12.sp,
                    color = typeColor,
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp)
                )
            }
            Spacer(Modifier.weight(1.5f))

            if (granted) {
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = .16f))
                        .semantics { contentDescription = "Actualizar clima" }
                        .clickable(enabled = !isLoading) { refresh++ },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (isLoading) "…" else "↻",
                        color = Color.White.copy(alpha = .95f),
                        fontSize = 33.sp,
                        fontWeight = FontWeight.Light
                    )
                }
                Spacer(Modifier.height(9.dp))
                Text(
                    if (isLoading) "Actualizando" else "Actualizar clima",
                    color = Color.White.copy(alpha = .96f),
                    fontSize = 13.sp
                )
            } else {
                Button(
                    onClick = {
                        repo.requestedLocationBefore = true
                        locationLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = .91f),
                        contentColor = typeColor
                    )
                ) { Text("Permitir ubicación") }
                TextButton(onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                }) { Text("Configurar permisos", color = Color.White, fontSize = 12.sp) }
            }
            if (error != null) {
                Spacer(Modifier.height(5.dp))
                Text(
                    error!!,
                    fontSize = 11.sp,
                    color = typeColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (settingsVisible) {
        ModalBottomSheet(
            onDismissRequest = { settingsVisible = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFFF8F4F1),
            contentColor = Color(0xFF292626),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 28.dp).padding(bottom = 35.dp),
            ) {
                Text("Unidades", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Solo lo esencial para ver tu clima.", color = Color(0xFF6C7D90), fontSize = 14.sp)
                Spacer(Modifier.height(25.dp))
                UnitRow("Temperatura", listOf("°C", "°F"), if (fahrenheit) 1 else 0) { index ->
                    fahrenheit = index == 1
                    repo.fahrenheit = fahrenheit
                }
                Spacer(Modifier.height(26.dp))
                UnitRow("Velocidad del viento", listOf("km/h", "mph"), if (mph) 1 else 0) { index ->
                    mph = index == 1
                    repo.mph = mph
                }
                Spacer(Modifier.height(25.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Avisos preventivos", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Revisa el pronóstico aprox. cada 30 minutos usando la última ubicación que consultaste. No son alertas oficiales.",
                            fontSize = 12.sp, lineHeight = 17.sp,
                            color = Color(0xFF6C7D90)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = alertsEnabled,
                        onCheckedChange = { checked ->
                            if (!checked) {
                                alertSettings.enabled = false
                                alertsEnabled = false
                            } else if (Build.VERSION.SDK_INT >= 33 &&
                                ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED) {
                                notificationPermissionLauncher.launch(
                                    Manifest.permission.POST_NOTIFICATIONS
                                )
                            } else {
                                alertSettings.enabled = true
                                alertsEnabled = true
                                lastKnownPoint?.let {
                                    alertSettings.rememberLocation(it.first, it.second)
                                }
                            }
                        }
                    )
                }
                Spacer(Modifier.height(13.dp))
                Text(
                    "Al activarlos, se guarda la última ubicación en este dispositivo para las comprobaciones periódicas; no se usa GPS en segundo plano. Puedes desactivarlos cuando quieras.",
                    fontSize = 11.sp, color = Color(0xFF6C7D90), lineHeight = 15.sp
                )
                Spacer(Modifier.height(20.dp))
                TextButton(onClick = {
                    context.startActivity(Intent(
                        Intent.ACTION_VIEW, Uri.parse("https://preparados.gob.mx/SIAT-CT/")
                    ))
                }) { Text("Ciclones: avisos oficiales SIAT-CT", fontSize = 13.sp) }
                TextButton(onClick = {
                    context.startActivity(Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=mx.erlia.jal.android")
                    ))
                }) { Text("Inundaciones: Jalisco Alerta oficial", fontSize = 13.sp) }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun PreventiveNoticeCard(
    notice: ForecastNotice,
    count: Int,
    openOfficial: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 330.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFFFF8EF).copy(alpha = 0.95f),
        shadowElevation = 0.dp
    ) {
        Column(Modifier.padding(horizontal = 15.dp, vertical = 14.dp)) {
            Text(
                text = "⚠  " + notice.title,
                color = Color(0xFF6E4C19),
                fontWeight = FontWeight.SemiBold, fontSize = 14.sp
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = notice.detail,
                color = Color(0xFF6B5C47), fontSize = 12.sp,
                lineHeight = 17.sp
            )
            if (count > 1) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "También se detectaron otros pronósticos preventivos.",
                    color = Color(0xFF6B5C47), fontSize = 11.sp
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Pronóstico de Open-Meteo · No es un aviso oficial",
                color = Color(0xFF886D4B), fontSize = 10.sp
            )
            TextButton(onClick = openOfficial, modifier = Modifier.align(Alignment.End)) {
                Text("Consultar Protección Civil", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun UnitRow(label: String, labels: List<String>, chosen: Int, select: (Int) -> Unit) {
    Column {
        Text(label, fontWeight = FontWeight.Medium, fontSize = 16.sp)
        Spacer(Modifier.height(11.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            labels.forEachIndexed { index, labelText ->
                val selected = chosen == index
                Surface(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                        .clickable { select(index) },
                    color = if (selected) Color(0xFF4178A9) else Color(0xFFE5ECF4),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(labelText, Modifier.padding(vertical = 15.dp),
                        textAlign = TextAlign.Center,
                        fontSize = 16.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else Color(0xFF3D5267))
                }
            }
        }
    }
}


@Composable
private fun WeatherDetails(w: MotusClimaToday, fahrenheit: Boolean, mph: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 315.dp),
        color = Color.White.copy(alpha = .62f),
        shape = RoundedCornerShape(23.dp),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 15.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            WeatherDatum(
                kind = 0,
                value = w.rainProbability?.let { it.toString() + "%" } ?: "--"
            )
            WeatherDatum(
                kind = 1,
                value = w.humidity?.let { it.toString() + "%" } ?: "--"
            )
            WeatherDatum(kind = 2, value = windSpeed(w.windKmh, mph))
        }
    }
}

@Composable
private fun WeatherDatum(kind: Int, value: String) {
    Column(
        modifier = Modifier.width(93.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        WeatherMetricIcon(kind, Modifier.size(25.dp))
        Spacer(Modifier.height(8.dp))
        Text(value, color = Color(0xFF34302E), fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun WeatherMetricIcon(kind: Int, modifier: Modifier) {
    Canvas(modifier) {
        val charcoal = Color(0xFF4A4543)
        val stroke = size.width * .075f
        when (kind) {
            0 -> {
                drawCircle(charcoal, radius = size.width * .20f,
                    center = Offset(size.width * .36f, size.height * .40f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                drawCircle(charcoal, radius = size.width * .22f,
                    center = Offset(size.width * .60f, size.height * .36f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                drawLine(charcoal, Offset(size.width * .25f,size.height * .59f),
                    Offset(size.width * .72f,size.height * .59f), stroke, cap=StrokeCap.Round)
                drawLine(charcoal, Offset(size.width * .42f,size.height * .71f),
                    Offset(size.width * .34f,size.height * .91f), stroke, cap=StrokeCap.Round)
                drawLine(charcoal, Offset(size.width * .63f,size.height * .73f),
                    Offset(size.width * .54f,size.height * .92f), stroke, cap=StrokeCap.Round)
            }
            1 -> {
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width * .50f,size.height * .07f)
                    cubicTo(size.width * .34f,size.height * .30f,size.width * .18f,
                        size.height * .51f,size.width * .20f,size.height * .67f)
                    cubicTo(size.width * .22f,size.height * .99f,size.width * .78f,
                        size.height * .99f,size.width * .80f,size.height * .67f)
                    cubicTo(size.width * .82f,size.height * .51f,size.width * .66f,
                        size.height * .30f,size.width * .50f,size.height * .07f)
                    close()
                }
                drawPath(p, charcoal,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
                drawLine(charcoal,Offset(size.width*.25f,size.height*.64f),
                    Offset(size.width*.75f,size.height*.64f),stroke,cap=StrokeCap.Round)
            }
            else -> {
                listOf(.28f,.47f,.67f).forEachIndexed { i, v ->
                    val len = if (i==1) .78f else .65f
                    drawLine(charcoal, Offset(size.width*.12f,size.height*v),
                        Offset(size.width*len,size.height*v), stroke,cap=StrokeCap.Round)
                    drawCircle(charcoal, radius=stroke*.75f,
                        center=Offset(size.width*len,size.height*v),
                        style=androidx.compose.ui.graphics.drawscope.Stroke(stroke*.65f))
                }
            }
        }
    }
}

private fun referencePalette(w: MotusClimaToday?): List<Color> = when {
    w == null -> listOf(Color(0xFFE9E8E5), Color(0xFFB8C9D4), Color(0xFF7D98B6))
    w.weatherCode in listOf(71,73,75,77,85,86) ->
        listOf(Color(0xFFF0FAFF), Color(0xFFB8E5F7), Color(0xFF75B9E4))
    w.weatherCode in listOf(51,53,55,56,57,61,63,65,66,67,80,81,82,95,96,99) ->
        listOf(Color(0xFFE0E2E4), Color(0xFF9BA3AD), Color(0xFF596571))
    w.weatherCode in listOf(45,48,3) ->
        listOf(Color(0xFFE2E5E6), Color(0xFFADB8BE), Color(0xFF788C98))
    !w.daylight ->
        listOf(Color(0xFFCFD5E5), Color(0xFF8194BC), Color(0xFF354D83))
    w.temperatureC >= 29.0 ->
        listOf(Color(0xFFFFE1A0), Color(0xFFFF8B29), Color(0xFFD9440B))
    w.temperatureC <= 22.0 ->
        listOf(Color(0xFFE0EEDB), Color(0xFF9ECDA5), Color(0xFF4E9475))
    w.weatherCode in listOf(0,1) ->
        listOf(Color(0xFFFFF4B8), Color(0xFFFFD34F), Color(0xFFE5AD16))
    else -> listOf(Color(0xFFE0EEDB), Color(0xFF9ECDA5), Color(0xFF4E9475))
}

private fun temperature(c: Double?, fahrenheit: Boolean): String =
    c?.let { "${(if (fahrenheit) it * 9 / 5 + 32 else it).roundToInt()}°" } ?: "--"

private fun windSpeed(kmh: Double?, mph: Boolean): String =
    kmh?.let { "${(if (mph) it * .621371 else it).roundToInt()} ${if (mph) "mph" else "km/h"}" } ?: "--"

private fun weatherPalette(code: Int?, day: Boolean): List<Color> = when {
    !day -> listOf(Color(0xFF152C55), Color(0xFF314A7D), Color(0xFF26365E))
    code in listOf(95, 96, 99) -> listOf(Color(0xFF344C6F), Color(0xFF5E7391), Color(0xFF425979))
    code in listOf(61, 63, 65, 66, 67, 80, 81, 82) ->
        listOf(Color(0xFF617E9F), Color(0xFF8EADBF), Color(0xFF617FA0))
    code in listOf(3, 45, 48) -> listOf(Color(0xFF7794B1), Color(0xFFADBFCB), Color(0xFF728EAF))
    else -> listOf(Color(0xFF5A98CF), Color(0xFF80B6DF), Color(0xFF4B7EBA))
}

@Composable
private fun WeatherAtmosphere() {
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(
            Brush.radialGradient(listOf(Color.White.copy(alpha = .18f), Color.Transparent)),
            radius = size.width * .84f,
            center = Offset(size.width * .98f, size.height * .09f),
        )
        drawCircle(
            Brush.radialGradient(listOf(Color.White.copy(alpha = .07f), Color.Transparent)),
            radius = size.width * .9f,
            center = Offset(size.width * .10f, size.height * .8f),
        )
    }
}

@Composable
private fun SettingsGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val c = Color(0xFF3A5265)
        val w = size.width
        val h = size.height
        val positions = listOf(.20f, .50f, .80f)
        positions.forEachIndexed { index, fraction ->
            val x = w * fraction
            val knob = h * listOf(.32f, .68f, .44f)[index]
            drawLine(
                c.copy(alpha = .75f), Offset(x, h * .08f), Offset(x, h * .92f),
                strokeWidth = w * .065f, cap = StrokeCap.Round
            )
            drawCircle(Color.White, radius = w * .145f, center = Offset(x, knob))
            drawCircle(c, radius = w * .108f, center = Offset(x, knob))
            drawCircle(Color.White.copy(alpha = .65f),
                radius = w * .031f, center = Offset(x - w * .028f, knob - w * .036f))
        }
    }
}

/** Lightweight vector illustration with no bundled images or weather icon dependency. */
@Composable
private fun WeatherGlyph(code: Int, day: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val unit = size.minDimension
        val center = Offset(size.width * .5f, size.height * .45f)
        val sunColor = if (day) Color(0xFFFFE8A3) else Color(0xFFECF2FE)
        if (code in listOf(0, 1, 2) || !day && code <= 3) {
            val rays = if (day) 8 else 0
            for (i in 0 until rays) {
                val a = i * 2.0 * PI / rays
                val start = Offset(center.x + cos(a).toFloat() * unit * .28f,
                    center.y + sin(a).toFloat() * unit * .28f)
                val end = Offset(center.x + cos(a).toFloat() * unit * .36f,
                    center.y + sin(a).toFloat() * unit * .36f)
                drawLine(sunColor.copy(alpha = .88f), start, end,
                    strokeWidth = unit * .025f, cap = StrokeCap.Round)
            }
            drawCircle(sunColor, radius = unit * .205f, center = center)
            if (!day) {
                drawCircle(Color(0xFF445C87), radius = unit * .19f,
                    center = Offset(center.x + unit * .1f, center.y - unit * .065f))
            }
        }
        if (code != 0) {
            val cloudy = Color(0xFFEFF6FB)
            val shadow = Color(0xFFCADCEA)
            val x = unit * .12f
            val y = unit * .52f
            drawRoundRect(shadow.copy(alpha = .36f), Offset(x + unit * .03f, y + unit * .02f),
                Size(unit * .76f, unit * .235f), CornerRadius(unit * .12f))
            drawCircle(cloudy, radius = unit * .16f, center = Offset(x + unit * .18f, y + unit * .08f))
            drawCircle(cloudy, radius = unit * .225f, center = Offset(x + unit * .4f, y - unit * .02f))
            drawCircle(cloudy, radius = unit * .155f, center = Offset(x + unit * .63f, y + unit * .08f))
            drawRoundRect(cloudy, Offset(x + unit * .02f, y + unit * .065f),
                Size(unit * .76f, unit * .22f), CornerRadius(unit * .12f))
            when (code) {
                in 51..67, in 80..82, in 95..99 -> {
                    repeat(3) { i ->
                        val dropX = unit * (.31f + i * .2f)
                        drawLine(Color(0xFFC6EAFF), Offset(dropX, unit * .84f),
                            Offset(dropX - unit * .05f, unit * .94f),
                            strokeWidth = unit * .026f, cap = StrokeCap.Round)
                    }
                }
                in 71..77, 85, 86 -> {
                    repeat(3) { i ->
                        val px = unit * (.31f + i * .2f)
                        drawCircle(Color.White, radius = unit * .023f, center = Offset(px, unit * .89f))
                    }
                }
            }
        }
    }
}

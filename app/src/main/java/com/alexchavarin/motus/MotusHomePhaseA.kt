package com.alexchavarin.motus

import android.graphics.BitmapFactory
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.io.File
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Approved MOTUS 5.1.0 home palette. Solid panels match the supplied six swatches. */
private val HomeGreen = Color(0xFF5EBD3E)
private val HomeYellow = Color(0xFFFFB900)
private val HomeOrange = Color(0xFFF78200)
private val HomeRed = Color(0xFFE23838)
private val HomePurple = Color(0xFF973999)
private val HomeBlue = Color(0xFF009CDF)
private val HomeInk = Color(0xFF151621)
private val HomeFrost = Color(0xFFFDFDFD)

@Composable
private fun MotusHomeAurora() {
    val wave = rememberInfiniteTransition(label = "Luz MOTUS")
    val drift by wave.animateFloat(
        initialValue = -.12f, targetValue = .12f,
        animationSpec = infiniteRepeatable(tween(16500), RepeatMode.Reverse),
        label = "Movimiento lento de halos")
    Canvas(Modifier.fillMaxSize()) {
        drawRect(HomeFrost)
        val r = size.width * .74f
        listOf(
            Triple(HomeGreen, Offset(size.width * (.07f + drift), size.height * .14f), .20f),
            Triple(HomeYellow, Offset(size.width * .45f, size.height * (.06f - drift)), .24f),
            Triple(HomeRed, Offset(size.width * (.83f - drift), size.height * .12f), .25f),
            Triple(HomeBlue, Offset(size.width * (.93f + drift), size.height * .48f), .20f),
            Triple(HomePurple, Offset(size.width * (.17f - drift), size.height * .82f), .13f),
            Triple(HomeOrange, Offset(size.width * .12f, size.height * .59f), .11f)
        ).forEach { (accent, center, strength) ->
            drawCircle(
                brush = Brush.radialGradient(
                    0f to accent.copy(alpha = strength),
                    .32f to accent.copy(alpha = strength * .53f),
                    1f to Color.Transparent,
                    center = center, radius = r
                ),
                center = center, radius = r
            )
        }
    }
}

@Composable
private fun MotusHomePortrait(
    name: String,
    onProfile: () -> Unit,
    height: androidx.compose.ui.unit.Dp,
    dateLabel: String
) {
    val context = LocalContext.current
    val avatarFile = File(context.filesDir, "avatar.jpg")
    val portrait = remember(avatarFile.path, avatarFile.lastModified()) {
        runCatching { BitmapFactory.decodeFile(avatarFile.path) }.getOrNull()
    }
    val haptic = rememberMotusHaptic()
    Box(Modifier.fillMaxWidth().height(height).clickable {
        haptic(MotusHapticEvent.NAVIGATE); onProfile()
    }) {
        if (portrait != null) {
            Image(
                bitmap = portrait.asImageBitmap(),
                contentDescription = "Abrir perfil",
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Black,
                                .77f to Color.Black,
                                .92f to Color.Black.copy(alpha = .58f),
                                1f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            )
        } else {
            Box(Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(
                    HomeBlue.copy(alpha = .15f), HomeGreen.copy(alpha = .12f),
                    Color.Transparent
                ))
            ), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Person,
                    contentDescription = "Añadir fotografía de perfil",
                    tint = HomeInk.copy(alpha = .27f),
                    modifier = Modifier.size(105.dp))
            }
        }
        Row(
            Modifier.fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 10.dp, start = 22.dp, end = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("MOTUS", color = Color(0xFF0E1013),
                fontSize = 22.sp, fontWeight = FontWeight.Black,
                letterSpacing = 4.5.sp)
            Spacer(Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.White.copy(alpha = .60f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = .87f))
            ) {
                Text("HOY · " + dateLabel,
                    color = HomeInk, fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp))
            }
        }
    }
}

@Composable
private fun MotusHomeSolidMetric(
    title: String,
    value: String,
    unit: String,
    icon: ImageVector,
    background: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val haptic = rememberMotusHaptic()
    val isYellow = background == HomeYellow
    // Black ink on yellow meets contrast needs; other saturated swatches use white.
    val foreground = if (isYellow) HomeInk else Color.White
    Surface(
        onClick = { haptic(MotusHapticEvent.SELECT); onClick() },
        modifier = modifier.height(158.dp),
        shape = RoundedCornerShape(23.dp),
        color = background,
        border = BorderStroke(1.dp, Color.White.copy(alpha = .78f))
    ) {
        Box(Modifier.fillMaxSize()) {
            // Gentle decorative arc on a truly opaque color, not another glass card.
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    foreground.copy(alpha = .085f),
                    radius = size.width * .34f,
                    center = Offset(size.width * .97f, size.height * 1.10f)
                )
            }
            Column(
                modifier = Modifier.fillMaxSize().padding(15.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null,
                        tint = foreground, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Rounded.ChevronRight,
                        contentDescription = "Abrir $title",
                        tint = foreground.copy(alpha = .91f),
                        modifier = Modifier.size(24.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(title, color = foreground.copy(alpha = .94f),
                        fontSize = 13.sp, lineHeight = 15.sp,
                        fontWeight = FontWeight.SemiBold, maxLines = 2,
                        overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(value, color = foreground,
                            fontSize = when {
                                value.length > 6 -> 27.sp
                                value.length > 4 -> 32.sp
                                else -> 38.sp
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false))
                        if (unit.isNotEmpty()) {
                            Spacer(Modifier.width(3.dp))
                            Text(unit, color = foreground.copy(alpha = .91f),
                                fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp),
                                maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

private data class MotusHomeQuick(
    val title: String,
    val icon: ImageVector,
    val color: Color
)

@Composable
private fun MotusHomeQuickAccess(
    onWeather: () -> Unit,
    onWater: () -> Unit,
    onSupplements: () -> Unit,
    onGallery: () -> Unit,
    onAchievements: () -> Unit,
    onUpcoming: (String) -> Unit
) {
    val haptic = rememberMotusHaptic()
    val modules = listOf(
        MotusHomeQuick("Clima", Icons.Rounded.WbSunny, HomeGreen),
        MotusHomeQuick("Agua bebida", Icons.Rounded.WaterDrop, HomeYellow),
        MotusHomeQuick("Suplementos", Icons.Rounded.Medication, HomeOrange),
        MotusHomeQuick("Ciclo", Icons.Rounded.Opacity, HomeRed),
        MotusHomeQuick("Galería de progreso", Icons.Rounded.Collections, HomePurple),
        MotusHomeQuick("Logros", Icons.Rounded.EmojiEvents, HomeBlue)
    )
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        modules.forEachIndexed { index, item ->
            val action: () -> Unit = when (index) {
                0 -> onWeather
                1 -> onWater
                2 -> onSupplements
                4 -> onGallery
                5 -> onAchievements
                else -> ({ onUpcoming(item.title) })
            }
            Surface(
                onClick = {
                    haptic(MotusHapticEvent.NAVIGATE)
                    action()
                },
                modifier = Modifier.weight(1f).aspectRatio(1f),
                shape = RoundedCornerShape(14.dp),
                color = item.color,
                border = BorderStroke(1.dp, Color.White.copy(alpha = .75f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(item.icon,
                        contentDescription = item.title,
                        tint = if (index == 1) HomeInk else Color.White,
                        modifier = Modifier.fillMaxSize(.48f)
                    )
                }
            }
        }
    }
}

/**
 * MOTUS Inicio 5.1.0, phase A: approved visual composition for phones.
 * No fake dashboard metrics. New trackers remain explicitly unavailable until
 * phase B rather than pretending to save user health information.
 */
@Composable
fun MotusHomePhaseA(
    profile: FitnessProfile, sessions: Int, activity: DayActivity?,
    healthAuthorized: Boolean, healthAvailable: Boolean, sensorsGranted: Boolean,
    onProfile: () -> Unit, onGym: () -> Unit, onProgress: () -> Unit,
    onWeather: () -> Unit, onGallery: () -> Unit,
    onHistory: () -> Unit, onSettings: () -> Unit,
    onRoutines: () -> Unit, onNutrition: () -> Unit, onRefresh: () -> Unit,
    onConnectHealth: () -> Unit, onSensorPermission: () -> Unit
) {
    val context = LocalContext.current
    val stats = remember(sessions) { MotusProfileStats.read(context) }
    var heart by remember { mutableStateOf(MotusWearStore.lastReceived(context)) }
    var dailyHeart by remember { mutableStateOf(MotusWearStore.lastDay(context)) }
    LaunchedEffect(context) {
        while (true) {
            heart = MotusWearStore.lastReceived(context)
            dailyHeart = MotusWearStore.lastDay(context)
            delay(5_000L)
        }
    }
    var dialog by remember { mutableStateOf<String?>(null) }
    var showWaterTracker by remember { mutableStateOf(false) }
    var showSupplementTracker by remember { mutableStateOf(false) }
    var wellnessRevision by remember { mutableIntStateOf(0) }
    val userName = profile.name.ifBlank { "de MOTUS" }
    val dateLabel = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM", Locale("es", "MX")))
            .uppercase(Locale("es", "MX"))
    }
    val height = LocalConfiguration.current.screenHeightDp
    val heroHeight = (height * .35f).dp.coerceIn(240.dp, 360.dp)
    val steps = activity?.steps?.let {
        NumberFormat.getIntegerInstance(Locale("es", "MX")).format(it)
    } ?: "—"
    val heartValue = when {
        dailyHeart.count > 0 -> dailyHeart.average.toString()
        heart != null -> heart!!.bpm.toString()
        else -> "—"
    }
    val calories = stats.estimatedCalories?.let {
        NumberFormat.getIntegerInstance(Locale("es", "MX")).format(it)
    } ?: "—"
    Box(Modifier.fillMaxSize().background(HomeFrost)) {
        MotusHomeAurora()
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(bottom = 116.dp)
        ) {
            // Top section deliberately has no outer card or upper fade.
            MotusHomePortrait(userName, onProfile, heroHeight, dateLabel)
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("TU ESPACIO", color = HomeInk.copy(alpha = .56f),
                            fontSize = 10.sp, letterSpacing = 2.sp,
                            fontWeight = FontWeight.SemiBold)
                        Text("Hola, " + userName + ".", color = HomeInk,
                            fontSize = 29.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Tu bienestar, en un solo lugar.",
                            color = HomeInk.copy(alpha = .64f), fontSize = 12.sp)
                    }
                    Surface(
                        onClick = onProfile,
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = .75f),
                        border = BorderStroke(1.dp, Color.White)
                    ) {
                        Box(Modifier.size(43.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Editar perfil",
                                tint = HomeInk, modifier = Modifier.size(19.dp))
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    MotusHomeSolidMetric("Ritmo cardíaco", heartValue, "lpm",
                        Icons.Rounded.Favorite, HomeGreen, Modifier.weight(1f)
                    ) { dialog = "Ritmo cardíaco" }
                    MotusHomeSolidMetric("Pasos", steps, "",
                        Icons.Rounded.DirectionsWalk, HomeYellow, Modifier.weight(1f)
                    ) { dialog = "Pasos" }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    MotusHomeSolidMetric("Entrenamientos completados", sessions.toString(), "",
                        Icons.Rounded.FitnessCenter, HomeOrange, Modifier.weight(1f)
                    ) { onHistory() }
                    MotusHomeSolidMetric("Calorías", calories,
                        if (calories == "—") "" else "kcal",
                        Icons.Rounded.LocalFireDepartment, HomeBlue, Modifier.weight(1f)
                    ) { dialog = "Calorías" }
                }
                Spacer(Modifier.height(1.dp))
                MotusHomeQuickAccess(
                    onWeather = onWeather,
                    onWater = { showWaterTracker = true },
                    onSupplements = { showSupplementTracker = true },
                    onGallery = onGallery,
                    onAchievements = onProfile,
                    onUpcoming = { dialog = it }
                )
                Row(Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Surface(onClick = onRoutines,
                        modifier = Modifier.weight(1f).height(55.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = HomeBlue) {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.Rounded.FitnessCenter, null,
                                tint = Color.White, modifier = Modifier.size(21.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("Mis rutinas", color = Color.White,
                                fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(onClick = onNutrition,
                        modifier = Modifier.weight(1f).height(55.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = HomeGreen) {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center) {
                            Icon(Icons.Rounded.Restaurant, null,
                                tint = Color.White, modifier = Modifier.size(21.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("Mi alimentación", color = Color.White,
                                fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(7.dp))
                MotusHomeDailyPreview(
                    revision = wellnessRevision,
                    onGym = onGym,
                    onHistory = onHistory,
                    onWater = { showWaterTracker = true },
                    onSupplements = { showSupplementTracker = true }
                )
                Spacer(Modifier.height(16.dp))
            }
        }
        if (showWaterTracker) {
            MotusWaterTrackerSheet(onDismiss = {
                showWaterTracker = false
                wellnessRevision++
            })
        }
        if (showSupplementTracker) {
            MotusSupplementTrackerSheet(onDismiss = {
                showSupplementTracker = false
                wellnessRevision++
            })
        }
        dialog?.let { title ->
            val body = when (title) {
                "Ritmo cardíaco" -> if (dailyHeart.count > 0)
                    "Promedio de 24 horas: ${dailyHeart.average} lpm. " +
                    "Mínimo: ${dailyHeart.minimum} · Máximo: ${dailyHeart.maximum}. " +
                    "Datos recibidos de MOTUS Wear."
                else if (heart != null)
                    "Última lectura de MOTUS Wear: ${heart!!.bpm} lpm."
                else "Todavía no hay una medición. Abre MOTUS Wear en tu reloj para registrar el pulso."
                "Pasos" -> "Pasos: $steps. " +
                    (activity?.let { "Origen: ${it.source}." } ?:
                    "Conecta Health Connect o concede acceso al sensor de pasos.")
                "Calorías" -> "Estimación acumulada de las sesiones registradas. " +
                    "No es una medición directa; las sesiones antiguas pueden no tener estimación."
                "Ciclo" ->
                    "Este acceso ya tiene su lugar en Inicio. " +
                    "Su registro y almacenamiento se incorporarán en la Fase B. " +
                    "Todavía no se guardan datos en este módulo."
                else -> "Función disponible en una fase posterior."
            }
            AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text(title) },
                text = { Text(body) },
                confirmButton = {
                    TextButton(onClick = { dialog = null }) { Text("Entendido") }
                },
                dismissButton = if (title == "Pasos") {
                    {
                        TextButton(onClick = {
                            dialog = null
                            if (!healthAuthorized && healthAvailable) onConnectHealth()
                            else if (!sensorsGranted) onSensorPermission()
                            else onRefresh()
                        }) { Text("Actualizar / conectar") }
                    }
                } else null
            )
        }
    }
}


@Composable
private fun MotusHomeDailyPreview(
    revision: Int,
    onGym: () -> Unit,
    onHistory: () -> Unit,
    onWater: () -> Unit,
    onSupplements: () -> Unit
) {
    val context = LocalContext.current
    val date = LocalDate.now()
    val waterMl = remember(revision, date) {
        MotusWaterStore.entries(context, date).sumOf { it.ml }
    }
    val goal = remember(revision) { MotusWaterStore.goalMl(context) }
    val plans = remember(revision) { MotusSupplementStore.schedules(context) }
    val takenIds = remember(revision, date) {
        MotusSupplementStore.intakes(context, date)
            .map { it.scheduleId }.toSet()
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Tu actividad de hoy", color = HomeInk,
                fontSize = 18.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f))
            TextButton(onClick = onHistory) { Text("Ver más") }
        }
        Surface(
            onClick = onGym,
            shape = RoundedCornerShape(24.dp),
            color = Color.White.copy(alpha = .68f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = .96f))
        ) {
            Row(Modifier.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(17.dp),
                    color = HomeBlue.copy(alpha = .15f)
                ) {
                    Box(Modifier.size(53.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.FitnessCenter, contentDescription = null,
                            tint = HomeBlue, modifier = Modifier.size(26.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Tu próximo entrenamiento", color = HomeInk,
                        fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Elige tu actividad y comienza",
                        color = HomeInk.copy(alpha = .60f), fontSize = 12.sp)
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Entrenar",
                    tint = HomeInk.copy(alpha = .70f))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Surface(
                onClick = onWater, modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = .73f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = .94f))
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WaterDrop,
                        contentDescription = null, tint = HomeBlue,
                        modifier = Modifier.size(23.dp))
                    Spacer(Modifier.width(7.dp))
                    Column {
                        Text("Agua bebida", color = HomeInk, fontSize = 11.sp,
                            maxLines = 1)
                        Text(waterMl.toString() + " / " + goal.toString() + " ml",
                            color = HomeInk, fontSize = 12.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
            Surface(
                onClick = onSupplements, modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = .73f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = .94f))
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Medication,
                        contentDescription = null, tint = HomeOrange,
                        modifier = Modifier.size(23.dp))
                    Spacer(Modifier.width(7.dp))
                    Column {
                        Text("Suplementos", color = HomeInk, fontSize = 11.sp,
                            maxLines = 1)
                        Text(
                            plans.count { it.id in takenIds }.toString() + " / " +
                                plans.size.toString() + " tomados",
                            color = HomeInk, fontSize = 12.sp,
                            fontWeight = FontWeight.Bold, maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

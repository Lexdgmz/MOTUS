package com.alexchavarin.motus

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.*
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.reflect.KClass

internal data class MotusHealthMetric(
    val group: String, val label: String, val value: String,
    val detail: String, val granted: Boolean
)

internal object MotusHealthCenterStore {
    private val tracked = listOf(
        StepsRecord::class, DistanceRecord::class,
        HeartRateRecord::class, RestingHeartRateRecord::class,
        BloodPressureRecord::class, OxygenSaturationRecord::class,
        RespiratoryRateRecord::class, BodyTemperatureRecord::class,
        WeightRecord::class, HeightRecord::class, BodyFatRecord::class,
        SleepSessionRecord::class, ExerciseSessionRecord::class,
        ActiveCaloriesBurnedRecord::class, TotalCaloriesBurnedRecord::class,
        HydrationRecord::class, FloorsClimbedRecord::class,
        ElevationGainedRecord::class
    )
    val permissions: Set<String> = tracked.map {
        HealthPermission.getReadPermission(it)
    }.toSet()

    private suspend fun <T : Record> recent(
        client: HealthConnectClient, record: KClass<T>,
        granted: Set<String>, from: Instant, until: Instant
    ): List<T> {
        if (HealthPermission.getReadPermission(record) !in granted) return emptyList()
        return runCatching {
            client.readRecords(ReadRecordsRequest(
                recordType = record,
                timeRangeFilter = TimeRangeFilter.between(from, until),
                pageSize = 100
            )).records
        }.getOrDefault(emptyList())
    }

    suspend fun read(context: android.content.Context, heightCm: Int):
        Pair<Set<String>, List<MotusHealthMetric>> = withContext(Dispatchers.IO) {
        val client = HealthConnectClient.getOrCreate(context)
        val allowed = client.permissionController.getGrantedPermissions()
        val now = Instant.now()
        val from = now.minus(30, ChronoUnit.DAYS)
        val fromDay = java.time.LocalDate.now().atStartOfDay(
            java.time.ZoneId.systemDefault()).toInstant()
        val entries = mutableListOf<MotusHealthMetric>()
        fun add(group: String, label: String, value: String?, cls: KClass<out Record>,
            detail: String = "Último registro disponible en 30 días") {
            val consent = HealthPermission.getReadPermission(cls) in allowed
            entries.add(MotusHealthMetric(group, label,
                if (!consent) "Sin permiso" else value ?: "Sin datos",
                if (!consent) "Activa la lectura en Health Connect" else detail, consent))
        }
        val stepsAllowed = HealthPermission.getReadPermission(StepsRecord::class) in allowed
        val distanceAllowed = HealthPermission.getReadPermission(DistanceRecord::class) in allowed
        val activity = if (stepsAllowed && distanceAllowed)
            MotusHealth.today(context, heightCm) else null
        add("Movimiento", "Pasos de hoy",
            activity?.steps?.let { "%,d".format(Locale.getDefault(), it) },
            StepsRecord::class, "Pasos agregados de hoy · Health Connect")
        add("Movimiento", "Distancia de hoy",
            activity?.km?.let { "%.2f km".format(Locale.getDefault(), it) },
            DistanceRecord::class,
            if (activity?.estimatedDistance == true) "Estimación por pasos"
            else "Distancia agregada de hoy")
        val floors = recent(client, FloorsClimbedRecord::class, allowed, fromDay, now)
        add("Movimiento", "Pisos subidos", floors.takeIf { it.isNotEmpty() }
            ?.sumOf { it.floors }?.let { "%.1f".format(Locale.getDefault(), it) },
            FloorsClimbedRecord::class, "Registros disponibles de hoy")
        val climbing = recent(client, ElevationGainedRecord::class, allowed, fromDay, now)
        add("Movimiento", "Desnivel positivo", climbing.takeIf { it.isNotEmpty() }
            ?.sumOf { it.elevation.inMeters }?.let { "%.0f m".format(Locale.getDefault(), it) },
            ElevationGainedRecord::class, "Registros disponibles de hoy")

        val hearts = recent(client, HeartRateRecord::class, allowed, from, now)
        val heart = hearts.flatMap { it.samples }.maxByOrNull { it.time }
        add("Corazón y signos vitales", "Frecuencia cardíaca",
            heart?.let { "${it.beatsPerMinute} lpm" },
            HeartRateRecord::class)
        val resting = recent(client, RestingHeartRateRecord::class, allowed, from, now)
        add("Corazón y signos vitales", "Pulso en reposo",
            resting.lastOrNull()?.let { "${it.beatsPerMinute} lpm" },
            RestingHeartRateRecord::class)
        val pressure = recent(client, BloodPressureRecord::class, allowed, from, now)
        add("Corazón y signos vitales", "Presión arterial",
            pressure.lastOrNull()?.let {
                "%.0f/%.0f mmHg".format(Locale.getDefault(),
                    it.systolic.inMillimetersOfMercury, it.diastolic.inMillimetersOfMercury)
            }, BloodPressureRecord::class)
        val oxygen = recent(client, OxygenSaturationRecord::class, allowed, from, now)
        add("Corazón y signos vitales", "Oxígeno en sangre",
            oxygen.lastOrNull()?.let { "%.1f %%".format(Locale.getDefault(), it.percentage.value) },
            OxygenSaturationRecord::class)
        val breathing = recent(client, RespiratoryRateRecord::class, allowed, from, now)
        add("Corazón y signos vitales", "Frecuencia respiratoria",
            breathing.lastOrNull()?.let { "%.1f rpm".format(Locale.getDefault(), it.rate) },
            RespiratoryRateRecord::class)
        val temperature = recent(client, BodyTemperatureRecord::class, allowed, from, now)
        add("Corazón y signos vitales", "Temperatura corporal",
            temperature.lastOrNull()?.let { "%.1f °C".format(Locale.getDefault(), it.temperature.inCelsius) },
            BodyTemperatureRecord::class)

        val weights = recent(client, WeightRecord::class, allowed, from, now)
        add("Composición corporal", "Peso",
            weights.lastOrNull()?.let { "%.1f kg".format(Locale.getDefault(), it.weight.inKilograms) },
            WeightRecord::class)
        val heights = recent(client, HeightRecord::class, allowed, from, now)
        add("Composición corporal", "Estatura",
            heights.lastOrNull()?.let { "%.2f m".format(Locale.getDefault(), it.height.inMeters) },
            HeightRecord::class)
        val bodyFat = recent(client, BodyFatRecord::class, allowed, from, now)
        add("Composición corporal", "Grasa corporal",
            bodyFat.lastOrNull()?.let { "%.1f %%".format(Locale.getDefault(), it.percentage.value) },
            BodyFatRecord::class)

        val sleep = recent(client, SleepSessionRecord::class, allowed, from, now)
        add("Recuperación", "Última sesión de sueño",
            sleep.lastOrNull()?.let {
                val minutes = ChronoUnit.MINUTES.between(it.startTime, it.endTime).coerceAtLeast(0)
                "${minutes / 60} h ${minutes % 60} min"
            }, SleepSessionRecord::class)
        val sessions = recent(client, ExerciseSessionRecord::class, allowed, from, now)
        add("Recuperación", "Sesiones de ejercicio",
            sessions.takeIf { it.isNotEmpty() }?.size?.toString(),
            ExerciseSessionRecord::class, "Sesiones encontradas en los últimos 30 días")

        val active = recent(client, ActiveCaloriesBurnedRecord::class, allowed, fromDay, now)
        add("Nutrición y energía", "Energía activa",
            active.takeIf { it.isNotEmpty() }?.sumOf { it.energy.inKilocalories }
                ?.let { "%.0f kcal".format(Locale.getDefault(), it) },
            ActiveCaloriesBurnedRecord::class, "Registros de hoy · pueden incluir varias fuentes")
        val total = recent(client, TotalCaloriesBurnedRecord::class, allowed, fromDay, now)
        add("Nutrición y energía", "Energía total",
            total.takeIf { it.isNotEmpty() }?.sumOf { it.energy.inKilocalories }
                ?.let { "%.0f kcal".format(Locale.getDefault(), it) },
            TotalCaloriesBurnedRecord::class, "Registros de hoy · pueden incluir varias fuentes")
        val drink = recent(client, HydrationRecord::class, allowed, fromDay, now)
        add("Nutrición y energía", "Hidratación",
            drink.takeIf { it.isNotEmpty() }?.sumOf { it.volume.inLiters }
                ?.let { "%.2f L".format(Locale.getDefault(), it) },
            HydrationRecord::class, "Registros disponibles de hoy")
        allowed to entries
    }
}

/** Records are never read before user authorization, uploaded, or diagnosed. */
@Composable
internal fun MotusHealthCenterScreen(onBack: () -> Unit, heightCm: Int) {
    val ctx = LocalContext.current
    val pal = MotusStyle.current
    var revision by remember { mutableIntStateOf(0) }
    var metrics by remember { mutableStateOf<List<MotusHealthMetric>>(emptyList()) }
    var access by remember { mutableStateOf<Set<String>>(emptySet()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val available = remember { MotusHealth.available(ctx) }
    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { revision++ }
    LaunchedEffect(revision, available) {
        if (!available) return@LaunchedEffect
        loading = true
        try {
            val read = MotusHealthCenterStore.read(ctx, heightCm)
            access = read.first
            metrics = read.second
            error = ""
        } catch (e: Exception) {
            error = "No fue posible consultar Health Connect. Revisa sus permisos."
        } finally { loading = false }
    }
    val surface = if (pal.lightStatusIcons) Color.White else pal.middle
    Column(Modifier.fillMaxSize().background(pal.top)
        .systemBarsPadding().verticalScroll(rememberScrollState())
        .padding(horizontal = 18.dp).padding(bottom = 132.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, "Volver", tint = pal.text)
            }
            Column(Modifier.weight(1f)) {
                Text("MOTUS · BIENESTAR", fontSize = 11.sp,
                    color = MotusVisual.Route, letterSpacing = 2.sp)
                Text("Mi salud", fontSize = 35.sp,
                    fontWeight = FontWeight.Bold, color = pal.text)
            }
            Icon(Icons.Rounded.Favorite, null, tint = MotusVisual.Heart,
                modifier = Modifier.size(29.dp))
        }
        Surface(color = surface, shape = RoundedCornerShape(27.dp),
            border = BorderStroke(1.dp, pal.text.copy(alpha = .09f))) {
            Column(Modifier.fillMaxWidth().padding(19.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Text("Tu información, bajo tu control", fontSize = 19.sp,
                    fontWeight = FontWeight.Bold, color = pal.text)
                Text("MOTUS lee las mediciones que autorices en Health Connect. " +
                    "No crea valores faltantes ni comparte esta información con Gemini.",
                    color = pal.text.copy(alpha = .7f), fontSize = 13.sp)
                Text(if (!available) "Health Connect no está disponible en este dispositivo."
                    else "${access.size} de ${MotusHealthCenterStore.permissions.size} permisos concedidos",
                    fontSize = 12.sp, color = pal.text)
                Button(onClick = {
                    permissionLauncher.launch(MotusHealthCenterStore.permissions)
                }, enabled = available && !loading,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MotusVisual.Route)) {
                    Icon(Icons.Rounded.HealthAndSafety, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Gestionar permisos de salud")
                }
                TextButton(onClick = { revision++ }, enabled = available && !loading) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(17.dp))
                    Text("Actualizar mediciones")
                }
            }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (error.isNotBlank()) Text(error, color = MotusVisual.Destructive)
        if (access.isEmpty() && !loading) {
            Text("Autoriza las categorías que deseas consultar. Los campos sin datos " +
                "se mostrarán como «Sin datos».",
                color = pal.text.copy(alpha = .67f), fontSize = 13.sp)
        }
        metrics.groupBy { it.group }.forEach { (group, items) ->
            Text(group, color = pal.text, fontSize = 19.sp,
                fontWeight = FontWeight.Bold)
            items.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { metric ->
                        Surface(modifier = Modifier.weight(1f),
                            color = surface, shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, pal.text.copy(alpha = .1f))) {
                            Column(Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(metric.label, fontSize = 12.sp, color = pal.text.copy(alpha = .7f))
                                Text(metric.value, fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold, color = pal.text)
                                Text(metric.detail, fontSize = 10.sp, lineHeight = 14.sp,
                                    color = pal.text.copy(alpha = .57f))
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Text("Datos de Health Connect según fuentes conectadas, permisos y disponibilidad. " +
            "La información es orientativa, no sustituye una evaluación médica.",
            fontSize = 11.sp, color = pal.text.copy(alpha = .61f))
    }
}

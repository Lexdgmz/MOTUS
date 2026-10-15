package com.alexchavarin.motus

import android.graphics.BitmapFactory
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import android.content.Context
import android.view.View
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.PermissionController
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private val ORANGE get() = MotusStyle.current.action
private val CORAL get() = MotusStyle.current.danger
private val BLUE get() = MotusStyle.current.info
private val ROYAL get() = MotusStyle.current.secondary
private val GREEN get() = MotusStyle.current.success
private val YELLOW get() = MotusStyle.current.warning
private val WHITE get() = MotusStyle.current.text
private val INK get() = MotusStyle.current.onLight

class MainActivity : ComponentActivity() {
    private var overlayReopenNonce by mutableIntStateOf(0)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == MotusFloatingWorkoutService.OPEN ||
            intent.getBooleanExtra("motus_open_weather", false))
            overlayReopenNonce++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // One-time visual migration to the approved light MOTUS Health identity.
        // People may select any other palette after this initial upgrade.
        val visualMigration = getSharedPreferences("motus_visual_v445", MODE_PRIVATE)
        if (!visualMigration.getBoolean("applied", false)) {
            MotusStore.saveTheme(this, "pastel")
            MotusStore.saveOled(this, false)
            visualMigration.edit().putBoolean("applied", true).apply()
        }
        // One-time migration to the new theme on upgrades from 6.8.1/6.8.2.
        // This does not reset user data, workouts or the OLED preference,
        // and users may freely change their theme afterward.
        val smartglassDefault = getSharedPreferences(
            "motus_smartglass_classic_v683_default", MODE_PRIVATE)
        if (!smartglassDefault.getBoolean("applied", false)) {
            MotusStore.saveTheme(this, "smartglass")
            smartglassDefault.edit().putBoolean("applied", true).apply()
        }
        MotusStyle.select(MotusStore.themeId(this))
        MotusStyle.setOled(MotusStore.oledEnabled(this))
        setContent {
            val colors = MotusStyle.current
            SideEffect {
                window.statusBarColor = colors.top.toArgb()
                window.navigationBarColor = colors.bottom.toArgb()
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = if (colors.lightStatusIcons)
                    (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR) else 0
            }
            val scheme = if (colors.lightStatusIcons) lightColorScheme(
                primary = colors.action, secondary = colors.secondary,
                background = colors.middle, surface = colors.glass,
                onSurface = colors.text, onBackground = colors.text)
            else darkColorScheme(
                primary = colors.action, onPrimary = colors.onLight,
                secondary = colors.secondary, onSecondary = colors.onLight,
                background = colors.middle, onBackground = colors.text,
                surface = colors.middle, onSurface = colors.text
            )
            MaterialTheme(colorScheme = scheme) { MotusApp(overlayReopenNonce) }
        }
    }
}

@Composable
private fun MotusBackdrop(content: @Composable BoxScope.() -> Unit) {
    val pal = MotusStyle.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        val canvas = if (pal.lightStatusIcons) Brush.verticalGradient(
            listOf(Color(0xFFFFFFFF), Color(0xFFF7F8FA), Color(0xFFF5F6F9)))
            else Brush.verticalGradient(listOf(pal.top, pal.middle, pal.bottom))
        Box(Modifier.fillMaxSize().background(canvas))
        // Aurora is a barely-there ambient tint, not a large glowing panel.
        if (pal.lightStatusIcons) {
            Box(Modifier.fillMaxWidth().height(235.dp)
                .align(Alignment.TopCenter)
                .background(Brush.verticalGradient(
                    listOf(Color(0x40F8C6D8), Color(0x20CFE8FF), Color.Transparent))))
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Box(if (wide) Modifier.fillMaxSize()
                else Modifier.widthIn(max = 700.dp).fillMaxSize(), content = content)
        }
    }
}

@Composable
fun Glass(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val pal = MotusStyle.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = if (pal.lightStatusIcons) Color.White
            else pal.glass.copy(alpha = if (pal.oled) .09f else .13f),
        shadowElevation = if (pal.lightStatusIcons) 3.dp else 0.dp,
        border = BorderStroke(1.dp, if (pal.lightStatusIcons) Color(0xFFE9EDF2)
            else pal.glassEdge.copy(alpha = .29f))
    ) {
        Column(Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun MotusButton(title: String, modifier: Modifier = Modifier,
    color: Color = MotusStyle.current.action,
    foreground: Color = MotusStyle.current.onLight, enabled: Boolean = true, onClick: () -> Unit) {
    val haptic = rememberMotusHaptic()
    val press = remember { MutableInteractionSource() }
    val pushed by press.collectIsPressedAsState()
    val squish by animateFloatAsState(if (pushed) .935f else 1f,
        spring(dampingRatio = .47f, stiffness = 420f), label = "liquid button bounce")
    Button(onClick = {
        haptic(MotusHapticEvent.CONFIRM); onClick()
    }, enabled = enabled, interactionSource = press,
        modifier = modifier.heightIn(min = 54.dp).graphicsLayer {
            scaleX = squish; scaleY = 1f - (1f - squish) * .65f
        }, shape = RoundedCornerShape(100.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = foreground,
            disabledContainerColor = MotusStyle.current.glass.copy(alpha = .3f), disabledContentColor = WHITE)) {
        Text(title, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
            fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 19.sp)
    }
}

@Composable
private fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(100.dp),
        color = if (selected) MotusStyle.current.action.copy(alpha = .12f)
            else if (MotusStyle.current.lightStatusIcons) Color.White else WHITE.copy(alpha = .16f),
        border = BorderStroke(1.dp, WHITE.copy(alpha = .38f)),
        modifier = Modifier.liquidClickable(onClick)) {
        Text(text, Modifier.padding(horizontal = 15.dp, vertical = 11.dp),
            color = if (selected) MotusStyle.current.action else WHITE, fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

@Composable
private fun Header(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null) {
    val pal = MotusStyle.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)
                .background(if (pal.lightStatusIcons) Color.White
                    else pal.glass.copy(alpha = .12f), CircleShape)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = pal.text)
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = pal.text, fontSize = 30.sp, fontWeight = FontWeight.Bold,
                lineHeight = 35.sp)
            if (subtitle != null) Text(subtitle, color = pal.text.copy(alpha = .65f),
                fontSize = 13.sp)
        }
    }
}

@Composable
private fun BodyField(label: String, value: String, onChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text, modifier: Modifier = Modifier) {
    OutlinedTextField(value = value, onValueChange = onChange,
        label = { Text(label) }, singleLine = true, modifier = modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(20.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = WHITE, unfocusedTextColor = WHITE,
            focusedLabelColor = WHITE, unfocusedLabelColor = WHITE.copy(alpha = .78f),
            focusedBorderColor = WHITE, unfocusedBorderColor = WHITE.copy(alpha = .35f),
            cursorColor = WHITE
        ))
}

@Composable
private fun Avatar(size: Int = 62) {
    val ctx = LocalContext.current
    val photo = File(ctx.filesDir, "avatar.jpg")
    val bitmap = remember(photo.lastModified()) {
        runCatching { BitmapFactory.decodeFile(photo.path) }.getOrNull()
    }
    Box(Modifier.size(size.dp).clip(CircleShape).background(WHITE.copy(alpha = .28f)),
        contentAlignment = Alignment.Center) {
        if (bitmap != null) Image(bitmap.asImageBitmap(), "Avatar", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(Icons.Default.Person, "Avatar", tint = WHITE, modifier = Modifier.size((size / 2).dp))
    }
}

@Composable
private fun MotusApp(overlayReopenNonce: Int) {
    val ctx = LocalContext.current
    remember(ctx) { MotusUISounds.prepare(ctx); true }
    val scope = rememberCoroutineScope()
    val voiceCoach = remember(ctx) { MotusVoiceCoach(ctx.applicationContext) }
    var voiceEnabled by remember { mutableStateOf(MotusStore.voiceEnabled(ctx)) }
    DisposableEffect(voiceCoach) { onDispose { voiceCoach.close() } }
    fun announce(message: String) {
        if (voiceEnabled) voiceCoach.say(message)
    }
    val restoredSession = remember { MotusStore.getActiveSession(ctx) }
    var screen by rememberSaveable {
        mutableStateOf(
            if (restoredSession != null &&
                (ctx as? android.app.Activity)?.intent?.action ==
                    MotusFloatingWorkoutService.OPEN) "session"
            else if ((ctx as? android.app.Activity)?.intent?.getBooleanExtra(
                    "motus_open_weather", false) == true && MotusStore.hasProfile(ctx))
                "weather"
            else if (restoredSession != null) "home" else "welcome"
        )
    }
    var motusAiReturn by rememberSaveable { mutableStateOf("settings") }
    var v6Return by rememberSaveable { mutableStateOf("home") }
    var v6InitialPage by rememberSaveable { mutableStateOf("routines") }
    val permissionsPrefs = remember(ctx) { ctx.getSharedPreferences("motus_permissions_guide", Context.MODE_PRIVATE) }
    var permissionsReturn by rememberSaveable { mutableStateOf("") }
    // Existing beta testers get a one-time review of the expanded permission
    // guide. Never interrupt a restored active workout with onboarding.
    LaunchedEffect(Unit) {
        if (restoredSession == null && screen == "home" &&
            permissionsPrefs.getBoolean("completed", false) &&
            !permissionsPrefs.getBoolean("beta11_reviewed", false)) {
            permissionsReturn = "home"
            screen = "permissions"
        }
    }
    var weatherReturn by rememberSaveable { mutableStateOf("gym") }
    LaunchedEffect(overlayReopenNonce) {
        val activity = ctx as? android.app.Activity ?: return@LaunchedEffect
        if (activity.intent?.getBooleanExtra("motus_open_weather", false) == true &&
            MotusStore.hasProfile(ctx)) {
            weatherReturn = "home"
            screen = "weather"
            activity.intent?.removeExtra("motus_open_weather")
        }
    }
    // Back from routine review resumes the duration selector with the same values.
    var returnToDuration by rememberSaveable { mutableStateOf(false) }
    // Glass diagnostics are explicitly scoped to the laboratory screen.
    // All production destinations always use the default optical lens.
    var glassLabPattern by rememberSaveable { mutableStateOf("rayas") }
    var glassLabMode by rememberSaveable { mutableStateOf("lens") }
    var glassLabRefraction by rememberSaveable { mutableFloatStateOf(.67f) }
    var glassLabOpacity by rememberSaveable { mutableFloatStateOf(.40f) }
    var glassLabSamplingOffset by rememberSaveable { mutableFloatStateOf(0f) }
    // Keep the new welcome genuinely white, including Android system bars.
    // Other screens retain their selected theme without changing user preferences.
    SideEffect {
        (ctx as? android.app.Activity)?.window?.let { win ->
            val palette = MotusStyle.current
            // Match Android system bars to the atmospheric Block D backdrop.
            val activeRose = android.graphics.Color.rgb(24, 22, 28)
            win.statusBarColor = when (screen) {
                "welcome" -> android.graphics.Color.WHITE
                "session" -> activeRose
                else -> palette.top.toArgb()
            }
            win.navigationBarColor = when (screen) {
                "welcome" -> android.graphics.Color.WHITE
                "session" -> android.graphics.Color.TRANSPARENT
                else -> if (palette.lightStatusIcons) android.graphics.Color.rgb(248, 250, 253)
                    else palette.bottom.toArgb()
            }
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                win.isNavigationBarContrastEnforced = screen != "session"
            }
            @Suppress("DEPRECATION")
            win.decorView.systemUiVisibility = if (screen == "welcome" ||
                (screen != "session" && palette.lightStatusIcons))
                (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR)
                else 0
        }
    }
    var sessionActive by remember { mutableStateOf(restoredSession != null) }
    var overlayGranted by remember {
        mutableStateOf(MotusFloatingWorkoutService.allowed(ctx))
    }
    var overlayOfferDismissed by rememberSaveable { mutableStateOf(false) }
    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        overlayGranted = MotusFloatingWorkoutService.allowed(ctx)
        if (overlayGranted) overlayOfferDismissed = true
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var miniSessionTucked by rememberSaveable { mutableStateOf(false) }
    var confirmCancelSession by remember { mutableStateOf(false) }
    var capsuleDragPx by remember { mutableFloatStateOf(0f) }
    val cancelDragThreshold = with(LocalDensity.current) {
        LocalConfiguration.current.screenHeightDp.dp.toPx() * .48f
    }
    val glassCurtain = remember { Animatable(0f) }
    var profile by remember { mutableStateOf(MotusStore.getProfile(ctx)) }
    var profileEditReturn by rememberSaveable { mutableStateOf("home") }
    var minutes by remember { mutableIntStateOf(MotusStore.gymMinutes(ctx)) }
    var sport by remember { mutableStateOf(MotusSport.fromId(MotusStore.sportId(ctx))) }
    var rest by remember { mutableIntStateOf(MotusStore.restSeconds(ctx)) }
    var exerciseRest by remember { mutableIntStateOf(MotusStore.exerciseRestSeconds(ctx)) }
    var workout by remember { mutableStateOf(MotusStore.getWorkout(ctx)) }
    var generatedByAi by remember { mutableStateOf(false) }
    var generating by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var sessionIndex by rememberSaveable { mutableIntStateOf(restoredSession?.exerciseIndex ?: 0) }
    var currentSet by rememberSaveable { mutableIntStateOf(restoredSession?.setIndex ?: 1) }
    var segment by rememberSaveable { mutableStateOf(restoredSession?.segment ?: "work") }
    var seconds by rememberSaveable { mutableIntStateOf(restoredSession?.remainingSec ?: 45) }
    var segmentTotal by rememberSaveable { mutableIntStateOf(restoredSession?.totalSec ?: 45) }
    var deadline by rememberSaveable { mutableLongStateOf(restoredSession?.deadlineEpochMs ?: 0L) }
    var running by rememberSaveable { mutableStateOf(restoredSession?.running ?: false) }
    var startTime by rememberSaveable { mutableLongStateOf(restoredSession?.startedEpochMs ?: 0L) }
    var completedMinutes by remember { mutableIntStateOf(0) }
    // Foreground overlay starts only while MOTUS is visible, after opt-in.
    // Android draws the pill over other apps only when the OS permission is granted.
    LaunchedEffect(sessionActive, screen, overlayGranted) {
        if (!sessionActive) {
            MotusFloatingWorkoutService.stop(ctx)
        } else if (overlayGranted) {
            if (MotusFloatingWorkoutService.start(ctx)) {
                MotusFloatingWorkoutService.show(ctx, screen != "session")
            }
        }
    }
    LaunchedEffect(overlayReopenNonce) {
        if (overlayReopenNonce > 0 && sessionActive) {
            screen = "session"
            MotusFloatingWorkoutService.show(ctx, false)
        }
    }
    val latestSession by rememberUpdatedState(sessionActive)
    val latestScreen by rememberUpdatedState(screen)
    val latestPermission by rememberUpdatedState(overlayGranted)
    DisposableEffect(lifecycleOwner, ctx) {
        val listener = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP ->
                    if (latestSession && latestPermission)
                        MotusFloatingWorkoutService.show(ctx, true)
                Lifecycle.Event.ON_START ->
                    if (latestSession && latestPermission)
                        MotusFloatingWorkoutService.show(ctx, latestScreen != "session")
                Lifecycle.Event.ON_RESUME ->
                    overlayGranted = MotusFloatingWorkoutService.allowed(ctx)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(listener)
        onDispose { lifecycleOwner.lifecycle.removeObserver(listener) }
    }
    var version by remember { mutableIntStateOf(0) }
    var unlockedMedals by remember { mutableStateOf<List<MotusDisciplineMedal>>(emptyList()) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun requestNotificationAccess() {
        if (Build.VERSION.SDK_INT >= 33 && MotusStore.notificationsEnabled(ctx) &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    fun nextExerciseTitle(): String {
        val e = workout.getOrNull(sessionIndex) ?: return "tu siguiente serie"
        return if (currentSet < e.sets)
            "${e.titleForSet(currentSet)} · serie ${currentSet + 1}"
        else workout.getOrNull(sessionIndex + 1)?.titleForSet(0) ?: "tu siguiente ejercicio"
    }

    fun requestSelectedAiRoutine() {
        // Explicit action only. Entering a workout never invokes AI.
        if (generating) return
        if (!MotusAiPreferences.ready(ctx)) {
            error = MotusAiPreferences.setupHint(ctx)
            return
        }
        generating = true
        error = ""
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    MotusRoutineAi.generate(ctx, profile, minutes, rest)
                }
                workout = result
                generatedByAi = true
                MotusStore.saveWorkout(ctx, workout)
            } catch (e: Exception) {
                error = (e.message ?: "La IA no respondió.") +
                    " Conservamos tu rutina local."
            } finally {
                generating = false
            }
        }
    }
    fun startSession() {
        if (workout.isEmpty()) return
        if (sessionActive) { screen = "session"; return }
        sessionActive = true
        sessionIndex = 0; currentSet = 1; segment = "work"
        seconds = workout[0].workSec; segmentTotal = seconds
        running = true; startTime = System.currentTimeMillis()
        deadline = System.currentTimeMillis() + seconds * 1000L
        requestNotificationAccess()
        MotusStore.saveActiveSession(ctx, ActiveWorkoutState(0, 1, "work", seconds, segmentTotal, deadline, true, startTime))
        screen = "session"
        announce("¿Listo para iniciar? Comenzamos con " + workout[0].titleForSet(0) + ".")
    }
    fun finishSession() {
        val elapsed = ((System.currentTimeMillis() - startTime) / 60000).toInt().coerceAtLeast(1)
        completedMinutes = elapsed
        WorkoutRestService.cancel(ctx)
        MotusRestChime.stop()
        if (MotusGpsService.supported(sport)) {
            MotusGpsService.stop(ctx)
            GpsProgressStore.complete(ctx, startTime, sport.id, elapsed)
        }
        MotusStore.logSession(ctx, elapsed)
        val previousAwards = MotusDisciplineAwards.all(ctx)
            .filter { it.earned }.map { "${it.sport.id}|${it.title}|${it.requirement}" }
            .toSet()
        MotusProfileStats.recordSession(
            ctx, sport.id, elapsed, profile.weightKg,
            if (sport == MotusSport.GYM)
                workout.flatMap { e -> (0 until e.sets).map { e.exerciseIdForSet(it) } }
            else emptyList()
        )
        unlockedMedals = if (MotusStore.trophyPopupsEnabled(ctx))
            MotusDisciplineAwards.all(ctx).filter { medal ->
            medal.earned && ("${medal.sport.id}|${medal.title}|${medal.requirement}") !in previousAwards
        } else emptyList()
        // Keep the received heart-rate samples associated with this workout.
        MotusWearStore.markWorkoutFinished(ctx, startTime)
        version += 1; running = false; sessionActive = false
        MotusStore.clearActiveSession(ctx)
        screen = "done"
        announce("¡Entrenamiento completado! Excelente trabajo.")
    }
    fun cancelSession() {
        if (!sessionActive) return
        WorkoutRestService.cancel(ctx)
        MotusRestChime.stop()
        MotusGpsService.stop(ctx)
        GpsProgressStore.discard(ctx, startTime)
        MotusStore.clearActiveSession(ctx)
        voiceCoach.stop()
        running = false
        sessionActive = false
        startTime = 0L
        capsuleDragPx = 0f
        confirmCancelSession = false
        screen = "home"
    }
    fun skipCurrentExercise() {
        WorkoutRestService.cancel(ctx)
        if (sessionIndex >= workout.lastIndex) { finishSession(); return }
        sessionIndex += 1
        currentSet = 1
        segment = "work"
        seconds = workout[sessionIndex].workSec
        segmentTotal = seconds
        deadline = System.currentTimeMillis() + seconds * 1000L
        running = true
        announce("El siguiente ejercicio es " +
            workout[sessionIndex].titleForSet(0) + ".")
    }
    fun restCompleted() {
        if (!sessionActive || segment != "rest" || !running) return
        // A completed rest is explicitly waiting for a tap on Seguir.
        seconds = 0
        deadline = 0L
        running = false
        WorkoutRestService.finishInForeground(ctx, nextExerciseTitle())
        MotusRestChime.play(ctx)
        announce(MotusRestMotivation.onFinished(sessionIndex, currentSet))
    }
    fun nextSegment(skipped: Boolean = false) {
        val current = workout.getOrNull(sessionIndex) ?: return
        if (segment == "work") {
            if (currentSet >= current.sets && sessionIndex >= workout.lastIndex) {
                finishSession(); return
            }
            segment = "rest"
            seconds = if (currentSet < current.sets) rest else exerciseRest
            segmentTotal = seconds
            running = true
            deadline = System.currentTimeMillis() + seconds * 1000L
            WorkoutRestService.start(ctx, seconds, nextExerciseTitle())
            MotusRestChime.play(ctx)
            val completed = workout.take(sessionIndex).sumOf { it.sets } + currentSet
            val motivation = MotusRestMotivation.onStart(
                sessionIndex, currentSet, completed, workout.sumOf { it.sets })
            if (MotusStore.restMotivationEnabled(ctx)) {
                WorkoutRestService.showMotivation(ctx, motivation)
                announce(motivation)
            } else announce("Descanso iniciado.")
        } else {
            // Only a direct button press can advance beyond any rest.
            val skippedEarly = running && seconds > 0
            WorkoutRestService.cancel(ctx)
            if (skippedEarly) MotusRestChime.play(ctx)
            if (currentSet < current.sets) currentSet += 1
            else { sessionIndex += 1; currentSet = 1 }
            segment = "work"
            seconds = workout.getOrNull(sessionIndex)?.workSec ?: 45
            segmentTotal = seconds
            running = true
            deadline = System.currentTimeMillis() + seconds * 1000L
            val upcoming = workout.getOrNull(sessionIndex)
            if (upcoming != null) {
                when {
                    currentSet == 1 -> announce("El siguiente ejercicio es " +
                        upcoming.titleForSet(0) + ".")
                    currentSet == upcoming.sets -> announce("Es tu última serie de " +
                        upcoming.titleForSet(currentSet - 1) + ". ¡Vamos!")
                    else -> announce("Continuamos con la serie " + currentSet +
                        " de " + upcoming.titleForSet(currentSet - 1) + ".")
                }
            }
        }
    }
    // Workout owns its clock, not the screen. Navigation and theme changes never reset it.
    LaunchedEffect(sessionActive, running, segment, deadline) {
        while (sessionActive && running) {
            val remaining = ((deadline - System.currentTimeMillis() + 999L) / 1000L)
                .coerceAtLeast(0L).toInt()
            seconds = remaining
            if (remaining == 0) {
                if (segment == "rest") restCompleted() else nextSegment()
                break
            }
            delay(250L)
        }
    }
    LaunchedEffect(sessionActive, sessionIndex, currentSet, segment, seconds, segmentTotal,
        deadline, running, startTime) {
        if (sessionActive) MotusStore.saveActiveSession(ctx,
            ActiveWorkoutState(sessionIndex, currentSet, segment, seconds, segmentTotal,
                deadline, running, startTime))
    }
    // Android system Back and predictive Back use the same app navigation policy.
    // A workout remains running while moving to Resumen; Back never deletes it.
    BackHandler(enabled = screen != "home" && screen != "welcome") {
        screen = when (screen) {
            "weather" -> weatherReturn.takeIf { it == "home" || it == "gym" } ?: "home"
            "plan" -> { returnToDuration = true; "gym" }
            "ready" -> "plan"
            "motus_ai" -> motusAiReturn
            "glasslab" -> "settings"
            "gallery" -> "progress"
            "permissions" -> permissionsReturn.ifBlank {
                if (MotusStore.hasProfile(ctx)) "home" else "profile"
            }
            "profileOverview" -> "home"
            "profile" -> if (MotusStore.hasProfile(ctx))
                profileEditReturn else "profile"
            "session", "settings", "progress", "history", "gym", "done", "v6", "steps", "health", "achievements",
            "water", "supplements", "cycle" -> "home"
            else -> "home"
        }
    }
    // Use the actual compact window size, not a Motorola/model whitelist.
    // A Flip cover can be exposed by Android as a resized app window on any OEM.
    // Keeping this derived from LocalConfiguration makes fold/unfold transitions
    // immediately reselect the correct UI without touching workout state.
    val coverExternal = LocalConfiguration.current.let { configuration ->
        MotusCoverWindow.isCoverSized(
            configuration.screenWidthDp, configuration.screenHeightDp
        )
    }
    val phoneDock = !coverExternal &&
        LocalConfiguration.current.screenWidthDp < 840 &&
        screen != "session" &&
        screen != "welcome" && screen != "permissions" &&
        (screen != "profile" || MotusStore.hasProfile(ctx))

    // Capture ONLY the scene under the dock, not the dock itself.
    // The opaque foundation ensures text and unpainted regions also
    // blur correctly, rather than punching sharp holes in the material.
    val capturePalette = MotusStyle.current
    // Record the same ambient canvas that MOTUS actually displays. Filling
    // transparent portions with a single solid swatch made the old glass look
    // white and stationary whenever there was no card directly beneath it.
    val capturePaint: ContentDrawScope.() -> Unit = remember(
        capturePalette.top, capturePalette.middle, capturePalette.bottom,
        capturePalette.lightStatusIcons
    ) {
        {
            drawRect(
                if (capturePalette.lightStatusIcons) {
                    Brush.verticalGradient(listOf(
                        Color(0xFFFFFFFF), Color(0xFFF7F8FA), Color(0xFFF5F6F9)
                    ))
                } else {
                    Brush.verticalGradient(listOf(
                        capturePalette.top, capturePalette.middle, capturePalette.bottom
                    ))
                }
            )
            drawContent()
        }
    }
    val glassPageBackdrop = rememberLayerBackdrop(onDraw = capturePaint)
    val glassAvailable = phoneDock && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    MotusBackdrop {
        Box(Modifier.fillMaxSize().blur((glassCurtain.value * 28f).dp)) {
        val tabletShell = LocalConfiguration.current.screenWidthDp >= 840 &&
            screen !in listOf("welcome", "permissions", "profile")
        // Capture an entire root scene that includes the app page AND
        // diagnostic textures, while keeping the floating dock outside.
        // Root-level diagnostics now share the exact viewport with the dock.
        Box(Modifier.fillMaxSize()
            .then(if (glassAvailable) Modifier.layerBackdrop(glassPageBackdrop)
                else Modifier)) {
        Row(Modifier.fillMaxSize()) {
            if (tabletShell) {
                MotusTabletSidebar(
                    selected = when (screen) {
                        "session", "plan", "ready", "gym", "weather", "v6" -> "gym"
                        "gallery", "progress", "achievements" -> "progress"
                        "history" -> "history"
                        "settings", "motus_ai", "glasslab" -> "settings"
                        else -> "home"
                    },
                    onHome = { screen = "home" },
                    onGym = { screen = "gym" },
                    onProgress = { screen = "progress" },
                    onHistory = { screen = "history" },
                    onSettings = { screen = "settings" },
                    onProfile = { screen = "profileOverview" }
                )
            }
        AnimatedContent(
            // Render the whole scene behind the floating navigation lens.
            // The former 90dp reserved rectangle blocked optical interaction.
            modifier = Modifier.weight(1f).fillMaxHeight(),
            targetState = screen,
            transitionSpec = {
                (fadeIn(tween(300, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 12 })
                    .togetherWith(
                        fadeOut(tween(200)) +
                        slideOutVertically(tween(210)) { -it / 16 }
                    )
            },
            label = "Cambio suave de pantalla"
        ) { visibleScreen ->
        if (coverExternal && visibleScreen in setOf(
                "home", "gym", "session", "progress", "history", "settings", "weather", "plan", "ready", "done"
            )) {
            MotusFlipCoverScreen(
                destination = visibleScreen,
                selectedSport = sport,
                minutes = minutes,
                activeSession = sessionActive,
                running = running,
                remainingSeconds = seconds,
                durationSeconds = segmentTotal,
                isRest = segment == "rest",
                onSport = {
                    sport = it
                    MotusStore.saveSport(ctx, it.id)
                },
                onMinutes = {
                    minutes = it
                    MotusStore.saveGymMinutes(ctx, it)
                },
                onStart = {
                    if (sessionActive) {
                        screen = "session"
                    } else when (visibleScreen) {
                        "ready" -> startSession()
                        "plan" -> screen = "ready"
                        else -> {
                            workout = if (sport == MotusSport.GYM)
                                buildOfflineWorkout(profile, minutes, rest)
                            else SportRoutines.create(sport, minutes, rest)
                            MotusStore.saveWorkout(ctx, workout)
                            generatedByAi = false
                            screen = "plan"
                        }
                    }
                },
                onPause = {
                    if (segment == "rest" && !running && seconds == 0) {
                        nextSegment(skipped = true)
                    } else if (running) {
                        seconds = ((deadline - System.currentTimeMillis() + 999L) / 1000L)
                            .coerceAtLeast(1L).toInt()
                        running = false
                        if (MotusGpsService.supported(sport)) MotusGpsService.pause(ctx)
                        if (segment == "rest") WorkoutRestService.cancel(ctx)
                    } else {
                        running = true
                        deadline = System.currentTimeMillis() + seconds * 1000L
                        if (MotusGpsService.supported(sport)) MotusGpsService.resume(ctx)
                        if (segment == "rest")
                            WorkoutRestService.start(ctx, seconds, nextExerciseTitle())
                    }
                },
                onNext = { nextSegment(skipped = true) },
                onShowHome = { screen = "home" }
            )
        } else when (visibleScreen) {
            "welcome" -> LiquidEntranceScreen(name = profile.name) {
                // Sicily welcome runs five seconds before permission setup or Home.
                screen = if (!permissionsPrefs.getBoolean("completed", false) ||
                    !permissionsPrefs.getBoolean("beta11_reviewed", false)) "permissions"
                    else if (MotusStore.hasProfile(ctx)) "home" else "profile"
            }
            "permissions" -> MotusPermissionsScreen {
                permissionsPrefs.edit()
                    .putBoolean("completed", true)
                    .putBoolean("beta11_reviewed", true)
                    .apply()
                screen = permissionsReturn.ifBlank {
                    if (MotusStore.hasProfile(ctx)) "home" else "profile"
                }
                permissionsReturn = ""
            }
            "profile" -> ProfileScreen(profile, onSave = {
                profile = it
                MotusStore.saveProfile(ctx, it)
                version += 1
                screen = profileEditReturn
            }, onBack = {
                screen = if (MotusStore.hasProfile(ctx)) profileEditReturn else "welcome"
            })
            "profileOverview" -> MotusProfileOverview(
                profile = profile, refreshKey = version,
                onBack = { screen = "home" },
                onEdit = { profileEditReturn = "profileOverview"; screen = "profile" },
                onProgress = { screen = "progress" },
                onWorkout = { screen = "gym" },
                onHealth = { screen = "health" }, onSteps = { screen = "steps" }
            )
            "home" -> HomeScreen(profile, version,
                onSettings = { screen = "settings" },
                onRoutines = {
                    v6InitialPage = "routines"; v6Return = "home"; screen = "v6"
                },
                onNutrition = {
                    v6InitialPage = "meals"; v6Return = "home"; screen = "v6"
                },
                onProfile = { screen = "profileOverview" },
                onGym = { screen = "gym" },
                onWeather = { weatherReturn = "home"; screen = "weather" },
                onGallery = { screen = "gallery" },
                onProgress = { screen = "progress" }, onHistory = { screen = "history" },
                onHealth = { screen = "health" }, onSteps = { screen = "steps" },
                onWater = { screen = "water" }, onSupplements = { screen = "supplements" },
                onCycle = { if (profile.genderIdentity == "Mujer") screen = "cycle" },
                onAchievements = { screen = "achievements" })
            "health" -> MotusHealthCenterScreen(onBack = { screen = "home" }, heightCm = profile.heightCm)
            "steps" -> MotusStepsScreen(onBack = { screen = "home" },
                onHealth = { screen = "health" }, heightCm = profile.heightCm)
            "water" -> MotusWaterTrackerSheet(onDismiss = { screen = "home" })
            "supplements" -> MotusSupplementTrackerSheet(onDismiss = { screen = "home" })
            "cycle" -> if (profile.genderIdentity == "Mujer") {
                MotusCycleTrackerSheet(onDismiss = { screen = "home" })
            } else {
                LaunchedEffect(Unit) { screen = "home" }
            }
            "achievements" -> MotusEarnedAwardsGallery(onBack = { screen = "home" })
            "gym" -> GymScreen(minutes, sport, startAtDuration = returnToDuration,
                onWeather = {
                weatherReturn = "gym"; screen = "weather"
            }, onMyRoutine = {
                v6InitialPage = "routines"; v6Return = "gym"; screen = "v6"
            }, onSport = {
                sport = it; MotusStore.saveSport(ctx, it.id)
            }, onMinutes = {
                minutes = it; MotusStore.saveGymMinutes(ctx, it)
            }, error = error,
                onBack = {
                    returnToDuration = false
                    screen = "home"
                }, onNext = {
                    returnToDuration = false
                    if (sessionActive) {
                        screen = "session"
                    } else {
                    workout = if (sport == MotusSport.GYM) buildOfflineWorkout(profile, minutes, rest)
                              else SportRoutines.create(sport, minutes, rest)
                    MotusStore.saveWorkout(ctx, workout)
                    generatedByAi = false
                    error = ""; screen = "plan"
                    }
                })
            "weather" -> MotusClimaHoyScreen(onBack = { screen = weatherReturn })
            "plan" -> PlanScreen(workout, sport, minutes, generatedByAi, generating, error,
                onBack = {
                    returnToDuration = true
                    screen = "gym"
                }, onStart = { screen = "ready" },
                onOwnRoutine = {
                    v6InitialPage = "routines"; v6Return = "plan"; screen = "v6"
                },
                onRegenerate = { requestSelectedAiRoutine() }, onSettings = {
                    motusAiReturn = "plan"; screen = "motus_ai"
                },
                onReplace = { idx, setIndex, newId ->
                    if (sport == MotusSport.GYM && idx in workout.indices &&
                        newId in ExerciseCatalog.items &&
                        setIndex in 0 until workout[idx].sets) {
                        workout = workout.toMutableList().apply {
                            val original = this[idx]
                            val replacements = (0 until original.sets)
                                .map { original.exerciseIdForSet(it) }.toMutableList()
                            replacements[setIndex] = newId
                            this[idx] = original.copy(seriesIds = replacements)
                        }
                        MotusStore.saveWorkout(ctx, workout)
                    }
                })
            "ready" -> MotusReadyToTrainScreen(
                sport = sport, minutes = minutes,
                routine = workout,
                onBack = { screen = "plan" },
                onReady = { startSession() }
            )
            "session" -> SessionScreen(
                workout.getOrNull(sessionIndex)?.let {
                    it.copy(id = it.exerciseIdForSet(currentSet - 1))
                }, workout, sessionIndex,
                workout.size, currentSet, segment, seconds, segmentTotal, running,
                sport, startTime, profile,
                nextExercise = nextExerciseTitle(), onPause = {
                    if (segment == "rest" && !running && seconds == 0) {
                        nextSegment(skipped = true)
                    } else if (running) {
                        seconds = ((deadline - System.currentTimeMillis() + 999L) / 1000L)
                            .coerceAtLeast(1L).toInt()
                        running = false
                        if (MotusGpsService.supported(sport)) MotusGpsService.pause(ctx)
                        if (segment == "rest") WorkoutRestService.cancel(ctx)
                    } else {
                        running = true
                        deadline = System.currentTimeMillis() + seconds * 1000L
                        if (MotusGpsService.supported(sport)) MotusGpsService.resume(ctx)
                        if (segment == "rest") WorkoutRestService.start(ctx, seconds, nextExerciseTitle())
                    }
                }, onSkip = { nextSegment(skipped = true) },
                onSkipExercise = { skipCurrentExercise() },
                onCancel = { confirmCancelSession = true },
                onExit = { screen = "home" })
            "done" -> DoneScreen(completedMinutes, sport, profile,
                onHome = { screen = "home" }, onProgress = { screen = "progress" })
            "glasslab" -> MotusGlassLabScreen(
                onBack = { screen = "settings" },
                pattern = glassLabPattern,
                onPattern = { glassLabPattern = it },
                opticalMode = glassLabMode,
                onOpticalMode = { glassLabMode = it },
                refractionStrength = glassLabRefraction,
                onRefractionStrength = { glassLabRefraction = it.coerceIn(0f, 1f) },
                opacityStrength = glassLabOpacity,
                onOpacityStrength = { glassLabOpacity = it.coerceIn(0f, 1f) },
                samplingOffsetDp = glassLabSamplingOffset,
                onSamplingOffsetDp = { glassLabSamplingOffset = it.coerceIn(-360f, 360f) },
                backdrop = if (glassAvailable) glassPageBackdrop else null
            )
            "settings" -> SettingsScreen(rest, exerciseRest, onManagePermissions = {
                permissionsReturn = "settings"; screen = "permissions"
            }, onRest = {
                rest = it; MotusStore.saveRest(ctx, it)
            }, onExerciseRest = {
                exerciseRest = it; MotusStore.saveExerciseRest(ctx, it)
            }, voiceEnabled = voiceEnabled,
                onVoiceEnabled = {
                    voiceEnabled = it
                    MotusStore.saveVoiceEnabled(ctx, it)
                    if (it) voiceCoach.say("Entrenador por voz activado. ¡Vamos a entrenar!")
                    else voiceCoach.stop()
                }, onPreviewVoice = {
                    voiceCoach.say("¿Listo para iniciar? El siguiente ejercicio es sentadillas. ¡Vamos!")
                },
                onBack = { screen = "home" }, onGym = { screen = "gym" },
                onProgress = { screen = "progress" }, onHistory = { screen = "history" },
                onMotusAi = { motusAiReturn = "settings"; screen = "motus_ai" },
                onGlassLab = { screen = "glasslab" })
            "motus_ai" -> MotusAiHubScreen(onBack = {
                screen = motusAiReturn
            })
            "v6" -> MotusV6HubScreen(
                initialPage = v6InitialPage,
                onBack = { screen = v6Return },
                onOpenAi = { motusAiReturn = "v6"; screen = "motus_ai" },
                onUseRoutine = { chosen ->
                    if (sessionActive) {
                        android.widget.Toast.makeText(ctx,
                            "Termina o cancela tu entrenamiento antes de cargar otra rutina.",
                            android.widget.Toast.LENGTH_LONG).show()
                    } else {
                        sport = MotusSport.GYM
                        MotusStore.saveSport(ctx, sport.id)
                        workout = chosen.exercises
                        MotusStore.saveWorkout(ctx, workout)
                        generatedByAi = false
                        val estimated = workout.sumOf { it.sets * (it.workSec + it.restSec) }
                        minutes = (estimated / 60).coerceIn(30, 240)
                        MotusStore.saveGymMinutes(ctx, minutes)
                        error = ""
                        screen = "plan"
                    }
                }
            )
            "progress" -> ProgressScreen(profile, version, onBack = { screen = "home" },
                onGallery = { screen = "gallery" },
                onGym = { screen = "gym" }, onHistory = { screen = "history" },
                onAchievements = { screen = "achievements" },
                onSettings = { screen = "settings" })
            "gallery" -> Box(Modifier.fillMaxSize()
                .padding(bottom = if (phoneDock) 101.dp else 0.dp)) {
                ProgressGallery { screen = "progress" }
            }
            "history" -> HistoryScreen(onBack = { screen = "home" },
                onGym = { screen = "gym" }, onProgress = { screen = "progress" },
                onSettings = { screen = "settings" })
        }
        }
        } // Row: animated app screens
        if (screen == "glasslab") {
            // The test texture is part of the recorded ROOT scene, not a
            // potentially clipped child inside AnimatedContent. The fixed
            // geometry forces it behind the nav at all scroll positions.
            MotusGlassDiagnosticPattern(
                pattern = glassLabPattern,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth().height(430.dp)
            )
        }
        } // Root Box: sampled by LayerBackdrop
        } // Glass curtain Box
        if (phoneDock) {
            Box(Modifier.align(Alignment.BottomCenter)
                .widthIn(max = 1050.dp).fillMaxWidth()
                .navigationBarsPadding().padding(bottom = 8.dp)) {
                BottomNavigation(
                    selected = when (screen) {
                        "session", "plan", "ready", "gym", "weather", "v6" -> "gym"
                        "gallery", "progress", "achievements" -> "progress"
                        "history" -> "history"
                        "settings", "motus_ai", "glasslab" -> "settings"
                        else -> "home"
                    },
                    onHome = { screen = "home" },
                    onPlan = { screen = "gym" },
                    onProgress = { screen = "progress" },
                    onHistory = { screen = "history" },
                    onSettings = { screen = "settings" },
                    backdrop = if (glassAvailable) glassPageBackdrop else null,
                    glassLabMode = if (screen == "glasslab") glassLabMode else "lens",
                    labRefractionStrength = if (screen == "glasslab") glassLabRefraction else null,
                    labOpacityStrength = if (screen == "glasslab") glassLabOpacity else null,
                    labSampleYOffsetDp = if (screen == "glasslab") glassLabSamplingOffset else 0f
                )
            }
            // Tiny session indicator, always above the content and never over navigation.
            // Tuck it into a 40dp dot when even the small capsule feels intrusive.
            if (sessionActive && screen != "session" && !overlayGranted) {
                if (capsuleDragPx > 35f) {
                    Surface(modifier = Modifier.align(Alignment.BottomCenter)
                        .navigationBarsPadding().padding(bottom = 116.dp),
                        shape = RoundedCornerShape(44.dp),
                        color = MotusStyle.current.danger.copy(
                            alpha = if (capsuleDragPx >= cancelDragThreshold) .75f else .3f),
                        border = BorderStroke(1.dp, MotusStyle.current.danger)) {
                        Row(Modifier.padding(horizontal = 23.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DeleteForever, null, tint = WHITE)
                            Spacer(Modifier.width(8.dp))
                            Text(if (capsuleDragPx >= cancelDragThreshold) "Suelta para eliminar"
                                else "Arrastra aquí para eliminar",
                                color = WHITE, fontSize = 13.sp)
                        }
                    }
                }
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 86.dp, end = 14.dp)
                        .graphicsLayer { translationY = capsuleDragPx }
                        .pointerInput(sessionActive, cancelDragThreshold) {
                            detectDragGesturesAfterLongPress(
                                onDrag = { change, amount ->
                                    change.consume()
                                    capsuleDragPx = (capsuleDragPx + amount.y).coerceAtLeast(0f)
                                },
                                onDragEnd = {
                                    if (capsuleDragPx >= cancelDragThreshold)
                                        confirmCancelSession = true
                                    capsuleDragPx = 0f
                                },
                                onDragCancel = { capsuleDragPx = 0f }
                            )
                        }
                        .height(42.dp),
                    shape = RoundedCornerShape(50),
                    color = MotusStyle.current.glass.copy(alpha = .36f),
                    border = BorderStroke(1.dp, MotusStyle.current.glassEdge.copy(alpha = .72f)),
                    shadowElevation = 5.dp
                ) {
                    if (miniSessionTucked) {
                        Box(Modifier.size(42.dp).liquidClickable { screen = "session" },
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.PlayArrow, "Retomar entrenamiento",
                                tint = MotusStyle.current.action, modifier = Modifier.size(21.dp))
                        }
                    } else {
                        Row(Modifier.width(134.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.weight(1f).fillMaxHeight()
                                .liquidClickable { screen = "session" }
                                .padding(start = 11.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (segment == "rest") Icons.Default.HourglassBottom
                                     else Icons.Default.FitnessCenter,
                                    "Volver al entrenamiento", tint = MotusStyle.current.action,
                                    modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text((seconds / 60).toString() + ":" +
                                    (seconds % 60).toString().padStart(2, '0'),
                                    color = WHITE, fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium, maxLines = 1)
                            }
                            IconButton(onClick = { miniSessionTucked = true },
                                modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Default.ChevronRight, "Reducir a un círculo",
                                    tint = WHITE.copy(alpha = .77f), modifier = Modifier.size(17.dp))
                            }
                            Spacer(Modifier.width(2.dp))
                        }
                    }
                }
            }
        }
        if (sessionActive && !overlayGranted && !overlayOfferDismissed) {
            AlertDialog(
                onDismissRequest = { overlayOfferDismissed = true },
                title = { Text("Cápsula flotante de entrenamiento") },
                text = { Text("Para mantener el contador visible y moverlo sobre otras " +
                    "aplicaciones, Android necesita que autorices «Mostrar sobre otras apps». " +
                    "La cápsula solo aparecerá durante un entrenamiento activo.") },
                confirmButton = {
                    TextButton(onClick = {
                        overlayOfferDismissed = true
                        overlayPermissionLauncher.launch(
                            MotusFloatingWorkoutService.permissionIntent(ctx))
                    }) { Text("Autorizar cápsula") }
                },
                dismissButton = {
                    TextButton(onClick = { overlayOfferDismissed = true }) {
                        Text("Ahora no")
                    }
                }
            )
        }
        if (confirmCancelSession) {
            AlertDialog(
                onDismissRequest = { confirmCancelSession = false },
                title = { Text("¿Eliminar entrenamiento?") },
                text = { Text("Se cancelará la sesión actual sin contarla como completada. El progreso de esta rutina no se podrá recuperar.") },
                confirmButton = {
                    TextButton(onClick = { cancelSession() }) {
                        Text("Eliminar", color = MotusStyle.current.danger)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmCancelSession = false }) {
                        Text("Conservar entrenamiento")
                    }
                }
            )
        }
        unlockedMedals.firstOrNull()?.let { medal ->
            MotusAchievementCelebration(medal) {
                unlockedMedals = unlockedMedals.drop(1)
            }
        }
        if (glassCurtain.value > .01f) {
            Box(Modifier.fillMaxSize().background(
                Color.White.copy(alpha = .26f * glassCurtain.value)))
            // Multiple overlapping panes, like light passing through milky glass.
            Box(Modifier.fillMaxWidth().height(230.dp).align(Alignment.TopCenter)
                .blur(48.dp).background(MotusStyle.current.glow.copy(alpha = .33f * glassCurtain.value)))
        }
    }
}

@Composable
private fun WelcomeScreen(onStart: () -> Unit) {
    val ctx = LocalContext.current
    val avatarPhoto = remember {
        runCatching { BitmapFactory.decodeFile(File(ctx.filesDir, "avatar.jpg").path) }.getOrNull()
    }
    Box(Modifier.fillMaxSize()) {
        if (avatarPhoto != null) {
            Image(avatarPhoto.asImageBitmap(), "Tu fotografía de bienvenida",
                Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Image(painterResource(R.drawable.glass_treadmill), "Deportista en cristal",
                Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                colorFilter = if (MotusStyle.current.id == "sunset") null else
                    ColorFilter.tint(MotusStyle.current.glow, BlendMode.Modulate))
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
            MotusStyle.current.top.copy(alpha = .45f),
            MotusStyle.current.middle.copy(alpha = .15f),
            MotusStyle.current.bottom.copy(alpha = .94f)))))
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("MOTUS", color = WHITE, fontSize = 19.sp, letterSpacing = 7.sp,
                fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            Glass(Modifier.fillMaxWidth()) {
                Text("Bienvenido", color = WHITE, fontSize = 32.sp,
                    fontWeight = FontWeight.Light, modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center)
                Text("¿Estás listo?", color = WHITE, fontSize = 27.sp,
                    fontWeight = FontWeight.Light, modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center)
                Text("Hoy es un buen día para entrenar.", color = WHITE.copy(alpha = .85f),
                    fontSize = 16.sp, lineHeight = 23.sp,
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                MotusButton("Comenzar →", Modifier.fillMaxWidth(), color = ORANGE,
                    foreground = WHITE, onClick = onStart)
            }
            Spacer(Modifier.height(20.dp))
            Text("Creada por Alex Chavarin", Modifier.fillMaxWidth(), color = WHITE,
                fontSize = 11.sp, textAlign = TextAlign.Center)
            Text("Con asistencia de ChatGPT", Modifier.fillMaxWidth(),
                color = WHITE.copy(alpha = .75f), fontSize = 10.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ProfileScreen(initial: FitnessProfile, onSave: (FitnessProfile) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var name by remember(initial) { mutableStateOf(initial.name) }
    var age by remember(initial) { mutableStateOf(initial.age.toString()) }
    var height by remember(initial) { mutableStateOf(initial.heightCm.toString()) }
    var weight by remember(initial) { mutableStateOf(initial.weightKg.toString()) }
    var fat by remember(initial) { mutableStateOf(initial.bodyFat?.toString() ?: "") }
    var goal by remember(initial) { mutableStateOf(initial.goal) }
    var experience by remember(initial) { mutableStateOf(initial.experience) }
    var days by remember(initial) { mutableIntStateOf(initial.daysPerWeek) }
    var genderIdentity by remember(initial) { mutableStateOf(initial.genderIdentity) }
    var limitations by remember(initial) { mutableStateOf(initial.limitations) }
    var targetWeight by remember(initial) { mutableStateOf(initial.targetWeightKg?.toString() ?: "") }
    var targetFat by remember(initial) { mutableStateOf(initial.targetBodyFat?.toString() ?: "") }
    var validation by remember { mutableStateOf("") }
    var avatarVersion by remember { mutableIntStateOf(0) }
    var avatarCropSource by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    val avatar = remember(avatarVersion) {
        runCatching { BitmapFactory.decodeFile(File(ctx.filesDir, "avatar.jpg").path) }.getOrNull()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                val source = File(ctx.filesDir, "avatar_original.jpg")
                ctx.contentResolver.openInputStream(uri)?.use { input ->
                    source.outputStream().use { input.copyTo(it) }
                } ?: error("No se pudo abrir la imagen seleccionada.")
                MotusAvatarEditor.loadSource(source)
                    ?: error("El formato seleccionado no pudo abrirse.")
            }.onSuccess { avatarCropSource = it }
                .onFailure { validation = "No se pudo abrir la fotografía: " + (it.message ?: "") }
        }
    }
    avatarCropSource?.let { source ->
        MotusAvatarCropDialog(
            bitmap = source,
            onDismiss = { avatarCropSource = null },
            onSave = { cropped ->
                runCatching {
                    File(ctx.filesDir, "avatar.jpg").outputStream().use {
                        cropped.compress(android.graphics.Bitmap.CompressFormat.JPEG, 94, it)
                    }
                    avatarVersion += 1
                    avatarCropSource = null
                }.onFailure {
                    validation = "No se pudo guardar el encuadre de la foto."
                }
            }
        )
    }
    Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())
        .imePadding().padding(22.dp).padding(bottom=145.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Header("Tu perfil", "Vamos a conocerte", onBack)
        Glass(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.size(84.dp).clip(CircleShape).background(WHITE.copy(alpha = .25f))
                    .liquidClickable { picker.launch("image/*") }, contentAlignment = Alignment.Center) {
                    if (avatar == null) Icon(Icons.Default.AddAPhoto, "Añadir fotografía", tint = WHITE)
                    else Image(avatar.asImageBitmap(), "Fotografía", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    Text("Tu avatar", color = MotusStyle.current.text, fontSize = 17.sp)
                    Text("Selecciona una fotografía y ajusta su encuadre.",
                        color = MotusStyle.current.text.copy(alpha = .72f), fontSize = 12.sp)
                    if (avatar != null) TextButton(onClick = {
                        val source = File(ctx.filesDir, "avatar_original.jpg")
                        avatarCropSource = MotusAvatarEditor.loadSource(
                            if (source.exists()) source else File(ctx.filesDir, "avatar.jpg"))
                    }) {
                        Text("Ajustar rostro y zoom", color = MotusStyle.current.action)
                    }
                }
            }
            if (avatar != null) {
                // Full-width editorial hero portrait instead of only a circular avatar.
                Box(Modifier.fillMaxWidth().height(215.dp).clip(RoundedCornerShape(25.dp))) {
                    Image(avatar.asImageBitmap(), "Vista previa de tu retrato",
                        Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                        listOf(Color.Transparent, MotusStyle.current.bottom.copy(alpha=.7f)))))
                    Text("TU RETRATO", Modifier.align(Alignment.BottomStart).padding(15.dp),
                        color = Color.White, fontSize = 11.sp, letterSpacing = 2.sp)
                }
            }
            Text("ELIGE TU ESTILO", color = WHITE, fontSize = 12.sp, letterSpacing = 2.sp)
            Text("Tu selfie y tu tema definirán el aspecto de MOTUS desde hoy.",
                color = WHITE.copy(alpha=.76f), fontSize=12.sp)
            MotusStyle.themes.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    pair.forEach { theme ->
                        val active = MotusStyle.current.id == theme.id
                        Surface(modifier = Modifier.weight(1f).liquidClickable {
                            MotusStyle.select(theme.id); MotusStore.saveTheme(ctx, theme.id)
                        }, color = theme.middle, shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(if(active) 2.dp else 1.dp,
                                theme.text.copy(alpha=if(active) 1f else .35f))) {
                            Column(Modifier.padding(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(theme.top,theme.action,theme.secondary).forEach {
                                        Box(Modifier.size(17.dp).background(it,CircleShape))
                                    }
                                }
                                Text(theme.title + if(active) " ✓" else "", color=theme.text,
                                    fontSize=13.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            BodyField("Nombre", name, { name = it })
            Text("¿Cómo te identificas? (opcional)",
                color = MotusStyle.current.text, fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold)
            Text("Personaliza los módulos visibles en Inicio. Puedes cambiarlo cuando quieras.",
                color = MotusStyle.current.text.copy(alpha = .7f), fontSize = 12.sp)
            listOf("Mujer", "Hombre", "No binario", "Prefiero no decirlo")
                .chunked(2).forEach { choices ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        choices.forEach { identity ->
                            Surface(onClick = { genderIdentity = identity },
                                modifier = Modifier.weight(1f),
                                color = if (genderIdentity == identity)
                                    MotusSicily.Deep.copy(alpha = .17f)
                                else MotusStyle.current.glass,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    if (genderIdentity == identity) 2.dp else 1.dp,
                                    if (genderIdentity == identity) MotusSicily.Deep
                                    else MotusStyle.current.glassEdge
                                )) {
                                Text(identity, Modifier.padding(11.dp),
                                    fontSize = 12.sp, color = MotusStyle.current.text)
                            }
                        }
                    }
                }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BodyField("Edad (años)", age, { age = it }, KeyboardType.Number, Modifier.weight(1f))
                BodyField("Altura (cm)", height, { height = it }, KeyboardType.Number, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BodyField("Peso (kg)", weight, { weight = it }, KeyboardType.Decimal, Modifier.weight(1f))
                BodyField("Grasa (%) opcional", fat, { fat = it }, KeyboardType.Decimal, Modifier.weight(1f))
            }
        }
        Text("¿Cuál es tu meta?", color = WHITE, fontSize = 20.sp, fontWeight = FontWeight.Light)
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            listOf("Bajar de peso", "Tonificar", "Mejorar resistencia", "Aumentar músculo").forEach { item ->
                Glass(Modifier.fillMaxWidth().liquidClickable { goal = item }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (goal == item) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                            null, tint = if (goal == item) YELLOW else WHITE)
                        Spacer(Modifier.width(12.dp))
                        Text(item, color = WHITE, fontWeight = if (goal == item) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }
        }
        if (goal == "Bajar de peso" || goal == "Aumentar músculo") {
            BodyField("Peso objetivo (kg)", targetWeight, { targetWeight = it }, KeyboardType.Decimal)
            Text("La gráfica comenzará en tu peso registrado al crear el perfil.",
                color = WHITE.copy(alpha = .7f), fontSize = 12.sp)
        } else if (goal == "Tonificar") {
            BodyField("Grasa corporal objetivo (%)", targetFat, { targetFat = it }, KeyboardType.Decimal)
            Text("Si no conoces tu porcentaje, puedes añadirlo más adelante.",
                color = WHITE.copy(alpha = .7f), fontSize = 12.sp)
        } else {
            Text("Tu progreso se medirá por sesiones realizadas cada semana.",
                color = WHITE.copy(alpha = .78f), fontSize = 12.sp)
        }
        Text("Experiencia", color = WHITE, fontSize = 19.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Principiante", "Intermedio", "Avanzado").forEach { item ->
                ChoiceChip(item, experience == item) { experience = item }
            }
        }
        Text("Días de gimnasio por semana: $days", color = WHITE)
        Slider(value = days.toFloat(), onValueChange = { days = it.roundToInt() },
            valueRange = 1f..7f, steps = 5,
            colors = SliderDefaults.colors(thumbColor = WHITE, activeTrackColor = YELLOW))
        BodyField("Lesiones o limitaciones (si aplica)", limitations, { limitations = it })
        if (validation.isNotBlank()) Text(validation, color = YELLOW, fontSize = 13.sp)
        MotusButton("Guardar y continuar", Modifier.fillMaxWidth()) {
            val a = age.toIntOrNull()
            val h = height.toIntOrNull()
            val w = weight.replace(',', '.').toFloatOrNull()
            val bf = fat.replace(',', '.').toFloatOrNull()
            val tw = targetWeight.replace(',', '.').toFloatOrNull()
            val tf = targetFat.replace(',', '.').toFloatOrNull()
            if ((targetWeight.isNotBlank() && (tw == null || tw !in 30f..350f)) ||
                (targetFat.isNotBlank() && (tf == null || tf !in 2f..70f))) {
                validation = "Revisa los valores de tu meta." 
            } else if (name.isBlank() || a == null || a !in 16..100 || h == null || h !in 110..240 ||
                w == null || w !in 30f..350f || (fat.isNotBlank() && (bf == null || bf !in 2f..70f))) {
                validation = "Revisa nombre, edad (16–100), altura (110–240), peso (30–350) y grasa corporal."
            } else onSave(FitnessProfile(name.trim(), a, h, w, bf,
                goal, experience, days, limitations.trim(),
                if (goal in listOf("Bajar de peso", "Aumentar músculo")) tw else null,
                if (goal == "Tonificar") tf else null,
                if (MotusStore.hasProfile(ctx) && initial.goal == goal)
                    initial.initialWeightKg.takeIf { it > 0f } ?: initial.weightKg else w,
                if (MotusStore.hasProfile(ctx) && initial.goal == goal)
                    initial.initialBodyFat else bf,
                genderIdentity = genderIdentity))
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun HomeScreen(p: FitnessProfile, version: Int,
    onSettings: () -> Unit,
    onRoutines: () -> Unit, onNutrition: () -> Unit,
    onProfile: () -> Unit, onGym: () -> Unit, onWeather: () -> Unit,
    onGallery: () -> Unit, onProgress: () -> Unit, onHistory: () -> Unit,
    onHealth: () -> Unit, onSteps: () -> Unit,
    onWater: () -> Unit, onSupplements: () -> Unit, onCycle: () -> Unit,
    onAchievements: () -> Unit) {
    val ctx = LocalContext.current
    val sessions = remember(version) { MotusStore.sessions(ctx) }
    val photo = File(ctx.filesDir, "avatar.jpg")
    val bitmap = remember(photo.lastModified()) {
        runCatching { BitmapFactory.decodeFile(photo.path) }.getOrNull()
    }
    var healthDay by remember { mutableStateOf<DayActivity?>(null) }
    var sensorSteps by remember { mutableStateOf<Long?>(null) }
    var sensorEnabled by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var healthAuthorized by remember { mutableStateOf(false) }
    var sensorAllowed by remember { mutableStateOf(Build.VERSION.SDK_INT < 29 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED) }
    val sensorLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        sensorAllowed = it
    }
    val healthLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()) { granted ->
        if (granted.containsAll(MotusHealth.permissions)) refresh++
    }
    LaunchedEffect(refresh, p.heightCm) {
        while (true) {
            healthAuthorized = MotusHealth.available(ctx) && MotusHealth.granted(ctx)
            healthDay = if (healthAuthorized) MotusHealth.today(ctx, p.heightCm) else null
            delay(45_000L)
        }
    }
    DisposableEffect(sensorAllowed) {
        val observer = MotusStepSensor(ctx) { sensorSteps = it }
        sensorEnabled = sensorAllowed && observer.available() && observer.start()
        onDispose { observer.stop() }
    }
    val sensorData = sensorSteps?.let {
        DayActivity(it, MotusHealth.estimatedKm(it, p.heightCm), "Sensor desde primera lectura", true)
    }
    val currentDay = if ((healthDay?.steps ?: 0L) > 0 || (healthDay?.km ?: 0.0) > 0.0)
        healthDay else sensorData

    val connectHealth = { healthLauncher.launch(MotusHealth.permissions) }
    val enableSteps = { sensorLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION) }
    if (LocalConfiguration.current.screenWidthDp >= 840) {
        HealthDashboardTablet(
            profile = p, sessions = sessions, activity = currentDay,
            healthAuthorized = healthAuthorized, healthAvailable = MotusHealth.available(ctx),
            sensorsGranted = sensorAllowed,
            onProfile = onProfile, onGym = onGym, onProgress = onProgress,
            onWeather = onWeather, onHistory = onHistory, onSettings = onSettings,
            onRoutines = onRoutines, onNutrition = onNutrition,
            onRefresh = { refresh++ }, onConnectHealth = connectHealth,
            onSensorPermission = enableSteps, onHealth = onHealth, onSteps = onSteps,
            onWater = onWater, onSupplements = onSupplements, onCycle = onCycle,
            onAchievements = onAchievements
        )
    } else {
        HealthDashboardPhone(
            profile = p, sessions = sessions, activity = currentDay,
            healthAuthorized = healthAuthorized, healthAvailable = MotusHealth.available(ctx),
            sensorsGranted = sensorAllowed,
            onProfile = onProfile, onGym = onGym, onProgress = onProgress,
            onWeather = onWeather, onGallery = onGallery,
            onHistory = onHistory, onSettings = onSettings,
            onRoutines = onRoutines, onNutrition = onNutrition,
            onRefresh = { refresh++ }, onConnectHealth = connectHealth,
            onSensorPermission = enableSteps, onHealth = onHealth, onSteps = onSteps,
            onWater = onWater, onSupplements = onSupplements, onCycle = onCycle,
            onAchievements = onAchievements
        )
    }
}

@Composable
private fun MovingPortraitSheen() {
    val palette = MotusStyle.current
    val animation = rememberInfiniteTransition(label="Luz sobre el retrato")
    val dx by animation.animateFloat(-.4f, .6f,
        infiniteRepeatable(tween(17000), RepeatMode.Reverse), label="Reflejo horizontal")
    val dy by animation.animateFloat(.4f, -.2f,
        infiniteRepeatable(tween(22000), RepeatMode.Reverse), label="Reflejo vertical")
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Box(Modifier.size(maxWidth.coerceAtMost(700.dp))
            .graphicsLayer { translationX = size.width * dx; translationY = size.height * dy }
            .background(Brush.radialGradient(listOf(palette.glow.copy(alpha=.24f),
                palette.action.copy(alpha=.08f), Color.Transparent))))
    }
}

@Composable
private fun BottomNavigation(selected: String, onHome: () -> Unit, onPlan: () -> Unit,
    onProgress: () -> Unit, onHistory: () -> Unit, onSettings: () -> Unit,
    backdrop: LayerBackdrop? = null,
    glassLabMode: String = "lens",
    labRefractionStrength: Float? = null,
    labOpacityStrength: Float? = null,
    labSampleYOffsetDp: Float = 0f
) {
    MotusLiquidNavigation(selected, onHome, onPlan, onProgress, onHistory,
        onSettings, backdrop = backdrop, glassLabMode = glassLabMode,
        labRefractionStrength = labRefractionStrength,
        labOpacityStrength = labOpacityStrength,
        labSampleYOffsetDp = labSampleYOffsetDp)
}

@Composable
private fun HistoryScreen(onBack: () -> Unit, onGym: () -> Unit,
    onProgress: () -> Unit, onSettings: () -> Unit) {
    MotusHistoryDashboard(onGym = onGym, onProgress = onProgress)
}

@Composable
private fun GymScreen(minutes: Int, sport: MotusSport,
    startAtDuration: Boolean, onWeather: () -> Unit,
    onMyRoutine: () -> Unit,
    onSport: (MotusSport) -> Unit, onMinutes: (Int) -> Unit, error: String,
    onBack: () -> Unit, onNext: () -> Unit) {
    MotusTrainingDashboard(
        minutes, sport, onSport, onMinutes, error,
        onBack, onNext, onWeather, onMyRoutine,
        tablet = LocalConfiguration.current.screenWidthDp >= 840,
        startAtDuration = startAtDuration
    )
}

@Composable
private fun MotusReadyButton(enabled: Boolean, onClick: () -> Unit) {
    val haptic = rememberMotusHaptic()
    Box(Modifier.fillMaxWidth().padding(vertical = 16.dp),
        contentAlignment = Alignment.Center) {
        Surface(onClick = { haptic(MotusHapticEvent.CONFIRM); onClick() },
            enabled = enabled, modifier = Modifier.size(132.dp),
            shape = CircleShape, color = MotusVisual.Ready, shadowElevation = 7.dp) {
            Column(verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null,
                    tint = Color.White, modifier = Modifier.size(32.dp))
                Spacer(Modifier.height(6.dp))
                Text("¡Listo!", color = Color.White,
                    fontWeight = FontWeight.Bold, fontSize = 24.sp)
            }
        }
    }
}

@Composable
private fun PlanScreen(
    list: List<WorkoutExercise>, sport: MotusSport, minutes: Int,
    ai: Boolean, generating: Boolean, error: String,
    onBack: () -> Unit, onStart: () -> Unit, onRegenerate: () -> Unit,
    onOwnRoutine: () -> Unit,
    onSettings: () -> Unit, onReplace: (Int, Int, String) -> Unit
) {
    MotusColorRoutinePresentation(
        list, sport, minutes, ai, generating, error,
        onBack, onStart, onRegenerate, onSettings, onOwnRoutine, onReplace
    )
}

@Composable
private fun CircularCountdown(seconds: Int, total: Int, isRest: Boolean) {
    val fraction = (seconds.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f)
    val c = MotusVisual.Time
    Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(WHITE.copy(alpha = .12f), style = Stroke(16.dp.toPx()))
            drawArc(c, startAngle = -90f, sweepAngle = 360 * fraction,
                useCenter = false, style = Stroke(16.dp.toPx(), cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (isRest) "DESCANSO" else "EN MOVIMIENTO", color = WHITE.copy(alpha = .8f),
                fontSize = 11.sp, letterSpacing = 2.sp)
            Text("%02d:%02d".format(seconds / 60, seconds % 60), color = WHITE,
                fontWeight = FontWeight.Light, fontSize = 58.sp)
        }
    }
}

@Composable
private fun SessionScreen(ex: WorkoutExercise?, workout: List<WorkoutExercise>,
    index: Int, total: Int, set: Int, segment: String,
    seconds: Int, segmentTotal: Int, running: Boolean,
    sport: MotusSport, started: Long, profile: FitnessProfile,
    nextExercise: String, onPause: () -> Unit, onSkip: () -> Unit,
    onSkipExercise: () -> Unit, onCancel: () -> Unit, onExit: () -> Unit) {
    MotusActiveWorkoutScreen(
        ex = ex, workout = workout, index = index, total = total, set = set,
        segment = segment, seconds = seconds, segmentTotal = segmentTotal,
        running = running, sport = sport, started = started,
        profile = profile, nextExercise = nextExercise,
        onPause = onPause, onSkip = onSkip,
        onSkipExercise = onSkipExercise, onCancel = onCancel, onExit = onExit
    )
}

@Composable
private fun MinimalTimeRuler(seconds: Int, total: Int) {
    val fraction = (1f - seconds.toFloat()/total.coerceAtLeast(1)).coerceIn(0f,1f)
    val movement by animateFloatAsState(fraction, tween(460), label="Indicador del tiempo")
    Canvas(Modifier.fillMaxWidth().height(48.dp)) {
        val marks = 18
        val step = size.width / (marks - 1).toFloat()
        for (i in 0 until marks) {
            val center = size.width * movement
            val x = i * step
            val active = kotlin.math.abs(x-center) < step * 1.2f
            drawLine(if(active) MotusVisual.Time else MotusStyle.current.text.copy(alpha=.30f),
                Offset(x, if(active) 5f else 15f), Offset(x, size.height-(if(active) 5f else 15f)),
                strokeWidth=if(active) 5.dp.toPx() else 2.dp.toPx(), cap=StrokeCap.Round)
        }
    }
}

@Composable
private fun DoneScreen(duration: Int, sport: MotusSport, profile: FitnessProfile,
    onHome: () -> Unit, onProgress: () -> Unit) {
    Column(Modifier.fillMaxSize().systemBarsPadding().padding(26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Icon(Icons.Default.CheckCircle, "Finalizado", tint = GREEN, modifier = Modifier.size(110.dp))
        Spacer(Modifier.height(26.dp))
        Text("¡Lo lograste!", fontSize = 38.sp, color = WHITE, fontWeight = FontWeight.Light)
        Text("Tu entrenamiento quedó registrado.", color = WHITE.copy(alpha = .82f))
        Spacer(Modifier.height(36.dp))
        Glass(Modifier.fillMaxWidth()) {
            Text("Tiempo entrenado", color = WHITE.copy(alpha = .8f))
            Text("$duration minutos", color = WHITE, fontSize = 35.sp)
            if (sport.trackingOnly) Text("≈ " +
                MotusCalories.estimate(sport, profile.weightKg, duration.toDouble()) +
                " kcal · cálculo aproximado (MET), no dato medido",
                color = WHITE.copy(alpha = .8f), fontSize = 12.sp)
        }
        Spacer(Modifier.height(30.dp))
        MotusButton("Volver a inicio", Modifier.fillMaxWidth(), onClick = onHome)
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onProgress) { Text("Ver progreso", color = WHITE) }
    }
}

@Composable
private fun ProgressScreen(profile: FitnessProfile, version: Int, onBack: () -> Unit,
    onGallery: () -> Unit, onGym: () -> Unit, onHistory: () -> Unit,
    onAchievements: () -> Unit, onSettings: () -> Unit) {
    MotusEvolutionV2(profile, onGallery = onGallery, onHistory = onHistory,
        onAchievements = onAchievements)
}

@Composable
private fun SettingsScreen(rest: Int, exerciseRest: Int, onManagePermissions: () -> Unit, onRest: (Int) -> Unit,
    onExerciseRest: (Int) -> Unit,
    voiceEnabled: Boolean, onVoiceEnabled: (Boolean) -> Unit, onPreviewVoice: () -> Unit,
    onBack: () -> Unit, onGym: () -> Unit,
    onProgress: () -> Unit, onHistory: () -> Unit,
    onMotusAi: () -> Unit, onGlassLab: () -> Unit) {
    val ctx = LocalContext.current
    var status by remember { mutableStateOf("") }
    var notifs by remember { mutableStateOf(MotusStore.notificationsEnabled(ctx)) }
    var uiSounds by remember { mutableStateOf(MotusStore.uiSoundsEnabled(ctx)) }
    var restSound by remember { mutableStateOf(MotusStore.restSoundEnabled(ctx)) }
    var restMotivation by remember { mutableStateOf(MotusStore.restMotivationEnabled(ctx)) }
    var trophyPopups by remember { mutableStateOf(MotusStore.trophyPopupsEnabled(ctx)) }
    var vibra by remember { mutableStateOf(MotusStore.vibrateEnabled(ctx)) }
    var uiHaptics by remember { mutableStateOf(MotusHaptics.enabled(ctx)) }
    var showWeather by remember { mutableStateOf(MotusWeatherCache.enabled(ctx)) }
    val settingsHaptic = rememberMotusHaptic()
    var advancedOpen by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = if (LocalConfiguration.current.screenWidthDp >= 840) 28.dp else 20.dp,
            vertical = 22.dp)
        .padding(bottom = if (LocalConfiguration.current.screenWidthDp >= 840) 50.dp else 154.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Header("Configuración", "Personaliza tu experiencia", onBack)
        TextButton(onClick = onManagePermissions) {
            Text("Revisar permisos de MOTUS →", color = MotusStyle.current.action,
                fontSize = 15.sp)
        }
        Glass(Modifier.fillMaxWidth()) {
            Text("Escoge tu estilo", color = WHITE, fontSize = 20.sp)
            Text("Seis paletas completas que cambian todos los colores. OLED funciona con todas.",
                color = WHITE.copy(alpha = .80f), fontSize = 12.sp)
            MotusStyle.themes.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { theme ->
                        val selected = MotusStyle.current.id == theme.id
                        Surface(modifier = Modifier.weight(1f).liquidClickable {
                            MotusStyle.select(theme.id); MotusStore.saveTheme(ctx, theme.id)
                        }, shape = RoundedCornerShape(21.dp),
                            color = theme.middle,
                            border = BorderStroke(if (selected) 2.dp else 1.dp,
                                if (selected) theme.text else theme.text.copy(alpha = .35f))) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(theme.top, theme.action, theme.secondary).forEach { swatch ->
                                        Box(Modifier.size(22.dp).background(swatch, CircleShape))
                                    }
                                }
                                Text(theme.title + if (selected) " ✓" else "", color = theme.text,
                                    fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                Text(theme.subtitle, color = theme.text.copy(alpha = .75f), fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
        Surface(
            onClick = onGlassLab,
            modifier = Modifier.fillMaxWidth(),
            color = if (MotusStyle.current.lightStatusIcons) Color.White
                else MotusStyle.current.middle,
            shape = RoundedCornerShape(23.dp),
            border = BorderStroke(1.dp, MotusStyle.current.action.copy(alpha = .32f))
        ) {
            Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Science, contentDescription = null,
                    tint = MotusStyle.current.action, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Laboratorio de vidrio", fontWeight = FontWeight.SemiBold,
                        color = MotusStyle.current.text, fontSize = 16.sp)
                    Text("Prueba el efecto óptico sobre líneas y colores en movimiento.",
                        color = MotusStyle.current.text.copy(alpha = .7f),
                        lineHeight = 16.sp, fontSize = 12.sp)
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Abrir prueba",
                    tint = MotusStyle.current.action, modifier = Modifier.size(22.dp))
            }
        }
        Glass(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.DarkMode, contentDescription = null,
                    tint = MotusStyle.current.action, modifier = Modifier.size(27.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Modo oscuro OLED", color = WHITE, fontSize = 17.sp)
                    Text("Negro profundo, letras marfil y acentos de tu tema. Se guarda automáticamente.",
                        color = WHITE.copy(alpha = .82f), fontSize = 12.sp)
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = MotusStyle.oledEnabled,
                    onCheckedChange = {
                        MotusStyle.setOled(it)
                        MotusStore.saveOled(ctx, it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MotusStyle.current.onLight,
                        checkedTrackColor = MotusStyle.current.action
                    )
                )
            }
        }
        Glass(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.TouchApp, contentDescription = null,
                    tint = MotusStyle.current.action, modifier = Modifier.size(27.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Respuesta háptica premium", color = WHITE,
                        fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text("Pulsos breves para navegación, selectores y acciones. " +
                        "Respeta los ajustes de vibración de Android.",
                        color = WHITE.copy(alpha = .70f), fontSize = 12.sp)
                }
                Switch(checked = uiHaptics, onCheckedChange = {
                    uiHaptics = it
                    MotusHaptics.setEnabled(ctx, it)
                    if (it) settingsHaptic(MotusHapticEvent.CONFIRM)
                })
            }
        }
        Glass(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CloudQueue, null,
                    tint = MotusVisual.Route, modifier = Modifier.size(27.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Clima automático en Inicio", color = WHITE,
                        fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text("Consulta Open-Meteo al abrir Resumen o Entrenar y mientras estén visibles. " +
                        "Envía ubicación aproximada, nunca tu trayecto GPS.",
                        color = WHITE.copy(alpha = .70f), fontSize = 12.sp)
                }
                Switch(checked = showWeather, onCheckedChange = {
                    showWeather = it
                    MotusWeatherCache.setEnabled(ctx, it)
                    settingsHaptic(MotusHapticEvent.SELECT)
                })
            }
        }
        // MOTUS 6: intelligence settings have their own destination.
        Surface(
            onClick = {
                settingsHaptic(MotusHapticEvent.NAVIGATE)
                onMotusAi()
            },
            modifier = Modifier.fillMaxWidth(),
            color = if (MotusStyle.current.lightStatusIcons) Color.White
                else MotusStyle.current.middle,
            shape = RoundedCornerShape(23.dp),
            border = BorderStroke(
                1.dp, MotusVisual.Exercise.copy(alpha = .27f)
            )
        ) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(47.dp)
                        .background(
                            MotusVisual.AuroraLilac,
                            RoundedCornerShape(15.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome, null,
                        tint = MotusVisual.Insight,
                        modifier = Modifier.size(27.dp)
                    )
                }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "MotusAI",
                        color = MotusStyle.current.text,
                        fontSize = 20.sp, fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Proveedores, modelos, conexiones y privacidad",
                        color = MotusStyle.current.text.copy(alpha = .72f),
                        fontSize = 12.sp
                    )
                }
                Icon(Icons.Rounded.ChevronRight, null,
                    tint = MotusStyle.current.action)
            }
        }
        // Secondary settings are available without dominating the main page.
        Glass(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Opciones avanzadas", color = WHITE, fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold)
                    Text("Sincronización experimental",
                        color = WHITE.copy(alpha = .65f), fontSize = 12.sp)
                }
                TextButton(onClick = { advancedOpen = !advancedOpen }) {
                    Text(if (advancedOpen) "Ocultar" else "Mostrar",
                        color = MotusStyle.current.action)
                }
            }
        }
        if (advancedOpen) {
        // Alpha 4.3: local-only sync scopes; no account or network access yet.
        MotusSyncPanel()
        }
        Glass(Modifier.fillMaxWidth()) {
            Text("Descansos personalizados", color = WHITE, fontSize = 20.sp)
            MotusTimePicker(
                minutes = rest / 60, onMinutesChange = { onRest(it * 60) },
                minMinutes = 1, maxMinutes = 5, stepMinutes = 1,
                title = "DESCANSO ENTRE SERIES"
            )
            HorizontalDivider(color = MotusStyle.current.text.copy(alpha = .1f))
            MotusTimePicker(
                minutes = exerciseRest / 60,
                onMinutesChange = { onExerciseRest(it * 60) },
                minMinutes = 1, maxMinutes = 5, stepMinutes = 1,
                title = "DESCANSO ENTRE EJERCICIOS"
            )
            Text("Selecciona de 1 a 5 minutos para cada tipo de pausa.",
                color = WHITE.copy(alpha = .74f), fontSize = 12.sp)
        }
        MotusWearPanel()
        MotusMusicPlayer()
        Glass(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.RecordVoiceOver, contentDescription = null,
                    tint = MotusStyle.current.action, modifier = Modifier.size(29.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Entrenador por voz", color = WHITE, fontSize = 20.sp)
                    Text("Avisos en español al comenzar, cambiar de ejercicio, llegar a la última serie y terminar.",
                        color = WHITE.copy(alpha = .82f), fontSize = 12.sp)
                }
                Switch(checked = voiceEnabled, onCheckedChange = onVoiceEnabled)
            }
            Text("Utiliza la voz del teléfono, sin micrófono ni clave API. También funciona con rutinas locales. Puedes desactivarlo cuando quieras.",
                color = WHITE.copy(alpha = .74f), fontSize = 11.sp)
            if (voiceEnabled) {
                TextButton(onClick = onPreviewVoice) {
                    Icon(Icons.Default.VolumeUp, null, tint = MotusStyle.current.action)
                    Spacer(Modifier.width(6.dp))
                    Text("Escuchar una demostración", color = MotusStyle.current.action)
                }
            }
        }
        Glass(Modifier.fillMaxWidth()) {
            Text("Sonidos y motivación", color = WHITE, fontSize = 20.sp)
            Text("Los sonidos respetan el volumen multimedia y el modo silencio.",
                color = WHITE.copy(alpha = .76f), fontSize = 12.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = uiSounds, onCheckedChange = {
                    uiSounds = it; MotusStore.setUiSoundsEnabled(ctx, it)
                })
                Spacer(Modifier.width(10.dp))
                Text("Ruedas mecánicas y botones de avance",
                    Modifier.weight(1f), color = WHITE, fontSize = 13.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = restSound, onCheckedChange = {
                    restSound = it; MotusStore.setRestSoundEnabled(ctx, it)
                })
                Spacer(Modifier.width(10.dp))
                Text("Alarma Flamengo en descansos",
                    Modifier.weight(1f), color = WHITE, fontSize = 13.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = restMotivation, onCheckedChange = {
                    restMotivation = it; MotusStore.setRestMotivationEnabled(ctx, it)
                })
                Spacer(Modifier.width(10.dp))
                Text("Mensajes motivacionales en descansos",
                    Modifier.weight(1f), color = WHITE, fontSize = 13.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = trophyPopups, onCheckedChange = {
                    trophyPopups = it; MotusStore.setTrophyPopupsEnabled(ctx, it)
                })
                Spacer(Modifier.width(10.dp))
                Text("Celebración al desbloquear un trofeo",
                    Modifier.weight(1f), color = WHITE, fontSize = 13.sp)
            }
        }
        Glass(Modifier.fillMaxWidth()) {
            Text("Avisos del gimnasio", color = WHITE, fontSize = 20.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = notifs, onCheckedChange = {
                    notifs = it; MotusStore.setNotificationsEnabled(ctx, it)
                })
                Spacer(Modifier.width(10.dp))
                Text("Notificar al terminar el descanso", Modifier.weight(1f),
                    color = WHITE, fontSize = 13.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = vibra, onCheckedChange = {
                    vibra = it; MotusStore.setVibrateEnabled(ctx, it)
                })
                Spacer(Modifier.width(10.dp))
                Text("Vibración de avisos", Modifier.weight(1f), color = WHITE, fontSize = 13.sp)
            }
            Text("Android solicitará permiso para avisos. Con la app en segundo plano, Android puede " +
                "retrasar ligeramente una alarma según el ahorro de batería.",
                color = WHITE.copy(alpha = .77f), fontSize = 12.sp)
        }
        Glass(Modifier.fillMaxWidth()) {
            Text("Actualizaciones de MOTUS", color = WHITE, fontSize = 20.sp)
            val installedVersion = remember {
                runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }
                    .getOrNull().orEmpty()
            }
            Text("Versión instalada: " + installedVersion.ifBlank { "desconocida" },
                color = WHITE.copy(alpha = .88f), fontSize = 13.sp)
            Text("La distribución todavía es privada. Por ahora GitHub Actions ofrece los APK de prueba; las actualizaciones asistidas llegarán mediante un canal seguro de distribución.",
                color = WHITE.copy(alpha = .78f), fontSize = 12.sp)
            MotusButton("Ver nuevas versiones en GitHub ↗", Modifier.fillMaxWidth(),
                color = MotusStyle.current.action, foreground = MotusStyle.current.onLight) {
                runCatching {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/Lexdgmz/MOTUS/actions/workflows/android.yml")))
                }.onFailure { status = "No fue posible abrir GitHub desde el teléfono." }
            }
        }
        Glass(Modifier.fillMaxWidth()) {
            Text("MOTUS", color = WHITE, fontSize = 18.sp)
            Text("Creada por Alex Chavarin · Con asistencia de ChatGPT",
                color = WHITE.copy(alpha = .8f), fontSize = 12.sp)
        }
    }
}

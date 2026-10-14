package com.alexchavarin.motus

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * MotusAI, the provider-independent intelligence settings destination.
 *
 * Centralized UX: overview, accounts/models/keys and per-provider privacy.
 * Never runs AI in a composable side effect; offline is the default.
 */
@Composable
internal fun MotusAiHubScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val palette = MotusStyle.current
    val haptic = rememberMotusHaptic()
    var page by rememberSaveable { mutableStateOf("overview") }
    var revision by remember { mutableIntStateOf(0) }
    fun closeOrBack() {
        if (page == "overview") onBack() else {
            page = "overview"
            revision++
        }
    }
    BackHandler { closeOrBack() }
    val selected = remember(page, revision) { MotusAiPreferences.choice(ctx) }
    val ready = remember(page, revision) { MotusAiPreferences.ready(ctx) }
    val title = if (selected == MotusAiChoice.LOCAL) "Modo local"
        else if (selected == MotusAiChoice.GROK) "Grok · xAI"
        else selected.title

    Column(
        Modifier.fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = if (LocalConfiguration.current.screenWidthDp >= 840)
                    32.dp else 19.dp,
                vertical = 16.dp
            )
            .padding(bottom = 135.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { haptic(MotusHapticEvent.NAVIGATE); closeOrBack() },
                modifier = Modifier.size(43.dp)
                    .background(
                        if (palette.lightStatusIcons) Color.White
                        else palette.middle,
                        CircleShape
                    )
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Volver",
                    tint = palette.text)
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "MotusAI", color = palette.text,
                    fontSize = 29.sp, fontWeight = FontWeight.Black,
                    letterSpacing = -.3.sp
                )
                Text(
                    when (page) {
                        "accounts" -> "Proveedores y modelos"
                        "privacy" -> "Permisos y privacidad"
                        else -> "Tu centro de inteligencia"
                    },
                    color = palette.text.copy(alpha = .65f),
                    fontSize = 13.sp
                )
            }
            Box(
                Modifier.size(42.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(MotusVisual.AuroraLilac),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.AutoAwesome, null,
                    tint = MotusVisual.Insight,
                    modifier = Modifier.size(24.dp))
            }
        }

        when (page) {
            "overview" -> {
                MotusAiHero(title, ready, selected == MotusAiChoice.LOCAL)
                Text(
                    "CENTRAL DE CONFIGURACIÓN",
                    color = palette.text.copy(alpha = .60f),
                    fontSize = 10.sp, letterSpacing = 1.5.sp,
                    fontWeight = FontWeight.Bold
                )
                MotusAiHubAction(
                    icon = Icons.Rounded.Hub,
                    title = "Elegir proveedor de IA",
                    subtitle = "ChatGPT, Gemini, DeepSeek, Grok, Groq y OpenRouter",
                    accent = MotusVisual.Exercise,
                    onClick = { page = "accounts" }
                )
                MotusAiHubAction(
                    icon = Icons.Rounded.Tune,
                    title = "Modelos y conexiones",
                    subtitle = "Claves protegidas, modelo y estado de tu cuenta",
                    accent = MotusVisual.Insight,
                    onClick = { page = "accounts" }
                )
                MotusAiHubAction(
                    icon = Icons.Rounded.Shield,
                    title = "Privacidad y autorizaciones",
                    subtitle = "Controla qué proveedor recibe datos de tu perfil",
                    accent = MotusVisual.Ready,
                    onClick = { page = "privacy" }
                )

                Text(
                    "FUNCIONES DE MOTUSAI",
                    color = palette.text.copy(alpha = .60f),
                    fontSize = 10.sp, letterSpacing = 1.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Glass(Modifier.fillMaxWidth()) {
                    MotusAiFeatureRow(
                        Icons.Rounded.FitnessCenter,
                        "Personalizar rutinas",
                        "Disponible: inicia la IA únicamente cuando tú lo solicitas.",
                        available = true
                    )
                    HorizontalDivider(color = palette.text.copy(alpha = .12f))
                    MotusAiFeatureRow(
                        Icons.Rounded.FileUpload,
                        "Importar rutina o dieta",
                        "Disponible: texto y documentos PDF o imagen mediante Gemini autorizado.",
                        available = true
                    )
                    HorizontalDivider(color = palette.text.copy(alpha = .12f))
                    MotusAiFeatureRow(
                        Icons.Rounded.CameraAlt,
                        "Escáner nutricional",
                        "Próxima fase: estimaciones revisables de alimentos.",
                        available = false
                    )
                    HorizontalDivider(color = palette.text.copy(alpha = .12f))
                    MotusAiFeatureRow(
                        Icons.Rounded.ShoppingBasket,
                        "Lista semanal de compras",
                        "Disponible: sumas de ingredientes y lista semanal editable.",
                        available = true
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, null,
                        tint = palette.text.copy(alpha = .65f),
                        modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        "Las rutinas y los registros funcionan sin IA ni internet. " +
                            "Nunca enviamos información al cambiar de proveedor.",
                        color = palette.text.copy(alpha = .70f),
                        fontSize = 12.sp
                    )
                }
            }
            "accounts" -> {
                Text(
                    "Selecciona tu inteligencia",
                    color = palette.text,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Una sola IA activa a la vez. Cada conexión tiene " +
                        "sus credenciales, límites y permisos independientes.",
                    color = palette.text.copy(alpha = .71f),
                    fontSize = 12.sp
                )
                MotusAiSettingsPanel()
            }
            "privacy" -> {
                MotusAiPrivacyCenter(
                    onManage = { page = "accounts" },
                    onUpdate = { revision++ }
                )
            }
        }
    }
}

@Composable
private fun MotusAiHero(provider: String, connected: Boolean, offline: Boolean) {
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(27.dp))
            .background(Brush.linearGradient(listOf(
                Color(0xFF101A38),
                Color(0xFF253A73),
                Color(0xFF27204E)
            )))
    ) {
        Canvas(Modifier.matchParentSize()) {
            val center = Offset(size.width * .89f, size.height * .25f)
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFB3DDFB).copy(alpha = .26f),
                        Color.Transparent),
                    center = center,
                    radius = size.width * .50f
                ),
                radius = size.width * .50f,
                center = center
            )
        }
        Column(
            Modifier.fillMaxWidth().padding(19.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null,
                    tint = Color(0xFFCFD5FF),
                    modifier = Modifier.size(27.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "MOTUS · INTELLIGENCE",
                    color = Color.White.copy(alpha = .79f),
                    fontSize = 10.sp,
                    letterSpacing = 1.3.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                if (offline) "La inteligencia la eliges tú."
                else "Tu IA, tus reglas.",
                color = Color.White, fontSize = 25.sp,
                lineHeight = 29.sp, fontWeight = FontWeight.Bold
            )
            Surface(
                color = Color.White.copy(alpha = .13f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = .29f))
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(8.dp).background(
                            if (connected) Color(0xFF84F0C2)
                            else Color(0xFFFFC968),
                            CircleShape
                        )
                    )
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(provider, color = Color.White,
                            fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            if (offline) "IA desactivada · sin envíos a la nube"
                            else if (connected) "Configuración lista"
                            else "Configuración pendiente",
                            color = Color.White.copy(alpha = .77f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MotusAiHubAction(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    val palette = MotusStyle.current
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = if (palette.lightStatusIcons) Color.White
            else palette.middle,
        border = BorderStroke(
            1.dp,
            palette.text.copy(alpha = .10f)
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(43.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = .14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent,
                    modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = palette.text,
                    fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(subtitle,
                    color = palette.text.copy(alpha = .68f),
                    fontSize = 11.sp, lineHeight = 15.sp)
            }
            Icon(Icons.Rounded.ChevronRight, null,
                tint = palette.text.copy(alpha = .58f))
        }
    }
}

@Composable
private fun MotusAiFeatureRow(
    icon: ImageVector, title: String, subtitle: String,
    available: Boolean
) {
    val palette = MotusStyle.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null,
            tint = if (available) MotusVisual.Ready
                else palette.text.copy(alpha = .45f),
            modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = palette.text,
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = palette.text.copy(alpha = .67f),
                fontSize = 11.sp)
        }
        if (!available) {
            Text("PRONTO", fontSize = 9.sp,
                color = palette.text.copy(alpha = .58f),
                fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MotusAiPrivacyCenter(
    onManage: () -> Unit,
    onUpdate: () -> Unit
) {
    val ctx = LocalContext.current
    val palette = MotusStyle.current
    var revision by remember { mutableIntStateOf(0) }
    Text(
        "Tú controlas los datos",
        color = palette.text, fontSize = 22.sp,
        fontWeight = FontWeight.Bold
    )
    Text(
        "No hay un permiso global oculto. Puedes autorizar o revocar " +
            "el envío de datos por separado para cada servicio.",
        color = palette.text.copy(alpha = .73f), fontSize = 12.sp
    )
    Glass(Modifier.fillMaxWidth()) {
        Text("Autorizaciones por proveedor",
            color = palette.text, fontSize = 17.sp,
            fontWeight = FontWeight.Bold)
        MotusAiChoice.values()
            .filter { it != MotusAiChoice.LOCAL }
            .forEach { provider ->
                val selectedConsent = when(provider) {
                    MotusAiChoice.GEMINI -> MotusStore.hasConsent(ctx)
                    MotusAiChoice.CHATGPT ->
                        MotusAiPreferences.hasChatGptDataConsent(ctx)
                    else -> MotusRemoteAiKeys.consent(ctx, provider)
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            provider.title, color = palette.text,
                            fontSize = 14.sp, fontWeight = FontWeight.Medium
                        )
                        Text(
                            if (selectedConsent) "Permiso concedido"
                            else "Sin autorización",
                            color = palette.text.copy(alpha = .67f),
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = selectedConsent,
                        onCheckedChange = { granted ->
                            when (provider) {
                                MotusAiChoice.GEMINI ->
                                    MotusStore.saveConsent(ctx, granted)
                                MotusAiChoice.CHATGPT ->
                                    MotusAiPreferences.setChatGptDataConsent(ctx, granted)
                                else ->
                                    MotusRemoteAiKeys.setConsent(ctx, provider, granted)
                            }
                            revision++
                            onUpdate()
                        }
                    )
                }
                if (provider != MotusAiChoice.OPENROUTER)
                    HorizontalDivider(
                        color = palette.text.copy(alpha = .10f)
                    )
            }
    }
    Glass(Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.Info, null,
            tint = MotusVisual.Exercise)
        Text(
            "Estos permisos se aplican solo cuando pulsas una " +
                "función de MotusAI. No conceden acceso continuo " +
                "a tus fotos, comidas ni rutinas.",
            color = palette.text,
            fontSize = 12.sp
        )
        Text(
            "Para borrar una clave o cerrar una cuenta, abre " +
                "Proveedores y modelos. La información local de " +
                "entrenamientos permanece en tu dispositivo.",
            color = palette.text.copy(alpha = .71f),
            fontSize = 12.sp
        )
        OutlinedButton(
            onClick = onManage,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Key, null)
            Spacer(Modifier.width(7.dp))
            Text("Administrar conexiones")
        }
    }
}

package com.alexchavarin.motus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

/**
 * Provider chooser for MOTUS 6.0.0, local-first and explicitly invoked.
 * No provider is selected automatically, no background AI generation.
 */
@Composable
internal fun MotusAiSettingsPanel() {
    val ctx = LocalContext.current
    val pal = MotusStyle.current
    val haptic = rememberMotusHaptic()
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(MotusAiPreferences.choice(ctx)) }
    var geminiKey by remember { mutableStateOf("") }
    var hasGeminiKey by remember { mutableStateOf(LocalKeyVault.read(ctx).isNotBlank()) }
    var geminiConsent by remember { mutableStateOf(MotusStore.hasConsent(ctx)) }
    var openAiConsent by remember {
        mutableStateOf(MotusAiPreferences.hasChatGptDataConsent(ctx))
    }
    var connected by remember { mutableStateOf(MotusChatGptAuth.isConnected(ctx)) }
    var chatGptAccount by remember { mutableStateOf(MotusChatGptAuth.accountLabel(ctx)) }
    var connecting by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }

    Glass(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.AutoAwesome, null,
                tint = MotusVisual.Exercise, modifier = Modifier.size(29.dp)
            )
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "MOTUS Intelligence", color = pal.text,
                    fontSize = 21.sp, fontWeight = FontWeight.Bold
                )
                Text("Tú eliges qué IA utilizar.",
                    color = pal.text.copy(alpha = .72f), fontSize = 12.sp)
            }
        }
        Text(
            "La IA funciona solo cuando pides una acción. Las rutinas, " +
                "temporizadores y registros siguen disponibles sin conexión.",
            color = pal.text.copy(alpha = .79f), fontSize = 12.sp
        )
        MotusAiChoice.values().forEach { provider ->
            val current = selected == provider
            val title = when (provider) {
                MotusAiChoice.LOCAL -> "Sin IA · modo local"
                MotusAiChoice.GEMINI -> "Google Gemini"
                MotusAiChoice.CHATGPT -> "ChatGPT"
            }
            val description = when (provider) {
                MotusAiChoice.LOCAL -> "Todo queda en tu teléfono."
                MotusAiChoice.GEMINI -> "Usa tu clave local de Google AI Studio."
                MotusAiChoice.CHATGPT -> "Conecta tu plan con autorización de OpenAI."
            }
            Surface(
                onClick = {
                    haptic(MotusHapticEvent.SELECT)
                    selected = provider
                    MotusAiPreferences.select(ctx, provider)
                    status = ""
                },
                shape = RoundedCornerShape(19.dp),
                color = if (current) MotusVisual.Exercise.copy(alpha = .11f)
                    else pal.middle.copy(alpha = .55f),
                border = BorderStroke(
                    if (current) 2.dp else 1.dp,
                    if (current) MotusVisual.Exercise.copy(alpha = .70f)
                    else pal.text.copy(alpha = .17f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        when (provider) {
                            MotusAiChoice.LOCAL -> Icons.Rounded.Smartphone
                            MotusAiChoice.GEMINI -> Icons.Rounded.AutoAwesome
                            MotusAiChoice.CHATGPT -> Icons.Rounded.Hub
                        },
                        null, tint = if (current) MotusVisual.Exercise else pal.text,
                        modifier = Modifier.size(25.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            color = pal.text)
                        Text(description, fontSize = 11.sp,
                            color = pal.text.copy(alpha = .70f))
                    }
                    RadioButton(
                        selected = current,
                        onClick = {
                            selected = provider
                            MotusAiPreferences.select(ctx, provider)
                            status = ""
                        }
                    )
                }
            }
        }
        when (selected) {
            MotusAiChoice.LOCAL -> {
                Text(
                    "Modo local activo. MOTUS no realizará solicitudes de IA.",
                    color = pal.text.copy(alpha = .77f), fontSize = 12.sp
                )
            }
            MotusAiChoice.GEMINI -> {
                Text(
                    if (hasGeminiKey) "Clave de Gemini guardada en este dispositivo"
                    else "Configura la API de Gemini",
                    color = pal.text, fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                OutlinedTextField(
                    value = geminiKey,
                    onValueChange = { geminiKey = it.trim() },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Clave de Google AI Studio") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            try {
                                LocalKeyVault.save(ctx, geminiKey)
                                geminiKey = ""
                                hasGeminiKey = true
                                status = "Clave almacenada en Android Keystore."
                            } catch (_: Exception) {
                                status = "No se pudo guardar la clave."
                            }
                        },
                        enabled = geminiKey.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Guardar clave", fontSize = 12.sp)
                    }
                    TextButton(onClick = {
                        LocalKeyVault.save(ctx, "")
                        hasGeminiKey = false
                        status = "Clave eliminada."
                    }) {
                        Text("Borrar")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = geminiConsent,
                        onCheckedChange = {
                            geminiConsent = it
                            MotusStore.saveConsent(ctx, it)
                        }
                    )
                    Text(
                        "Autorizo compartir mi perfil físico con Gemini " +
                            "cuando solicite generar una rutina.",
                        color = pal.text, fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    "El modo gratuito de Gemini depende de las cuotas y condiciones " +
                        "de Google. La integración de Firebase sin clave personal " +
                        "necesitará configuración adicional del proyecto.",
                    color = pal.text.copy(alpha = .72f),
                    fontSize = 11.sp
                )
            }
            MotusAiChoice.CHATGPT -> {
                Text(
                    "Sign in with ChatGPT", color = pal.text,
                    fontSize = 17.sp, fontWeight = FontWeight.Bold
                )
                Text(
                    if (connected)
                        "Conectado: " + chatGptAccount
                    else "Inicia sesión de forma segura en el navegador. " +
                        "No necesitas clave API de OpenAI.",
                    color = pal.text.copy(alpha = .82f), fontSize = 12.sp
                )
                if (!connected) {
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !connecting,
                        onClick = {
                            haptic(MotusHapticEvent.CONFIRM)
                            connecting = true
                            status = ""
                            scope.launch {
                                try {
                                    status = MotusChatGptAuth.connect(ctx)
                                } catch (e: Exception) {
                                    status = e.message?.take(180)
                                        ?: "No fue posible conectar con ChatGPT."
                                } finally {
                                    connected = MotusChatGptAuth.isConnected(ctx)
                                    chatGptAccount = MotusChatGptAuth.accountLabel(ctx)
                                    connecting = false
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Login, null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (connecting) "Conectando…" else "Continue with ChatGPT")
                    }
                } else {
                    TextButton(onClick = {
                        MotusChatGptAuth.disconnect(ctx)
                        connected = false
                        chatGptAccount = ""
                        status = "Sesión borrada del dispositivo. " +
                            "También puedes revocar MOTUS en Configuración de ChatGPT."
                    }) {
                        Text("Cerrar sesión de ChatGPT")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = openAiConsent,
                        onCheckedChange = {
                            openAiConsent = it
                            MotusAiPreferences.setChatGptDataConsent(ctx, it)
                        }
                    )
                    Text(
                        "Autorizo compartir edad, peso, altura, objetivos " +
                            "y limitaciones con OpenAI cuando yo solicite " +
                            "una rutina generada con IA.",
                        color = pal.text, fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    "El inicio de sesión y el permiso para utilizar " +
                        "tu plan son autorizaciones distintas. Los usos disponibles " +
                        "dependen de tu cuenta y sus límites. " +
                        "No se accede a tus conversaciones de ChatGPT.",
                    color = pal.text.copy(alpha = .70f), fontSize = 11.sp
                )
            }
        }
        val ready = MotusAiPreferences.ready(ctx)
        Text(
            if (selected == MotusAiChoice.LOCAL) "IA desactivada"
            else if (ready) selected.title + " · Lista para usarse"
            else "Pendiente: " + MotusAiPreferences.setupHint(ctx),
            color = if (ready) MotusVisual.Ready else pal.text.copy(alpha = .78f),
            fontSize = 12.sp, fontWeight = FontWeight.Medium
        )
        if (status.isNotBlank()) {
            Text(status, color = pal.text, fontSize = 12.sp)
        }
    }
}

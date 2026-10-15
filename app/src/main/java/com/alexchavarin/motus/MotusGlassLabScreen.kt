package com.alexchavarin.motus

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import com.kyant.backdrop.backdrops.LayerBackdrop
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Laboratory 5 compares all three high-contrast patterns at the SAME physical
 * position as production navigation, and exposes the capture pipeline stages.
 *
 * Backdrop is always the same page layer; the diagnostic controls only change
 * the drawBackdrop effects and never substitute a fabricated screenshot.
 */
@Composable
internal fun MotusGlassLabScreen(
    onBack: () -> Unit,
    pattern: String,
    onPattern: (String) -> Unit,
    opticalMode: String,
    onOpticalMode: (String) -> Unit,
    refractionStrength: Float,
    onRefractionStrength: (Float) -> Unit,
    opacityStrength: Float,
    onOpacityStrength: (Float) -> Unit,
    samplingOffsetDp: Float,
    onSamplingOffsetDp: (Float) -> Unit,
    backdrop: LayerBackdrop?
) {
    val pal = MotusStyle.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var sourcePreview by remember { mutableStateOf<ImageBitmap?>(null) }
    var snapshotStatus by remember {
        mutableStateOf("Sin capturar. Pulsa el botón mientras se mueven las franjas.")
    }
    // One-shot readback for diagnostics. Never stored, polled or uploaded.
    fun inspectSourceLayer() {
        val source = backdrop
        if (source == null) {
            snapshotStatus = "El motor de fondo no está disponible en esta pantalla."
            return
        }
        scope.launch {
            snapshotStatus = "Leyendo la capa gráfica…"
            try {
                val shot = source.graphicsLayer.toImageBitmap()
                if (shot.width <= 0 || shot.height <= 0) {
                    snapshotStatus = "La capa gráfica está vacía (0 píxeles)."
                    sourcePreview = null
                } else {
                    val bmp = shot.asAndroidBitmap()
                    val displayHeight = (290f * density.density).roundToInt()
                        .coerceAtMost(bmp.height)
                    val cropped = Bitmap.createBitmap(
                        bmp, 0, bmp.height - displayHeight, bmp.width, displayHeight
                    )
                    sourcePreview = cropped.asImageBitmap()
                    snapshotStatus = "Fuente ${bmp.width} × ${bmp.height} px " +
                        "· vista de los últimos ${displayHeight} px · sin filtro ni lente"
                }
            } catch (e: Exception) {
                sourcePreview = null
                snapshotStatus = "No se pudo leer la capa: " +
                    (e.localizedMessage ?: e.javaClass.simpleName)
            }
        }
    }
    Box(Modifier.fillMaxSize()
        .background(if (pal.lightStatusIcons) Color(0xFFF8F8FD) else pal.top)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 17.dp, vertical = 18.dp)
                .padding(bottom = 365.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, "Volver a Ajustes", tint = pal.text)
                }
                Icon(Icons.Rounded.Science, null, tint = pal.action,
                    modifier = Modifier.size(25.dp))
                Spacer(Modifier.width(7.dp))
                Text("Laboratorio de vidrio", fontSize = 21.sp,
                    color = pal.text, fontWeight = FontWeight.Bold)
            }
            Text("Las tres pruebas se dibujan exactamente detrás de la barra inferior. " +
                "Elige un patrón y deja que se mueva sin tocar el teléfono.",
                color = pal.text.copy(alpha = .83f), fontSize = 12.sp, lineHeight = 18.sp)

            Text("1. ¿Qué debe verse debajo del vidrio?",
                color = pal.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("rayas" to "Franjas", "cuadricula" to "Retícula",
                    "circulos" to "Círculos").forEach { (id, label) ->
                    LabChoice(label = label, selected = pattern == id,
                        modifier = Modifier.weight(1f), color = pal.action,
                        onClick = { onPattern(id) }, textColor = pal.text)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("2. Comprobar la fuente real de Backdrop",
                color = pal.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Button(
                onClick = { inspectSourceLayer() },
                enabled = backdrop != null,
                modifier = Modifier.fillMaxWidth().height(49.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(containerColor = pal.action)
            ) {
                Text("Inspeccionar imagen capturada", color = Color.White,
                    fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
            Text(snapshotStatus,
                color = pal.text.copy(alpha = .78f),
                fontSize = 11.sp, lineHeight = 16.sp)
            sourcePreview?.let { preview ->
                Image(
                    bitmap = preview,
                    contentDescription = "Vista de los píxeles reales capturados por Backdrop",
                    modifier = Modifier.fillMaxWidth().height(126.dp)
                        .clip(RoundedCornerShape(13.dp)),
                    contentScale = ContentScale.FillBounds
                )
                Text("Esta imagen viene directamente de la capa gráfica; " +
                    "no pasa por el vidrio. Si muestra las franjas y la barra no, " +
                    "debemos corregir el muestreo de la barra.",
                    color = pal.text.copy(alpha = .73f),
                    fontSize = 11.sp, lineHeight = 16.sp)
            }
            Spacer(Modifier.height(5.dp))
            Text("3. ¿Qué etapa del motor probar?",
                color = pal.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("clear" to "Aire", "raw" to "Captura",
                    "blur" to "Blur", "lens" to "Lente").forEach { (id, label) ->
                    LabChoice(label = label, selected = opticalMode == id,
                        modifier = Modifier.weight(1f), color = pal.action,
                        onClick = { onOpticalMode(id) }, textColor = pal.text)
                }
            }
            Surface(shape = RoundedCornerShape(18.dp),
                color = pal.action.copy(alpha = .13f)) {
                Text(
                    when (opticalMode) {
                        "clear" -> "AIRE: sin vidrio, sombra ni desenfoque. " +
                            "Si no se ven los patrones dentro de la barra, otra capa opaca está tapándolos."
                        "raw" -> "CAPTURA: la fuente de Backdrop se dibuja sin efectos. " +
                            "Si Aire muestra franjas y Captura no, hay un problema de muestreo o alineación."
                        "blur" -> "BLUR: los colores deben seguir cambiando, pero con " +
                            "los bordes difuminados. No se aplica refracción."
                        else -> "LENTE: además del desenfoque, los bordes deben curvarse " +
                            "o desplazarse. Esta es la configuración normal de MOTUS."
                    },
                    modifier = Modifier.padding(14.dp),
                    color = pal.text, fontSize = 12.sp, lineHeight = 18.sp
                )
            }
            Spacer(Modifier.height(3.dp))
            Text("4. Ajuste óptico en tiempo real",
                color = pal.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(
                "Refracción: ${(refractionStrength * 100f).roundToInt()}%",
                fontSize = 12.sp, color = pal.text
            )
            Slider(
                value = refractionStrength.coerceIn(0f, 1f),
                onValueChange = onRefractionStrength,
                valueRange = 0f..1f,
                enabled = opticalMode == "lens",
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "Cuerpo perlado: ${((.10f + opacityStrength * .6f) * 100f).roundToInt()}% de opacidad",
                fontSize = 12.sp, color = pal.text
            )
            Slider(
                value = opacityStrength.coerceIn(0f, 1f),
                onValueChange = onOpacityStrength,
                valueRange = 0f..1f,
                enabled = opticalMode == "lens",
                modifier = Modifier.fillMaxWidth()
            )
            Text("5. Alineación vertical de la captura",
                fontSize = 13.sp, fontWeight = FontWeight.Bold, color = pal.text)
            Text(
                "Muestreo vertical: ${samplingOffsetDp.roundToInt()} dp",
                fontSize = 12.sp, color = pal.text
            )
            Slider(
                value = samplingOffsetDp.coerceIn(-360f, 360f),
                onValueChange = onSamplingOffsetDp,
                valueRange = -360f..360f,
                enabled = opticalMode != "clear",
                modifier = Modifier.fillMaxWidth()
            )
            Text("Desplaza la captura hacia arriba o abajo sin mover las franjas reales. " +
                "Si aparecen dentro del vidrio en algún punto, habremos localizado " +
                "un error de coordenadas entre la capa y la barra.",
                color = pal.text.copy(alpha = .72f),
                fontSize = 11.sp, lineHeight = 16.sp)
            TextButton(
                onClick = {
                    onRefractionStrength(.67f)
                    onOpacityStrength(.40f)
                    onSamplingOffsetDp(0f)
                    onOpticalMode("lens")
                }
            ) {
                Text("Restablecer valores de prueba", color = pal.action)
            }
            Text(
                "Los deslizadores afectan solamente a este laboratorio. Al salir, " +
                    "MOTUS vuelve automáticamente al vidrio normal.",
                color = pal.text.copy(alpha = .72f),
                fontSize = 11.sp, lineHeight = 16.sp
            )
            Text("Puedes repetir las tres pruebas con Viola y con OLED. " +
                "Los patrones siempre permanecen físicamente bajo la cápsula.",
                color = pal.text.copy(alpha = .66f), fontSize = 11.sp,
                lineHeight = 16.sp)
        }


    }
}

/**
 * Drawn into MainActivity's *root* recorded scene, after AnimatedContent,
 * but before the floating dock. This placement guarantees that the test
 * texture occupies the same physical viewport as the navigation bar.
 * The Lab screen itself contains only controls and explanations.
 */
@Composable
internal fun MotusGlassDiagnosticPattern(
    pattern: String,
    modifier: Modifier = Modifier
) {
    val movement = rememberInfiniteTransition(label = "Patrón reactivo de referencia")
    val phase by movement.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ), label = "Movimiento óptico"
    )

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF603CCF), Color(0xFF117CB5), Color(0xFFEB86CC))
            )
        )
        when (pattern) {
            "cuadricula" -> {
                val cell = (w / 10f).coerceAtLeast(1f)
                val shifted = phase * cell * 2f
                val rows = (h / cell).toInt() + 4
                for (y in -2..rows) for (x in -2..12) {
                    val left = x * cell + shifted
                    val top = y * cell
                    drawRect(
                        if ((x + y + 1000) % 2 == 0) Color.White
                        else Color(0xFF20143D),
                        topLeft = Offset(left, top),
                        size = Size(cell * .98f, cell * .98f)
                    )
                }
            }
            "circulos" -> {
                val cell = w / 4.8f
                val radius = cell * .39f
                for (y in -1..7) for (x in -1..6) {
                    val cx = (x + .35f) * cell + phase * cell
                    val cy = (y + .2f) * cell
                    drawCircle(Color.White, radius, Offset(cx, cy))
                    drawCircle(Color(0xFF24133C), radius * .68f,
                        Offset(cx, cy))
                    drawCircle(Color(0xFF15E5D0), radius * .36f,
                        Offset(cx, cy))
                }
            }
            else -> {
                val unit = w / 13f
                val shift = phase * unit * 4f
                for (i in -5..18) {
                    val x = i * unit + shift
                    val col = when ((i + 1000) % 4) {
                        0 -> Color.White
                        1 -> Color(0xFF1F123F)
                        2 -> Color(0xFFFFAF2D)
                        else -> Color(0xFF37E4EB)
                    }
                    drawRect(col,
                        topLeft = Offset(x, 0f),
                        size = Size(unit * .94f, h))
                }
            }
        }
    }
}


@Composable
private fun LabChoice(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    color: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(44.dp),
        color = if (selected) color.copy(alpha = .22f)
            else textColor.copy(alpha = .055f),
        shape = RoundedCornerShape(13.dp),
        border = androidx.compose.foundation.BorderStroke(
            if (selected) 1.6.dp else .6.dp,
            if (selected) color else textColor.copy(alpha = .19f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = textColor, maxLines = 1)
        }
    }
}

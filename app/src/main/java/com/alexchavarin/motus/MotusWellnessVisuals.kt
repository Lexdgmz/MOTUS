package com.alexchavarin.motus

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF111A2C)
private val White = Color(0xFFFDFEFF)

/**
 * Shared MOTUS wellbeing visual language. On-screen light blooms are painted
 * using radial brushes, so they can never expose the squared bitmap artifact.
 * No health records are owned by this design layer.
 */
@Composable
private fun WellnessAmbient(accent: Color, secondary: Color) {
    val transition = rememberInfiniteTransition(label = "Auras del bienestar")
    val drift by transition.animateFloat(
        initialValue = -.13f, targetValue = .13f,
        animationSpec = infiniteRepeatable(tween(13000), RepeatMode.Reverse),
        label = "Deriva ambiental")
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Color(0xFFF7FAFD))
        val r = size.width * .9f
        val blooms = listOf(
            Triple(accent, Offset(size.width * (.82f + drift), size.height * .15f), .20f),
            Triple(secondary, Offset(size.width * (.07f - drift), size.height * .40f), .15f),
            Triple(Color(0xFF973999), Offset(size.width * (.76f - drift), size.height * .92f), .10f)
        )
        blooms.forEach { (color, center, alpha) ->
            drawCircle(
                Brush.radialGradient(
                    0f to color.copy(alpha = alpha),
                    .52f to color.copy(alpha = alpha * .28f),
                    1f to Color.Transparent,
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )
        }
    }
}

/** Tall edge-to-edge frosted environment that replaces the generic Material sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MotusWellnessShell(
    title: String,
    date: String,
    symbol: ImageVector,
    accent: Color,
    secondary: Color,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        sheetState = state,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
        containerColor = Color.Transparent,
        scrimColor = Color(0xFF080D1A).copy(alpha = .56f),
        dragHandle = {
            Box(
                Modifier.padding(top = 11.dp, bottom = 8.dp)
                    .width(42.dp).height(4.dp)
                    .background(Color(0xFF1A2438).copy(alpha = .38f),
                        RoundedCornerShape(3.dp))
            )
        }
    ) {
        Box(Modifier.fillMaxWidth().fillMaxHeight(.94f)
            .clip(RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp))
        ) {
            WellnessAmbient(accent, secondary)
            Column(
                modifier = Modifier.fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 19.dp)
                    .padding(top = 5.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(17.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = accent, shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, White.copy(alpha = .6f))
                    ) {
                        Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                            Icon(symbol, contentDescription = null, tint = White,
                                modifier = Modifier.size(32.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("MOTUS  /  BIENESTAR",
                            color = Ink.copy(alpha = .51f),
                            fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                            letterSpacing = 2.sp)
                        Text(title, color = Ink, fontSize = 26.sp,
                            fontWeight = FontWeight.Bold)
                        Text(date, color = Ink.copy(alpha = .60f), fontSize = 12.sp)
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        color = White.copy(alpha = .77f),
                        border = BorderStroke(1.dp, Color.White)
                    ) {
                        Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, "Cerrar módulo",
                                tint = Ink, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                content()
            }
        }
    }
}

/** Cinematic metric hero, identical geometry across Water / Supplements / Cycle. */
@Composable
fun MotusWellnessHero(
    eyebrow: String,
    value: String,
    unit: String,
    description: String,
    progress: Float,
    accent: Color,
    secondary: Color,
    trailing: String = ""
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(800),
        label = "Indicador de bienestar")
    Box(
        Modifier.fillMaxWidth().height(294.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(Brush.linearGradient(listOf(
                Color(0xFF0B1830), Color(0xFF142D4A), Color(0xFF0B1A32)
            )))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width * .52f, size.height * .45f)
            val radius = size.width * .46f
            drawCircle(Brush.radialGradient(
                0f to accent.copy(alpha = .39f),
                .36f to secondary.copy(alpha = .19f),
                1f to Color.Transparent,
                center = c, radius = radius * 1.28f
            ), radius = radius * 1.28f, center = c)
            val rr = minOf(size.width * .365f, size.height * .45f)
            val top = Offset(c.x - rr, c.y - rr)
            val sizeArc = Size(rr * 2f, rr * 2f)
            drawArc(White.copy(alpha = .24f), 155f, 230f, false,
                topLeft = top, size = sizeArc,
                style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            if (animated > 0f) {
                drawArc(secondary.copy(alpha = .23f), 155f, 230f * animated, false,
                    topLeft = top, size = sizeArc,
                    style = Stroke(16.dp.toPx(), cap = StrokeCap.Round))
                drawArc(White.copy(alpha = .97f), 155f, 230f * animated, false,
                    topLeft = top, size = sizeArc,
                    style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
                val angle = Math.toRadians((155f + 230f * animated).toDouble())
                val dot = Offset(
                    c.x + rr * kotlin.math.cos(angle).toFloat(),
                    c.y + rr * kotlin.math.sin(angle).toFloat()
                )
                drawCircle(White.copy(alpha = .22f), 10.dp.toPx(), dot)
                drawCircle(White, 4.dp.toPx(), dot)
            }
        }
        Column(
            modifier = Modifier.align(Alignment.TopCenter)
                .fillMaxWidth().padding(top = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(eyebrow.uppercase(), color = White.copy(alpha = .79f),
                fontSize = 11.sp, letterSpacing = 2.1.sp,
                fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(31.dp))
            Text(value, color = White, fontSize = if (value.length > 6) 49.sp else 65.sp,
                fontWeight = FontWeight.Light,
                maxLines = 1)
            Text(unit, color = White.copy(alpha = .76f), fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold)
        }
        Row(
            modifier = Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth().padding(horizontal = 21.dp, vertical = 17.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(description, color = White.copy(alpha = .91f),
                fontSize = 13.sp, lineHeight = 18.sp,
                modifier = Modifier.weight(1f))
            if (trailing.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(trailing, color = secondary, fontSize = 13.sp,
                    fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Consistent refined frosted content card. Actual data is supplied by callers. */
@Composable
fun MotusWellnessGlassCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(25.dp),
        color = White.copy(alpha = .83f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = .95f)),
        shadowElevation = 1.dp
    ) {
        Column(
            Modifier.fillMaxWidth().padding(17.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

/** Solid pill with MOTUS haptic feedback and guaranteed contrast. */
@Composable
fun MotusWellnessAction(
    label: String,
    accent: Color,
    foreground: Color = Color.White,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val haptic = rememberMotusHaptic()
    Surface(
        onClick = {
            haptic(MotusHapticEvent.SELECT)
            onClick()
        },
        enabled = enabled,
        modifier = modifier.heightIn(min = 53.dp),
        color = accent,
        shape = RoundedCornerShape(19.dp),
        border = BorderStroke(1.dp, White.copy(alpha = .70f))
    ) {
        Box(Modifier.padding(horizontal = 9.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                color = foreground, textAlign = TextAlign.Center,
                maxLines = 2, lineHeight = 17.sp)
        }
    }
}

@Composable
fun MotusWellnessSectionTitle(title: String, trailing: String = "") {
    Row(Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, color = Ink, fontSize = 19.sp,
            fontWeight = FontWeight.Bold)
        if (trailing.isNotBlank()) Text(trailing, color = Ink.copy(alpha = .54f),
            fontSize = 12.sp)
    }
}

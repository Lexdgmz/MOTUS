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
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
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

/** Reuses the user's exact abstract organic backgrounds across wellbeing modules. */
enum class MotusWellnessArtwork { WATER, SUPPLEMENTS, CYCLE }

/** Cinematic metric hero, consistent geometry and module-specific artwork. */
@Composable
fun MotusWellnessHero(
    eyebrow: String,
    value: String,
    unit: String,
    description: String,
    progress: Float,
    accent: Color,
    secondary: Color,
    trailing: String = "",
    artwork: MotusWellnessArtwork = MotusWellnessArtwork.WATER
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(800),
        label = "Indicador de bienestar")
    val resource = when (artwork) {
        MotusWellnessArtwork.WATER -> R.drawable.motus_wellness_water
        MotusWellnessArtwork.SUPPLEMENTS -> R.drawable.motus_wellness_supplements
        MotusWellnessArtwork.CYCLE -> R.drawable.motus_wellness_cycle
    }
    val context = LocalContext.current
    val bitmap = remember(resource) {
        ImageBitmap.imageResource(context.resources, resource)
    }
    Box(
        Modifier.fillMaxWidth().height(300.dp)
            .clip(RoundedCornerShape(32.dp))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.verticalGradient(listOf(
                    Color(0xFF07162B),
                    Color(0xFF123550),
                    Color(0xFF07182E)
                ))
            )
            // Preserve the original user-supplied artwork: remove its white
            // field, then reinforce the coloured contour ridges behind metrics.
            val whiteToTransparent = ColorMatrix(floatArrayOf(
                1f,0f,0f,0f,0f,
                0f,1f,0f,0f,0f,
                0f,0f,1f,0f,0f,
                -1f,-1f,-1f,0f,3f
            ))
            val imageSize = minOf(size.width * 1.22f, size.height * 1.85f).toInt()
            drawImage(
                image = bitmap,
                dstOffset = IntOffset(
                    ((size.width - imageSize) / 2f).toInt(),
                    ((size.height - imageSize) / 2f).toInt()
                ),
                dstSize = IntSize(imageSize, imageSize),
                alpha = 1f,
                colorFilter = ColorFilter.colorMatrix(whiteToTransparent)
            )
            // Bright ribbon contours make the organic movement perceptible
            // even on photographs with extremely pale outer rings.
            val palette = when (artwork) {
                MotusWellnessArtwork.WATER ->
                    listOf(Color(0xFF00B5A2), Color(0xFF009CDF), Color(0xFF71E0B5))
                MotusWellnessArtwork.SUPPLEMENTS ->
                    listOf(Color(0xFFFF9900), Color(0xFFEF4B23), Color(0xFFFFCF60))
                MotusWellnessArtwork.CYCLE ->
                    listOf(Color(0xFF973999), Color(0xFF8F73DB), Color(0xFFE2A1DA))
            }
            for (layer in 0..6) {
                val j = layer.toFloat()
                val k = 1f - layer / 9f
                val path = Path().apply {
                    moveTo(size.width * (.24f + j * .023f),
                        size.height * (.09f + j * .018f))
                    cubicTo(size.width * (.88f - j * .018f),
                        size.height * (.05f + j * .025f),
                        size.width * (1.13f - j * .015f),
                        size.height * (.58f + j * .012f),
                        size.width * (.81f - j * .020f),
                        size.height * (.73f + j * .007f))
                    cubicTo(size.width * (.57f - j * .013f),
                        size.height * (.91f - j * .013f),
                        size.width * (.28f + j * .011f),
                        size.height * (.73f - j * .009f),
                        size.width * (.24f + j * .023f),
                        size.height * (.09f + j * .018f))
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(listOf(
                        palette[layer % 3].copy(alpha = .08f + .026f * k),
                        palette[(layer + 1) % 3].copy(alpha = .24f * k),
                        palette[(layer + 2) % 3].copy(alpha = .08f)
                    ))
                )
            }
            val center = Offset(size.width * .50f, size.height * .52f)
            drawCircle(
                Brush.radialGradient(
                    0f to accent.copy(alpha = .23f),
                    .57f to secondary.copy(alpha = .07f),
                    1f to Color.Transparent,
                    center = center,
                    radius = size.width * .49f
                ),
                center = center, radius = size.width * .49f
            )
            val radius = minOf(size.width * .34f, size.height * .32f)
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            drawArc(White.copy(alpha = .40f), 155f, 230f, false,
                topLeft = topLeft, size = arcSize,
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            if (animated > 0f) {
                drawArc(secondary.copy(alpha = .40f), 155f, 230f * animated, false,
                    topLeft = topLeft, size = arcSize,
                    style = Stroke(10.dp.toPx(), cap = StrokeCap.Round))
                drawArc(White, 155f, 230f * animated, false,
                    topLeft = topLeft, size = arcSize,
                    style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                val angle = Math.toRadians((155f + 230f * animated).toDouble())
                val point = Offset(
                    center.x + radius * kotlin.math.cos(angle).toFloat(),
                    center.y + radius * kotlin.math.sin(angle).toFloat()
                )
                drawCircle(White.copy(alpha = .24f), 8.dp.toPx(), point)
                drawCircle(White, 3.dp.toPx(), point)
            }
        }
        Text(
            eyebrow.uppercase(),
            color = White.copy(alpha = .82f),
            fontSize = 10.sp,
            letterSpacing = 1.9.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 19.dp)
        )
        Column(
            modifier = Modifier.align(Alignment.Center).padding(bottom = 0.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                value, color = White,
                fontSize = if (value.length > 6) 46.sp else 60.sp,
                fontWeight = FontWeight.Light, maxLines = 1
            )
            Text(unit, color = White.copy(alpha = .89f),
                fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                letterSpacing = .2.sp, maxLines = 1,
                modifier = Modifier.widthIn(max = 225.dp),
                textAlign = TextAlign.Center)
        }
        Row(
            modifier = Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 19.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(description, color = White.copy(alpha = .94f),
                fontSize = 12.sp, lineHeight = 17.sp,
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
    val shape = RoundedCornerShape(25.dp)
    // No nested opaque Surface. A single rounded frosted layer prevents the
    // rectangular white backplates reported on Motorola devices.
    Column(
        modifier = Modifier.fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(
                Color.White.copy(alpha = .55f),
                Color(0xFFF9FCFF).copy(alpha = .32f)
            )))
            .border(BorderStroke(1.dp, Color.White.copy(alpha = .88f)), shape)
            .padding(17.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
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

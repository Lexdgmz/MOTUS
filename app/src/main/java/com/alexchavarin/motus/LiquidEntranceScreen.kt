package com.alexchavarin.motus

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch

/** Full-width tablet screen and original mobile entry share the same video and start callback. */
@Composable
fun LiquidEntranceScreen(onEnter: () -> Unit) {
    if (LocalConfiguration.current.screenWidthDp >= 840) {
        val context = LocalContext.current
        val resourceId = remember(context) {
            context.resources.getIdentifier("motus_welcome", "raw", context.packageName)
        }
        TabletEntranceScreen(resourceId, onEnter)
    } else {
        MobileEntranceScreen(onEnter)
    }
}

/** Video fondo silencioso, logotipo dorado y botón con ondas acuáticas. */
@Composable
private fun MobileEntranceScreen(onEnter: () -> Unit) {
    val context = LocalContext.current
    val videoId = remember(context) {
        context.resources.getIdentifier("motus_welcome", "raw", context.packageName)
    }
    val scope = rememberCoroutineScope()
    val enter by rememberUpdatedState(onEnter)
    var activated by remember { mutableStateOf(false) }
    var wavePoint by remember { mutableStateOf(Offset.Zero) }
    val wave = remember { Animatable(0f) }
    val goldMotion = rememberInfiniteTransition(label = "Metal")
    val shine by goldMotion.animateFloat(
        initialValue = -300f, targetValue = 450f,
        animationSpec = infiniteRepeatable(tween(5300, easing = LinearEasing), RepeatMode.Reverse),
        label = "Luz oro"
    )
    val scale by animateFloatAsState(
        targetValue = if (activated) .975f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "Boton elastico"
    )
    val begin: (Offset) -> Unit = { touch ->
        if (!activated) {
            activated = true
            wavePoint = touch
            scope.launch {
                wave.snapTo(0f)
                wave.animateTo(1f, tween(630, easing = FastOutSlowInEasing))
                enter()
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xFFF4F4F4))) {
        if (videoId == 0) {
            Image(
                painter = painterResource(R.drawable.welcome_embossed),
                contentDescription = null, modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            // Keep the full frame visible. The tablet has its own wide welcome layout.
            AndroidView(
                factory = { WelcomeVideoView(it, videoId) },
                modifier = Modifier.align(Alignment.Center)
                    .fillMaxWidth().fillMaxHeight(.64f),
                onRelease = { it.release() }
            )
            Box(
                Modifier.align(Alignment.Center)
                    .fillMaxWidth().fillMaxHeight(.64f)
                    .background(Brush.verticalGradient(
                        0f to Color(0xFFF4F4F4),
                        .13f to Color.Transparent,
                        .85f to Color.Transparent,
                        1f to Color(0xFFF4F4F4)
                    ))
            )
        }
        // Water ripple radiates beyond the button rather than being clipped
        // inside its rounded outline. It never intercepts tap events.
        Canvas(Modifier.fillMaxSize()) {
            if (wave.value > 0f && wave.value < 1f) {
                val point = Offset(size.width / 2f, size.height - 129.dp.toPx())
                for (i in 0..2) {
                    val progress = (wave.value - i * .16f).coerceIn(0f, 1f)
                    if (progress > 0f && progress < 1f) {
                        drawCircle(
                            color = Color.White.copy(alpha = (1f - progress) * .62f),
                            radius = 42.dp.toPx() + progress * size.height * .68f,
                            center = point,
                            style = Stroke(width = (2.8f - progress * 1.2f).dp.toPx())
                        )
                        drawCircle(
                            color = Color(0xFFB9975B).copy(alpha = (1f - progress) * .34f),
                            radius = 46.dp.toPx() + progress * size.height * .68f,
                            center = point,
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }
                }
            }
        }
        Text(
            "MOTUS",
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 46.dp),
            fontSize = 53.sp, letterSpacing = 4.sp, fontWeight = FontWeight.Light,
            style = TextStyle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF70430D), Color(0xFFC58B31), Color(0xFFFFE6A8),
                        Color(0xFF925819), Color(0xFFD7A652)
                    ),
                    start = Offset(shine, 0f), end = Offset(shine + 420f, 120f)
                ),
                shadow = Shadow(Color(0x75FFFFFF), Offset(0f, 2f), 6f)
            )
        )

        val shape = RoundedCornerShape(100.dp)
        Box(
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                .padding(horizontal = 30.dp, vertical = 44.dp)
                .fillMaxWidth().height(65.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .shadow(6.dp, shape).clip(shape)
                .background(Brush.verticalGradient(
                    listOf(Color(0xCFFFFFFF), Color(0x97E5E9F0), Color(0xB9FFFFFF))))
                .border(1.dp, Color(0xEFFFFFFF), shape)
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    onClick(label = "Estoy listo para comenzar") {
                        begin(Offset.Zero); true
                    }
                }
                .pointerInput(activated) {
                    detectTapGestures(onTap = { begin(it) })
                },
            contentAlignment = Alignment.Center
        ) {
            if (activated || wave.value > 0f) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = if (wavePoint == Offset.Zero)
                        Offset(size.width / 2f, size.height / 2f) else wavePoint
                    for (i in 0..2) {
                        val t = (wave.value - .14f * i).coerceIn(0f, 1f)
                        if (t > 0f && t < 1f) drawCircle(
                            Color.White.copy(alpha = (1f - t) * .8f),
                            radius = t * size.width * 1.2f, center = center,
                            style = Stroke(width = (3.5f - t * 1.8f).dp.toPx())
                        )
                    }
                }
            }
            Text(
                "Estoy listo para comenzar",
                color = Color(0xFF4D4539), fontSize = 16.sp,
                fontWeight = FontWeight.Medium, letterSpacing = .2.sp
            )
        }
    }
}

/** FIT_CENTER: preserves every video frame, with letterboxing instead of cropping. */
internal class WelcomeVideoView(
    context: Context, private val resourceId: Int
) : TextureView(context), TextureView.SurfaceTextureListener {
    private var player: MediaPlayer? = null
    private var vw = 0
    private var vh = 0
    init {
        setOpaque(false)
        surfaceTextureListener = this
    }

    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
        release()
        val p = MediaPlayer()
        try {
            val fd = context.resources.openRawResourceFd(resourceId)
            if (fd == null) { p.release(); return }
            fd.use { p.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            val surface = Surface(texture)
            p.setSurface(surface)
            surface.release()
            p.isLooping = true
            p.setVolume(0f, 0f)
            p.setOnPreparedListener { mp ->
                vw = mp.videoWidth
                vh = mp.videoHeight
                updateCrop()
                mp.start()
            }
            p.setOnVideoSizeChangedListener { _, w, h ->
                vw = w
                vh = h
                updateCrop()
            }
            p.setOnErrorListener { _, _, _ -> true }
            player = p
            p.prepareAsync()
        } catch (_: Exception) {
            p.release()
            player = null
        }
    }
    private fun updateCrop() {
        if (width <= 0 || height <= 0 || vw <= 0 || vh <= 0) return
        val factor = minOf(width.toFloat()/vw, height.toFloat()/vh)
        val transform = Matrix().apply {
            setScale(factor*vw/width, factor*vh/height, width/2f, height/2f)
        }
        setTransform(transform)
    }
    override fun onSurfaceTextureSizeChanged(t: SurfaceTexture, w: Int, h: Int) = updateCrop()
    override fun onSurfaceTextureDestroyed(t: SurfaceTexture): Boolean {
        release(); return true
    }
    override fun onSurfaceTextureUpdated(t: SurfaceTexture) = Unit
    fun release() { try { player?.release() } catch (_: Exception) {} ; player = null }
}

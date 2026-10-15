package com.alexchavarin.motus

import android.animation.ValueAnimator
import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.Color
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.provider.Settings
import android.net.Uri
import android.view.*
import android.view.animation.DecelerateInterpolator
import android.widget.*
import androidx.core.content.ContextCompat
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Compact 5.1.9 workout capsule: approximately half the original width,
 * persistent outside MOTUS (with overlay permission) and magnetically
 * attracted to either vertical screen edge.
 */
class MotusFloatingWorkoutService : Service() {
    companion object {
        const val OPEN = "com.alexchavarin.motus.OPEN_ACTIVE_WORKOUT"
        private const val START = "motus.overlay.START"
        private const val SHOW = "motus.overlay.SHOW"
        private const val HIDE = "motus.overlay.HIDE"
        private const val CHANNEL = "motus_floating_workout_1"
        private const val NOTIFICATION_ID = 7219
        private const val PREFS = "motus_floating_position_1"

        fun allowed(c: Context) = Settings.canDrawOverlays(c)
        fun permissionIntent(c: Context) =
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + c.packageName))

        fun start(c: Context): Boolean {
            if (!allowed(c) || MotusStore.getActiveSession(c) == null) return false
            return runCatching {
                ContextCompat.startForegroundService(c,
                    Intent(c, MotusFloatingWorkoutService::class.java).setAction(START))
                true
            }.getOrDefault(false)
        }

        fun show(c: Context, visible: Boolean) {
            if (!allowed(c) || MotusStore.getActiveSession(c) == null) return
            runCatching {
                c.startService(Intent(c, MotusFloatingWorkoutService::class.java)
                    .setAction(if (visible) SHOW else HIDE))
            }
        }

        fun stop(c: Context) {
            runCatching {
                c.stopService(Intent(c, MotusFloatingWorkoutService::class.java))
            }
        }
    }

    private lateinit var wm: WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private var root: LinearLayout? = null
    private var clock: TextView? = null
    private var params: WindowManager.LayoutParams? = null
    private var magnetAnimator: ValueAnimator? = null
    private var foreground = false

    private fun px(v: Int) = (v * resources.displayMetrics.density).roundToInt()

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL,
                "MOTUS · Entrenamiento flotante", NotificationManager.IMPORTANCE_LOW))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!allowed(this) || MotusStore.getActiveSession(this) == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!foreground) {
            try {
                if (Build.VERSION.SDK_INT >= 34)
                    startForeground(NOTIFICATION_ID, notification(),
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                else startForeground(NOTIFICATION_ID, notification())
                foreground = true
            } catch (_: Exception) {
                stopSelf()
                return START_NOT_STICKY
            }
        }
        if (root == null) createWindow()
        root?.visibility = if (intent?.action == SHOW) View.VISIBLE else View.GONE
        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_NOT_STICKY
    }

    private fun pendingOpen() = PendingIntent.getActivity(this, 53,
        Intent(this, MainActivity::class.java).apply {
            action = OPEN
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun notification(): Notification = Notification.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_motus_notification)
        .setContentTitle("MOTUS · Entrenamiento activo")
        .setContentText("Toca para volver al entrenamiento")
        .setContentIntent(pendingOpen())
        .setOngoing(true).setOnlyAlertOnce(true).build()

    private fun createWindow() {
        val capsule = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(px(8), px(3), px(8), px(3))
            // A system TYPE_APPLICATION_OVERLAY cannot capture the pixels of
            // other applications with LayerBackdrop. Use a lightweight
            // SmartGlass-inspired translucent optical surface here, without
            // requesting screen capture or reading other apps' content.
            val pearl = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    0xB8FFFFFF.toInt(),
                    0x80BFDDF6.toInt(),
                    0x9AE8D4F8.toInt(),
                    0xA9FFFFFF.toInt()
                )
            ).apply {
                cornerRadius = px(23).toFloat()
            }
            val rim = GradientDrawable().apply {
                cornerRadius = px(23).toFloat()
                setColor(Color.TRANSPARENT)
                setStroke(px(1), 0xEEFFFFFF.toInt())
            }
            background = LayerDrawable(arrayOf<Drawable>(pearl, rim))
            elevation = px(9).toFloat()
            contentDescription = "MOTUS, tiempo del entrenamiento. Toca para volver o arrastra para mover."
        }
        val dot = TextView(this).apply {
            text = "●"
            textSize = 12f
            setTextColor(0xFF6C4EE5.toInt())
            gravity = Gravity.CENTER
        }
        capsule.addView(dot, LinearLayout.LayoutParams(px(20), px(32)))
        val value = TextView(this).apply {
            text = "0:00"
            textSize = 15f
            includeFontPadding = false
            setTextColor(0xFF14263B.toInt())
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
            maxLines = 1
        }
        capsule.addView(value, LinearLayout.LayoutParams(
            px(72), px(32)))
        clock = value

        val metrics = resources.displayMetrics
        val width = px(112)
        val height = px(36)
        val margin = px(10)
        val preferences = getSharedPreferences(PREFS, MODE_PRIVATE)
        val lp = WindowManager.LayoutParams(
            width, height, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            val maxX = (metrics.widthPixels - width).coerceAtLeast(0)
            val maxY = (metrics.heightPixels - height - px(28)).coerceAtLeast(px(30))
            x = preferences.getInt("x", maxX - margin).coerceIn(0, maxX)
            y = preferences.getInt("y", px(140)).coerceIn(px(30), maxY)
        }
        params = lp
        var originX = 0
        var originY = 0
        var touchX = 0f
        var touchY = 0f
        var dragged = false
        val touch = View.OnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    magnetAnimator?.cancel()
                    originX = lp.x
                    originY = lp.y
                    touchX = event.rawX
                    touchY = event.rawY
                    dragged = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - touchX
                    val dy = event.rawY - touchY
                    if (abs(dx) + abs(dy) > px(5)) dragged = true
                    if (dragged) {
                        val maxX = (metrics.widthPixels - width).coerceAtLeast(0)
                        val maxY = (metrics.heightPixels - height - px(28))
                            .coerceAtLeast(px(30))
                        val desiredX = (originX + dx.roundToInt()).coerceIn(0, maxX)
                        val magneticZone = px(60)
                        // A subtle pull already begins before the user lets go.
                        lp.x = when {
                            desiredX < magneticZone -> (desiredX * .72f).roundToInt()
                            maxX - desiredX < magneticZone ->
                                maxX - ((maxX - desiredX) * .72f).roundToInt()
                            else -> desiredX
                        }
                        lp.y = (originY + dy.roundToInt()).coerceIn(px(30), maxY)
                        runCatching { wm.updateViewLayout(capsule, lp) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragged) {
                        runCatching { pendingOpen().send() }
                    } else {
                        val maxX = (metrics.widthPixels - width).coerceAtLeast(0)
                        val dockX = if (lp.x + width / 2 < metrics.widthPixels / 2)
                            margin else (maxX - margin).coerceAtLeast(0)
                        // Animated magnetism; no abrupt teleport to the edge.
                        magnetAnimator = ValueAnimator.ofInt(lp.x, dockX).apply {
                            duration = 255L
                            interpolator = DecelerateInterpolator(2f)
                            addUpdateListener {
                                lp.x = it.animatedValue as Int
                                runCatching { wm.updateViewLayout(capsule, lp) }
                            }
                            start()
                        }
                        preferences.edit()
                            .putInt("x", dockX).putInt("y", lp.y).apply()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    dragged = false
                    true
                }
                else -> false
            }
        }
        capsule.setOnTouchListener(touch)
        dot.setOnTouchListener(touch)
        value.setOnTouchListener(touch)
        try {
            wm.addView(capsule, lp)
            root = capsule
            capsule.visibility = View.GONE
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            val state = MotusStore.getActiveSession(this@MotusFloatingWorkoutService)
            if (state == null || !allowed(this@MotusFloatingWorkoutService)) {
                stopSelf()
                return
            }
            val seconds = if (state.running) {
                ((state.deadlineEpochMs - System.currentTimeMillis() + 999L) / 1000L)
                    .coerceAtLeast(0).toInt()
            } else state.remainingSec.coerceAtLeast(0)
            clock?.text = (seconds / 60).toString() + ":" +
                (seconds % 60).toString().padStart(2, '0')
            handler.postDelayed(this, 850L)
        }
    }

    override fun onDestroy() {
        magnetAnimator?.cancel()
        handler.removeCallbacks(tick)
        root?.let { runCatching { wm.removeView(it) } }
        root = null
        super.onDestroy()
    }
}

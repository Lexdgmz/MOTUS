package com.alexchavarin.motus

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.provider.Settings
import android.net.Uri
import android.view.*
import android.widget.*
import androidx.core.content.ContextCompat
import kotlin.math.abs
import kotlin.math.roundToInt

/** Opt-in floating workout overlay, kept alive by a visible foreground service. */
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
            runCatching { c.stopService(Intent(c, MotusFloatingWorkoutService::class.java)) }
        }
    }

    private lateinit var wm: WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private var root: LinearLayout? = null
    private var clock: TextView? = null
    private var label: TextView? = null
    private var params: WindowManager.LayoutParams? = null
    private var foreground = false
    private var expanded = true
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
                stopSelf(); return START_NOT_STICKY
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
        .setSmallIcon(android.R.drawable.ic_media_play)
        .setContentTitle("MOTUS · Entrenamiento activo")
        .setContentText("Toca para volver al entrenamiento")
        .setContentIntent(pendingOpen())
        .setOngoing(true).setOnlyAlertOnce(true).build()

    private fun tv(value: String, size: Float, color: Int): TextView =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            gravity = Gravity.CENTER_VERTICAL; includeFontPadding = false
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

    private fun createWindow() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(12), px(7), px(9), px(7))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xE8FFFFFF.toInt(), 0xC9DCEFFA.toInt(), 0xC9EEF3FF.toInt()))
                .apply {
                    cornerRadius = px(28).toFloat()
                    setStroke(px(1), 0xF7FFFFFF.toInt())
                }
            elevation = px(13).toFloat()
        }
        val marker = tv("●", 15f, 0xFF009CDF.toInt())
        box.addView(marker, LinearLayout.LayoutParams(px(25), px(35)))
        val stack = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        label = tv("EN MOVIMIENTO", 9f, 0xFF52647A.toInt())
        clock = tv("0:00", 18f, 0xFF14263B.toInt())
        stack.addView(label)
        stack.addView(clock)
        box.addView(stack, LinearLayout.LayoutParams(px(132), px(43)))
        val compact = tv("›", 26f, 0xFF38516B.toInt()).apply {
            gravity = Gravity.CENTER
            contentDescription = "Reducir o ampliar cápsula"
            setOnClickListener {
                expanded = !expanded
                label?.visibility = if (expanded) View.VISIBLE else View.GONE
                marker.text = if (expanded) "●" else "◉"
            }
        }
        box.addView(compact, LinearLayout.LayoutParams(px(26), px(43)))
        val display = resources.displayMetrics
        val width = px(210); val height = px(58)
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val lp = WindowManager.LayoutParams(width, height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.getInt("x", (display.widthPixels - width - px(12)).coerceAtLeast(0))
            y = prefs.getInt("y", px(145))
        }
        params = lp
        var startX = 0f; var startY = 0f
        var originX = 0; var originY = 0; var dragged = false
        val onTouch = View.OnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX; startY = event.rawY
                    originX = lp.x; originY = lp.y; dragged = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - startX
                    val dy = event.rawY - startY
                    if (abs(dx) + abs(dy) > px(7)) dragged = true
                    if (dragged) {
                        lp.x = (originX + dx.roundToInt()).coerceIn(
                            0, (display.widthPixels - width).coerceAtLeast(0))
                        lp.y = (originY + dy.roundToInt()).coerceIn(
                            px(28), (display.heightPixels - height - px(28))
                                .coerceAtLeast(px(28)))
                        runCatching { wm.updateViewLayout(box, lp) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (dragged) {
                        lp.x = if (lp.x + width / 2 < display.widthPixels / 2) px(12)
                            else (display.widthPixels - width - px(12)).coerceAtLeast(0)
                        runCatching { wm.updateViewLayout(box, lp) }
                        prefs.edit().putInt("x", lp.x).putInt("y", lp.y).apply()
                    } else runCatching { pendingOpen().send() }
                    true
                }
                else -> false
            }
        }
        box.setOnTouchListener(onTouch)
        stack.setOnTouchListener(onTouch)
        clock?.setOnTouchListener(onTouch)
        label?.setOnTouchListener(onTouch)
        marker.setOnTouchListener(onTouch)
        try {
            wm.addView(box, lp)
            root = box
            box.visibility = View.GONE
        } catch (_: Exception) { stopSelf() }
    }

    private val tick = object : Runnable {
        override fun run() {
            val state = MotusStore.getActiveSession(this@MotusFloatingWorkoutService)
            if (state == null || !allowed(this@MotusFloatingWorkoutService)) {
                stopSelf(); return
            }
            val time = if (state.running)
                ((state.deadlineEpochMs - System.currentTimeMillis() + 999L) / 1000L)
                    .coerceAtLeast(0).toInt()
                else state.remainingSec.coerceAtLeast(0)
            clock?.text = (time / 60).toString() + ":" +
                (time % 60).toString().padStart(2, '0')
            label?.text = if (state.running) "EN MOVIMIENTO" else "EN PAUSA"
            handler.postDelayed(this, 850L)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        root?.let { runCatching { wm.removeView(it) } }
        root = null
        super.onDestroy()
    }
}

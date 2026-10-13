package com.alexchavarin.motus

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

enum class MotusHapticEvent { NAVIGATE, TICK, SELECT, CONFIRM, DESTRUCTIVE, START_WORKOUT }

/** Uses Android system haptic feedback; respects the device setting and MOTUS toggle. */
object MotusHaptics {
    private const val PREF = "motus_ui_haptics"
    fun enabled(context: Context) = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        .getBoolean("enabled", true)
    fun setEnabled(context: Context, value: Boolean) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putBoolean("enabled", value).apply()
    }
    fun perform(context: Context, view: View, type: MotusHapticEvent) {
        if (!enabled(context)) return
        val systemDisabled = runCatching {
            Settings.System.getInt(context.contentResolver,
                Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 0
        }.getOrDefault(false)
        if (systemDisabled) return
        val constant = when (type) {
            MotusHapticEvent.NAVIGATE -> HapticFeedbackConstants.VIRTUAL_KEY
            MotusHapticEvent.TICK -> HapticFeedbackConstants.CLOCK_TICK
            MotusHapticEvent.SELECT -> HapticFeedbackConstants.CONTEXT_CLICK
            MotusHapticEvent.CONFIRM -> HapticFeedbackConstants.LONG_PRESS
            MotusHapticEvent.DESTRUCTIVE -> HapticFeedbackConstants.LONG_PRESS
            MotusHapticEvent.START_WORKOUT -> HapticFeedbackConstants.LONG_PRESS
        }
        if (type == MotusHapticEvent.START_WORKOUT &&
            context.checkSelfPermission(Manifest.permission.VIBRATE) ==
                PackageManager.PERMISSION_GRANTED) {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (vibrator?.hasVibrator() == true) {
                vibrator.vibrate(VibrationEffect.createOneShot(75L, 225))
                return
            }
        }
        view.performHapticFeedback(constant)
    }
}

@Composable
fun rememberMotusHaptic(): (MotusHapticEvent) -> Unit {
    val view = LocalView.current
    val context = LocalContext.current
    return remember(view, context) {
        { type: MotusHapticEvent -> MotusHaptics.perform(context, view, type) }
    }
}

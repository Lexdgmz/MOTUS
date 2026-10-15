package com.alexchavarin.motus

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.SystemClock

/**
 * MOTUS's three tiny bundled sounds: mechanical carousel, confirmation breeze
 * and independent rest chime. Low-latency SoundPool never holds an Activity.
 */
internal object MotusUISounds {
    private var pool: SoundPool? = null
    private var tickId = 0
    private var confirmId = 0
    private var tickReady = false
    private var confirmReady = false
    private var lastTickAt = 0L
    private var lastConfirmAt = 0L

    @Synchronized fun prepare(context: Context) {
        if (pool != null) return
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val created = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(attributes)
            .build()
        created.setOnLoadCompleteListener { _, id, status ->
            synchronized(this) {
                if (status == 0 && id == tickId) tickReady = true
                if (status == 0 && id == confirmId) confirmReady = true
            }
        }
        pool = created
        tickId = created.load(context.applicationContext, R.raw.motus_wheel_tick, 1)
        confirmId = created.load(context.applicationContext, R.raw.motus_ui_confirm, 1)
    }

    private fun audible(context: Context): Boolean {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return MotusStore.uiSoundsEnabled(context) &&
            audio.getStreamVolume(AudioManager.STREAM_MUSIC) > 0 &&
            audio.ringerMode != AudioManager.RINGER_MODE_SILENT
    }

    @Synchronized fun tick(context: Context) {
        prepare(context)
        val now = SystemClock.elapsedRealtime()
        if (now - lastTickAt < 43 || !tickReady || !audible(context)) return
        lastTickAt = now
        pool?.play(tickId, .29f, .29f, 0, 0, 1f)
    }

    @Synchronized fun confirm(context: Context) {
        prepare(context)
        val now = SystemClock.elapsedRealtime()
        if (now - lastConfirmAt < 120 || !confirmReady || !audible(context)) return
        lastConfirmAt = now
        pool?.play(confirmId, .65f, .65f, 1, 0, 1f)
    }
}

package com.alexchavarin.motus

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer

/** User-supplied Flamengo chime for rest start and end, local and offline. */
internal object MotusRestChime {
    private var player: MediaPlayer? = null

    @Synchronized fun play(context: Context) {
        if (!MotusStore.restSoundEnabled(context)) return
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audio == null ||
            audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 0 ||
            audio.ringerMode == AudioManager.RINGER_MODE_SILENT) return
        runCatching {
            stop()
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            MediaPlayer.create(context.applicationContext,
                R.raw.motus_rest_flamengo, attrs, 0)?.also { p ->
                player = p
                p.setVolume(.75f, .75f)
                p.setOnCompletionListener { completed ->
                    synchronized(this) { if (player === completed) player = null }
                    completed.release()
                }
                p.setOnErrorListener { failed, _, _ ->
                    synchronized(this) { if (player === failed) player = null }
                    failed.release()
                    true
                }
                p.start()
            }
        }
    }

    @Synchronized fun stop() {
        runCatching { player?.release() }
        player = null
    }
}

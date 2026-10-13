package com.alexchavarin.motus

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView

/**
 * Legacy, isolated, silent video player retained for compatibility
 * with the old tablet layout; the new 3-second welcome does not use it.
 */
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

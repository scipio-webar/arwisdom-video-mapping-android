package com.arwisdom.videomapping.video

import android.content.Context
import android.graphics.SurfaceTexture
import android.net.Uri
import android.opengl.GLES11Ext
import android.opengl.GLES30
import android.opengl.Matrix
import android.os.Handler
import android.os.Looper
import android.view.Surface
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.extractor.DefaultExtractorsFactory
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Hardware-accelerated HD (up to 1920x1080) MP4 & AVI video decoder backed by Media3 ExoPlayer,
 * outputting zero-copy frames directly to an OpenGL ES external OES texture via SurfaceTexture.
 */
class VideoSurfacePlayer(
    private val context: Context,
    private val onError: (String) -> Unit = {}
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val frameAvailable = AtomicBoolean(false)

    var oesTextureId: Int = 0
        private set

    private var surfaceTexture: SurfaceTexture? = null
    private var outputSurface: Surface? = null
    private var player: ExoPlayer? = null
    private var currentUri: String? = null

    val stMatrix: FloatArray = FloatArray(16).also { Matrix.setIdentityM(it, 0) }

    /** Must be called on the OpenGL thread. */
    fun initGlTexture() {
        if (oesTextureId != 0) return
        val textures = IntArray(1)
        GLES30.glGenTextures(1, textures, 0)
        oesTextureId = textures[0]
        GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTextureId)
        GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        val st = SurfaceTexture(oesTextureId).apply {
            setOnFrameAvailableListener { frameAvailable.set(true) }
        }
        surfaceTexture = st
        outputSurface = Surface(st)
    }

    /** Must be called on the OpenGL thread before drawing this video texture. */
    fun updateTexImageIfReady(): Boolean {
        val st = surfaceTexture ?: return false
        if (frameAvailable.compareAndSet(true, false)) {
            st.updateTexImage()
            st.getTransformMatrix(stMatrix)
            return true
        }
        return currentUri != null
    }

    @OptIn(UnstableApi::class)
    fun bindVideo(uriString: String, playing: Boolean, muted: Boolean, speed: Float) {
        mainHandler.post {
            val surface = outputSurface ?: return@post
            val p = player ?: createExoPlayer(surface).also { player = it }

            if (currentUri != uriString) {
                currentUri = uriString
                val mediaItem = MediaItem.fromUri(Uri.parse(uriString))
                p.setMediaItem(mediaItem)
                p.prepare()
            }
            p.volume = if (muted) 0f else 1f
            p.playbackParameters = PlaybackParameters(speed.coerceIn(0.25f, 2.0f))
            p.playWhenReady = playing
        }
    }

    @OptIn(UnstableApi::class)
    private fun createExoPlayer(surface: Surface): ExoPlayer {
        // DefaultExtractorsFactory natively includes Mp4Extractor AND AviExtractor (Media3 1.5+)
        val extractorsFactory = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)

        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    // Support up to 4K UHD/DCI video in both Landscape (3840x2160) and Portrait (2160x3840)
                    .setMaxVideoSize(4096, 4096)
                    .setMaxVideoFrameRate(60)
                    .setForceLowestBitrate(false)
            )
        }

        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            .setEnableDecoderFallback(true)

        return ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(context, extractorsFactory))
            .setTrackSelector(trackSelector)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ALL
                setVideoSurface(surface)
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        onError(error.message ?: "Unsupported video codec in MP4/AVI container")
                    }
                })
            }
    }

    fun release() {
        val p = player
        player = null
        currentUri = null
        mainHandler.post { p?.release() }
        outputSurface?.release()
        outputSurface = null
        surfaceTexture?.release()
        surfaceTexture = null
        if (oesTextureId != 0) {
            GLES30.glDeleteTextures(1, intArrayOf(oesTextureId), 0)
            oesTextureId = 0
        }
    }
}

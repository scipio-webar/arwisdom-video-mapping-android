package com.arwisdom.videomapping.video

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.PorterDuff
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.opengl.GLES30
import android.opengl.GLUtils
import android.os.Build
import java.util.concurrent.Executors

/**
 * Decodes Animated GIF (via Android ImageDecoder + AnimatedImageDrawable on API 28+)
 * and static images (PNG/JPEG/WebP) into a reusable GL_TEXTURE_2D for OpenGL ES 3.0 warping.
 */
class AnimatedGifTexture(
    private val context: Context,
    private val onError: (String) -> Unit = {}
) {
    private val loader = Executors.newSingleThreadExecutor()

    var textureId: Int = 0
        private set

    @Volatile private var currentUri: String? = null
    @Volatile private var drawable: Drawable? = null
    @Volatile private var bitmap: Bitmap? = null
    @Volatile private var canvas: Canvas? = null
    @Volatile private var isAnimated: Boolean = false
    @Volatile private var needsStaticUpload: Boolean = false

    fun initGlTexture() {
        if (textureId != 0) return
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        textureId = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
    }

    fun bindMedia(uriString: String, playing: Boolean) {
        if (currentUri != uriString) {
            currentUri = uriString
            loader.execute { decodeUri(uriString) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val anim = drawable as? AnimatedImageDrawable
            if (anim != null) {
                if (playing && !anim.isRunning) anim.start()
                else if (!playing && anim.isRunning) anim.stop()
            }
        }
    }

    private fun decodeUri(uriString: String) {
        try {
            val uri = Uri.parse(uriString)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                val decoded = ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
                    val maxDim = 1024
                    val w = info.size.width.coerceAtLeast(1)
                    val h = info.size.height.coerceAtLeast(1)
                    if (w > maxDim || h > maxDim) {
                        val scale = maxDim.toFloat() / maxOf(w, h)
                        decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
                    }
                }
                val bw = decoded.intrinsicWidth.coerceIn(1, 1024)
                val bh = decoded.intrinsicHeight.coerceIn(1, 1024)
                decoded.setBounds(0, 0, bw, bh)
                val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
                val c = Canvas(bmp)
                if (decoded is AnimatedImageDrawable) {
                    decoded.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                    decoded.start()
                    isAnimated = true
                } else {
                    isAnimated = false
                }
                decoded.draw(c)
                drawable = decoded
                bitmap = bmp
                canvas = c
                needsStaticUpload = true
            } else {
                val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                if (bmp != null) {
                    bitmap = bmp
                    isAnimated = false
                    needsStaticUpload = true
                }
            }
        } catch (e: Exception) {
            onError(e.message ?: "Failed to decode GIF/image")
        }
    }

    /** Must be called on the OpenGL thread before drawing. Returns true if a valid frame is ready. */
    fun uploadFrameIfReady(playing: Boolean): Boolean {
        val bmp = bitmap ?: return false
        if (textureId == 0) initGlTexture()

        if (isAnimated && playing) {
            val c = canvas
            val d = drawable
            if (c != null && d != null) {
                c.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                d.draw(c)
                GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
                GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
                return true
            }
        } else if (needsStaticUpload) {
            needsStaticUpload = false
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        }
        return true
    }

    fun release() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            (drawable as? AnimatedImageDrawable)?.stop()
        }
        drawable = null
        bitmap?.recycle()
        bitmap = null
        canvas = null
        currentUri = null
        loader.shutdownNow()
        if (textureId != 0) {
            GLES30.glDeleteTextures(1, intArrayOf(textureId), 0)
            textureId = 0
        }
    }
}

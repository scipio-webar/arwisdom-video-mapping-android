package com.arwisdom.videomapping.video

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.opengl.GLES11Ext
import android.opengl.GLES30
import android.opengl.Matrix
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Zero-copy live Camera2 video stream bound directly to an OpenGL ES GL_TEXTURE_EXTERNAL_OES
 * texture via SurfaceTexture, allowing live camera feeds to be perspective-warped and
 * mesh-mapped onto any surface (Quad, Cone, Sphere, Polygon, Triangle, Circle).
 */
class CameraSurfaceSource(
    private val context: Context,
    private val onError: (String) -> Unit = {}
) {
    private val frameAvailable = AtomicBoolean(false)
    private var bgThread: HandlerThread? = null
    private var bgHandler: Handler? = null

    var oesTextureId: Int = 0
        private set

    private var surfaceTexture: SurfaceTexture? = null
    private var previewSurface: Surface? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var activeFacingFront: Boolean? = null
    private var isOpening: Boolean = false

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
            setDefaultBufferSize(1280, 720)
            setOnFrameAvailableListener { frameAvailable.set(true) }
        }
        surfaceTexture = st
        previewSurface = Surface(st)
    }

    /** Must be called on the OpenGL thread before drawing. */
    fun updateTexImageIfReady(): Boolean {
        val st = surfaceTexture ?: return false
        if (frameAvailable.compareAndSet(true, false)) {
            st.updateTexImage()
            st.getTransformMatrix(stMatrix)
            return true
        }
        return cameraDevice != null
    }

    fun ensureStarted(facingFront: Boolean) {
        if (activeFacingFront == facingFront && (cameraDevice != null || isOpening)) return
        if (activeFacingFront != null && activeFacingFront != facingFront) {
            closeCameraOnly()
        }
        activeFacingFront = facingFront
        isOpening = true

        val thread = bgThread ?: HandlerThread("ARWisdomCamera2").also {
            it.start()
            bgThread = it
            bgHandler = Handler(it.looper)
        }
        val handler = bgHandler ?: Handler(thread.looper).also { bgHandler = it }
        handler.post { openCamera(facingFront, handler) }
    }

    @SuppressLint("MissingPermission")
    private fun openCamera(facingFront: Boolean, handler: Handler) {
        try {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val desiredLens = if (facingFront) CameraCharacteristics.LENS_FACING_FRONT else CameraCharacteristics.LENS_FACING_BACK
            val cameraId = manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == desiredLens
            } ?: manager.cameraIdList.firstOrNull()

            if (cameraId == null) {
                isOpening = false
                onError("No camera found on this device")
                return
            }

            manager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    isOpening = false
                    startPreviewSession(camera, handler)
                }

                override fun onDisconnected(camera: CameraDevice) {
                    isOpening = false
                    camera.close()
                    if (cameraDevice === camera) cameraDevice = null
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    isOpening = false
                    camera.close()
                    if (cameraDevice === camera) cameraDevice = null
                    onError("Camera error code $error")
                }
            }, handler)
        } catch (e: SecurityException) {
            isOpening = false
            onError("Camera permission required")
        } catch (e: Exception) {
            isOpening = false
            onError(e.message ?: "Failed to open camera")
        }
    }

    @Suppress("DEPRECATION")
    private fun startPreviewSession(camera: CameraDevice, handler: Handler) {
        val surface = previewSurface ?: return
        try {
            val builder = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(surface)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO)
            }
            camera.createCaptureSession(
                listOf(surface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        captureSession = session
                        runCatching { session.setRepeatingRequest(builder.build(), null, handler) }
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        onError("Failed to configure live camera session")
                    }
                },
                handler
            )
        } catch (e: Exception) {
            onError(e.message ?: "Camera preview error")
        }
    }

    private fun closeCameraOnly() {
        runCatching { captureSession?.close() }
        captureSession = null
        runCatching { cameraDevice?.close() }
        cameraDevice = null
        isOpening = false
    }

    fun release() {
        closeCameraOnly()
        activeFacingFront = null
        previewSurface?.release()
        previewSurface = null
        surfaceTexture?.release()
        surfaceTexture = null
        bgThread?.quitSafely()
        bgThread = null
        bgHandler = null
        if (oesTextureId != 0) {
            GLES30.glDeleteTextures(1, intArrayOf(oesTextureId), 0)
            oesTextureId = 0
        }
    }
}

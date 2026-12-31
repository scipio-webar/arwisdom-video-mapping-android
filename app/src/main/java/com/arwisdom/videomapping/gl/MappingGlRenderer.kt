package com.arwisdom.videomapping.gl

import android.content.Context
import android.opengl.GLES11Ext
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import com.arwisdom.videomapping.math.HomographyMath
import com.arwisdom.videomapping.model.BlendMode
import com.arwisdom.videomapping.model.GeneratorType
import com.arwisdom.videomapping.model.MappingSurface
import com.arwisdom.videomapping.model.SurfaceType
import com.arwisdom.videomapping.video.AnimatedGifTexture
import com.arwisdom.videomapping.video.VideoSurfacePlayer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

data class RenderSnapshot(
    val surfaces: List<MappingSurface> = emptyList(),
    val playing: Boolean = true,
    val testGridGlobal: Boolean = false
)

/**
 * OpenGL ES 3.0 Video Mapping Renderer supporting:
 * - Exact 3x3 inverse homography perspective warping for Quad & Circle surfaces
 * - 2x2..4x4 Mesh grid warping for curved projection surfaces
 * - Triangle & ear-clipped Blackout Mask polygons
 * - Hardware-accelerated up to 4K MP4 & AVI video textures (GL_TEXTURE_EXTERNAL_OES)
 * - Animated GIF & static image textures (GL_TEXTURE_2D)
 * - Real-time GLSL procedural shaders (Calibration Grid, Facade Beams, Liquid Aurora)
 */
class MappingGlRenderer(
    private val context: Context,
    private val onVideoError: (String) -> Unit = {}
) : GLSurfaceView.Renderer {

    private val snapshotRef = AtomicReference(RenderSnapshot())
    private val videoPlayers = ConcurrentHashMap<String, VideoSurfacePlayer>()
    private val gifTextures = ConcurrentHashMap<String, AnimatedGifTexture>()

    private var videoProgram = 0
    private var imageProgram = 0
    private var procProgram = 0
    private var startTimeNs = System.nanoTime()
    private var animTimeSec = 0f
    private var lastFrameNs = System.nanoTime()

    private var posBuffer: FloatBuffer = allocateFloatBuffer(1024)
    private var uvBuffer: FloatBuffer = allocateFloatBuffer(1024)

    fun updateSnapshot(snapshot: RenderSnapshot) {
        snapshotRef.set(snapshot)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.015f, 0.015f, 0.02f, 1f)
        videoProgram = createProgram(VS_SRC, FS_VIDEO_SRC)
        imageProgram = createProgram(VS_SRC, FS_IMAGE_SRC)
        procProgram = createProgram(VS_SRC, FS_PROC_SRC)
        startTimeNs = System.nanoTime()
        lastFrameNs = startTimeNs
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.1f)
        lastFrameNs = now

        val snap = snapshotRef.get()
        if (snap.playing) animTimeSec += dt

        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)

        // Release ExoPlayers & GIF textures for deleted or switched surfaces
        val activeVideoIds = snap.surfaces.filter { it.videoUri != null && !it.isImageOrGif && it.type != SurfaceType.MASK }.map { it.id }.toSet()
        for (id in videoPlayers.keys.toList()) {
            if (id !in activeVideoIds) videoPlayers.remove(id)?.release()
        }
        val activeGifIds = snap.surfaces.filter { it.videoUri != null && it.isImageOrGif && it.type != SurfaceType.MASK }.map { it.id }.toSet()
        for (id in gifTextures.keys.toList()) {
            if (id !in activeGifIds) gifTextures.remove(id)?.release()
        }

        for (s in snap.surfaces) {
            if (!s.visible) continue

            GLES30.glEnable(GLES30.GL_BLEND)
            when (s.blendMode) {
                BlendMode.ADDITIVE -> GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
                BlendMode.NORMAL -> GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
            }

            val mediaUri = s.videoUri
            val useVideo = !snap.testGridGlobal && s.type != SurfaceType.MASK && mediaUri != null && !s.isImageOrGif
            val useGif = !snap.testGridGlobal && s.type != SurfaceType.MASK && mediaUri != null && s.isImageOrGif

            val player = if (useVideo && mediaUri != null) {
                val vp = videoPlayers.getOrPut(s.id) {
                    VideoSurfacePlayer(context, onVideoError).also { it.initGlTexture() }
                }
                vp.bindVideo(mediaUri, snap.playing, s.muted, s.playbackSpeed)
                vp.updateTexImageIfReady()
                vp
            } else null

            val gifTex = if (useGif && mediaUri != null) {
                val gt = gifTextures.getOrPut(s.id) {
                    AnimatedGifTexture(context, onVideoError).also { it.initGlTexture() }
                }
                gt.bindMedia(mediaUri, snap.playing)
                if (gt.uploadFrameIfReady(snap.playing)) gt else null
            } else null

            val prog = when {
                player != null -> videoProgram
                gifTex != null -> imageProgram
                else -> procProgram
            }
            GLES30.glUseProgram(prog)

            val geom = buildGeometry(s)
            if (geom.vertexCount == 0) continue

            ensureCapacity(geom.positions.size)
            posBuffer.clear(); posBuffer.put(geom.positions); posBuffer.position(0)
            uvBuffer.clear(); uvBuffer.put(geom.uvs); uvBuffer.position(0)

            val aPos = GLES30.glGetAttribLocation(prog, "aPos")
            val aUv = GLES30.glGetAttribLocation(prog, "aUv")
            GLES30.glEnableVertexAttribArray(aPos)
            GLES30.glVertexAttribPointer(aPos, 2, GLES30.GL_FLOAT, false, 0, posBuffer)
            GLES30.glEnableVertexAttribArray(aUv)
            GLES30.glVertexAttribPointer(aUv, 2, GLES30.GL_FLOAT, false, 0, uvBuffer)

            GLES30.glUniform1i(GLES30.glGetUniformLocation(prog, "uMode"), geom.mode)
            GLES30.glUniformMatrix3fv(GLES30.glGetUniformLocation(prog, "uInvH"), 1, false, geom.invH, 0)
            GLES30.glUniform1f(GLES30.glGetUniformLocation(prog, "uOpacity"), s.opacity)
            GLES30.glUniform4f(
                GLES30.glGetUniformLocation(prog, "uFeather"),
                s.feather.top, s.feather.right, s.feather.bottom, s.feather.left
            )
            GLES30.glUniform2f(GLES30.glGetUniformLocation(prog, "uFlip"), if (s.flipX) 1f else 0f, if (s.flipY) 1f else 0f)
            GLES30.glUniform1f(GLES30.glGetUniformLocation(prog, "uUvRot"), s.rotationDeg.toFloat())
            GLES30.glUniform1f(GLES30.glGetUniformLocation(prog, "uBrightness"), s.brightness)
            GLES30.glUniform1f(GLES30.glGetUniformLocation(prog, "uContrast"), s.contrast)

            when {
                player != null -> {
                    GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
                    GLES30.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, player.oesTextureId)
                    GLES30.glUniform1i(GLES30.glGetUniformLocation(prog, "uVideoTex"), 0)
                    GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(prog, "uStMatrix"), 1, false, player.stMatrix, 0)
                }
                gifTex != null -> {
                    GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
                    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, gifTex.textureId)
                    GLES30.glUniform1i(GLES30.glGetUniformLocation(prog, "uImageTex"), 0)
                }
                else -> {
                    val genIndex = when {
                        s.type == SurfaceType.MASK -> 3
                        snap.testGridGlobal -> 0
                        s.generator == GeneratorType.CALIBRATION_GRID -> 0
                        s.generator == GeneratorType.FACADE_BEAMS -> 1
                        else -> 2
                    }
                    GLES30.glUniform1i(GLES30.glGetUniformLocation(prog, "uGenType"), genIndex)
                    GLES30.glUniform1f(GLES30.glGetUniformLocation(prog, "uTime"), animTimeSec)
                }
            }

            GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, geom.vertexCount)
            GLES30.glDisableVertexAttribArray(aPos)
            GLES30.glDisableVertexAttribArray(aUv)
        }
    }

    fun releaseAllPlayers() {
        for (id in videoPlayers.keys.toList()) videoPlayers.remove(id)?.release()
        for (id in gifTextures.keys.toList()) gifTextures.remove(id)?.release()
    }

    private data class Geometry(
        val positions: FloatArray,
        val uvs: FloatArray,
        val vertexCount: Int,
        val mode: Int,
        val invH: FloatArray
    )

    private fun buildGeometry(s: MappingSurface): Geometry {
        val identity = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        return when {
            s.type == SurfaceType.QUAD && s.meshCols == 1 && s.meshRows == 1 && s.points.size >= 4 -> {
                val p0 = s.points[0]; val p1 = s.points[1]; val p2 = s.points[2]; val p3 = s.points[3]
                val invH = HomographyMath.invert3x3RowMajorToColMajor(
                    HomographyMath.computeUnitToQuadHomography(p0, p1, p2, p3)
                )
                Geometry(
                    positions = floatArrayOf(p0.x, p0.y, p1.x, p1.y, p2.x, p2.y, p0.x, p0.y, p2.x, p2.y, p3.x, p3.y),
                    uvs = floatArrayOf(0f, 0f, 1f, 0f, 1f, 1f, 0f, 0f, 1f, 1f, 0f, 1f),
                    vertexCount = 6,
                    mode = 0,
                    invH = invH
                )
            }
            s.type == SurfaceType.QUAD && s.points.size >= (s.meshCols + 1) * (s.meshRows + 1) -> {
                val cols = s.meshCols; val rows = s.meshRows; val stride = cols + 1
                val pos = FloatArray(cols * rows * 12)
                val uv = FloatArray(cols * rows * 12)
                var pi = 0
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val p00 = s.points[r * stride + c]
                        val p10 = s.points[r * stride + c + 1]
                        val p11 = s.points[(r + 1) * stride + c + 1]
                        val p01 = s.points[(r + 1) * stride + c]
                        val u0 = c.toFloat() / cols; val u1 = (c + 1).toFloat() / cols
                        val v0 = r.toFloat() / rows; val v1 = (r + 1).toFloat() / rows
                        pos[pi] = p00.x; uv[pi++] = u0
                        pos[pi] = p00.y; uv[pi++] = v0
                        pos[pi] = p10.x; uv[pi++] = u1
                        pos[pi] = p10.y; uv[pi++] = v0
                        pos[pi] = p11.x; uv[pi++] = u1
                        pos[pi] = p11.y; uv[pi++] = v1
                        pos[pi] = p00.x; uv[pi++] = u0
                        pos[pi] = p00.y; uv[pi++] = v0
                        pos[pi] = p11.x; uv[pi++] = u1
                        pos[pi] = p11.y; uv[pi++] = v1
                        pos[pi] = p01.x; uv[pi++] = u0
                        pos[pi] = p01.y; uv[pi++] = v1
                    }
                }
                Geometry(pos, uv, cols * rows * 6, 1, identity)
            }
            s.type == SurfaceType.CIRCLE && s.points.size >= 4 -> {
                val p0 = s.points[0]; val p1 = s.points[1]; val p2 = s.points[2]; val p3 = s.points[3]
                val invH = HomographyMath.invert3x3RowMajorToColMajor(
                    HomographyMath.computeUnitToQuadHomography(p0, p1, p2, p3)
                )
                Geometry(
                    positions = floatArrayOf(p0.x, p0.y, p1.x, p1.y, p2.x, p2.y, p0.x, p0.y, p2.x, p2.y, p3.x, p3.y),
                    uvs = floatArrayOf(0f, 0f, 1f, 0f, 1f, 1f, 0f, 0f, 1f, 1f, 0f, 1f),
                    vertexCount = 6,
                    mode = 2,
                    invH = invH
                )
            }
            s.type == SurfaceType.TRIANGLE && s.points.size >= 3 -> {
                val p0 = s.points[0]; val p1 = s.points[1]; val p2 = s.points[2]
                Geometry(
                    positions = floatArrayOf(p0.x, p0.y, p1.x, p1.y, p2.x, p2.y),
                    uvs = floatArrayOf(0.5f, 0f, 1f, 1f, 0f, 1f),
                    vertexCount = 3,
                    mode = 1,
                    invH = identity
                )
            }
            s.type == SurfaceType.MASK && s.points.size >= 3 -> {
                val tris = HomographyMath.triangulatePolygon(s.points)
                val pos = FloatArray(tris.size * 2)
                val uv = FloatArray(tris.size * 2)
                for (i in tris.indices) {
                    val p = s.points[tris[i]]
                    pos[i * 2] = p.x
                    pos[i * 2 + 1] = p.y
                }
                Geometry(pos, uv, tris.size, 3, identity)
            }
            else -> Geometry(FloatArray(0), FloatArray(0), 0, 0, identity)
        }
    }

    private fun ensureCapacity(floatCount: Int) {
        if (posBuffer.capacity() < floatCount) {
            posBuffer = allocateFloatBuffer(floatCount * 2)
            uvBuffer = allocateFloatBuffer(floatCount * 2)
        }
    }

    private fun allocateFloatBuffer(size: Int): FloatBuffer =
        ByteBuffer.allocateDirect(size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()

    private fun createProgram(vs: String, fs: String): Int {
        val vShader = compileShader(GLES30.GL_VERTEX_SHADER, vs)
        val fShader = compileShader(GLES30.GL_FRAGMENT_SHADER, fs)
        return GLES30.glCreateProgram().also { prog ->
            GLES30.glAttachShader(prog, vShader)
            GLES30.glAttachShader(prog, fShader)
            GLES30.glLinkProgram(prog)
        }
    }

    private fun compileShader(type: Int, src: String): Int =
        GLES30.glCreateShader(type).also { s ->
            GLES30.glShaderSource(s, src)
            GLES30.glCompileShader(s)
        }

    companion object {
        private const val VS_SRC = """#version 300 es
            in vec2 aPos;
            in vec2 aUv;
            out vec2 vNormPos;
            out vec2 vUv;
            void main() {
                vNormPos = aPos;
                vUv = aUv;
                vec2 clip = aPos * 2.0 - 1.0;
                gl_Position = vec4(clip.x, -clip.y, 0.0, 1.0);
            }
        """

        private const val COMMON_UV_FN = """
            vec2 computeMappedUv(vec2 normPos, vec2 meshUv, int mode, mat3 invH) {
                if (mode == 0 || mode == 2) {
                    vec3 p = invH * vec3(normPos, 1.0);
                    return p.xy / p.z;
                }
                return meshUv;
            }
            float computeEdgeAlpha(vec2 uv, int mode, vec4 feather) {
                if (mode == 2) {
                    float d = length((uv - 0.5) * 2.0);
                    float soft = max(0.01, feather.x);
                    return 1.0 - smoothstep(1.0 - soft, 1.0, d);
                }
                float a = 1.0;
                if (feather.w > 0.001) a *= smoothstep(0.0, feather.w, uv.x);
                if (feather.y > 0.001) a *= smoothstep(0.0, feather.y, 1.0 - uv.x);
                if (feather.x > 0.001) a *= smoothstep(0.0, feather.x, uv.y);
                if (feather.z > 0.001) a *= smoothstep(0.0, feather.z, 1.0 - uv.y);
                return a;
            }
            vec2 transformUv(vec2 uv, vec2 flip, float rotDeg) {
                vec2 s = uv;
                if (flip.x > 0.5) s.x = 1.0 - s.x;
                if (flip.y > 0.5) s.y = 1.0 - s.y;
                if (rotDeg > 45.0 && rotDeg < 135.0) s = vec2(1.0 - s.y, s.x);
                else if (rotDeg >= 135.0 && rotDeg < 225.0) s = vec2(1.0 - s.x, 1.0 - s.y);
                else if (rotDeg >= 225.0) s = vec2(s.y, 1.0 - s.x);
                return s;
            }
        """

        private const val FS_VIDEO_SRC = """#version 300 es
            #extension GL_OES_EGL_image_external_essl3 : require
            precision highp float;
            uniform samplerExternalOES uVideoTex;
            uniform mat4 uStMatrix;
            uniform int uMode;
            uniform mat3 uInvH;
            uniform float uOpacity;
            uniform vec4 uFeather;
            uniform vec2 uFlip;
            uniform float uUvRot;
            uniform float uBrightness;
            uniform float uContrast;
            in vec2 vNormPos;
            in vec2 vUv;
            out vec4 fragColor;
            $COMMON_UV_FN
            void main() {
                vec2 uv = computeMappedUv(vNormPos, vUv, uMode, uInvH);
                float edgeAlpha = computeEdgeAlpha(uv, uMode, uFeather);
                if (edgeAlpha <= 0.001) discard;
                vec2 tuv = transformUv(uv, uFlip, uUvRot);
                // SurfaceTexture uses OpenGL bottom-left origin; flip Y before applying stMatrix
                vec4 stUv = uStMatrix * vec4(tuv.x, 1.0 - tuv.y, 0.0, 1.0);
                vec4 tex = texture(uVideoTex, clamp(stUv.xy, 0.0, 1.0));
                vec3 col = ((tex.rgb - 0.5) * uContrast + 0.5) * uBrightness;
                fragColor = vec4(clamp(col, 0.0, 1.0), tex.a * uOpacity * edgeAlpha);
            }
        """

        private const val FS_IMAGE_SRC = """#version 300 es
            precision highp float;
            uniform sampler2D uImageTex;
            uniform int uMode;
            uniform mat3 uInvH;
            uniform float uOpacity;
            uniform vec4 uFeather;
            uniform vec2 uFlip;
            uniform float uUvRot;
            uniform float uBrightness;
            uniform float uContrast;
            in vec2 vNormPos;
            in vec2 vUv;
            out vec4 fragColor;
            $COMMON_UV_FN
            void main() {
                vec2 uv = computeMappedUv(vNormPos, vUv, uMode, uInvH);
                float edgeAlpha = computeEdgeAlpha(uv, uMode, uFeather);
                if (edgeAlpha <= 0.001) discard;
                vec2 tuv = transformUv(uv, uFlip, uUvRot);
                vec4 tex = texture(uImageTex, clamp(tuv, 0.0, 1.0));
                vec3 col = ((tex.rgb - 0.5) * uContrast + 0.5) * uBrightness;
                fragColor = vec4(clamp(col, 0.0, 1.0), tex.a * uOpacity * edgeAlpha);
            }
        """

        private const val FS_PROC_SRC = """#version 300 es
            precision highp float;
            uniform int uMode;
            uniform int uGenType;
            uniform float uTime;
            uniform mat3 uInvH;
            uniform float uOpacity;
            uniform vec4 uFeather;
            uniform vec2 uFlip;
            uniform float uUvRot;
            uniform float uBrightness;
            uniform float uContrast;
            in vec2 vNormPos;
            in vec2 vUv;
            out vec4 fragColor;
            $COMMON_UV_FN
            void main() {
                if (uMode == 3 || uGenType == 3) {
                    fragColor = vec4(0.0, 0.0, 0.0, uOpacity);
                    return;
                }
                vec2 uv = computeMappedUv(vNormPos, vUv, uMode, uInvH);
                float edgeAlpha = computeEdgeAlpha(uv, uMode, uFeather);
                if (edgeAlpha <= 0.001) discard;
                vec2 p = transformUv(uv, uFlip, uUvRot);
                vec3 col = vec3(0.04, 0.05, 0.08);
                if (uGenType == 0) {
                    // Calibration Grid
                    vec2 g = abs(fract(p * 8.0 - 0.5) - 0.5) / 0.04;
                    float line = 1.0 - min(min(g.x, g.y), 1.0);
                    float border = (p.x < 0.02 || p.x > 0.98 || p.y < 0.02 || p.y > 0.98) ? 1.0 : 0.0;
                    float diag = (abs(p.x - p.y) < 0.01 || abs(p.x + p.y - 1.0) < 0.01) ? 1.0 : 0.0;
                    float ring = abs(length(p - 0.5) - 0.34) < 0.012 ? 1.0 : 0.0;
                    col = vec3(0.05, 0.07, 0.11);
                    col = mix(col, vec3(0.35, 0.42, 0.55), line * 0.65);
                    col = mix(col, vec3(0.12, 0.36, 1.0), diag * 0.85);
                    col = mix(col, vec3(0.85, 0.98, 0.23), ring);
                    col = mix(col, vec3(1.0, 0.23, 0.11), border);
                } else if (uGenType == 1) {
                    // Facade Beams
                    float hBeam = exp(-abs(p.y - fract(uTime * 0.28)) * 18.0);
                    float vBeam = exp(-abs(p.x - fract(uTime * 0.19 + 0.35)) * 18.0);
                    float ribs = step(0.92, fract(p.y * 12.0)) * 0.18;
                    float frame = (p.x < 0.022 || p.x > 0.978 || p.y < 0.022 || p.y > 0.978) ? (0.55 + 0.45 * sin(uTime * 3.0)) : 0.0;
                    col = vec3(0.02, 0.05, 0.10) + vec3(0.18, 0.65, 1.0) * (hBeam + ribs)
                        + vec3(1.0, 0.32, 0.15) * vBeam * 0.85
                        + vec3(0.85, 0.98, 0.23) * frame;
                } else {
                    // Liquid Aurora
                    float w1 = sin(p.x * 5.0 + uTime * 1.1) * cos(p.y * 4.0 - uTime * 0.8);
                    float w2 = sin((p.x + p.y) * 6.0 - uTime * 1.4);
                    col = vec3(
                        0.15 + 0.45 * (0.5 + 0.5 * sin(w1 * 2.2 + 0.5)),
                        0.30 + 0.55 * (0.5 + 0.5 * cos(w2 * 2.0 + 1.4)),
                        0.45 + 0.50 * (0.5 + 0.5 * sin(w1 + w2 + 2.5))
                    );
                }
                col = ((col - 0.5) * uContrast + 0.5) * uBrightness;
                fragColor = vec4(clamp(col, 0.0, 1.0), uOpacity * edgeAlpha);
            }
        """
    }
}

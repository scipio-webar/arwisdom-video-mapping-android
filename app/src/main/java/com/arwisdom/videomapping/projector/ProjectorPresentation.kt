package com.arwisdom.videomapping.projector

import android.app.Presentation
import android.content.Context
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.Display
import android.view.WindowManager
import com.arwisdom.videomapping.gl.MappingGlRenderer
import com.arwisdom.videomapping.gl.RenderSnapshot

/**
 * Clean secondary-display Presentation for HDMI / USB-C projectors.
 * Renders the OpenGL ES mapped output without any UI handles or chrome,
 * while the user continues warping live on their Android phone or tablet screen.
 */
class ProjectorPresentation(
    outerContext: Context,
    display: Display
) : Presentation(outerContext, display) {

    private lateinit var glView: GLSurfaceView
    private val renderer = MappingGlRenderer(outerContext)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        glView = GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
        setContentView(glView)
    }

    fun updateSnapshot(snapshot: RenderSnapshot) {
        renderer.updateSnapshot(snapshot)
    }

    override fun onStop() {
        super.onStop()
        renderer.releaseAllPlayers()
    }
}

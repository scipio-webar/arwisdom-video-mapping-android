package com.arwisdom.videomapping

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.hardware.display.DisplayManager
import android.net.Uri
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.arwisdom.videomapping.audio.ShowAudioPlayer
import com.arwisdom.videomapping.cad.NormalizedRect
import com.arwisdom.videomapping.cad.StepModelParser
import com.arwisdom.videomapping.gl.MappingGlRenderer
import com.arwisdom.videomapping.math.HomographyMath
import com.arwisdom.videomapping.model.BgRemoveMode
import com.arwisdom.videomapping.model.BlendMode
import com.arwisdom.videomapping.model.GeneratorType
import com.arwisdom.videomapping.model.MappingSurface
import com.arwisdom.videomapping.model.SurfaceType
import com.arwisdom.videomapping.projector.ProjectorPresentation
import com.arwisdom.videomapping.viewmodel.MappingViewModel
import com.arwisdom.videomapping.viewmodel.StudioUiState
import kotlin.math.hypot

private val Citrus = Color(0xFFD9F93B)
private val Vermilion = Color(0xFFFF3B1D)
private val Cobalt = Color(0xFF1D5BFF)
private val Ink = Color(0xFF141413)
private val PanelBg = Color(0xFF1B1C20)
private val CardBg = Color(0xFF24262C)

class MainActivity : ComponentActivity() {

    private val viewModel: MappingViewModel by viewModels()
    private lateinit var glRenderer: MappingGlRenderer
    private lateinit var showAudioPlayer: ShowAudioPlayer
    private var presentation: ProjectorPresentation? = null
    private lateinit var displayManager: DisplayManager

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refreshExternalProjector()
        override fun onDisplayRemoved(displayId: Int) = refreshExternalProjector()
        override fun onDisplayChanged(displayId: Int) = refreshExternalProjector()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        glRenderer = MappingGlRenderer(applicationContext) { errorMsg ->
            viewModel.setStatusBanner("Media error: $errorMsg")
        }
        showAudioPlayer = ShowAudioPlayer(applicationContext) { errorMsg ->
            viewModel.setStatusBanner("Audio error: $errorMsg")
        }

        displayManager = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        displayManager.registerDisplayListener(displayListener, null)
        refreshExternalProjector()

        setContent {
            val state by viewModel.uiState.collectAsState()

            LaunchedEffect(state) {
                val snapshot = state.toRenderSnapshot()
                glRenderer.updateSnapshot(snapshot)
                presentation?.updateSnapshot(snapshot)
                showAudioPlayer.sync(
                    uriString = state.audioUri,
                    playing = state.playing,
                    volume = state.audioVolume,
                    muted = state.audioMuted
                )
            }

            LaunchedEffect(state.presentMode) {
                setSystemBarsVisible(!state.presentMode)
            }

            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Citrus,
                    onPrimary = Ink,
                    secondary = Cobalt,
                    background = Ink,
                    surface = PanelBg
                )
            ) {
                VideoMappingStudioScreen(
                    state = state,
                    viewModel = viewModel,
                    glRenderer = glRenderer
                )
            }
        }
    }

    private fun refreshExternalProjector() {
        val displays = displayManager.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
        val extDisplay = displays.firstOrNull()
        if (extDisplay != null && presentation == null) {
            presentation = ProjectorPresentation(this, extDisplay).apply {
                show()
                updateSnapshot(viewModel.uiState.value.toRenderSnapshot())
            }
            viewModel.setExternalProjectorConnected(true)
        } else if (extDisplay == null && presentation != null) {
            presentation?.dismiss()
            presentation = null
            viewModel.setExternalProjectorConnected(false)
        }
    }

    private fun setSystemBarsVisible(visible: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (visible) controller.show(WindowInsetsCompat.Type.systemBars())
        else controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onDestroy() {
        super.onDestroy()
        displayManager.unregisterDisplayListener(displayListener)
        presentation?.dismiss()
        presentation = null
        glRenderer.releaseAllPlayers()
        showAudioPlayer.release()
    }
}

@Composable
private fun VideoMappingStudioScreen(
    state: StudioUiState,
    viewModel: MappingViewModel,
    glRenderer: MappingGlRenderer
) {
    val context = LocalContext.current

    // SAF Picker supporting 4K MP4, AVI, Animated GIF, and images with persistable URI permission
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val name = queryDisplayName(context, uri) ?: "Media"
            val mime = context.contentResolver.getType(uri).orEmpty()
            val isImageOrGif = mime.startsWith("image/") ||
                name.endsWith(".gif", ignoreCase = true) ||
                name.endsWith(".png", ignoreCase = true) ||
                name.endsWith(".jpg", ignoreCase = true) ||
                name.endsWith(".jpeg", ignoreCase = true) ||
                name.endsWith(".webp", ignoreCase = true)
            viewModel.assignVideoToSelected(uri.toString(), name, isImageOrGif = isImageOrGif)
        }
    }

    // SAF Picker for Show Audio Track (MP3 / WAV)
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val name = queryDisplayName(context, uri) ?: "Audio Track"
            viewModel.assignAudioTrack(uri.toString(), name)
        }
    }

    // Export JSON project
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.exportProjectJson().toByteArray(Charsets.UTF_8))
                }
                viewModel.setStatusBanner("Project saved to JSON")
            }.onFailure {
                viewModel.setStatusBanner("Save failed: ${it.message}")
            }
        }
    }

    // Import JSON project
    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (text != null) viewModel.importProjectJson(text)
            }.onFailure {
                viewModel.setStatusBanner("Load failed: ${it.message}")
            }
        }
    }

    // SAF Picker for Stage Blueprint (.stp / .step 3D CAD OR .jpg / .png photo) -> Auto-Fit to Screen
    val blueprintPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val name = queryDisplayName(context, uri) ?: "Blueprint"
            val isStep = name.endsWith(".stp", ignoreCase = true) ||
                name.endsWith(".step", ignoreCase = true)
            runCatching {
                if (isStep) {
                    val stepText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    val guide = stepText?.let { StepModelParser.parseToGuideBitmap(it, 1280, 720) }
                    if (guide != null) {
                        viewModel.applyFittedReferenceGuide(
                            bitmap = guide.bitmap,
                            name = name,
                            bounds = guide.normalizedBounds,
                            meshGrid = 6,
                            cadPointCount = guide.pointCount
                        )
                    } else {
                        viewModel.setStatusBanner("Could not extract 3D points from STEP file")
                    }
                } else {
                    val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    if (bmp != null) {
                        // Compute aspect-correct normalized bounding rect matching ContentScale.Fit on 16:9 stage
                        val stageAspect = 16f / 9f
                        val imgAspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                        val normW: Float
                        val normH: Float
                        if (imgAspect > stageAspect) {
                            normW = 0.92f
                            normH = (0.92f * (stageAspect / imgAspect)).coerceIn(0.15f, 0.92f)
                        } else {
                            normH = 0.92f
                            normW = (0.92f * (imgAspect / stageAspect)).coerceIn(0.15f, 0.92f)
                        }
                        val left = (1f - normW) * 0.5f
                        val top = (1f - normH) * 0.5f
                        viewModel.applyFittedReferenceGuide(
                            bitmap = bmp,
                            name = name,
                            bounds = NormalizedRect(left, top, left + normW, top + normH),
                            meshGrid = 6
                        )
                    } else {
                        viewModel.setStatusBanner("Could not decode JPG/PNG blueprint image")
                    }
                }
            }.onFailure {
                viewModel.setStatusBanner("Blueprint import error: ${it.message}")
            }
        }
    }

    var pendingCameraFront by remember { mutableStateOf(false) }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.assignLiveCameraToSelected(facingFront = pendingCameraFront)
        } else {
            viewModel.setStatusBanner("Camera permission denied")
        }
    }

    fun launchLiveCamera(facingFront: Boolean = false) {
        pendingCameraFront = facingFront
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.assignLiveCameraToSelected(facingFront = facingFront)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchVideoPicker() {
        videoPickerLauncher.launch(
            arrayOf("video/mp4", "video/x-msvideo", "video/avi", "video/*", "image/gif", "image/*")
        )
    }

    fun launchAudioPicker() {
        audioPickerLauncher.launch(
            arrayOf("audio/mpeg", "audio/wav", "audio/x-wav", "audio/vnd.wave", "audio/*")
        )
    }

    fun launchBlueprintPicker() {
        blueprintPickerLauncher.launch(
            arrayOf("image/jpeg", "image/png", "image/webp", "application/octet-stream", "text/plain", "*/*")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (!state.presentMode) {
            TopStudioToolbar(
                state = state,
                viewModel = viewModel,
                onPickVideo = ::launchVideoPicker,
                onPickAudio = ::launchAudioPicker,
                onPickBlueprint = ::launchBlueprintPicker,
                onPickLiveCamera = { launchLiveCamera(false) },
                onExportJson = { exportJsonLauncher.launch("arwisdom-mapping-project.json") },
                onImportJson = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) }
            )
        }

        val isPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT

        val stageContent: @Composable (Modifier) -> Unit = { stageModifier ->
            // Main OpenGL ES 3.0 Projection Stage + Blueprint Guide + Interactive Touch Warp Overlay
            Box(
                modifier = stageModifier.background(Color.Black)
            ) {
                var stageSize by remember { mutableStateOf(IntSize(1, 1)) }
                var activeDragPoint by remember { mutableIntStateOf(-1) }
                var draggingSurface by remember { mutableStateOf(false) }

                AndroidView(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { stageSize = it },
                    factory = { ctx ->
                        GLSurfaceView(ctx).apply {
                            setEGLContextClientVersion(3)
                            setRenderer(glRenderer)
                            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                        }
                    }
                )

                // Translucent Auto-Fitted .STP / .JPG Blueprint Overlay (hidden in Output / HDMI mode)
                if (!state.presentMode && state.showReferenceGuide && state.referenceGuideBitmap != null) {
                    Image(
                        bitmap = state.referenceGuideBitmap.asImageBitmap(),
                        contentDescription = "Stage Blueprint",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(state.referenceGuideOpacity)
                    )
                }

                // Interactive Vector Handle Overlay (hidden in Present / Output mode)
                if (!state.presentMode) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(state.surfaces, state.selectedId, stageSize) {
                                detectTapGestures(
                                    onTap = { offset ->
                                        val nx = offset.x / stageSize.width.coerceAtLeast(1)
                                        val ny = offset.y / stageSize.height.coerceAtLeast(1)
                                        val hit = findTopSurfaceAt(nx, ny, state.surfaces)
                                        viewModel.selectSurface(hit?.id, -1)
                                    },
                                    onDoubleTap = { offset ->
                                        val nx = offset.x / stageSize.width.coerceAtLeast(1)
                                        val ny = offset.y / stageSize.height.coerceAtLeast(1)
                                        viewModel.insertVertexOnNearestEdge(nx, ny)
                                    }
                                )
                            }
                            .pointerInput(state.surfaces, state.selectedId, stageSize) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        val w = stageSize.width.coerceAtLeast(1).toFloat()
                                        val h = stageSize.height.coerceAtLeast(1).toFloat()
                                        val nx = start.x / w
                                        val ny = start.y / h

                                        val cur = state.selectedSurface
                                        val ptIdx = if (cur != null && !cur.locked && cur.visible) {
                                            findClosestHandle(start, cur, w, h)
                                        } else -1

                                        if (ptIdx != -1) {
                                            activeDragPoint = ptIdx
                                            draggingSurface = false
                                            viewModel.selectSurface(cur!!.id, ptIdx)
                                        } else {
                                            val hit = findTopSurfaceAt(nx, ny, state.surfaces)
                                            if (hit != null && !hit.locked) {
                                                viewModel.selectSurface(hit.id, -1)
                                                activeDragPoint = -1
                                                draggingSurface = true
                                            } else {
                                                activeDragPoint = -1
                                                draggingSurface = false
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        activeDragPoint = -1
                                        draggingSurface = false
                                    },
                                    onDragCancel = {
                                        activeDragPoint = -1
                                        draggingSurface = false
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val w = stageSize.width.coerceAtLeast(1).toFloat()
                                        val h = stageSize.height.coerceAtLeast(1).toFloat()
                                        val cur = viewModel.uiState.value.selectedSurface ?: return@detectDragGestures
                                        if (activeDragPoint != -1) {
                                            val nx = change.position.x / w
                                            val ny = change.position.y / h
                                            viewModel.movePoint(cur.id, activeDragPoint, nx, ny)
                                        } else if (draggingSurface) {
                                            viewModel.translateSurface(cur.id, dragAmount.x / w, dragAmount.y / h)
                                        }
                                    }
                                )
                            }
                    ) {
                        val w = size.width
                        val h = size.height

                        // Toggleable Full-Stage Alignment Grid & Center Crosshair (auto-hidden in Output / HDMI mode)
                        if (state.showStageGrid) {
                            val cols = 16
                            val rows = 9
                            val minorColor = Color(0xFF38BDF8).copy(alpha = 0.22f)
                            val majorColor = Citrus.copy(alpha = 0.45f)
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))

                            for (c in 1 until cols) {
                                val x = w * (c.toFloat() / cols)
                                val isCenter = c == cols / 2
                                drawLine(
                                    color = if (isCenter) majorColor else minorColor,
                                    start = Offset(x, 0f),
                                    end = Offset(x, h),
                                    strokeWidth = if (isCenter) 2f else 1f,
                                    pathEffect = if (isCenter) dashEffect else null
                                )
                            }
                            for (r in 1 until rows) {
                                val y = h * (r.toFloat() / rows)
                                val isCenter = r == rows / 2
                                drawLine(
                                    color = if (isCenter) majorColor else minorColor,
                                    start = Offset(0f, y),
                                    end = Offset(w, y),
                                    strokeWidth = if (isCenter) 2f else 1f,
                                    pathEffect = if (isCenter) dashEffect else null
                                )
                            }
                            // Center bullseye target
                            drawCircle(
                                color = majorColor,
                                radius = 16f,
                                center = Offset(w * 0.5f, h * 0.5f),
                                style = Stroke(1.5f)
                            )
                            // 5% projector safe-area border
                            val insetX = w * 0.05f
                            val insetY = h * 0.05f
                            val safePath = Path().apply {
                                moveTo(insetX, insetY)
                                lineTo(w - insetX, insetY)
                                lineTo(w - insetX, h - insetY)
                                lineTo(insetX, h - insetY)
                                close()
                            }
                            drawPath(safePath, Color.White.copy(alpha = 0.18f), style = Stroke(1.2f, pathEffect = dashEffect))
                        }

                        for (s in state.surfaces) {
                            if (!s.visible) continue
                            val isSelected = s.id == state.selectedId
                            val strokeColor = when {
                                s.type == SurfaceType.MASK && isSelected -> Vermilion
                                s.type == SurfaceType.MASK -> Vermilion.copy(alpha = 0.5f)
                                isSelected -> Citrus
                                else -> Color.White.copy(alpha = 0.3f)
                            }
                            val strokeWidth = if (isSelected) 3f else 1.5f

                            if (s.type == SurfaceType.QUAD && (s.meshCols > 1 || s.meshRows > 1)) {
                                val stride = s.meshCols + 1
                                for (r in 0..s.meshRows) {
                                    val path = Path()
                                    for (c in 0..s.meshCols) {
                                        val pt = s.points[r * stride + c]
                                        if (c == 0) path.moveTo(pt.x * w, pt.y * h) else path.lineTo(pt.x * w, pt.y * h)
                                    }
                                    drawPath(path, strokeColor, style = Stroke(strokeWidth))
                                }
                                for (c in 0..s.meshCols) {
                                    val path = Path()
                                    for (r in 0..s.meshRows) {
                                        val pt = s.points[r * stride + c]
                                        if (r == 0) path.moveTo(pt.x * w, pt.y * h) else path.lineTo(pt.x * w, pt.y * h)
                                    }
                                    drawPath(path, strokeColor, style = Stroke(strokeWidth))
                                }
                            } else if (s.points.size >= 3) {
                                val path = Path()
                                s.points.forEachIndexed { idx, pt ->
                                    if (idx == 0) path.moveTo(pt.x * w, pt.y * h) else path.lineTo(pt.x * w, pt.y * h)
                                }
                                path.close()
                                val effect = if (s.type == SurfaceType.MASK) PathEffect.dashPathEffect(floatArrayOf(12f, 8f)) else null
                                drawPath(path, strokeColor, style = Stroke(strokeWidth, pathEffect = effect))
                            }

                            if (isSelected && !s.locked) {
                                s.points.forEachIndexed { idx, pt ->
                                    val center = Offset(pt.x * w, pt.y * h)
                                    val isActive = idx == state.selectedPointIdx
                                    val radius = if (isActive) 15f else 11f
                                    drawCircle(color = if (isActive) Vermilion else Ink, radius = radius, center = center)
                                    drawCircle(color = if (isActive) Color.White else strokeColor, radius = radius, center = center, style = Stroke(3f))
                                }
                            }
                        }
                    }
                } else {
                    // Subtle Exit Present Mode pill in top-right corner
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                            .clickable { viewModel.setPresentMode(false) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Exit", tint = Citrus, modifier = Modifier.size(14.dp))
                            Text("EXIT OUTPUT", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Floating Status Toast Banner
                state.statusBanner?.let { msg ->
                    if (!state.presentMode) {
                        Surface(
                            color = Ink.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 12.dp)
                                .border(1.dp, Citrus.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                                .clickable { viewModel.setStatusBanner(null) }
                        ) {
                            Text(
                                text = msg,
                                color = Citrus,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        if (isPortrait) {
            Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                stageContent(Modifier.weight(1f).fillMaxWidth())
                if (!state.presentMode && state.inspectorOpen) {
                    InspectorSidebar(
                        state = state,
                        viewModel = viewModel,
                        onPickVideo = ::launchVideoPicker,
                        onPickAudio = ::launchAudioPicker,
                        onPickBlueprint = ::launchBlueprintPicker,
                        onPickLiveCamera = ::launchLiveCamera,
                        modifier = Modifier.fillMaxWidth().height(290.dp)
                    )
                }
            }
        } else {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                stageContent(Modifier.weight(1f).fillMaxHeight())
                if (!state.presentMode && state.inspectorOpen) {
                    InspectorSidebar(
                        state = state,
                        viewModel = viewModel,
                        onPickVideo = ::launchVideoPicker,
                        onPickAudio = ::launchAudioPicker,
                        onPickBlueprint = ::launchBlueprintPicker,
                        onPickLiveCamera = ::launchLiveCamera,
                        modifier = Modifier.width(272.dp).fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun TopStudioToolbar(
    state: StudioUiState,
    viewModel: MappingViewModel,
    onPickVideo: () -> Unit,
    onPickAudio: () -> Unit,
    onPickBlueprint: () -> Unit,
    onPickLiveCamera: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PanelBg)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(color = Cobalt, shape = RoundedCornerShape(6.dp)) {
            Text(
                text = "ARWISDOM PREMIUM",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }

        if (state.externalProjectorConnected) {
            Surface(color = Citrus, shape = RoundedCornerShape(6.dp)) {
                Text(
                    text = "HDMI LIVE",
                    color = Ink,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                )
            }
        }

        ToolbarChip("+ Quad", onClick = { viewModel.addSurface(SurfaceType.QUAD) })
        ToolbarChip("+ 9:16", onClick = { viewModel.addPortraitQuad() })
        ToolbarChip("+ Cone", onClick = { viewModel.addConeMesh() })
        ToolbarChip("+ Sphere", onClick = { viewModel.addSphereMesh() })
        ToolbarChip("+ Poly", onClick = { viewModel.addSurface(SurfaceType.POLYGON) })
        ToolbarChip("+ Tri", onClick = { viewModel.addSurface(SurfaceType.TRIANGLE) })
        ToolbarChip("+ Circle", onClick = { viewModel.addSurface(SurfaceType.CIRCLE) })
        ToolbarChip("+ Mask", onClick = { viewModel.addSurface(SurfaceType.MASK) })

        ToolbarChip(
            label = "STP/JPG",
            highlighted = state.referenceGuideBitmap != null,
            highlightColor = Citrus,
            icon = {
                Icon(
                    Icons.Default.Architecture,
                    null,
                    modifier = Modifier.size(14.dp),
                    tint = if (state.referenceGuideBitmap != null) Ink else Color.White
                )
            },
            onClick = onPickBlueprint
        )

        ToolbarChip(
            label = "MP4/AVI/GIF",
            highlighted = true,
            highlightColor = Cobalt,
            icon = { Icon(Icons.Default.VideoFile, null, modifier = Modifier.size(14.dp), tint = Color.White) },
            onClick = onPickVideo
        )

        val camActive = state.selectedSurface?.useLiveCamera == true
        ToolbarChip(
            label = "Live Cam",
            highlighted = camActive,
            highlightColor = Vermilion,
            icon = { Icon(Icons.Default.Videocam, null, modifier = Modifier.size(14.dp), tint = Color.White) },
            onClick = onPickLiveCamera
        )

        ToolbarChip(
            label = "MP3/WAV",
            highlighted = state.audioUri != null,
            highlightColor = Citrus,
            icon = {
                Icon(
                    Icons.Default.AudioFile,
                    null,
                    modifier = Modifier.size(14.dp),
                    tint = if (state.audioUri != null) Ink else Color.White
                )
            },
            onClick = onPickAudio
        )

        ToolbarChip(
            label = if (state.playing) "Pause" else "Play",
            icon = {
                Icon(
                    if (state.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                    null,
                    modifier = Modifier.size(14.dp)
                )
            },
            onClick = { viewModel.togglePlay() }
        )

        ToolbarChip(
            label = "Test Grid",
            highlighted = state.testGridGlobal,
            icon = { Icon(Icons.Default.GridOn, null, modifier = Modifier.size(14.dp)) },
            onClick = { viewModel.toggleTestGrid() }
        )

        ToolbarChip(
            label = "Stage Grid",
            highlighted = state.showStageGrid,
            onClick = { viewModel.toggleStageGrid() }
        )

        ToolbarChip(
            label = "Snap",
            highlighted = state.snapEnabled,
            onClick = { viewModel.toggleSnap() }
        )

        ToolbarChip(
            label = "Save",
            icon = { Icon(Icons.Default.Save, null, modifier = Modifier.size(14.dp)) },
            onClick = onExportJson
        )
        ToolbarChip(
            label = "Load",
            icon = { Icon(Icons.Default.UploadFile, null, modifier = Modifier.size(14.dp)) },
            onClick = onImportJson
        )

        ToolbarChip(
            label = "Inspector",
            highlighted = state.inspectorOpen,
            icon = { Icon(Icons.Default.Tune, null, modifier = Modifier.size(14.dp)) },
            onClick = { viewModel.toggleInspector() }
        )

        ToolbarChip(
            label = "Output",
            highlighted = true,
            highlightColor = Vermilion,
            icon = { Icon(Icons.Default.Fullscreen, null, modifier = Modifier.size(14.dp), tint = Color.White) },
            onClick = { viewModel.setPresentMode(true) }
        )
    }
}

@Composable
private fun ToolbarChip(
    label: String,
    highlighted: Boolean = false,
    highlightColor: Color = Citrus,
    icon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val bg = if (highlighted) highlightColor else CardBg
    val fg = if (highlighted && highlightColor == Citrus) Ink else Color.White
    Surface(
        color = bg,
        shape = RoundedCornerShape(7.dp),
        modifier = Modifier
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) icon()
            Text(label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun InspectorSidebar(
    state: StudioUiState,
    viewModel: MappingViewModel,
    onPickVideo: () -> Unit,
    onPickAudio: () -> Unit,
    onPickBlueprint: () -> Unit,
    onPickLiveCamera: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(PanelBg)
            .border(1.dp, Color.White.copy(alpha = 0.1f))
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Surfaces Layer List
        Text("SURFACES (${state.surfaces.size})", color = Citrus, fontSize = 11.sp, fontWeight = FontWeight.Black)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            state.surfaces.asReversed().forEach { s ->
                val active = s.id == state.selectedId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (active) Cobalt.copy(alpha = 0.35f) else CardBg, RoundedCornerShape(7.dp))
                        .border(1.dp, if (active) Citrus else Color.Transparent, RoundedCornerShape(7.dp))
                        .clickable { viewModel.selectSurface(s.id) }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.name,
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.moveLayer(s.id, 1) }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.KeyboardArrowUp, "Up", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { viewModel.moveLayer(s.id, -1) }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.KeyboardArrowDown, "Down", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { viewModel.toggleLock(s.id) }, modifier = Modifier.size(24.dp)) {
                        Icon(
                            if (s.locked) Icons.Default.Lock else Icons.Default.LockOpen,
                            "Lock",
                            tint = if (s.locked) Citrus else Color.Gray,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    IconButton(onClick = { viewModel.toggleVisibility(s.id) }, modifier = Modifier.size(24.dp)) {
                        Icon(
                            if (s.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            "Visibility",
                            tint = if (s.visible) Color.White else Color.Gray,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // Projector Calibration (Orientation, Size / Throw Distance, Mirror & Keystone)
        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("PROJECTOR (SIZE · ORIENT · DIST)", color = Citrus, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
            ToolbarChip("Reset") { viewModel.resetProjectorTransform() }
        }
        val pt = state.projectorTransform
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            listOf(0, 90, 180, 270).forEach { deg ->
                ToolbarChip(
                    label = "${deg}°",
                    highlighted = pt.rotationDeg == deg,
                    onClick = { viewModel.updateProjectorTransform { it.copy(rotationDeg = deg) } }
                )
            }
            ToolbarChip("Mirror H", highlighted = pt.mirrorH) {
                viewModel.updateProjectorTransform { it.copy(mirrorH = !it.mirrorH) }
            }
            ToolbarChip("Mirror V", highlighted = pt.mirrorV) {
                viewModel.updateProjectorTransform { it.copy(mirrorV = !it.mirrorV) }
            }
        }
        LabeledSlider("Size / Dist", pt.zoom, 0.25f..2.50f) { v ->
            viewModel.updateProjectorTransform { it.copy(zoom = v) }
        }
        LabeledSlider("Shift X", pt.offsetX, -0.50f..0.50f) { v ->
            viewModel.updateProjectorTransform { it.copy(offsetX = v) }
        }
        LabeledSlider("Shift Y", pt.offsetY, -0.50f..0.50f) { v ->
            viewModel.updateProjectorTransform { it.copy(offsetY = v) }
        }
        LabeledSlider("Keystone V", pt.keystoneV, -0.35f..0.35f) { v ->
            viewModel.updateProjectorTransform { it.copy(keystoneV = v) }
        }
        LabeledSlider("Keystone H", pt.keystoneH, -0.35f..0.35f) { v ->
            viewModel.updateProjectorTransform { it.copy(keystoneH = v) }
        }

        // Stage Blueprint (.STP CAD / .JPG Photo) Auto-Fit Guide
        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
        Text("STAGE BLUEPRINT (STP / JPG)", color = Citrus, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onPickBlueprint,
                colors = ButtonDefaults.buttonColors(containerColor = CardBg, contentColor = Color.White),
                modifier = Modifier.weight(1f).height(34.dp)
            ) {
                Icon(Icons.Default.Architecture, null, modifier = Modifier.size(14.dp), tint = Citrus)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = state.referenceGuideName ?: "Upload .STP / .JPG",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 11.sp
                )
            }
            if (state.referenceGuideBitmap != null) {
                IconButton(onClick = { viewModel.clearReferenceGuide() }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Close, "Clear Blueprint", tint = Vermilion, modifier = Modifier.size(16.dp))
                }
            }
        }
        if (state.referenceGuideBitmap != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Show Blueprint Guide", color = Color.White, fontSize = 11.sp)
                Switch(checked = state.showReferenceGuide, onCheckedChange = { viewModel.toggleReferenceGuide() })
            }
            LabeledSlider("Guide Alpha", state.referenceGuideOpacity, 0f..1f) { v ->
                viewModel.setReferenceGuideOpacity(v)
            }
        }

        // Show Audio Track (MP3 / WAV)
        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
        Text("SHOW AUDIO (MP3 / WAV)", color = Citrus, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onPickAudio,
                colors = ButtonDefaults.buttonColors(containerColor = CardBg, contentColor = Color.White),
                modifier = Modifier.weight(1f).height(34.dp)
            ) {
                Icon(Icons.Default.AudioFile, null, modifier = Modifier.size(14.dp), tint = Citrus)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = state.audioDisplayName ?: "Pick .MP3 / .WAV",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 11.sp
                )
            }
            if (state.audioUri != null) {
                IconButton(onClick = { viewModel.clearAudioTrack() }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Default.Close, "Clear Audio", tint = Vermilion, modifier = Modifier.size(16.dp))
                }
            }
        }
        if (state.audioUri != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Mute Show Audio", color = Color.White, fontSize = 11.sp)
                Switch(checked = state.audioMuted, onCheckedChange = { viewModel.toggleAudioMute() })
            }
            LabeledSlider("Audio Vol", state.audioVolume, 0f..1f) { v -> viewModel.setAudioVolume(v) }
        }

        val sel = state.selectedSurface ?: return
        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

        // Quick Actions
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { viewModel.duplicateSelected() },
                colors = ButtonDefaults.buttonColors(containerColor = CardBg, contentColor = Color.White),
                modifier = Modifier.weight(1f).height(34.dp)
            ) {
                Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Dup", fontSize = 11.sp)
            }
            Button(
                onClick = { viewModel.deleteSelected() },
                colors = ButtonDefaults.buttonColors(containerColor = Vermilion, contentColor = Color.White),
                modifier = Modifier.weight(1f).height(34.dp)
            ) {
                Icon(Icons.Default.Delete, null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Del", fontSize = 11.sp)
            }
        }

        // Precision Nudge Pad
        Text("PRECISION NUDGE", color = Color.LightGray, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = { viewModel.nudgeSelected(-0.002f, 0f) }) {
                Icon(Icons.Default.KeyboardArrowLeft, "Left", tint = Citrus)
            }
            IconButton(onClick = { viewModel.nudgeSelected(0f, -0.002f) }) {
                Icon(Icons.Default.KeyboardArrowUp, "Up", tint = Citrus)
            }
            IconButton(onClick = { viewModel.nudgeSelected(0f, 0.002f) }) {
                Icon(Icons.Default.KeyboardArrowDown, "Down", tint = Citrus)
            }
            IconButton(onClick = { viewModel.nudgeSelected(0.002f, 0f) }) {
                Icon(Icons.Default.KeyboardArrowRight, "Right", tint = Citrus)
            }
        }

        // Mesh Grid Subdivision (Quad / Cone / Sphere / Fitted Blueprint Mesh)
        if (sel.type == SurfaceType.QUAD) {
            Text("WARP MESH GRID (${sel.points.size} PTS)", color = Color.LightGray, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                listOf(1, 2, 3, 4, 6, 8).forEach { n ->
                    ToolbarChip(
                        label = "${n}x$n",
                        highlighted = sel.meshCols == n,
                        onClick = { viewModel.setMeshSubdivision(n) }
                    )
                }
            }
        }

        // Freeform Polygon / Mask Vertex Controls
        if (sel.type == SurfaceType.POLYGON || sel.type == SurfaceType.MASK) {
            Text("VERTEX EDIT (${sel.points.size} PTS)", color = Color.LightGray, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            Text("Double-tap any edge on stage to add a point.", color = Color.Gray, fontSize = 10.5.sp)
            if (state.selectedPointIdx in sel.points.indices && sel.points.size > 3) {
                Button(
                    onClick = { viewModel.removeSelectedVertex() },
                    colors = ButtonDefaults.buttonColors(containerColor = Vermilion, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(34.dp)
                ) {
                    Text("Remove Selected Vertex #${state.selectedPointIdx + 1}", fontSize = 11.sp)
                }
            }
        }

        // Media Source (4K MP4 / AVI / Animated GIF / Live Camera) + Procedural Shaders
        if (sel.type != SurfaceType.MASK) {
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Text("4K VIDEO / GIF / LIVE CAM", color = Citrus, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
            Button(
                onClick = onPickVideo,
                colors = ButtonDefaults.buttonColors(containerColor = Cobalt, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(36.dp)
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = sel.videoDisplayName ?: "Pick .MP4, .AVI, or .GIF",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 11.5.sp
                )
            }

            // Live Camera Livestream Source (Back / Front)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                ToolbarChip(
                    label = "Back Cam",
                    highlighted = sel.useLiveCamera && !sel.cameraFacingFront,
                    highlightColor = Vermilion,
                    icon = { Icon(Icons.Default.Videocam, null, modifier = Modifier.size(13.dp), tint = Color.White) },
                    onClick = { onPickLiveCamera(false) }
                )
                ToolbarChip(
                    label = "Front Cam",
                    highlighted = sel.useLiveCamera && sel.cameraFacingFront,
                    highlightColor = Vermilion,
                    icon = { Icon(Icons.Default.Videocam, null, modifier = Modifier.size(13.dp), tint = Color.White) },
                    onClick = { onPickLiveCamera(true) }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                GeneratorType.entries.forEach { gen ->
                    ToolbarChip(
                        label = gen.label.split(" ").first(),
                        highlighted = sel.videoUri == null && !sel.useLiveCamera && sel.generator == gen,
                        onClick = { viewModel.assignGeneratorToSelected(gen) }
                    )
                }
            }

            // Automatic Alpha Channel Background Remover (GPU real-time keying)
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("AUTO ALPHA BG REMOVER", color = Citrus, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                Switch(
                    checked = sel.bgRemoveMode != BgRemoveMode.OFF,
                    onCheckedChange = { enabled ->
                        viewModel.updateSelectedSurface {
                            it.copy(bgRemoveMode = if (enabled) BgRemoveMode.AUTO_CORNER else BgRemoveMode.OFF)
                        }
                    }
                )
            }
            if (sel.bgRemoveMode != BgRemoveMode.OFF) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    BgRemoveMode.entries.filter { it != BgRemoveMode.OFF }.forEach { mode ->
                        ToolbarChip(
                            label = mode.label,
                            highlighted = sel.bgRemoveMode == mode,
                            onClick = { viewModel.updateSelectedSurface { it.copy(bgRemoveMode = mode) } }
                        )
                    }
                }
                LabeledSlider("Key Cutoff", sel.bgRemoveThreshold, 0.04f..0.75f) { v ->
                    viewModel.updateSelectedSurface { it.copy(bgRemoveThreshold = v) }
                }
            }

            if (sel.videoUri != null && !sel.isImageOrGif) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Mute Video Audio", color = Color.White, fontSize = 11.sp)
                    Switch(
                        checked = sel.muted,
                        onCheckedChange = { m -> viewModel.updateSelectedSurface { it.copy(muted = m) } }
                    )
                }
                LabeledSlider("Speed", sel.playbackSpeed, 0.25f..2.0f) { v ->
                    viewModel.updateSelectedSurface { it.copy(playbackSpeed = v) }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
            Text("COMPOSITING & UV", color = Color.LightGray, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ToolbarChip("Normal", highlighted = sel.blendMode == BlendMode.NORMAL) {
                    viewModel.updateSelectedSurface { it.copy(blendMode = BlendMode.NORMAL) }
                }
                ToolbarChip("Additive", highlighted = sel.blendMode == BlendMode.ADDITIVE) {
                    viewModel.updateSelectedSurface { it.copy(blendMode = BlendMode.ADDITIVE) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ToolbarChip("Rot ${sel.rotationDeg}°") {
                    viewModel.updateSelectedSurface { it.copy(rotationDeg = (it.rotationDeg + 90) % 360) }
                }
                ToolbarChip("Flip H", highlighted = sel.flipX) {
                    viewModel.updateSelectedSurface { it.copy(flipX = !it.flipX) }
                }
                ToolbarChip("Flip V", highlighted = sel.flipY) {
                    viewModel.updateSelectedSurface { it.copy(flipY = !it.flipY) }
                }
            }

            LabeledSlider("Opacity", sel.opacity, 0f..1f) { v ->
                viewModel.updateSelectedSurface { it.copy(opacity = v) }
            }
            LabeledSlider("Brightness", sel.brightness, 0.1f..2f) { v ->
                viewModel.updateSelectedSurface { it.copy(brightness = v) }
            }
            LabeledSlider("Contrast", sel.contrast, 0.2f..2f) { v ->
                viewModel.updateSelectedSurface { it.copy(contrast = v) }
            }

            Text("EDGE FEATHERING", color = Color.LightGray, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            LabeledSlider("Top", sel.feather.top, 0f..0.45f) { v ->
                viewModel.updateSelectedSurface { it.copy(feather = it.feather.copy(top = v)) }
            }
            LabeledSlider("Right", sel.feather.right, 0f..0.45f) { v ->
                viewModel.updateSelectedSurface { it.copy(feather = it.feather.copy(right = v)) }
            }
            LabeledSlider("Bottom", sel.feather.bottom, 0f..0.45f) { v ->
                viewModel.updateSelectedSurface { it.copy(feather = it.feather.copy(bottom = v)) }
            }
            LabeledSlider("Left", sel.feather.left, 0f..0.45f) { v ->
                viewModel.updateSelectedSurface { it.copy(feather = it.feather.copy(left = v)) }
            }
        }
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color.LightGray, fontSize = 11.sp)
            Text(String.format("%.2f", value), color = Citrus, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = Citrus, activeTrackColor = Cobalt),
            modifier = Modifier.height(26.dp)
        )
    }
}

private fun findClosestHandle(touch: Offset, s: MappingSurface, w: Float, h: Float): Int {
    var bestIdx = -1
    var bestDist = 48f // Touch-friendly hit radius in px
    s.points.forEachIndexed { idx, pt ->
        val d = hypot(pt.x * w - touch.x, pt.y * h - touch.y)
        if (d < bestDist) {
            bestDist = d
            bestIdx = idx
        }
    }
    return bestIdx
}

private fun findTopSurfaceAt(nx: Float, ny: Float, surfaces: List<MappingSurface>): MappingSurface? {
    for (i in surfaces.lastIndex downTo 0) {
        val s = surfaces[i]
        if (!s.visible) continue
        val poly = if (s.type == SurfaceType.QUAD && (s.meshCols > 1 || s.meshRows > 1)) {
            val cols = s.meshCols; val rows = s.meshRows; val stride = cols + 1
            buildList {
                for (c in 0..cols) add(s.points[c])
                for (r in 1..rows) add(s.points[r * stride + cols])
                for (c in cols - 1 downTo 0) add(s.points[rows * stride + c])
                for (r in rows - 1 downTo 1) add(s.points[r * stride])
            }
        } else s.points
        if (HomographyMath.pointInPolygon(nx, ny, poly)) return s
    }
    return null
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }
}

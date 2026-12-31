package com.arwisdom.videomapping.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import com.arwisdom.videomapping.cad.NormalizedRect
import com.arwisdom.videomapping.gl.RenderSnapshot
import com.arwisdom.videomapping.math.HomographyMath
import com.arwisdom.videomapping.model.GeneratorType
import com.arwisdom.videomapping.model.MappingProject
import com.arwisdom.videomapping.model.MappingSurface
import com.arwisdom.videomapping.model.Point2D
import com.arwisdom.videomapping.model.ProjectorTransform
import com.arwisdom.videomapping.model.SurfaceType
import com.arwisdom.videomapping.model.createConeMeshSurface
import com.arwisdom.videomapping.model.createDefaultSurface
import com.arwisdom.videomapping.model.createSphereMeshSurface
import com.arwisdom.videomapping.model.defaultDemoSurfaces
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.abs
import kotlin.math.hypot

data class StudioUiState(
    val projectName: String = "ARWISDOM Stage Map",
    val surfaces: List<MappingSurface> = defaultDemoSurfaces(),
    val selectedId: String? = "surf-1",
    val selectedPointIdx: Int = -1,
    val playing: Boolean = true,
    val testGridGlobal: Boolean = false,
    val showStageGrid: Boolean = true,
    val snapEnabled: Boolean = true,
    val presentMode: Boolean = false,
    val inspectorOpen: Boolean = true,
    val externalProjectorConnected: Boolean = false,
    val audioUri: String? = null,
    val audioDisplayName: String? = null,
    val audioVolume: Float = 0.85f,
    val audioMuted: Boolean = false,
    val referenceGuideBitmap: Bitmap? = null,
    val referenceGuideName: String? = null,
    val referenceGuideOpacity: Float = 0.50f,
    val showReferenceGuide: Boolean = true,
    val projectorTransform: ProjectorTransform = ProjectorTransform(),
    val statusBanner: String? = null
) {
    val selectedSurface: MappingSurface?
        get() = surfaces.find { it.id == selectedId }

    fun toRenderSnapshot(): RenderSnapshot = RenderSnapshot(
        surfaces = surfaces,
        playing = playing,
        testGridGlobal = testGridGlobal,
        projectorTransform = projectorTransform
    )
}

class MappingViewModel : ViewModel() {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private var nextId = 5
    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    fun addSurface(type: SurfaceType) {
        val idx = nextId++
        val surface = createDefaultSurface("surf-$idx", idx, type)
        _uiState.update {
            it.copy(
                surfaces = it.surfaces + surface,
                selectedId = surface.id,
                selectedPointIdx = -1,
                statusBanner = "Added ${surface.name}"
            )
        }
    }

    fun addPortraitQuad() {
        val idx = nextId++
        val offset = ((idx % 5) - 2) * 0.02f
        val surface = MappingSurface(
            id = "surf-$idx",
            name = "Portrait 9:16 #$idx",
            type = SurfaceType.QUAD,
            points = listOf(
                Point2D((0.36f + offset).coerceIn(0.05f, 0.9f), 0.10f),
                Point2D((0.64f + offset).coerceIn(0.1f, 0.95f), 0.10f),
                Point2D((0.64f + offset).coerceIn(0.1f, 0.95f), 0.90f),
                Point2D((0.36f + offset).coerceIn(0.05f, 0.9f), 0.90f)
            )
        )
        _uiState.update {
            it.copy(
                surfaces = it.surfaces + surface,
                selectedId = surface.id,
                selectedPointIdx = -1,
                statusBanner = "Added ${surface.name}"
            )
        }
    }

    fun addConeMesh() {
        val idx = nextId++
        val surface = createConeMeshSurface("surf-$idx", idx)
        _uiState.update {
            it.copy(
                surfaces = it.surfaces + surface,
                selectedId = surface.id,
                selectedPointIdx = -1,
                statusBanner = "Added ${surface.name} (6x6 Curved)"
            )
        }
    }

    fun addSphereMesh() {
        val idx = nextId++
        val surface = createSphereMeshSurface("surf-$idx", idx)
        _uiState.update {
            it.copy(
                surfaces = it.surfaces + surface,
                selectedId = surface.id,
                selectedPointIdx = -1,
                statusBanner = "Added ${surface.name} (6x6 Dome)"
            )
        }
    }

    fun applyFittedReferenceGuide(
        bitmap: Bitmap,
        name: String,
        bounds: NormalizedRect,
        meshGrid: Int = 6,
        cadPointCount: Int? = null
    ) {
        val idx = nextId++
        val corners = listOf(
            Point2D(bounds.left, bounds.top),
            Point2D(bounds.right, bounds.top),
            Point2D(bounds.right, bounds.bottom),
            Point2D(bounds.left, bounds.bottom)
        )
        val fittedPts = HomographyMath.buildMeshGridPoints(corners, meshGrid, meshGrid)
        val surface = MappingSurface(
            id = "surf-$idx",
            name = "${name.substringBeforeLast('.')} Mesh",
            type = SurfaceType.QUAD,
            points = fittedPts,
            meshCols = meshGrid,
            meshRows = meshGrid,
            generator = GeneratorType.CALIBRATION_GRID
        )
        val detail = if (cadPointCount != null) "$cadPointCount CAD pts" else "auto-fitted"
        _uiState.update {
            it.copy(
                referenceGuideBitmap = bitmap,
                referenceGuideName = name,
                showReferenceGuide = true,
                surfaces = it.surfaces + surface,
                selectedId = surface.id,
                selectedPointIdx = -1,
                statusBanner = "Fitted $name ($detail) — drag ${meshGrid}x$meshGrid mesh points to fine-tune"
            )
        }
    }

    fun setReferenceGuideOpacity(opacity: Float) =
        _uiState.update { it.copy(referenceGuideOpacity = opacity.coerceIn(0f, 1f)) }

    fun toggleReferenceGuide() =
        _uiState.update { it.copy(showReferenceGuide = !it.showReferenceGuide) }

    fun clearReferenceGuide() =
        _uiState.update { it.copy(referenceGuideBitmap = null, referenceGuideName = null, statusBanner = "Blueprint cleared") }

    fun insertVertexOnNearestEdge(nx: Float, ny: Float) {
        _uiState.update { state ->
            val s = state.selectedSurface ?: return@update state
            if (s.locked || (s.type != SurfaceType.POLYGON && s.type != SurfaceType.MASK)) return@update state
            if (s.points.size >= 48) return@update state

            var bestIdx = -1
            var bestDist = 0.06f
            for (i in s.points.indices) {
                val a = s.points[i]
                val b = s.points[(i + 1) % s.points.size]
                val d = distToSegment(nx, ny, a.x, a.y, b.x, b.y)
                if (d < bestDist) {
                    bestDist = d
                    bestIdx = i + 1
                }
            }
            if (bestIdx == -1) return@update state
            val pts = s.points.toMutableList()
            pts.add(bestIdx, Point2D(nx.coerceIn(0f, 1f), ny.coerceIn(0f, 1f)))
            state.copy(
                surfaces = state.surfaces.map { if (it.id == s.id) it.copy(points = pts) else it },
                selectedPointIdx = bestIdx,
                statusBanner = "Added vertex (${pts.size} pts)"
            )
        }
    }

    fun removeSelectedVertex() {
        _uiState.update { state ->
            val s = state.selectedSurface ?: return@update state
            if (s.locked || (s.type != SurfaceType.POLYGON && s.type != SurfaceType.MASK)) return@update state
            if (s.points.size <= 3 || state.selectedPointIdx !in s.points.indices) return@update state
            val pts = s.points.toMutableList()
            pts.removeAt(state.selectedPointIdx)
            state.copy(
                surfaces = state.surfaces.map { if (it.id == s.id) it.copy(points = pts) else it },
                selectedPointIdx = -1,
                statusBanner = "Removed vertex (${pts.size} pts)"
            )
        }
    }

    private fun distToSegment(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1; val dy = y2 - y1
        val l2 = dx * dx + dy * dy
        if (l2 < 1e-8f) return hypot(px - x1, py - y1)
        val t = (((px - x1) * dx + (py - y1) * dy) / l2).coerceIn(0f, 1f)
        return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
    }

    fun selectSurface(id: String?, pointIdx: Int = -1) {
        _uiState.update { it.copy(selectedId = id, selectedPointIdx = pointIdx) }
    }

    fun movePoint(surfaceId: String, pointIdx: Int, rawX: Float, rawY: Float) {
        _uiState.update { state ->
            val target = state.surfaces.find { it.id == surfaceId } ?: return@update state
            if (target.locked || pointIdx !in target.points.indices) return@update state

            val snapped = if (state.snapEnabled) {
                snapNormalizedPoint(rawX, rawY, surfaceId, state.surfaces, state.showStageGrid)
            } else {
                Point2D(rawX.coerceIn(0f, 1f), rawY.coerceIn(0f, 1f))
            }

            val updatedPts = target.points.toMutableList()
            updatedPts[pointIdx] = snapped
            state.copy(
                surfaces = state.surfaces.map { if (it.id == surfaceId) it.copy(points = updatedPts) else it },
                selectedPointIdx = pointIdx
            )
        }
    }

    fun translateSurface(surfaceId: String, dx: Float, dy: Float) {
        _uiState.update { state ->
            val target = state.surfaces.find { it.id == surfaceId } ?: return@update state
            if (target.locked) return@update state
            val moved = target.points.map {
                Point2D((it.x + dx).coerceIn(0f, 1f), (it.y + dy).coerceIn(0f, 1f))
            }
            state.copy(
                surfaces = state.surfaces.map { if (it.id == surfaceId) it.copy(points = moved) else it }
            )
        }
    }

    fun nudgeSelected(dx: Float, dy: Float) {
        val state = _uiState.value
        val s = state.selectedSurface ?: return
        if (s.locked) return
        if (state.selectedPointIdx in s.points.indices) {
            val p = s.points[state.selectedPointIdx]
            movePoint(s.id, state.selectedPointIdx, p.x + dx, p.y + dy)
        } else {
            translateSurface(s.id, dx, dy)
        }
    }

    fun setMeshSubdivision(n: Int) {
        val clamped = n.coerceIn(1, 8)
        _uiState.update { state ->
            val s = state.selectedSurface ?: return@update state
            if (s.type != SurfaceType.QUAD || s.meshCols == clamped) return@update state
            val cols = s.meshCols
            val rows = s.meshRows
            val stride = cols + 1
            val corners = listOf(
                s.points[0],
                s.points[cols],
                s.points[rows * stride + cols],
                s.points[rows * stride]
            )
            val newPts = HomographyMath.buildMeshGridPoints(corners, clamped, clamped)
            state.copy(
                surfaces = state.surfaces.map {
                    if (it.id == s.id) it.copy(meshCols = clamped, meshRows = clamped, points = newPts) else it
                },
                selectedPointIdx = -1
            )
        }
    }

    fun assignVideoToSelected(uriString: String, displayName: String, isImageOrGif: Boolean = false) {
        _uiState.update { state ->
            val s = state.selectedSurface ?: return@update state
            if (s.type == SurfaceType.MASK) {
                return@update state.copy(statusBanner = "Select a Quad, Cone, Sphere, Polygon, Triangle, or Circle to assign media")
            }
            state.copy(
                surfaces = state.surfaces.map {
                    if (it.id == s.id) {
                        it.copy(
                            videoUri = uriString,
                            videoDisplayName = displayName,
                            isImageOrGif = isImageOrGif,
                            useLiveCamera = false
                        )
                    } else it
                },
                statusBanner = "Loaded $displayName -> ${s.name}"
            )
        }
    }

    fun assignLiveCameraToSelected(facingFront: Boolean = false) {
        _uiState.update { state ->
            val s = state.selectedSurface ?: return@update state
            if (s.type == SurfaceType.MASK) {
                return@update state.copy(statusBanner = "Select a non-Mask surface for Live Camera")
            }
            val label = if (facingFront) "Live Front Cam" else "Live Back Cam"
            state.copy(
                surfaces = state.surfaces.map {
                    if (it.id == s.id) {
                        it.copy(
                            videoUri = null,
                            videoDisplayName = label,
                            isImageOrGif = false,
                            useLiveCamera = true,
                            cameraFacingFront = facingFront
                        )
                    } else it
                },
                statusBanner = "$label -> ${s.name}"
            )
        }
    }

    fun assignGeneratorToSelected(generator: GeneratorType) {
        updateSelectedSurface {
            it.copy(
                videoUri = null,
                videoDisplayName = null,
                isImageOrGif = false,
                useLiveCamera = false,
                generator = generator
            )
        }
    }

    fun assignAudioTrack(uriString: String, displayName: String) {
        _uiState.update {
            it.copy(
                audioUri = uriString,
                audioDisplayName = displayName,
                audioMuted = false,
                statusBanner = "Audio track: $displayName"
            )
        }
    }

    fun clearAudioTrack() {
        _uiState.update {
            it.copy(audioUri = null, audioDisplayName = null, statusBanner = "Audio track cleared")
        }
    }

    fun setAudioVolume(volume: Float) =
        _uiState.update { it.copy(audioVolume = volume.coerceIn(0f, 1f)) }

    fun toggleAudioMute() =
        _uiState.update { it.copy(audioMuted = !it.audioMuted) }

    fun updateSelectedSurface(transform: (MappingSurface) -> MappingSurface) {
        _uiState.update { state ->
            val selId = state.selectedId ?: return@update state
            state.copy(
                surfaces = state.surfaces.map { if (it.id == selId) transform(it) else it }
            )
        }
    }

    fun toggleVisibility(id: String) {
        _uiState.update { state ->
            state.copy(surfaces = state.surfaces.map { if (it.id == id) it.copy(visible = !it.visible) else it })
        }
    }

    fun toggleLock(id: String) {
        _uiState.update { state ->
            state.copy(surfaces = state.surfaces.map { if (it.id == id) it.copy(locked = !it.locked) else it })
        }
    }

    fun moveLayer(id: String, delta: Int) {
        _uiState.update { state ->
            val list = state.surfaces.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            val targetIdx = idx + delta
            if (idx == -1 || targetIdx !in list.indices) return@update state
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            state.copy(surfaces = list)
        }
    }

    fun duplicateSelected() {
        val s = _uiState.value.selectedSurface ?: return
        val idx = nextId++
        val copy = s.copy(
            id = "surf-$idx",
            name = "${s.name} Copy",
            points = s.points.map { Point2D((it.x + 0.03f).coerceAtMost(0.98f), (it.y + 0.03f).coerceAtMost(0.98f)) }
        )
        _uiState.update {
            it.copy(surfaces = it.surfaces + copy, selectedId = copy.id, selectedPointIdx = -1)
        }
    }

    fun deleteSelected() {
        _uiState.update { state ->
            val selId = state.selectedId ?: return@update state
            val remaining = state.surfaces.filterNot { it.id == selId }
            state.copy(
                surfaces = remaining,
                selectedId = remaining.lastOrNull()?.id,
                selectedPointIdx = -1
            )
        }
    }

    fun togglePlay() = _uiState.update { it.copy(playing = !it.playing) }
    fun toggleTestGrid() = _uiState.update { it.copy(testGridGlobal = !it.testGridGlobal) }
    fun toggleStageGrid() = _uiState.update { it.copy(showStageGrid = !it.showStageGrid) }
    fun toggleSnap() = _uiState.update { it.copy(snapEnabled = !it.snapEnabled) }
    fun toggleInspector() = _uiState.update { it.copy(inspectorOpen = !it.inspectorOpen) }
    fun setPresentMode(on: Boolean) = _uiState.update { it.copy(presentMode = on) }
    fun setExternalProjectorConnected(connected: Boolean) =
        _uiState.update { it.copy(externalProjectorConnected = connected) }

    fun setStatusBanner(message: String?) = _uiState.update { it.copy(statusBanner = message) }

    fun updateProjectorTransform(transform: (ProjectorTransform) -> ProjectorTransform) {
        _uiState.update { it.copy(projectorTransform = transform(it.projectorTransform)) }
    }

    fun resetProjectorTransform() {
        _uiState.update {
            it.copy(
                projectorTransform = ProjectorTransform(),
                statusBanner = "Projector calibration reset"
            )
        }
    }

    fun exportProjectJson(): String {
        val st = _uiState.value
        return json.encodeToString(
            MappingProject(
                name = st.projectName,
                surfaces = st.surfaces,
                audioUri = st.audioUri,
                audioDisplayName = st.audioDisplayName,
                audioVolume = st.audioVolume,
                audioMuted = st.audioMuted,
                projectorTransform = st.projectorTransform
            )
        )
    }

    fun importProjectJson(raw: String) {
        try {
            val proj = json.decodeFromString<MappingProject>(raw)
            _uiState.update {
                it.copy(
                    projectName = proj.name,
                    surfaces = proj.surfaces,
                    selectedId = proj.surfaces.firstOrNull()?.id,
                    selectedPointIdx = -1,
                    audioUri = proj.audioUri,
                    audioDisplayName = proj.audioDisplayName,
                    audioVolume = proj.audioVolume,
                    audioMuted = proj.audioMuted,
                    projectorTransform = proj.projectorTransform,
                    statusBanner = "Loaded project: ${proj.name}"
                )
            }
        } catch (e: Exception) {
            _uiState.update { it.copy(statusBanner = "Failed to load JSON: ${e.message}") }
        }
    }

    private fun snapNormalizedPoint(
        x: Float,
        y: Float,
        ignoreId: String,
        surfaces: List<MappingSurface>,
        snapToGrid: Boolean = false
    ): Point2D {
        val thresh = 0.016f
        var sx = x.coerceIn(0f, 1f)
        var sy = y.coerceIn(0f, 1f)

        for (s in surfaces) {
            if (s.id == ignoreId || !s.visible) continue
            for (p in s.points) {
                if (hypot(p.x - sx, p.y - sy) < thresh) return p
                if (abs(p.x - sx) < thresh * 0.65f) sx = p.x
                if (abs(p.y - sy) < thresh * 0.65f) sy = p.y
            }
        }
        for (g in floatArrayOf(0f, 0.5f, 1f)) {
            if (abs(g - sx) < thresh * 0.7f) sx = g
            if (abs(g - sy) < thresh * 0.7f) sy = g
        }
        if (snapToGrid) {
            val gridStepX = 1f / 16f
            val gridStepY = 1f / 9f
            val nearestX = kotlin.math.round(sx / gridStepX) * gridStepX
            val nearestY = kotlin.math.round(sy / gridStepY) * gridStepY
            if (abs(nearestX - sx) < 0.011f) sx = nearestX.coerceIn(0f, 1f)
            if (abs(nearestY - sy) < 0.011f) sy = nearestY.coerceIn(0f, 1f)
        }
        return Point2D(sx, sy)
    }
}

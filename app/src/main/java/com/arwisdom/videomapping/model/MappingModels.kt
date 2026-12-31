package com.arwisdom.videomapping.model

import kotlinx.serialization.Serializable

@Serializable
data class Point2D(
    val x: Float,
    val y: Float
)

@Serializable
enum class SurfaceType {
    QUAD,
    TRIANGLE,
    CIRCLE,
    POLYGON,
    MASK
}

@Serializable
enum class BlendMode {
    NORMAL,
    ADDITIVE
}

@Serializable
enum class GeneratorType(val label: String) {
    CALIBRATION_GRID("Calibration Grid"),
    FACADE_BEAMS("Facade Beams"),
    LIQUID_AURORA("Liquid Aurora")
}

@Serializable
data class EdgeFeather(
    val top: Float = 0f,
    val right: Float = 0f,
    val bottom: Float = 0f,
    val left: Float = 0f
)

@Serializable
enum class BgRemoveMode(val label: String, val shaderId: Int) {
    OFF("Off", 0),
    AUTO_CORNER("Auto", 1),
    LUMA_BLACK("Black", 2),
    CHROMA_GREEN("Green", 3),
    CHROMA_BLUE("Blue", 4),
    LUMA_WHITE("White", 5)
}

@Serializable
data class MappingSurface(
    val id: String,
    val name: String,
    val type: SurfaceType,
    val visible: Boolean = true,
    val locked: Boolean = false,
    /** Normalized stage coordinates [0..1] x [0..1] so projects scale cleanly across any screen or HDMI projector. */
    val points: List<Point2D>,
    val meshCols: Int = 1,
    val meshRows: Int = 1,
    /** Content URI string of a local .mp4, .avi, or animated .gif file, or null to use [generator]. */
    val videoUri: String? = null,
    val videoDisplayName: String? = null,
    val isImageOrGif: Boolean = false,
    val useLiveCamera: Boolean = false,
    val cameraFacingFront: Boolean = false,
    val bgRemoveMode: BgRemoveMode = BgRemoveMode.OFF,
    val bgRemoveThreshold: Float = 0.24f,
    val generator: GeneratorType = GeneratorType.FACADE_BEAMS,
    val opacity: Float = 1f,
    val blendMode: BlendMode = BlendMode.NORMAL,
    val feather: EdgeFeather = EdgeFeather(),
    val flipX: Boolean = false,
    val flipY: Boolean = false,
    val rotationDeg: Int = 0,
    val brightness: Float = 1f,
    val contrast: Float = 1f,
    val muted: Boolean = true,
    val playbackSpeed: Float = 1f
)

@Serializable
data class ProjectorTransform(
    /** Global projection scale / throw distance adjustment (0.25x .. 2.50x). */
    val zoom: Float = 1.0f,
    /** Global horizontal shift (-0.50 .. +0.50). */
    val offsetX: Float = 0.0f,
    /** Global vertical shift (-0.50 .. +0.50). */
    val offsetY: Float = 0.0f,
    /** Output orientation in degrees: 0, 90, 180 (ceiling mount), 270. */
    val rotationDeg: Int = 0,
    /** Horizontal mirror (rear projection). */
    val mirrorH: Boolean = false,
    /** Vertical mirror. */
    val mirrorV: Boolean = false,
    /** Horizontal tilt keystone (-0.35 .. +0.35). */
    val keystoneH: Float = 0.0f,
    /** Vertical tilt keystone (-0.35 .. +0.35). */
    val keystoneV: Float = 0.0f
)

@Serializable
data class MappingProject(
    val version: Int = 1,
    val name: String = "ARWISDOM Stage Map",
    val surfaces: List<MappingSurface> = defaultDemoSurfaces(),
    val audioUri: String? = null,
    val audioDisplayName: String? = null,
    val audioVolume: Float = 0.85f,
    val audioMuted: Boolean = false,
    val projectorTransform: ProjectorTransform = ProjectorTransform()
)

fun createDefaultSurface(id: String, index: Int, type: SurfaceType): MappingSurface {
    val offset = ((index % 5) - 2) * 0.025f
    val pts = when (type) {
        SurfaceType.QUAD -> listOf(
            Point2D(0.32f + offset, 0.22f + offset),
            Point2D(0.68f + offset, 0.22f + offset),
            Point2D(0.68f + offset, 0.78f + offset),
            Point2D(0.32f + offset, 0.78f + offset)
        )
        SurfaceType.CIRCLE -> listOf(
            Point2D(0.38f + offset, 0.26f + offset),
            Point2D(0.62f + offset, 0.26f + offset),
            Point2D(0.62f + offset, 0.74f + offset),
            Point2D(0.38f + offset, 0.74f + offset)
        )
        SurfaceType.TRIANGLE -> listOf(
            Point2D(0.50f + offset, 0.20f + offset),
            Point2D(0.68f + offset, 0.75f + offset),
            Point2D(0.32f + offset, 0.75f + offset)
        )
        SurfaceType.POLYGON -> listOf(
            Point2D(0.50f + offset, 0.16f + offset),
            Point2D(0.68f + offset, 0.30f + offset),
            Point2D(0.64f + offset, 0.74f + offset),
            Point2D(0.50f + offset, 0.84f + offset),
            Point2D(0.36f + offset, 0.74f + offset),
            Point2D(0.32f + offset, 0.30f + offset)
        )
        SurfaceType.MASK -> listOf(
            Point2D(0.42f + offset, 0.36f + offset),
            Point2D(0.58f + offset, 0.36f + offset),
            Point2D(0.58f + offset, 0.64f + offset),
            Point2D(0.42f + offset, 0.64f + offset)
        )
    }
    return MappingSurface(
        id = id,
        name = "${type.name.lowercase().replaceFirstChar { it.uppercase() }} $index",
        type = type,
        points = pts
    )
}

/**
 * Generates a pre-curved 6x6 conical mesh (pinched apex, arched curved base)
 * ready for immediate projection mapping onto physical cones or lampshades.
 */
fun createConeMeshSurface(id: String, index: Int, cols: Int = 6, rows: Int = 6): MappingSurface {
    val pts = ArrayList<Point2D>((cols + 1) * (rows + 1))
    val cx = 0.50f
    val topY = 0.14f
    val botY = 0.82f
    val topHalfW = 0.04f
    val botHalfW = 0.30f
    for (r in 0..rows) {
        val v = r.toFloat() / rows.toFloat()
        val halfW = topHalfW + (botHalfW - topHalfW) * v
        val baseY = topY + (botY - topY) * v
        val archDepth = 0.065f * v
        for (c in 0..cols) {
            val u = c.toFloat() / cols.toFloat()
            val t = (u - 0.5f) * 2f // -1..1
            val x = cx + t * halfW
            val y = baseY + (1f - t * t) * archDepth
            pts.add(Point2D(x.coerceIn(0.02f, 0.98f), y.coerceIn(0.02f, 0.98f)))
        }
    }
    return MappingSurface(
        id = id,
        name = "Cone Mesh $index",
        type = SurfaceType.QUAD,
        points = pts,
        meshCols = cols,
        meshRows = rows,
        generator = GeneratorType.CALIBRATION_GRID
    )
}

/**
 * Generates a pre-curved 6x6 spherical/dome mesh with smooth barrel curvature
 * ready for projection mapping onto spheres, globes, or architectural domes.
 */
fun createSphereMeshSurface(id: String, index: Int, cols: Int = 6, rows: Int = 6): MappingSurface {
    val pts = ArrayList<Point2D>((cols + 1) * (rows + 1))
    val cx = 0.50f
    val cy = 0.50f
    val rx = 0.25f
    val ry = 0.38f
    for (r in 0..rows) {
        val v = r.toFloat() / rows.toFloat()
        val phi = (v - 0.5f) * Math.PI // -pi/2 .. pi/2
        val sinPhi = kotlin.math.sin(phi).toFloat()
        val cosPhi = kotlin.math.cos(phi).toFloat()
        for (c in 0..cols) {
            val u = c.toFloat() / cols.toFloat()
            val theta = (u - 0.5f) * Math.PI // -pi/2 .. pi/2
            val x = cx + kotlin.math.sin(theta).toFloat() * cosPhi * rx
            val y = cy + sinPhi * ry
            pts.add(Point2D(x.coerceIn(0.02f, 0.98f), y.coerceIn(0.02f, 0.98f)))
        }
    }
    return MappingSurface(
        id = id,
        name = "Sphere Dome $index",
        type = SurfaceType.QUAD,
        points = pts,
        meshCols = cols,
        meshRows = rows,
        generator = GeneratorType.CALIBRATION_GRID
    )
}

fun defaultDemoSurfaces(): List<MappingSurface> = listOf(
    MappingSurface(
        id = "surf-1",
        name = "Center Facade",
        type = SurfaceType.QUAD,
        generator = GeneratorType.FACADE_BEAMS,
        points = listOf(
            Point2D(0.33f, 0.18f),
            Point2D(0.67f, 0.18f),
            Point2D(0.67f, 0.86f),
            Point2D(0.33f, 0.86f)
        )
    ),
    MappingSurface(
        id = "surf-2",
        name = "Left Wing",
        type = SurfaceType.QUAD,
        generator = GeneratorType.LIQUID_AURORA,
        feather = EdgeFeather(top = 0.02f, right = 0.04f, bottom = 0.02f, left = 0.02f),
        points = listOf(
            Point2D(0.11f, 0.28f),
            Point2D(0.33f, 0.21f),
            Point2D(0.33f, 0.86f),
            Point2D(0.11f, 0.80f)
        )
    ),
    MappingSurface(
        id = "surf-3",
        name = "Right Wing",
        type = SurfaceType.QUAD,
        generator = GeneratorType.LIQUID_AURORA,
        flipX = true,
        feather = EdgeFeather(top = 0.02f, right = 0.02f, bottom = 0.02f, left = 0.04f),
        points = listOf(
            Point2D(0.67f, 0.21f),
            Point2D(0.89f, 0.28f),
            Point2D(0.89f, 0.80f),
            Point2D(0.67f, 0.86f)
        )
    ),
    MappingSurface(
        id = "surf-4",
        name = "Doorway Mask",
        type = SurfaceType.MASK,
        points = listOf(
            Point2D(0.455f, 0.62f),
            Point2D(0.545f, 0.62f),
            Point2D(0.545f, 0.86f),
            Point2D(0.455f, 0.86f)
        )
    )
)

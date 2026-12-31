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
data class MappingProject(
    val version: Int = 1,
    val name: String = "ARWISDOM Stage Map",
    val surfaces: List<MappingSurface> = defaultDemoSurfaces(),
    val audioUri: String? = null,
    val audioDisplayName: String? = null,
    val audioVolume: Float = 0.85f,
    val audioMuted: Boolean = false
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

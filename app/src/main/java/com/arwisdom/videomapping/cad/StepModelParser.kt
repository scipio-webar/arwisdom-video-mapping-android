package com.arwisdom.videomapping.cad

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import com.arwisdom.videomapping.model.Point2D
import kotlin.math.cos
import kotlin.math.sin

data class FittedCadGuide(
    val bitmap: Bitmap,
    val normalizedBounds: NormalizedRect,
    val hullPoints: List<Point2D>,
    val pointCount: Int
)

data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

/**
 * Lightweight ISO 10303-21 STEP (.stp / .step) 3D CAD parser & auto-fit projector.
 * Extracts CARTESIAN_POINT 3D geometry, projects onto a clean 2D orthographic blueprint,
 * auto-fits to the 16:9 projection stage with margin, computes the 2D convex hull,
 * and renders a crisp high-contrast guide bitmap for fine-tuning mesh points.
 */
object StepModelParser {

    private val CARTESIAN_REGEX = Regex(
        """CARTESIAN_POINT\s*\(\s*'[^']*'\s*,\s*\(\s*([-+]?\d*\.?\d+(?:[eE][-+]?\d+)?)\s*,\s*([-+]?\d*\.?\d+(?:[eE][-+]?\d+)?)\s*,\s*([-+]?\d*\.?\d+(?:[eE][-+]?\d+)?)\s*\)\s*\)""",
        RegexOption.IGNORE_CASE
    )

    data class Vec3(val x: Float, val y: Float, val z: Float)

    fun extractPoints(stepText: String, maxPoints: Int = 12000): List<Vec3> {
        val out = ArrayList<Vec3>()
        for (match in CARTESIAN_REGEX.findAll(stepText)) {
            val x = match.groupValues[1].toFloatOrNull() ?: continue
            val y = match.groupValues[2].toFloatOrNull() ?: continue
            val z = match.groupValues[3].toFloatOrNull() ?: continue
            if (x.isFinite() && y.isFinite() && z.isFinite()) {
                out.add(Vec3(x, y, z))
                if (out.size >= maxPoints) break
            }
        }
        return out
    }

    /**
     * Projects 3D CAD points to normalized [0..1]x[0..1] stage coordinates, auto-fitting
     * cleanly inside [0.10..0.90] while preserving true aspect ratio.
     */
    fun projectAndAutoFit(
        points3d: List<Vec3>,
        stageAspect: Float = 16f / 9f,
        yawDeg: Float = 0f,
        pitchDeg: Float = 0f
    ): Pair<List<Point2D>, NormalizedRect> {
        if (points3d.isEmpty()) {
            return emptyList<Point2D>() to NormalizedRect(0.2f, 0.15f, 0.8f, 0.85f)
        }

        val yaw = Math.toRadians(yawDeg.toDouble())
        val pitch = Math.toRadians(pitchDeg.toDouble())
        val cy = cos(yaw).toFloat(); val sy = sin(yaw).toFloat()
        val cp = cos(pitch).toFloat(); val sp = sin(pitch).toFloat()

        val projected = ArrayList<Point2D>(points3d.size)
        var minX = Float.POSITIVE_INFINITY; var maxX = Float.NEGATIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY; var maxY = Float.NEGATIVE_INFINITY

        for (v in points3d) {
            val rx = v.x * cy - v.z * sy
            val rz = v.x * sy + v.z * cy
            val ry = v.y * cp - rz * sp
            projected.add(Point2D(rx, -ry))
            if (rx < minX) minX = rx
            if (rx > maxX) maxX = rx
            if (-ry < minY) minY = -ry
            if (-ry > maxY) maxY = -ry
        }

        val spanX = (maxX - minX).coerceAtLeast(1e-4f)
        val spanY = (maxY - minY).coerceAtLeast(1e-4f)
        val margin = 0.09f
        val availW = 1f - 2f * margin
        val availH = 1f - 2f * margin

        // Account for stage aspect ratio so CAD geometry is never stretched
        val modelAspect = spanX / spanY
        val normW: Float
        val normH: Float
        if (modelAspect > stageAspect) {
            normW = availW
            normH = (availW * (stageAspect / modelAspect)).coerceIn(0.15f, availH)
        } else {
            normH = availH
            normW = (availH * (modelAspect / stageAspect)).coerceIn(0.15f, availW)
        }

        val left = (1f - normW) * 0.5f
        val top = (1f - normH) * 0.5f
        val fitted = projected.map { p ->
            Point2D(
                x = left + ((p.x - minX) / spanX) * normW,
                y = top + ((p.y - minY) / spanY) * normH
            )
        }
        return fitted to NormalizedRect(left, top, left + normW, top + normH)
    }

    /** Andrew's monotone chain 2D convex hull (simplified to at most [maxVertices] points). */
    fun computeConvexHull(points: List<Point2D>, maxVertices: Int = 12): List<Point2D> {
        if (points.size <= 3) return points
        val sorted = points.distinctBy { ((it.x * 1000).toInt() to (it.y * 1000).toInt()) }
            .sortedWith(compareBy<Point2D> { it.x }.thenBy { it.y })
        if (sorted.size <= 3) return sorted

        fun cross(o: Point2D, a: Point2D, b: Point2D): Float =
            (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)

        val lower = ArrayList<Point2D>()
        for (p in sorted) {
            while (lower.size >= 2 && cross(lower[lower.size - 2], lower.last(), p) <= 0f) {
                lower.removeAt(lower.lastIndex)
            }
            lower.add(p)
        }
        val upper = ArrayList<Point2D>()
        for (p in sorted.asReversed()) {
            while (upper.size >= 2 && cross(upper[upper.size - 2], upper.last(), p) <= 0f) {
                upper.removeAt(upper.lastIndex)
            }
            upper.add(p)
        }
        lower.removeAt(lower.lastIndex)
        upper.removeAt(upper.lastIndex)
        val full = lower + upper
        if (full.size <= maxVertices) return full

        // Uniformly subsample hull to keep touch-editing comfortable
        val step = full.size.toFloat() / maxVertices.toFloat()
        return List(maxVertices) { i -> full[(i * step).toInt().coerceIn(0, full.lastIndex)] }
    }

    /** Parses STEP ASCII text and renders a crisp blueprint bitmap fitted to [bitmapW]x[bitmapH]. */
    fun parseToGuideBitmap(
        stepText: String,
        bitmapW: Int = 1280,
        bitmapH: Int = 720
    ): FittedCadGuide? {
        val pts3d = extractPoints(stepText)
        if (pts3d.size < 3) return null

        val (fitted, bounds) = projectAndAutoFit(pts3d, stageAspect = bitmapW.toFloat() / bitmapH.toFloat())
        val hull = computeConvexHull(fitted, maxVertices = 10)

        val bmp = Bitmap.createBitmap(bitmapW, bitmapH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(10, 14, 22))

        // Subtle CAD grid
        val gridPaint = Paint().apply {
            color = Color.argb(45, 100, 130, 180)
            strokeWidth = 1f
        }
        for (i in 1..15) {
            val x = bitmapW * (i / 16f)
            canvas.drawLine(x, 0f, x, bitmapH.toFloat(), gridPaint)
        }
        for (i in 1..8) {
            val y = bitmapH * (i / 9f)
            canvas.drawLine(0f, y, bitmapW.toFloat(), y, gridPaint)
        }

        // Draw CAD vertex cloud & wireframe segments
        val ptPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(185, 56, 189, 248)
            strokeWidth = 2f
            style = Paint.Style.FILL
        }
        for (p in fitted) {
            canvas.drawCircle(p.x * bitmapW, p.y * bitmapH, 2.2f, ptPaint)
        }

        // Draw outer silhouette hull
        if (hull.size >= 3) {
            val hullPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(217, 249, 59)
                strokeWidth = 3f
                style = Paint.Style.STROKE
            }
            val path = Path()
            hull.forEachIndexed { idx, p ->
                if (idx == 0) path.moveTo(p.x * bitmapW, p.y * bitmapH)
                else path.lineTo(p.x * bitmapW, p.y * bitmapH)
            }
            path.close()
            canvas.drawPath(path, hullPaint)
        }

        return FittedCadGuide(
            bitmap = bmp,
            normalizedBounds = bounds,
            hullPoints = hull,
            pointCount = pts3d.size
        )
    }
}

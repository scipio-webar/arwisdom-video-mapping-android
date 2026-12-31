package com.arwisdom.videomapping.math

import com.arwisdom.videomapping.model.Point2D
import kotlin.math.abs

/**
 * Exact projective homography, mesh grid subdivision, and polygon ear-clipping math
 * for distortion-free OpenGL ES video mapping.
 */
object HomographyMath {

    /**
     * Computes row-major 3x3 homography H mapping unit square:
     * (0,0)->p0, (1,0)->p1, (1,1)->p2, (0,1)->p3.
     */
    fun computeUnitToQuadHomography(
        p0: Point2D,
        p1: Point2D,
        p2: Point2D,
        p3: Point2D
    ): FloatArray {
        val dx1 = p1.x - p2.x
        val dx2 = p3.x - p2.x
        val dx3 = p0.x - p1.x + p2.x - p3.x

        val dy1 = p1.y - p2.y
        val dy2 = p3.y - p2.y
        val dy3 = p0.y - p1.y + p2.y - p3.y

        val det = dx1 * dy2 - dx2 * dy1
        if (abs(det) < 1e-7f) {
            return floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        }

        val g = (dx3 * dy2 - dx2 * dy3) / det
        val h = (dx1 * dy3 - dx3 * dy1) / det

        val a = p1.x - p0.x + g * p1.x
        val b = p3.x - p0.x + h * p3.x
        val c = p0.x
        val d = p1.y - p0.y + g * p1.y
        val e = p3.y - p0.y + h * p3.y
        val f = p0.y

        return floatArrayOf(a, b, c, d, e, f, g, h, 1f)
    }

    /**
     * Inverts a row-major 3x3 matrix and returns it in OpenGL column-major order for glUniformMatrix3fv.
     */
    fun invert3x3RowMajorToColMajor(m: FloatArray): FloatArray {
        val a = m[0]; val b = m[1]; val c = m[2]
        val d = m[3]; val e = m[4]; val f = m[5]
        val g = m[6]; val h = m[7]; val i = m[8]

        val coA = e * i - f * h
        val coB = -(d * i - f * g)
        val coC = d * h - e * g
        val coD = -(b * i - c * h)
        val coE = a * i - c * g
        val coF = -(a * h - b * g)
        val coG = b * f - c * e
        val coH = -(a * f - c * d)
        val coI = a * e - b * d

        val det = a * coA + b * coB + c * coC
        if (abs(det) < 1e-9f) {
            return floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        }
        val inv = 1f / det
        return floatArrayOf(
            coA * inv, coB * inv, coC * inv,
            coD * inv, coE * inv, coF * inv,
            coG * inv, coH * inv, coI * inv
        )
    }

    fun buildMeshGridPoints(corners: List<Point2D>, cols: Int, rows: Int): List<Point2D> {
        require(corners.size >= 4) { "Quad requires 4 corners" }
        val p0 = corners[0]; val p1 = corners[1]; val p2 = corners[2]; val p3 = corners[3]
        val pts = ArrayList<Point2D>((cols + 1) * (rows + 1))
        for (r in 0..rows) {
            val v = r.toFloat() / rows.toFloat()
            for (c in 0..cols) {
                val u = c.toFloat() / cols.toFloat()
                val topX = p0.x + (p1.x - p0.x) * u
                val topY = p0.y + (p1.y - p0.y) * u
                val botX = p3.x + (p2.x - p3.x) * u
                val botY = p3.y + (p2.y - p3.y) * u
                pts.add(Point2D(topX + (botX - topX) * v, topY + (botY - topY) * v))
            }
        }
        return pts
    }

    fun triangulatePolygon(pts: List<Point2D>): IntArray {
        if (pts.size < 3) return IntArray(0)
        val indices = pts.indices.toMutableList()
        var signedArea = 0f
        for (i in pts.indices) {
            val a = pts[i]
            val b = pts[(i + 1) % pts.size]
            signedArea += a.x * b.y - b.x * a.y
        }
        if (signedArea < 0f) indices.reverse()

        val tris = ArrayList<Int>()
        var guard = 0
        while (indices.size > 3 && guard++ < 500) {
            var earFound = false
            for (i in indices.indices) {
                val i0 = indices[(i - 1 + indices.size) % indices.size]
                val i1 = indices[i]
                val i2 = indices[(i + 1) % indices.size]
                val a = pts[i0]; val b = pts[i1]; val c = pts[i2]
                val cross = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x)
                if (cross <= 0f) continue

                var contains = false
                for (idx in indices) {
                    if (idx == i0 || idx == i1 || idx == i2) continue
                    if (pointInTriangle(pts[idx], a, b, c)) {
                        contains = true
                        break
                    }
                }
                if (!contains) {
                    tris.add(i0); tris.add(i1); tris.add(i2)
                    indices.removeAt(i)
                    earFound = true
                    break
                }
            }
            if (!earFound) break
        }
        if (indices.size == 3) {
            tris.add(indices[0]); tris.add(indices[1]); tris.add(indices[2])
        }
        return tris.toIntArray()
    }

    fun pointInTriangle(p: Point2D, a: Point2D, b: Point2D, c: Point2D): Boolean {
        val v0x = c.x - a.x; val v0y = c.y - a.y
        val v1x = b.x - a.x; val v1y = b.y - a.y
        val v2x = p.x - a.x; val v2y = p.y - a.y
        val dot00 = v0x * v0x + v0y * v0y
        val dot01 = v0x * v1x + v0y * v1y
        val dot02 = v0x * v2x + v0y * v2y
        val dot11 = v1x * v1x + v1y * v1y
        val dot12 = v1x * v2x + v1y * v2y
        val denom = dot00 * dot11 - dot01 * dot01
        if (abs(denom) < 1e-9f) return false
        val inv = 1f / denom
        val u = (dot11 * dot02 - dot01 * dot12) * inv
        val v = (dot00 * dot12 - dot01 * dot02) * inv
        return u >= 0f && v >= 0f && (u + v) <= 1f
    }

    fun pointInPolygon(px: Float, py: Float, pts: List<Point2D>): Boolean {
        if (pts.size < 3) return false
        var inside = false
        var j = pts.lastIndex
        for (i in pts.indices) {
            val xi = pts[i].x; val yi = pts[i].y
            val xj = pts[j].x; val yj = pts[j].y
            val intersect = ((yi > py) != (yj > py)) &&
                (px < (xj - xi) * (py - yi) / (yj - yi + 1e-9f) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }
}

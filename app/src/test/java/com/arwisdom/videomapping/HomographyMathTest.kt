package com.arwisdom.videomapping

import com.arwisdom.videomapping.math.HomographyMath
import com.arwisdom.videomapping.model.Point2D
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomographyMathTest {

    @Test
    fun inverseHomographyMapsQuadCornersBackToUnitSquare() {
        val p0 = Point2D(0.15f, 0.22f)
        val p1 = Point2D(0.82f, 0.14f)
        val p2 = Point2D(0.91f, 0.85f)
        val p3 = Point2D(0.10f, 0.78f)

        val h = HomographyMath.computeUnitToQuadHomography(p0, p1, p2, p3)
        val invCol = HomographyMath.invert3x3RowMajorToColMajor(h)

        fun applyColMajor(m: FloatArray, pt: Point2D): Point2D {
            val x = m[0] * pt.x + m[3] * pt.y + m[6]
            val y = m[1] * pt.x + m[4] * pt.y + m[7]
            val z = m[2] * pt.x + m[5] * pt.y + m[8]
            return Point2D(x / z, y / z)
        }

        val u0 = applyColMajor(invCol, p0)
        val u1 = applyColMajor(invCol, p1)
        val u2 = applyColMajor(invCol, p2)
        val u3 = applyColMajor(invCol, p3)

        assertEquals(0f, u0.x, 1e-4f); assertEquals(0f, u0.y, 1e-4f)
        assertEquals(1f, u1.x, 1e-4f); assertEquals(0f, u1.y, 1e-4f)
        assertEquals(1f, u2.x, 1e-4f); assertEquals(1f, u2.y, 1e-4f)
        assertEquals(0f, u3.x, 1e-4f); assertEquals(1f, u3.y, 1e-4f)
    }

    @Test
    fun meshGridGeneratesExpectedSubdivisionCount() {
        val corners = listOf(
            Point2D(0f, 0f), Point2D(1f, 0f), Point2D(1f, 1f), Point2D(0f, 1f)
        )
        val grid = HomographyMath.buildMeshGridPoints(corners, 3, 3)
        assertEquals(16, grid.size)
        assertEquals(0.5f, HomographyMath.buildMeshGridPoints(corners, 2, 2)[4].x, 1e-4f)
    }

    @Test
    fun earClippingTriangulatesQuadMask() {
        val quad = listOf(
            Point2D(0.2f, 0.2f), Point2D(0.8f, 0.2f),
            Point2D(0.8f, 0.8f), Point2D(0.2f, 0.8f)
        )
        val tris = HomographyMath.triangulatePolygon(quad)
        assertEquals(6, tris.size)
        assertTrue(HomographyMath.pointInPolygon(0.5f, 0.5f, quad))
    }

    @Test
    fun stepParserExtractsAndAutoFitsCartesianPoints() {
        val sampleStep = """
            ISO-10303-21;
            DATA;
            #10 = CARTESIAN_POINT('Origin', (0.0, 0.0, 0.0));
            #11 = CARTESIAN_POINT('Top', (50.0, 120.0, 10.0));
            #12 = CARTESIAN_POINT('Right', (100.0, 0.0, -5.0));
            #13 = CARTESIAN_POINT('Inner', (40.0, 30.0, 2.0));
            ENDSEC;
        """.trimIndent()
        val pts = com.arwisdom.videomapping.cad.StepModelParser.extractPoints(sampleStep)
        assertEquals(4, pts.size)
        val (fitted, bounds) = com.arwisdom.videomapping.cad.StepModelParser.projectAndAutoFit(pts)
        assertEquals(4, fitted.size)
        assertTrue(bounds.left >= 0.08f && bounds.right <= 0.92f)
        assertTrue(bounds.top >= 0.08f && bounds.bottom <= 0.92f)
        val hull = com.arwisdom.videomapping.cad.StepModelParser.computeConvexHull(fitted)
        assertEquals(3, hull.size)
    }

    @Test
    fun coneAndSpherePresetsGenerate49ControlPoints() {
        val cone = com.arwisdom.videomapping.model.createConeMeshSurface("c1", 1)
        val sphere = com.arwisdom.videomapping.model.createSphereMeshSurface("s1", 2)
        assertEquals(49, cone.points.size)
        assertEquals(49, sphere.points.size)
    }
}

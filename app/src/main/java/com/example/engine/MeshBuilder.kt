package com.example.engine

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Interleaved vertex format: pos(3) + normal(3) + color(3) + emissive(1) = 10 floats */
const val FLOATS_PER_VERTEX = 10
const val BYTES_PER_VERTEX = FLOATS_PER_VERTEX * 4

class GpuMesh(data: FloatArray) {
    val vertexCount: Int = data.size / FLOATS_PER_VERTEX
    private val buffer: FloatBuffer = ByteBuffer.allocateDirect(data.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(data)
            position(0)
        }

    fun bindAndDraw(
        aPos: Int,
        aNormal: Int,
        aColor: Int,
        aEmissive: Int,
    ) {
        if (vertexCount == 0) return
        buffer.position(0)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, BYTES_PER_VERTEX, buffer)
        GLES20.glEnableVertexAttribArray(aPos)

        buffer.position(3)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, BYTES_PER_VERTEX, buffer)
        GLES20.glEnableVertexAttribArray(aNormal)

        buffer.position(6)
        GLES20.glVertexAttribPointer(aColor, 3, GLES20.GL_FLOAT, false, BYTES_PER_VERTEX, buffer)
        GLES20.glEnableVertexAttribArray(aColor)

        buffer.position(9)
        GLES20.glVertexAttribPointer(aEmissive, 1, GLES20.GL_FLOAT, false, BYTES_PER_VERTEX, buffer)
        GLES20.glEnableVertexAttribArray(aEmissive)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }
}

class MeshBuilder {
    private val data = FloatArray(10240)
    private var buf = data
    private var size = 0

    private fun ensure(needed: Int) {
        if (size + needed > buf.size) {
            buf = buf.copyOf(maxOf(buf.size * 2, size + needed + 1024))
        }
    }

    fun vertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f,
    ) {
        ensure(FLOATS_PER_VERTEX)
        buf[size++] = x
        buf[size++] = y
        buf[size++] = z
        buf[size++] = nx
        buf[size++] = ny
        buf[size++] = nz
        buf[size++] = r
        buf[size++] = g
        buf[size++] = b
        buf[size++] = emissive
    }

    fun addTri(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f,
    ) {
        val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
        val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz)
        if (len > 1e-6f) {
            nx /= len; ny /= len; nz /= len
        } else {
            nx = 0f; ny = 1f; nz = 0f
        }
        vertex(x1, y1, z1, nx, ny, nz, r, g, b, emissive)
        vertex(x2, y2, z2, nx, ny, nz, r, g, b, emissive)
        vertex(x3, y3, z3, nx, ny, nz, r, g, b, emissive)
    }

    fun addQuad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f,
    ) {
        addTri(x1, y1, z1, x2, y2, z2, x3, y3, z3, r, g, b, emissive)
        addTri(x1, y1, z1, x3, y3, z3, x4, y4, z4, r, g, b, emissive)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f,
    ) {
        val x0 = cx - sx * 0.5f; val x1 = cx + sx * 0.5f
        val y0 = cy - sy * 0.5f; val y1 = cy + sy * 0.5f
        val z0 = cz - sz * 0.5f; val z1 = cz + sz * 0.5f
        // Front (-Z faces forward)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, emissive)
        // Back (+Z)
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, emissive)
        // Left (-X)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r, g, b, emissive)
        // Right (+X)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r, g, b, emissive)
        // Top (+Y)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b, emissive)
        // Bottom (-Y)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r * 0.65f, g * 0.65f, b * 0.65f, emissive)
    }

    /**
     * Add a sculpted symmetric automotive section between two vertical-Z slices.
     * Useful for tapered hoods, sloped windshields, narrow roofs, and fastback tails!
     */
    fun addLoftBox(
        yBottom0: Float, yTop0: Float, z0: Float, halfWBot0: Float, halfWTop0: Float,
        yBottom1: Float, yTop1: Float, z1: Float, halfWBot1: Float, halfWTop1: Float,
        r: Float, g: Float, b: Float,
        capFront: Boolean = true,
        capBack: Boolean = true,
        emissive: Float = 0f,
    ) {
        // z0 is closer to front (-Z), z1 is further back (+Z)
        val flbX = -halfWBot0; val frbX = halfWBot0; val fltX = -halfWTop0; val frtX = halfWTop0
        val blbX = -halfWBot1; val brbX = halfWBot1; val bltX = -halfWTop1; val brtX = halfWTop1

        // Top
        addQuad(fltX, yTop0, z0, bltX, yTop1, z1, brtX, yTop1, z1, frtX, yTop0, z0, r, g, b, emissive)
        // Bottom
        addQuad(flbX, yBottom0, z0, frbX, yBottom0, z0, brbX, yBottom1, z1, blbX, yBottom1, z1, r * 0.5f, g * 0.5f, b * 0.5f, emissive)
        // Left (-X)
        addQuad(flbX, yBottom0, z0, blbX, yBottom1, z1, bltX, yTop1, z1, fltX, yTop0, z0, r * 0.94f, g * 0.94f, b * 0.94f, emissive)
        // Right (+X)
        addQuad(frbX, yBottom0, z0, frtX, yTop0, z0, brtX, yTop1, z1, brbX, yBottom1, z1, r * 0.94f, g * 0.94f, b * 0.94f, emissive)
        if (capFront) {
            addQuad(frbX, yBottom0, z0, flbX, yBottom0, z0, fltX, yTop0, z0, frtX, yTop0, z0, r * 0.9f, g * 0.9f, b * 0.9f, emissive)
        }
        if (capBack) {
            addQuad(blbX, yBottom1, z1, brbX, yBottom1, z1, brtX, yTop1, z1, bltX, yTop1, z1, r * 0.9f, g * 0.9f, b * 0.9f, emissive)
        }
    }

    /**
     * Cross-section descriptor for sculpted rounded automotive bodies (smooth vertex normals,
     * crowned hoods/roofs, tumblehome side glass curve, and tucked lower rocker panels).
     */
    data class SculptSection(
        val z: Float,
        val yBot: Float,
        val yBelt: Float,
        val yShoulder: Float,
        val yTop: Float,
        val hwBot: Float,
        val hwBelt: Float,
        val hwShoulder: Float,
        val hwTop: Float,
        val crownLift: Float = 0.03f,
    )

    /**
     * Builds a silky-smooth rounded car shell from a chain of [SculptSection] rings with
     * averaged vertex normals across rings and around the perimeter so clearcoat reflections
     * flow seamlessly instead of looking boxy or faceted.
     */
    fun addSmoothRoundedBodyChain(
        sections: List<SculptSection>,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f,
    ) {
        if (sections.size < 2) return
        val nRing = 14
        val nSec = sections.size

        // Build 14-point perimeter (CCW looking from +Z toward -Z) with smooth rocker bevel,
        // subtle door character crease, rounded shoulder, and crowned hood/roof:
        // 0: bottom-center, 1: R-under, 2: R-rocker, 3: R-belt, 4: R-crease, 5: R-shoulder, 6: R-top,
        // 7: top-center, 8: L-top, 9: L-shoulder, 10: L-crease, 11: L-belt, 12: L-rocker, 13: L-under
        val px = Array(nSec) { FloatArray(nRing) }
        val py = Array(nSec) { FloatArray(nRing) }
        val pz = Array(nSec) { FloatArray(nRing) }

        for (i in 0 until nSec) {
            val s = sections[i]
            val z = s.z
            val h = s.yTop - s.yBot
            val yUnder = s.yBot + h * 0.04f
            val yRocker = s.yBot + h * 0.16f
            val yCrease = s.yBelt + (s.yShoulder - s.yBelt) * 0.48f
            val hwUnder = s.hwBot * 0.88f
            val hwRocker = (s.hwBot + s.hwBelt) * 0.51f
            val hwCrease = (s.hwBelt + s.hwShoulder) * 0.506f
            val yTopEdge = s.yTop + s.crownLift * 0.42f

            px[i][0] = 0f;         py[i][0] = s.yBot;       pz[i][0] = z
            px[i][1] = hwUnder;    py[i][1] = yUnder;       pz[i][1] = z
            px[i][2] = hwRocker;   py[i][2] = yRocker;      pz[i][2] = z
            px[i][3] = s.hwBelt;   py[i][3] = s.yBelt;      pz[i][3] = z
            px[i][4] = hwCrease;   py[i][4] = yCrease;      pz[i][4] = z
            px[i][5] = s.hwShoulder; py[i][5] = s.yShoulder; pz[i][5] = z
            px[i][6] = s.hwTop;    py[i][6] = yTopEdge;     pz[i][6] = z
            px[i][7] = 0f;         py[i][7] = s.yTop + s.crownLift; pz[i][7] = z
            px[i][8] = -s.hwTop;   py[i][8] = yTopEdge;     pz[i][8] = z
            px[i][9] = -s.hwShoulder; py[i][9] = s.yShoulder; pz[i][9] = z
            px[i][10] = -hwCrease; py[i][10] = yCrease;     pz[i][10] = z
            px[i][11] = -s.hwBelt; py[i][11] = s.yBelt;     pz[i][11] = z
            px[i][12] = -hwRocker; py[i][12] = yRocker;     pz[i][12] = z
            px[i][13] = -hwUnder;  py[i][13] = yUnder;      pz[i][13] = z
        }

        // Compute smooth vertex normals averaged from surrounding surface tangents
        val nx = Array(nSec) { FloatArray(nRing) }
        val ny = Array(nSec) { FloatArray(nRing) }
        val nz = Array(nSec) { FloatArray(nRing) }

        for (i in 0 until nSec) {
            val iPrev = (i - 1).coerceAtLeast(0)
            val iNext = (i + 1).coerceAtMost(nSec - 1)
            for (j in 0 until nRing) {
                val jPrev = (j - 1 + nRing) % nRing
                val jNext = (j + 1) % nRing

                // Tangent along ring (around perimeter, CCW from +Z looking -Z)
                val rx = px[i][jNext] - px[i][jPrev]
                val ry = py[i][jNext] - py[i][jPrev]
                val rz = pz[i][jNext] - pz[i][jPrev]

                // Tangent along length (+Z direction)
                val zx = px[iNext][j] - px[iPrev][j]
                val zy = py[iNext][j] - py[iPrev][j]
                val zz = pz[iNext][j] - pz[iPrev][j]

                // Cross(tangentRing, tangentLength): (+Y) x (+Z) = (+X) on right side -> outward!
                var cx = ry * zz - rz * zy
                var cy = rz * zx - rx * zz
                var cz = rx * zy - ry * zx
                val len = sqrt(cx * cx + cy * cy + cz * cz)
                if (len > 1e-5f) {
                    cx /= len; cy /= len; cz /= len
                } else {
                    cx = 0f; cy = 1f; cz = 0f
                }
                nx[i][j] = cx; ny[i][j] = cy; nz[i][j] = cz
            }
        }

        // Emit outward CCW triangles with smooth vertex normals & ambient-occluded lower sills
        for (i in 0 until nSec - 1) {
            for (j in 0 until nRing) {
                val jn = (j + 1) % nRing
                val shade0 = when (j) {
                    0, 1, 13 -> 0.48f
                    2, 12 -> 0.76f
                    3, 11 -> 0.94f
                    else -> 1.02f
                }
                val shade1 = when (jn) {
                    0, 1, 13 -> 0.48f
                    2, 12 -> 0.76f
                    3, 11 -> 0.94f
                    else -> 1.02f
                }

                vertex(px[i][j], py[i][j], pz[i][j], nx[i][j], ny[i][j], nz[i][j], (r * shade0).coerceAtMost(1f), (g * shade0).coerceAtMost(1f), (b * shade0).coerceAtMost(1f), emissive)
                vertex(px[i][jn], py[i][jn], pz[i][jn], nx[i][jn], ny[i][jn], nz[i][jn], (r * shade1).coerceAtMost(1f), (g * shade1).coerceAtMost(1f), (b * shade1).coerceAtMost(1f), emissive)
                vertex(px[i + 1][jn], py[i + 1][jn], pz[i + 1][jn], nx[i + 1][jn], ny[i + 1][jn], nz[i + 1][jn], (r * shade1).coerceAtMost(1f), (g * shade1).coerceAtMost(1f), (b * shade1).coerceAtMost(1f), emissive)

                vertex(px[i][j], py[i][j], pz[i][j], nx[i][j], ny[i][j], nz[i][j], (r * shade0).coerceAtMost(1f), (g * shade0).coerceAtMost(1f), (b * shade0).coerceAtMost(1f), emissive)
                vertex(px[i + 1][jn], py[i + 1][jn], pz[i + 1][jn], nx[i + 1][jn], ny[i + 1][jn], nz[i + 1][jn], (r * shade1).coerceAtMost(1f), (g * shade1).coerceAtMost(1f), (b * shade1).coerceAtMost(1f), emissive)
                vertex(px[i + 1][j], py[i + 1][j], pz[i + 1][j], nx[i + 1][j], ny[i + 1][j], nz[i + 1][j], (r * shade0).coerceAtMost(1f), (g * shade0).coerceAtMost(1f), (b * shade0).coerceAtMost(1f), emissive)
            }
        }

        // Front cap (-Z outward normal)
        val f = sections.first()
        val fCy = (f.yBot + f.yTop) * 0.5f
        for (j in 0 until nRing) {
            val jn = (j + 1) % nRing
            vertex(0f, fCy, f.z, 0f, 0f, -1f, r * 0.90f, g * 0.90f, b * 0.90f, emissive)
            vertex(px[0][jn], py[0][jn], pz[0][jn], 0f, 0f, -1f, r * 0.90f, g * 0.90f, b * 0.90f, emissive)
            vertex(px[0][j], py[0][j], pz[0][j], 0f, 0f, -1f, r * 0.90f, g * 0.90f, b * 0.90f, emissive)
        }

        // Rear cap (+Z outward normal)
        val bk = sections.last()
        val li = nSec - 1
        val bCy = (bk.yBot + bk.yTop) * 0.5f
        for (j in 0 until nRing) {
            val jn = (j + 1) % nRing
            vertex(0f, bCy, bk.z, 0f, 0f, 1f, r * 0.92f, g * 0.92f, b * 0.92f, emissive)
            vertex(px[li][j], py[li][j], pz[li][j], 0f, 0f, 1f, r * 0.92f, g * 0.92f, b * 0.92f, emissive)
            vertex(px[li][jn], py[li][jn], pz[li][jn], 0f, 0f, 1f, r * 0.92f, g * 0.92f, b * 0.92f, emissive)
        }
    }

    /**
     * Cylinder aligned along X-axis (for car wheels, rims, exhaust tips, coins).
     * Uses verified outward CCW winding and smooth radial normals so surfaces are never culled.
     */
    fun addCylinderX(
        cx: Float, cy: Float, cz: Float,
        radius: Float, width: Float, segments: Int,
        r: Float, g: Float, b: Float,
        capColorR: Float = r, capColorG: Float = g, capColorB: Float = b,
        emissive: Float = 0f,
    ) {
        val x0 = cx - width * 0.5f
        val x1 = cx + width * 0.5f
        val step = (2.0 * Math.PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val y0 = cy + c0 * radius; val z0 = cz + s0 * radius
            val y1 = cy + c1 * radius; val z1 = cz + s1 * radius

            // Outward side wall with smooth radial normals
            vertex(x0, y0, z0, 0f, c0, s0, r, g, b, emissive)
            vertex(x0, y1, z1, 0f, c1, s1, r, g, b, emissive)
            vertex(x1, y1, z1, 0f, c1, s1, r, g, b, emissive)
            vertex(x0, y0, z0, 0f, c0, s0, r, g, b, emissive)
            vertex(x1, y1, z1, 0f, c1, s1, r, g, b, emissive)
            vertex(x1, y0, z0, 0f, c0, s0, r, g, b, emissive)

            // Left cap (-X outward normal)
            vertex(x0, cy, cz, -1f, 0f, 0f, capColorR, capColorG, capColorB, emissive)
            vertex(x0, y1, z1, -1f, 0f, 0f, capColorR, capColorG, capColorB, emissive)
            vertex(x0, y0, z0, -1f, 0f, 0f, capColorR, capColorG, capColorB, emissive)

            // Right cap (+X outward normal)
            vertex(x1, cy, cz, 1f, 0f, 0f, capColorR, capColorG, capColorB, emissive)
            vertex(x1, y0, z0, 1f, 0f, 0f, capColorR, capColorG, capColorB, emissive)
            vertex(x1, y1, z1, 1f, 0f, 0f, capColorR, capColorG, capColorB, emissive)
        }
    }

    /**
     * Cylinder aligned along Z-axis (for rear-facing exhaust pipes & tailpipes).
     * Uses verified outward CCW winding and smooth radial normals.
     */
    fun addCylinderZ(
        cx: Float, cy: Float, cz: Float,
        radius: Float, length: Float, segments: Int,
        r: Float, g: Float, b: Float,
        capColorR: Float = r * 0.18f, capColorG: Float = g * 0.18f, capColorB: Float = b * 0.18f,
        emissive: Float = 0f,
    ) {
        val z0 = cz - length * 0.5f
        val z1 = cz + length * 0.5f
        val step = (2.0 * Math.PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val x0 = cx + c0 * radius; val y0 = cy + s0 * radius
            val x1 = cx + c1 * radius; val y1 = cy + s1 * radius

            // Outward side wall with smooth radial normals
            vertex(x0, y0, z0, c0, s0, 0f, r, g, b, emissive)
            vertex(x1, y1, z0, c1, s1, 0f, r, g, b, emissive)
            vertex(x1, y1, z1, c1, s1, 0f, r, g, b, emissive)
            vertex(x0, y0, z0, c0, s0, 0f, r, g, b, emissive)
            vertex(x1, y1, z1, c1, s1, 0f, r, g, b, emissive)
            vertex(x0, y0, z1, c0, s0, 0f, r, g, b, emissive)

            // Rear cap (+Z outward normal — dark inner tailpipe recess by default)
            vertex(cx, cy, z1, 0f, 0f, 1f, capColorR, capColorG, capColorB, emissive)
            vertex(x0, y0, z1, 0f, 0f, 1f, capColorR, capColorG, capColorB, emissive)
            vertex(x1, y1, z1, 0f, 0f, 1f, capColorR, capColorG, capColorB, emissive)

            // Front cap (-Z outward normal)
            vertex(cx, cy, z0, 0f, 0f, -1f, capColorR, capColorG, capColorB, emissive)
            vertex(x1, y1, z0, 0f, 0f, -1f, capColorR, capColorG, capColorB, emissive)
            vertex(x0, y0, z0, 0f, 0f, -1f, capColorR, capColorG, capColorB, emissive)
        }
    }

    /**
     * Rotated rectangular spoke bar radiating outward along angle [angleRad] in the Y-Z plane.
     */
    fun addSpokeBarX(
        cx: Float,
        innerR: Float,
        outerR: Float,
        halfThickness: Float,
        width: Float,
        angleRad: Float,
        r: Float, g: Float, b: Float,
    ) {
        val ca = cos(angleRad); val sa = sin(angleRad)
        val py = -sa * halfThickness; val pz = ca * halfThickness
        val iy = ca * innerR; val iz = sa * innerR
        val oy = ca * outerR; val oz = sa * outerR
        val x0 = cx - width * 0.5f; val x1 = cx + width * 0.5f

        val i0y = iy - py; val i0z = iz - pz
        val i1y = iy + py; val i1z = iz + pz
        val o0y = oy - py; val o0z = oz - pz
        val o1y = oy + py; val o1z = oz + pz

        // Outer (-X and +X) faces with verified outward CCW winding
        addQuad(x0, i0y, i0z, x0, i1y, i1z, x0, o1y, o1z, x0, o0y, o0z, r, g, b)
        addQuad(x1, i1y, i1z, x1, i0y, i0z, x1, o0y, o0z, x1, o1y, o1z, r, g, b)
        // Side edges
        addQuad(x0, i0y, i0z, x0, o0y, o0z, x1, o0y, o0z, x1, i0y, i0z, r * 0.8f, g * 0.8f, b * 0.8f)
        addQuad(x0, o1y, o1z, x0, i1y, i1z, x1, i1y, i1z, x1, o1y, o1z, r * 0.8f, g * 0.8f, b * 0.8f)
    }

    /**
     * Vertical cylinder / frustum aligned along Y-axis (Milad Tower, mountains, turntable, trees, nitro cans).
     * Uses verified outward CCW winding and smooth radial normals so surfaces are never culled.
     */
    fun addCylinderY(
        cx: Float, cy: Float, cz: Float,
        radiusBottom: Float, radiusTop: Float, height: Float, segments: Int,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f,
    ) {
        val y0 = cy
        val y1 = cy + height
        val step = (2.0 * Math.PI / segments).toFloat()
        val slopeY = (radiusBottom - radiusTop)
        val nLen = sqrt(height * height + slopeY * slopeY).coerceAtLeast(1e-5f)
        val ny = slopeY / nLen
        val nRad = height / nLen

        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val bx0 = cx + c0 * radiusBottom; val bz0 = cz + s0 * radiusBottom
            val bx1 = cx + c1 * radiusBottom; val bz1 = cz + s1 * radiusBottom
            val tx0 = cx + c0 * radiusTop; val tz0 = cz + s0 * radiusTop
            val tx1 = cx + c1 * radiusTop; val tz1 = cz + s1 * radiusTop

            // Outward side wall (reversed winding from previous buggy code!)
            vertex(bx0, y0, bz0, c0 * nRad, ny, s0 * nRad, r, g, b, emissive)
            vertex(tx0, y1, tz0, c0 * nRad, ny, s0 * nRad, r, g, b, emissive)
            vertex(tx1, y1, tz1, c1 * nRad, ny, s1 * nRad, r, g, b, emissive)
            vertex(bx0, y0, bz0, c0 * nRad, ny, s0 * nRad, r, g, b, emissive)
            vertex(tx1, y1, tz1, c1 * nRad, ny, s1 * nRad, r, g, b, emissive)
            vertex(bx1, y0, bz1, c1 * nRad, ny, s1 * nRad, r, g, b, emissive)

            if (radiusTop > 0.001f) {
                // Top cap (+Y outward normal)
                vertex(cx, y1, cz, 0f, 1f, 0f, r, g, b, emissive)
                vertex(tx1, y1, tz1, 0f, 1f, 0f, r, g, b, emissive)
                vertex(tx0, y1, tz0, 0f, 1f, 0f, r, g, b, emissive)
            }
            if (radiusBottom > 0.001f) {
                // Bottom cap (-Y outward normal)
                vertex(cx, y0, cz, 0f, -1f, 0f, r * 0.7f, g * 0.7f, b * 0.7f, emissive)
                vertex(bx0, y0, bz0, 0f, -1f, 0f, r * 0.7f, g * 0.7f, b * 0.7f, emissive)
                vertex(bx1, y0, bz1, 0f, -1f, 0f, r * 0.7f, g * 0.7f, b * 0.7f, emissive)
            }
        }
    }

    /**
     * Smooth hollow tire ring (outer tread + rounded inner & outer sidewalls) along X-axis.
     */
    fun addTireRingX(
        cx: Float,
        innerR: Float,
        outerR: Float,
        width: Float,
        segments: Int,
        r: Float, g: Float, b: Float,
    ) {
        val x0 = cx - width * 0.5f
        val x1 = cx + width * 0.5f
        val step = (2.0 * Math.PI / segments).toFloat()
        val bevel = (outerR - innerR) * 0.14f
        val shoulderR = outerR - bevel
        val xTread0 = x0 + width * 0.09f
        val xTread1 = x1 - width * 0.09f
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            // Outer flat tread
            vertex(xTread0, c0 * outerR, s0 * outerR, 0f, c0, s0, r, g, b)
            vertex(xTread0, c1 * outerR, s1 * outerR, 0f, c1, s1, r, g, b)
            vertex(xTread1, c1 * outerR, s1 * outerR, 0f, c1, s1, r, g, b)
            vertex(xTread0, c0 * outerR, s0 * outerR, 0f, c0, s0, r, g, b)
            vertex(xTread1, c1 * outerR, s1 * outerR, 0f, c1, s1, r, g, b)
            vertex(xTread1, c0 * outerR, s0 * outerR, 0f, c0, s0, r, g, b)
            // Left bevel shoulder
            vertex(x0, c0 * shoulderR, s0 * shoulderR, -0.6f, c0 * 0.8f, s0 * 0.8f, r * 1.15f, g * 1.15f, b * 1.15f)
            vertex(x0, c1 * shoulderR, s1 * shoulderR, -0.6f, c1 * 0.8f, s1 * 0.8f, r * 1.15f, g * 1.15f, b * 1.15f)
            vertex(xTread0, c1 * outerR, s1 * outerR, -0.3f, c1 * 0.95f, s1 * 0.95f, r, g, b)
            vertex(x0, c0 * shoulderR, s0 * shoulderR, -0.6f, c0 * 0.8f, s0 * 0.8f, r * 1.15f, g * 1.15f, b * 1.15f)
            vertex(xTread0, c1 * outerR, s1 * outerR, -0.3f, c1 * 0.95f, s1 * 0.95f, r, g, b)
            vertex(xTread0, c0 * outerR, s0 * outerR, -0.3f, c0 * 0.95f, s0 * 0.95f, r, g, b)
            // Right bevel shoulder
            vertex(xTread1, c0 * outerR, s0 * outerR, 0.3f, c0 * 0.95f, s0 * 0.95f, r, g, b)
            vertex(xTread1, c1 * outerR, s1 * outerR, 0.3f, c1 * 0.95f, s1 * 0.95f, r, g, b)
            vertex(x1, c1 * shoulderR, s1 * shoulderR, 0.6f, c1 * 0.8f, s1 * 0.8f, r * 1.15f, g * 1.15f, b * 1.15f)
            vertex(xTread1, c0 * outerR, s0 * outerR, 0.3f, c0 * 0.95f, s0 * 0.95f, r, g, b)
            vertex(x1, c1 * shoulderR, s1 * shoulderR, 0.6f, c1 * 0.8f, s1 * 0.8f, r * 1.15f, g * 1.15f, b * 1.15f)
            vertex(x1, c0 * shoulderR, s0 * shoulderR, 0.6f, c0 * 0.8f, s0 * 0.8f, r * 1.15f, g * 1.15f, b * 1.15f)
            // Left annular sidewall (-X)
            vertex(x0, c0 * innerR, s0 * innerR, -1f, 0f, 0f, r * 1.35f, g * 1.35f, b * 1.35f)
            vertex(x0, c1 * innerR, s1 * innerR, -1f, 0f, 0f, r * 1.35f, g * 1.35f, b * 1.35f)
            vertex(x0, c1 * shoulderR, s1 * shoulderR, -1f, 0f, 0f, r * 1.15f, g * 1.15f, b * 1.15f)
            vertex(x0, c0 * innerR, s0 * innerR, -1f, 0f, 0f, r * 1.35f, g * 1.35f, b * 1.35f)
            vertex(x0, c1 * shoulderR, s1 * shoulderR, -1f, 0f, 0f, r * 1.15f, g * 1.15f, b * 1.15f)
            vertex(x0, c0 * shoulderR, s0 * shoulderR, -1f, 0f, 0f, r * 1.15f, g * 1.15f, b * 1.15f)
            // Right annular sidewall (+X)
            vertex(x1, c0 * innerR, s0 * innerR, 1f, 0f, 0f, r * 1.35f, g * 1.35f, b * 1.35f)
            vertex(x1, c1 * shoulderR, s1 * shoulderR, 1f, 0f, 0f, r * 1.15f, g * 1.15f, b * 1.15f)
            vertex(x1, c1 * innerR, s1 * innerR, 1f, 0f, 0f, r * 1.35f, g * 1.35f, b * 1.35f)
            vertex(x1, c0 * innerR, s0 * innerR, 1f, 0f, 0f, r * 1.35f, g * 1.35f, b * 1.35f)
            vertex(x1, c0 * shoulderR, s0 * shoulderR, 1f, 0f, 0f, r * 1.15f, g * 1.15f, b * 1.15f)
            vertex(x1, c1 * shoulderR, s1 * shoulderR, 1f, 0f, 0f, r * 1.15f, g * 1.15f, b * 1.15f)
        }
    }

    /**
     * Smooth ellipsoid with verified outward CCW winding and true analytic normals.
     * Ideal for organic human heads, rounded shoulders, torsos, joints, and hair/scarves.
     */
    fun addEllipsoid(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        latSegs: Int, lonSegs: Int,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f,
    ) {
        val latStep = (Math.PI / latSegs).toFloat()
        val lonStep = (2.0 * Math.PI / lonSegs).toFloat()
        val invRx2 = 1f / (rx * rx).coerceAtLeast(1e-6f)
        val invRy2 = 1f / (ry * ry).coerceAtLeast(1e-6f)
        val invRz2 = 1f / (rz * rz).coerceAtLeast(1e-6f)

        fun emitV(theta: Float, phi: Float) {
            val st = sin(theta); val ct = cos(theta)
            val sp = sin(phi); val cp = cos(phi)
            val dx = rx * st * cp
            val dy = ry * ct
            val dz = rz * st * sp
            var nx = dx * invRx2
            var ny = dy * invRy2
            var nz = dz * invRz2
            val len = sqrt(nx * nx + ny * ny + nz * nz)
            if (len > 1e-5f) {
                nx /= len; ny /= len; nz /= len
            } else {
                nx = 0f; ny = if (ct >= 0f) 1f else -1f; nz = 0f
            }
            vertex(cx + dx, cy + dy, cz + dz, nx, ny, nz, r, g, b, emissive)
        }

        for (i in 0 until latSegs) {
            val t0 = i * latStep
            val t1 = (i + 1) * latStep
            for (j in 0 until lonSegs) {
                val p0 = j * lonStep
                val p1 = (j + 1) * lonStep
                // Verified outward CCW: (+phi) x (+theta) = (+Z) x (-Y) = (+X) at (t=PI/2, p=0)
                if (i > 0) {
                    emitV(t0, p0)
                    emitV(t0, p1)
                    emitV(t1, p1)
                }
                if (i < latSegs - 1) {
                    emitV(t0, p0)
                    emitV(t1, p1)
                    emitV(t1, p0)
                }
            }
        }
    }

    fun build(): GpuMesh = GpuMesh(buf.copyOf(size))
}

fun hexToRgb(hex: Long): Triple<Float, Float, Float> {
    val r = ((hex shr 16) and 0xFF) / 255f
    val g = ((hex shr 8) and 0xFF) / 255f
    val b = (hex and 0xFF) / 255f
    return Triple(r, g, b)
}

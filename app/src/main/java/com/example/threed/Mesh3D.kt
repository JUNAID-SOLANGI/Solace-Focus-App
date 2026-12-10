package com.example.threed

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex layout: [x, y, z, nx, ny, nz] (6 floats = 24 bytes per vertex).
 */
class Mesh3D(
    vertices: FloatArray,
    indices: ShortArray,
) {
    val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }

    val indexBuffer: ShortBuffer = ByteBuffer
        .allocateDirect(indices.size * 2)
        .order(ByteOrder.nativeOrder())
        .asShortBuffer()
        .apply {
            put(indices)
            position(0)
        }

    val indexCount: Int = indices.size

    companion object {
        const val STRIDE_BYTES = 6 * 4
    }
}

object SolaceMeshes {
    val sphere: Mesh3D by lazy { createSphere(16, 22) }
    val box: Mesh3D by lazy { createBox() }
    val cylinder: Mesh3D by lazy { createFrustumCylinder(1f, 1f, 18) }
    val taperedTrunk: Mesh3D by lazy { createFrustumCylinder(1f, 0.58f, 18) }
    val taperedTower: Mesh3D by lazy { createFrustumCylinder(1f, 0.62f, 16) }
    val basketMesh: Mesh3D by lazy { createFrustumCylinder(0.76f, 1f, 18) }
    val cone: Mesh3D by lazy { createCone(18) }
    val pyramid4: Mesh3D by lazy { createCone(4) }
    val gableRoof: Mesh3D by lazy { createGableRoof() }
    val disc: Mesh3D by lazy { createDisc(28) }
    val ring: Mesh3D by lazy { createTorusArc(28, 10, (2.0 * PI).toFloat(), 1f, 0.085f) }
    val rainbowArc: Mesh3D by lazy { createTorusArc(30, 8, PI.toFloat(), 1f, 0.036f) }
    val islandBase: Mesh3D by lazy { createIslandBase(34) }
    val leafBlade: Mesh3D by lazy { createLeafBlade() }

    private fun createSphere(latBands: Int, lonBands: Int): Mesh3D {
        val verts = ArrayList<Float>((latBands + 1) * (lonBands + 1) * 6)
        val idx = ArrayList<Short>(latBands * lonBands * 6)
        for (lat in 0..latBands) {
            val theta = lat * PI / latBands
            val sinT = sin(theta).toFloat()
            val cosT = cos(theta).toFloat()
            for (lon in 0..lonBands) {
                val phi = lon * 2.0 * PI / lonBands
                val sinP = sin(phi).toFloat()
                val cosP = cos(phi).toFloat()
                val x = cosP * sinT
                val y = cosT
                val z = sinP * sinT
                verts.add(x); verts.add(y); verts.add(z)
                verts.add(x); verts.add(y); verts.add(z)
            }
        }
        val stride = lonBands + 1
        for (lat in 0 until latBands) {
            for (lon in 0 until lonBands) {
                val first = (lat * stride + lon).toShort()
                val second = ((lat + 1) * stride + lon).toShort()
                idx.add(first); idx.add((first + 1).toShort()); idx.add(second)
                idx.add(second); idx.add((first + 1).toShort()); idx.add((second + 1).toShort())
            }
        }
        return Mesh3D(verts.toFloatArray(), idx.toShortArray())
    }

    private fun createBox(): Mesh3D {
        val faces = listOf(
            // Front (+Z)
            FaceSpec(floatArrayOf(0f, 0f, 1f), arrayOf(
                floatArrayOf(-0.5f, -0.5f, 0.5f), floatArrayOf(0.5f, -0.5f, 0.5f),
                floatArrayOf(0.5f, 0.5f, 0.5f), floatArrayOf(-0.5f, 0.5f, 0.5f),
            )),
            // Back (-Z)
            FaceSpec(floatArrayOf(0f, 0f, -1f), arrayOf(
                floatArrayOf(0.5f, -0.5f, -0.5f), floatArrayOf(-0.5f, -0.5f, -0.5f),
                floatArrayOf(-0.5f, 0.5f, -0.5f), floatArrayOf(0.5f, 0.5f, -0.5f),
            )),
            // Right (+X)
            FaceSpec(floatArrayOf(1f, 0f, 0f), arrayOf(
                floatArrayOf(0.5f, -0.5f, 0.5f), floatArrayOf(0.5f, -0.5f, -0.5f),
                floatArrayOf(0.5f, 0.5f, -0.5f), floatArrayOf(0.5f, 0.5f, 0.5f),
            )),
            // Left (-X)
            FaceSpec(floatArrayOf(-1f, 0f, 0f), arrayOf(
                floatArrayOf(-0.5f, -0.5f, -0.5f), floatArrayOf(-0.5f, -0.5f, 0.5f),
                floatArrayOf(-0.5f, 0.5f, 0.5f), floatArrayOf(-0.5f, 0.5f, -0.5f),
            )),
            // Top (+Y)
            FaceSpec(floatArrayOf(0f, 1f, 0f), arrayOf(
                floatArrayOf(-0.5f, 0.5f, 0.5f), floatArrayOf(0.5f, 0.5f, 0.5f),
                floatArrayOf(0.5f, 0.5f, -0.5f), floatArrayOf(-0.5f, 0.5f, -0.5f),
            )),
            // Bottom (-Y)
            FaceSpec(floatArrayOf(0f, -1f, 0f), arrayOf(
                floatArrayOf(-0.5f, -0.5f, -0.5f), floatArrayOf(0.5f, -0.5f, -0.5f),
                floatArrayOf(0.5f, -0.5f, 0.5f), floatArrayOf(-0.5f, -0.5f, 0.5f),
            )),
        )
        val verts = ArrayList<Float>(faces.size * 24)
        val idx = ArrayList<Short>(faces.size * 6)
        faces.forEachIndexed { f, spec ->
            val base = (f * 4).toShort()
            for (p in spec.pts) {
                verts.add(p[0]); verts.add(p[1]); verts.add(p[2])
                verts.add(spec.n[0]); verts.add(spec.n[1]); verts.add(spec.n[2])
            }
            idx.add(base); idx.add((base + 1).toShort()); idx.add((base + 2).toShort())
            idx.add(base); idx.add((base + 2).toShort()); idx.add((base + 3).toShort())
        }
        return Mesh3D(verts.toFloatArray(), idx.toShortArray())
    }

    private class FaceSpec(val n: FloatArray, val pts: Array<FloatArray>)

    private fun createFrustumCylinder(bottomR: Float, topR: Float, segments: Int): Mesh3D {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        val slope = bottomR - topR
        val invLen = 1f / sqrt(1f + slope * slope)

        // Side wall: y in [0, 1]
        val sideStart = 0
        for (i in 0..segments) {
            val a = (i * 2.0 * PI / segments).toFloat()
            val c = cos(a); val s = sin(a)
            val nx = c * invLen; val ny = slope * invLen; val nz = s * invLen
            verts.add(bottomR * c); verts.add(0f); verts.add(bottomR * s)
            verts.add(nx); verts.add(ny); verts.add(nz)
            verts.add(topR * c); verts.add(1f); verts.add(topR * s)
            verts.add(nx); verts.add(ny); verts.add(nz)
        }
        for (i in 0 until segments) {
            val b0 = (sideStart + i * 2).toShort()
            val t0 = (b0 + 1).toShort()
            val b1 = (b0 + 2).toShort()
            val t1 = (b0 + 3).toShort()
            idx.add(b0); idx.add(t0); idx.add(b1)
            idx.add(b1); idx.add(t0); idx.add(t1)
        }

        // Top cap
        val topCenter = (verts.size / 6).toShort()
        verts.add(0f); verts.add(1f); verts.add(0f); verts.add(0f); verts.add(1f); verts.add(0f)
        for (i in 0..segments) {
            val a = (i * 2.0 * PI / segments).toFloat()
            verts.add(topR * cos(a)); verts.add(1f); verts.add(topR * sin(a))
            verts.add(0f); verts.add(1f); verts.add(0f)
        }
        for (i in 0 until segments) {
            idx.add(topCenter); idx.add((topCenter + 1 + i + 1).toShort()); idx.add((topCenter + 1 + i).toShort())
        }

        // Bottom cap
        val botCenter = (verts.size / 6).toShort()
        verts.add(0f); verts.add(0f); verts.add(0f); verts.add(0f); verts.add(-1f); verts.add(0f)
        for (i in 0..segments) {
            val a = (i * 2.0 * PI / segments).toFloat()
            verts.add(bottomR * cos(a)); verts.add(0f); verts.add(bottomR * sin(a))
            verts.add(0f); verts.add(-1f); verts.add(0f)
        }
        for (i in 0 until segments) {
            idx.add(botCenter); idx.add((botCenter + 1 + i).toShort()); idx.add((botCenter + 1 + i + 1).toShort())
        }

        return Mesh3D(verts.toFloatArray(), idx.toShortArray())
    }

    private fun createCone(segments: Int): Mesh3D {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        val offset = if (segments == 4) (PI / 4.0).toFloat() else 0f
        for (i in 0 until segments) {
            val a0 = (i * 2.0 * PI / segments).toFloat() + offset
            val a1 = ((i + 1) * 2.0 * PI / segments).toFloat() + offset
            val x0 = cos(a0); val z0 = sin(a0)
            val x1 = cos(a1); val z1 = sin(a1)
            val midA = (a0 + a1) * 0.5f
            val nx = cos(midA) * 0.707f
            val ny = 0.707f
            val nz = sin(midA) * 0.707f
            val base = (verts.size / 6).toShort()
            verts.add(x0); verts.add(0f); verts.add(z0); verts.add(nx); verts.add(ny); verts.add(nz)
            verts.add(0f); verts.add(1f); verts.add(0f); verts.add(nx); verts.add(ny); verts.add(nz)
            verts.add(x1); verts.add(0f); verts.add(z1); verts.add(nx); verts.add(ny); verts.add(nz)
            idx.add(base); idx.add((base + 1).toShort()); idx.add((base + 2).toShort())
        }
        val botCenter = (verts.size / 6).toShort()
        verts.add(0f); verts.add(0f); verts.add(0f); verts.add(0f); verts.add(-1f); verts.add(0f)
        for (i in 0..segments) {
            val a = (i * 2.0 * PI / segments).toFloat() + offset
            verts.add(cos(a)); verts.add(0f); verts.add(sin(a))
            verts.add(0f); verts.add(-1f); verts.add(0f)
        }
        for (i in 0 until segments) {
            idx.add(botCenter); idx.add((botCenter + 1 + i).toShort()); idx.add((botCenter + 1 + i + 1).toShort())
        }
        return Mesh3D(verts.toFloatArray(), idx.toShortArray())
    }

    /**
     * Pitched roof prism: X in [-0.5, 0.5], Y in [0, 1], Z in [-0.5, 0.5], ridge along Z.
     */
    private fun createGableRoof(): Mesh3D {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        fun addTri(a: FloatArray, b: FloatArray, c: FloatArray) {
            val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
            val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            nx /= len; ny /= len; nz /= len
            val base = (verts.size / 6).toShort()
            for (p in arrayOf(a, b, c)) {
                verts.add(p[0]); verts.add(p[1]); verts.add(p[2])
                verts.add(nx); verts.add(ny); verts.add(nz)
            }
            idx.add(base); idx.add((base + 1).toShort()); idx.add((base + 2).toShort())
        }
        val fl = floatArrayOf(-0.5f, 0f, 0.5f)
        val fr = floatArrayOf(0.5f, 0f, 0.5f)
        val bl = floatArrayOf(-0.5f, 0f, -0.5f)
        val br = floatArrayOf(0.5f, 0f, -0.5f)
        val ft = floatArrayOf(0f, 1f, 0.5f)
        val bt = floatArrayOf(0f, 1f, -0.5f)

        // Front & back gables
        addTri(fl, fr, ft)
        addTri(br, bl, bt)
        // Right slope
        addTri(fr, br, bt)
        addTri(fr, bt, ft)
        // Left slope
        addTri(bl, fl, ft)
        addTri(bl, ft, bt)
        // Bottom
        addTri(bl, br, fr)
        addTri(bl, fr, fl)
        return Mesh3D(verts.toFloatArray(), idx.toShortArray())
    }

    private fun createDisc(segments: Int): Mesh3D {
        val verts = ArrayList<Float>((segments + 2) * 6)
        val idx = ArrayList<Short>(segments * 3)
        verts.add(0f); verts.add(0f); verts.add(0f); verts.add(0f); verts.add(1f); verts.add(0f)
        for (i in 0..segments) {
            val a = (i * 2.0 * PI / segments).toFloat()
            verts.add(cos(a)); verts.add(0f); verts.add(sin(a))
            verts.add(0f); verts.add(1f); verts.add(0f)
        }
        for (i in 0 until segments) {
            idx.add(0); idx.add((i + 2).toShort()); idx.add((i + 1).toShort())
        }
        return Mesh3D(verts.toFloatArray(), idx.toShortArray())
    }

    private fun createTorusArc(
        majorSegs: Int,
        minorSegs: Int,
        arcRadians: Float,
        majorR: Float,
        minorR: Float,
    ): Mesh3D {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        val inXY = arcRadians < 4f // Rainbow sits upright in XY plane; halo ring sits in XZ plane
        for (i in 0..majorSegs) {
            val u = i.toFloat() / majorSegs * arcRadians
            val cu = cos(u); val su = sin(u)
            for (j in 0..minorSegs) {
                val v = (j.toFloat() / minorSegs * 2.0 * PI).toFloat()
                val cv = cos(v); val sv = sin(v)
                val x: Float; val y: Float; val z: Float
                val nx: Float; val ny: Float; val nz: Float
                if (inXY) {
                    x = (majorR + minorR * cv) * cu
                    y = (majorR + minorR * cv) * su
                    z = minorR * sv
                    nx = cv * cu; ny = cv * su; nz = sv
                } else {
                    x = (majorR + minorR * cv) * cu
                    y = minorR * sv
                    z = (majorR + minorR * cv) * su
                    nx = cv * cu; ny = sv; nz = cv * su
                }
                verts.add(x); verts.add(y); verts.add(z)
                verts.add(nx); verts.add(ny); verts.add(nz)
            }
        }
        val stride = minorSegs + 1
        for (i in 0 until majorSegs) {
            for (j in 0 until minorSegs) {
                val a = (i * stride + j).toShort()
                val b = ((i + 1) * stride + j).toShort()
                idx.add(a); idx.add(b); idx.add((a + 1).toShort())
                idx.add((a + 1).toShort()); idx.add(b); idx.add((b + 1).toShort())
            }
        }
        return Mesh3D(verts.toFloatArray(), idx.toShortArray())
    }

    /**
     * Sculpted floating 3D island earth cliff (y from 0 down to -0.45f, radius 1f at rim tapering to 0.35f).
     */
    private fun createIslandBase(segments: Int): Mesh3D {
        val verts = ArrayList<Float>()
        val idx = ArrayList<Short>()
        val rings = listOf(
            0.0f to 1.00f,
            -0.08f to 0.98f,
            -0.22f to 0.84f,
            -0.36f to 0.56f,
            -0.46f to 0.22f,
        )
        for ((rIdx, pair) in rings.withIndex()) {
            val (ry, rr) = pair
            for (i in 0..segments) {
                val a = (i * 2.0 * PI / segments).toFloat()
                val facet = 1f + 0.035f * sin(a * 5f + rIdx * 0.7f)
                val x = rr * facet * cos(a)
                val z = rr * facet * sin(a)
                val nLen = hypot(x, -ry + 0.2f).coerceAtLeast(0.01f)
                verts.add(x); verts.add(ry); verts.add(z)
                verts.add(x / nLen); verts.add(-0.38f); verts.add(z / nLen)
            }
        }
        val stride = segments + 1
        for (r in 0 until rings.size - 1) {
            for (i in 0 until segments) {
                val a = (r * stride + i).toShort()
                val b = ((r + 1) * stride + i).toShort()
                idx.add(a); idx.add((a + 1).toShort()); idx.add(b)
                idx.add(b); idx.add((a + 1).toShort()); idx.add((b + 1).toShort())
            }
        }
        val botIdx = (verts.size / 6).toShort()
        verts.add(0f); verts.add(-0.49f); verts.add(0f); verts.add(0f); verts.add(-1f); verts.add(0f)
        val lastRingStart = (rings.size - 1) * stride
        for (i in 0 until segments) {
            idx.add(botIdx); idx.add((lastRingStart + i).toShort()); idx.add((lastRingStart + i + 1).toShort())
        }
        return Mesh3D(verts.toFloatArray(), idx.toShortArray())
    }

    private fun createLeafBlade(): Mesh3D {
        val verts = floatArrayOf(
            0f, 0f, 0f,       0f, 1f, 0f,
            0.35f, 0.12f, -0.22f,  0f, 1f, 0f,
            1.0f, 0.05f, 0f,  0f, 1f, 0f,
            0.35f, 0.12f, 0.22f,   0f, 1f, 0f,
        )
        val idx = shortArrayOf(0, 1, 2, 0, 2, 3, 0, 2, 1, 0, 3, 2)
        return Mesh3D(verts, idx)
    }
}

package com.example.threed

import android.opengl.Matrix
import kotlin.math.cos
import kotlin.math.sin

object Mat4 {
    fun create(): FloatArray = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }

    fun identity(m: FloatArray) {
        Matrix.setIdentityM(m, 0)
    }

    fun copy(src: FloatArray, dst: FloatArray) {
        System.arraycopy(src, 0, dst, 0, 16)
    }

    fun perspective(m: FloatArray, fovYDeg: Float, aspect: Float, near: Float, far: Float) {
        Matrix.perspectiveM(m, 0, fovYDeg, aspect.coerceAtLeast(0.1f), near, far)
    }

    fun lookAt(
        m: FloatArray,
        eyeX: Float, eyeY: Float, eyeZ: Float,
        centerX: Float, centerY: Float, centerZ: Float,
        upX: Float = 0f, upY: Float = 1f, upZ: Float = 0f,
    ) {
        Matrix.setLookAtM(m, 0, eyeX, eyeY, eyeZ, centerX, centerY, centerZ, upX, upY, upZ)
    }

    fun multiply(out: FloatArray, lhs: FloatArray, rhs: FloatArray) {
        Matrix.multiplyMM(out, 0, lhs, 0, rhs, 0)
    }

    fun translate(m: FloatArray, x: Float, y: Float, z: Float) {
        Matrix.translateM(m, 0, x, y, z)
    }

    fun rotateX(m: FloatArray, angleDeg: Float) {
        if (angleDeg != 0f) Matrix.rotateM(m, 0, angleDeg, 1f, 0f, 0f)
    }

    fun rotateY(m: FloatArray, angleDeg: Float) {
        if (angleDeg != 0f) Matrix.rotateM(m, 0, angleDeg, 0f, 1f, 0f)
    }

    fun rotateZ(m: FloatArray, angleDeg: Float) {
        if (angleDeg != 0f) Matrix.rotateM(m, 0, angleDeg, 0f, 0f, 1f)
    }

    fun scale(m: FloatArray, x: Float, y: Float, z: Float) {
        Matrix.scaleM(m, 0, x, y, z)
    }

    /**
     * Computes inverse-transpose 3x3 normal matrix from a 4x4 column-major model matrix.
     */
    fun computeNormalMatrix3x3(model: FloatArray, tmpInv: FloatArray, tmpTrans: FloatArray, out9: FloatArray) {
        val ok = Matrix.invertM(tmpInv, 0, model, 0)
        if (!ok) {
            out9[0] = 1f; out9[1] = 0f; out9[2] = 0f
            out9[3] = 0f; out9[4] = 1f; out9[5] = 0f
            out9[6] = 0f; out9[7] = 0f; out9[8] = 1f
            return
        }
        Matrix.transposeM(tmpTrans, 0, tmpInv, 0)
        out9[0] = tmpTrans[0]; out9[1] = tmpTrans[1]; out9[2] = tmpTrans[2]
        out9[3] = tmpTrans[4]; out9[4] = tmpTrans[5]; out9[5] = tmpTrans[6]
        out9[6] = tmpTrans[8]; out9[7] = tmpTrans[9]; out9[8] = tmpTrans[10]
    }

    /**
     * Projects a 3D world point (wx, wy, wz) to 2D viewport pixel coordinates (sx, sy) and NDC depth z.
     * Returns null if behind camera (w <= 0).
     */
    fun projectToScreen(
        wx: Float,
        wy: Float,
        wz: Float,
        viewProj: FloatArray,
        viewportW: Float,
        viewportH: Float,
    ): ScreenPoint? {
        val cx = viewProj[0] * wx + viewProj[4] * wy + viewProj[8] * wz + viewProj[12]
        val cy = viewProj[1] * wx + viewProj[5] * wy + viewProj[9] * wz + viewProj[13]
        val cz = viewProj[2] * wx + viewProj[6] * wy + viewProj[10] * wz + viewProj[14]
        val cw = viewProj[3] * wx + viewProj[7] * wy + viewProj[11] * wz + viewProj[15]
        if (cw <= 0.001f) return null
        val ndcX = cx / cw
        val ndcY = cy / cw
        val ndcZ = cz / cw
        val sx = (ndcX * 0.5f + 0.5f) * viewportW
        val sy = (0.5f - ndcY * 0.5f) * viewportH
        return ScreenPoint(sx, sy, ndcZ)
    }

    fun orbitEye(
        yawDeg: Float,
        pitchDeg: Float,
        distance: Float,
        targetX: Float = 0f,
        targetY: Float = 0f,
        targetZ: Float = 0f,
    ): FloatArray {
        val yawRad = Math.toRadians(yawDeg.toDouble())
        val pitchRad = Math.toRadians(pitchDeg.toDouble())
        val horiz = distance * cos(pitchRad)
        val x = targetX + (horiz * sin(yawRad)).toFloat()
        val y = targetY + (distance * sin(pitchRad)).toFloat()
        val z = targetZ + (horiz * cos(yawRad)).toFloat()
        return floatArrayOf(x, y, z)
    }
}

data class ScreenPoint(
    val x: Float,
    val y: Float,
    val ndcZ: Float,
)

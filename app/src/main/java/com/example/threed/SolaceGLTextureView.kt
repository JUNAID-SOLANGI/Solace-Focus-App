package com.example.threed

import android.graphics.SurfaceTexture
import android.opengl.GLES20
import android.view.TextureView
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.viewinterop.AndroidView
import java.util.concurrent.atomic.AtomicBoolean
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLContext
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.egl.EGLSurface

interface SolaceSceneRenderer {
    fun render(
        shader: Toy3DShader,
        width: Int,
        height: Int,
        timeSec: Float,
        yawDeg: Float,
        pitchDeg: Float,
        zoom: Float,
    )
}

class Toy3DShader {
    private var program = 0
    private var aPosition = -1
    private var aNormal = -1
    private var uMVPMatrix = -1
    private var uNormalMatrix = -1
    private var uColor = -1
    private var uLightDir = -1
    private var uSkyAmbient = -1
    private var uGroundAmbient = -1
    private var uEmissive = -1
    private var uSpecular = -1
    private var uShininess = -1
    private var uRimStrength = -1
    private var uAlpha = -1

    private val tmpModel = Mat4.create()
    private val tmpMVP = Mat4.create()
    private val tmpInv = Mat4.create()
    private val tmpTrans = Mat4.create()
    private val tmpNorm9 = FloatArray(9)

    val viewProjMatrix = Mat4.create()

    fun init(): Boolean {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        if (vs == 0 || fs == 0) return false
        program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        val linked = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linked, 0)
        if (linked[0] == 0) {
            GLES20.glDeleteProgram(program)
            program = 0
            return false
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)

        aPosition = GLES20.glGetAttribLocation(program, "aPosition")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        uMVPMatrix = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        uNormalMatrix = GLES20.glGetUniformLocation(program, "uNormalMatrix")
        uColor = GLES20.glGetUniformLocation(program, "uColor")
        uLightDir = GLES20.glGetUniformLocation(program, "uLightDir")
        uSkyAmbient = GLES20.glGetUniformLocation(program, "uSkyAmbient")
        uGroundAmbient = GLES20.glGetUniformLocation(program, "uGroundAmbient")
        uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")
        uSpecular = GLES20.glGetUniformLocation(program, "uSpecular")
        uShininess = GLES20.glGetUniformLocation(program, "uShininess")
        uRimStrength = GLES20.glGetUniformLocation(program, "uRimStrength")
        uAlpha = GLES20.glGetUniformLocation(program, "uAlpha")
        return true
    }

    fun beginFrame(
        clearR: Float,
        clearG: Float,
        clearB: Float,
        lightX: Float,
        lightY: Float,
        lightZ: Float,
        skyR: Float = 0.96f,
        skyG: Float = 0.98f,
        skyB: Float = 1.0f,
        groundR: Float = 0.56f,
        groundG: Float = 0.62f,
        groundB: Float = 0.52f,
    ) {
        GLES20.glClearColor(clearR, clearG, clearB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glUseProgram(program)

        val len = kotlin.math.sqrt(lightX * lightX + lightY * lightY + lightZ * lightZ).coerceAtLeast(0.001f)
        GLES20.glUniform3f(uLightDir, lightX / len, lightY / len, lightZ / len)
        GLES20.glUniform3f(uSkyAmbient, skyR, skyG, skyB)
        GLES20.glUniform3f(uGroundAmbient, groundR, groundG, groundB)
    }

    fun draw(
        mesh: Mesh3D,
        modelMatrix: FloatArray,
        r: Float,
        g: Float,
        b: Float,
        alpha: Float = 1f,
        emissive: Float = 0f,
        specular: Float = 0.16f,
        shininess: Float = 24f,
        rimStrength: Float = 0.24f,
        cullFace: Boolean = true,
        depthWrite: Boolean = true,
    ) {
        if (program == 0) return
        if (cullFace) GLES20.glEnable(GLES20.GL_CULL_FACE) else GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(depthWrite)

        Mat4.multiply(tmpMVP, viewProjMatrix, modelMatrix)
        Mat4.computeNormalMatrix3x3(modelMatrix, tmpInv, tmpTrans, tmpNorm9)

        GLES20.glUniformMatrix4fv(uMVPMatrix, 1, false, tmpMVP, 0)
        GLES20.glUniformMatrix3fv(uNormalMatrix, 1, false, tmpNorm9, 0)
        GLES20.glUniform3f(uColor, r, g, b)
        GLES20.glUniform1f(uAlpha, alpha)
        GLES20.glUniform1f(uEmissive, emissive)
        GLES20.glUniform1f(uSpecular, specular)
        GLES20.glUniform1f(uShininess, shininess)
        GLES20.glUniform1f(uRimStrength, rimStrength)

        mesh.vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPosition)
        GLES20.glVertexAttribPointer(aPosition, 3, GLES20.GL_FLOAT, false, Mesh3D.STRIDE_BYTES, mesh.vertexBuffer)

        mesh.vertexBuffer.position(3)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, Mesh3D.STRIDE_BYTES, mesh.vertexBuffer)

        mesh.indexBuffer.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indexBuffer)

        if (!depthWrite) GLES20.glDepthMask(true)
        if (!cullFace) GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    fun buildModel(
        tx: Float = 0f, ty: Float = 0f, tz: Float = 0f,
        rx: Float = 0f, ry: Float = 0f, rz: Float = 0f,
        sx: Float = 1f, sy: Float = 1f, sz: Float = 1f,
        parent: FloatArray? = null,
        out: FloatArray = FloatArray(16),
    ): FloatArray {
        val local = if (parent == null) out else tmpModel
        Mat4.identity(local)
        if (tx != 0f || ty != 0f || tz != 0f) Mat4.translate(local, tx, ty, tz)
        if (ry != 0f) Mat4.rotateY(local, ry)
        if (rx != 0f) Mat4.rotateX(local, rx)
        if (rz != 0f) Mat4.rotateZ(local, rz)
        if (sx != 1f || sy != 1f || sz != 1f) Mat4.scale(local, sx, sy, sz)
        if (parent != null) {
            Mat4.multiply(out, parent, local)
        }
        return out
    }

    fun destroy() {
        if (program != 0) {
            GLES20.glDeleteProgram(program)
            program = 0
        }
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            uniform mat4 uMVPMatrix;
            uniform mat3 uNormalMatrix;
            varying vec3 vNormal;
            void main() {
                vNormal = normalize(uNormalMatrix * aNormal);
                gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            varying vec3 vNormal;
            uniform vec3 uColor;
            uniform vec3 uLightDir;
            uniform vec3 uSkyAmbient;
            uniform vec3 uGroundAmbient;
            uniform float uEmissive;
            uniform float uSpecular;
            uniform float uShininess;
            uniform float uRimStrength;
            uniform float uAlpha;
            void main() {
                vec3 N = normalize(vNormal);
                vec3 L = normalize(uLightDir);
                vec3 V = vec3(0.0, 0.25, 0.968);
                float ndotl = max(dot(N, L), 0.0);
                float wrap = clamp(dot(N, L) * 0.55 + 0.45, 0.0, 1.0);
                vec3 hemi = mix(uGroundAmbient, uSkyAmbient, clamp(N.y * 0.5 + 0.5, 0.0, 1.0));
                vec3 H = normalize(L + V);
                float spec = pow(max(dot(N, H), 0.0), uShininess) * uSpecular * step(0.01, ndotl);
                float rim = pow(1.0 - max(dot(N, V), 0.0), 2.6) * uRimStrength;
                vec3 lit = uColor * (hemi * 0.48 + wrap * 0.72) + vec3(1.0, 0.98, 0.92) * (spec + rim);
                vec3 finalCol = mix(lit, uColor * 1.15, clamp(uEmissive, 0.0, 1.0));
                gl_FragColor = vec4(clamp(finalCol, 0.0, 1.0), uAlpha);
            }
        """
    }
}

class SolaceGLController(
    private var renderer: SolaceSceneRenderer,
) : TextureView.SurfaceTextureListener {
    @Volatile var yawDeg: Float = 0f
    @Volatile var pitchDeg: Float = 18f
    @Volatile var zoom: Float = 1f
    @Volatile var autoSpinSpeed: Float = 0f

    private var thread: RenderThread? = null

    fun updateRenderer(newRenderer: SolaceSceneRenderer) {
        renderer = newRenderer
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        thread?.requestStop()
        thread = RenderThread(surface, width.coerceAtLeast(1), height.coerceAtLeast(1)).also {
            it.start()
        }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        thread?.resize(width.coerceAtLeast(1), height.coerceAtLeast(1))
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        thread?.requestStop()
        thread = null
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    fun shutdown() {
        thread?.requestStop()
        thread = null
    }

    private inner class RenderThread(
        private val surface: SurfaceTexture,
        @Volatile private var width: Int,
        @Volatile private var height: Int,
    ) : Thread("Solace3DRenderThread") {
        private val running = AtomicBoolean(true)

        fun resize(w: Int, h: Int) {
            width = w
            height = h
        }

        fun requestStop() {
            running.set(false)
        }

        override fun run() {
            val egl = EGLContext.getEGL() as EGL10
            val display = egl.eglGetDisplay(EGL10.EGL_DEFAULT_DISPLAY)
            if (display === EGL10.EGL_NO_DISPLAY) return
            val version = IntArray(2)
            if (!egl.eglInitialize(display, version)) return

            val config = chooseBestConfig(egl, display) ?: run {
                egl.eglTerminate(display)
                return
            }
            val ctxAttribs = intArrayOf(0x3098, 2, EGL10.EGL_NONE)
            val context = egl.eglCreateContext(display, config, EGL10.EGL_NO_CONTEXT, ctxAttribs)
            if (context == null || context === EGL10.EGL_NO_CONTEXT) {
                egl.eglTerminate(display)
                return
            }
            val eglSurface = egl.eglCreateWindowSurface(display, config, surface, null)
            if (eglSurface == null || eglSurface === EGL10.EGL_NO_SURFACE) {
                egl.eglDestroyContext(display, context)
                egl.eglTerminate(display)
                return
            }
            if (!egl.eglMakeCurrent(display, eglSurface, eglSurface, context)) {
                egl.eglDestroySurface(display, eglSurface)
                egl.eglDestroyContext(display, context)
                egl.eglTerminate(display)
                return
            }

            val shader = Toy3DShader()
            if (!shader.init()) {
                cleanupEgl(egl, display, eglSurface, context, shader)
                return
            }

            val startNs = System.nanoTime()
            var lastNs = startNs
            while (running.get()) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = nowNs
                val timeSec = (nowNs - startNs) / 1_000_000_000f

                if (autoSpinSpeed != 0f) {
                    yawDeg = (yawDeg + autoSpinSpeed * dt) % 360f
                }

                val w = width.coerceAtLeast(1)
                val h = height.coerceAtLeast(1)
                GLES20.glViewport(0, 0, w, h)
                renderer.render(shader, w, h, timeSec, yawDeg, pitchDeg, zoom)
                egl.eglSwapBuffers(display, eglSurface)

                try {
                    sleep(16L)
                } catch (_: InterruptedException) {
                    break
                }
            }

            cleanupEgl(egl, display, eglSurface, context, shader)
        }

        private fun chooseBestConfig(egl: EGL10, display: EGLDisplay): EGLConfig? {
            val msaaSpec = intArrayOf(
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_RED_SIZE, 8,
                EGL10.EGL_GREEN_SIZE, 8,
                EGL10.EGL_BLUE_SIZE, 8,
                EGL10.EGL_ALPHA_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 16,
                EGL10.EGL_SAMPLE_BUFFERS, 1,
                EGL10.EGL_SAMPLES, 4,
                EGL10.EGL_NONE,
            )
            val fallbackSpec = intArrayOf(
                EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_RED_SIZE, 8,
                EGL10.EGL_GREEN_SIZE, 8,
                EGL10.EGL_BLUE_SIZE, 8,
                EGL10.EGL_ALPHA_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 16,
                EGL10.EGL_NONE,
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfig = IntArray(1)
            if (egl.eglChooseConfig(display, msaaSpec, configs, 1, numConfig) && numConfig[0] > 0) {
                return configs[0]
            }
            if (egl.eglChooseConfig(display, fallbackSpec, configs, 1, numConfig) && numConfig[0] > 0) {
                return configs[0]
            }
            return null
        }

        private fun cleanupEgl(
            egl: EGL10,
            display: EGLDisplay,
            eglSurface: EGLSurface,
            context: EGLContext,
            shader: Toy3DShader,
        ) {
            shader.destroy()
            egl.eglMakeCurrent(display, EGL10.EGL_NO_SURFACE, EGL10.EGL_NO_SURFACE, EGL10.EGL_NO_CONTEXT)
            egl.eglDestroySurface(display, eglSurface)
            egl.eglDestroyContext(display, context)
            egl.eglTerminate(display)
        }
    }
}

@Composable
fun Solace3DViewport(
    renderer: SolaceSceneRenderer,
    modifier: Modifier = Modifier,
    initialYawDeg: Float = -14f,
    initialPitchDeg: Float = 18f,
    autoSpinSpeed: Float = 0f,
    minPitchDeg: Float = 6f,
    maxPitchDeg: Float = 62f,
    onOrbitChanged: ((yawDeg: Float, pitchDeg: Float) -> Unit)? = null,
    onTap: ((x: Float, y: Float, width: Int, height: Int) -> Unit)? = null,
) {
    val controller = remember {
        SolaceGLController(renderer).apply {
            yawDeg = initialYawDeg
            pitchDeg = initialPitchDeg
            this.autoSpinSpeed = autoSpinSpeed
        }
    }
    controller.updateRenderer(renderer)
    controller.autoSpinSpeed = autoSpinSpeed

    var yaw by remember { mutableFloatStateOf(initialYawDeg) }
    var pitch by remember { mutableFloatStateOf(initialPitchDeg) }
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnOrbit by rememberUpdatedState(onOrbitChanged)

    DisposableEffect(controller) {
        onDispose { controller.shutdown() }
    }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    yaw = (yaw - dragAmount.x * 0.42f) % 360f
                    pitch = (pitch + dragAmount.y * 0.30f).coerceIn(minPitchDeg, maxPitchDeg)
                    controller.yawDeg = yaw
                    controller.pitchDeg = pitch
                    latestOnOrbit?.invoke(yaw, pitch)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        yaw = initialYawDeg
                        pitch = initialPitchDeg
                        controller.yawDeg = yaw
                        controller.pitchDeg = pitch
                        latestOnOrbit?.invoke(yaw, pitch)
                    },
                    onTap = { offset ->
                        latestOnTap?.invoke(offset.x, offset.y, size.width, size.height)
                    },
                )
            },
    ) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    isOpaque = false
                    surfaceTextureListener = controller
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

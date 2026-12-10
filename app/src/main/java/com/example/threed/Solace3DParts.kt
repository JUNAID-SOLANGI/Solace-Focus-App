package com.example.threed

import com.example.data.CompanionType
import com.example.data.DecorItem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class Apple3DPlacement(
    val id: String,
    val wx: Float,
    val wy: Float,
    val wz: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    val harvested: Boolean,
    val scale: Float = 1f,
    val popAgeSec: Float? = null,
)

data class CanopyBlob(
    val cx: Float,
    val cy: Float,
    val cz: Float,
    val rx: Float,
    val ry: Float,
    val rz: Float,
    val greenShade: Float,
)

object Solace3DParts {

    val TREE_CANOPY_BLOBS = listOf(
        CanopyBlob(0f, 0.42f, 0f, 0.48f, 0.48f * 0.88f, 0.48f, 0.64f),
        CanopyBlob(-0.30f, 0.30f, 0.16f, 0.34f, 0.34f * 0.88f, 0.34f, 0.73f),
        CanopyBlob(0.30f, 0.30f, 0.16f, 0.34f, 0.34f * 0.88f, 0.34f, 0.70f),
        CanopyBlob(-0.22f, 0.32f, -0.24f, 0.33f, 0.33f * 0.88f, 0.33f, 0.67f),
        CanopyBlob(0.24f, 0.32f, -0.22f, 0.33f, 0.33f * 0.88f, 0.33f, 0.73f),
        CanopyBlob(0f, 0.64f, 0.04f, 0.34f, 0.34f * 0.88f, 0.34f, 0.76f),
        CanopyBlob(0f, 0.22f, 0.28f, 0.28f, 0.28f * 0.88f, 0.28f, 0.72f),
    )

    private val PRIMARY_APPLE_DIRS = listOf(
        Triple(-0.44f, 0.48f, 0.76f),  // Upper-left outer canopy
        Triple(0.45f, 0.44f, 0.77f),   // Upper-right outer canopy
        Triple(-0.74f, 0.14f, 0.66f),  // Middle-left outer canopy
        Triple(0.72f, 0.18f, 0.67f),   // Middle-right outer canopy
        Triple(-0.56f, -0.20f, 0.80f), // Lower-left outer canopy
        Triple(0.58f, -0.18f, 0.79f),  // Lower-right outer canopy
        Triple(-0.08f, 0.66f, 0.75f),  // Upper-center front canopy
        Triple(0.11f, -0.18f, 0.98f),  // Lower-center front canopy
        Triple(-0.92f, 0.06f, 0.39f),  // Far-left outer canopy
        Triple(0.90f, 0.08f, 0.43f),   // Far-right outer canopy
        Triple(-0.32f, 0.82f, 0.47f),  // Top-left crown canopy
        Triple(0.34f, 0.78f, 0.52f),   // Top-right crown canopy
    )

    val CANOPY_ATTACHMENT_POINTS: List<Triple<Float, Float, Float>> by lazy {
        buildCanopyAttachmentPoints(60)
    }

    fun minNormalizedCanopyDistance(x: Float, y: Float, z: Float): Float {
        var minD = Float.MAX_VALUE
        for (b in TREE_CANOPY_BLOBS) {
            val dx = (x - b.cx) / b.rx
            val dy = (y - b.cy) / b.ry
            val dz = (z - b.cz) / b.rz
            val d = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
            if (d < minD) minD = d
        }
        return minD
    }

    private fun projectOntoOuterCanopy(dx: Float, dy: Float, dz: Float, outwardOffset: Float = 0.048f): Triple<Float, Float, Float> {
        val len = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-5f)
        val ux = dx / len
        val uy = dy / len
        val uz = dz / len
        val ox = 0f
        val oy = 0.36f
        val oz = 0f

        var tMax = 0.35f
        for (b in TREE_CANOPY_BLOBS) {
            val mx = (ox - b.cx) / b.rx
            val my = (oy - b.cy) / b.ry
            val mz = (oz - b.cz) / b.rz
            val vx = ux / b.rx
            val vy = uy / b.ry
            val vz = uz / b.rz
            val a = vx * vx + vy * vy + vz * vz
            val bb = mx * vx + my * vy + mz * vz
            val c = mx * mx + my * my + mz * mz - 1f
            val disc = bb * bb - a * c
            if (disc >= 0f && a > 1e-6f) {
                val tExit = (-bb + kotlin.math.sqrt(disc)) / a
                if (tExit > tMax) tMax = tExit
            }
        }

        var t = tMax + outwardOffset
        var px = ox + ux * t
        var py = oy + uy * t
        var pz = oz + uz * t
        var guard = 0
        while (minNormalizedCanopyDistance(px, py, pz) < 1.11f && guard < 10) {
            t += 0.008f
            px = ox + ux * t
            py = oy + uy * t
            pz = oz + uz * t
            guard++
        }
        return Triple(px, py, pz)
    }

    private fun buildCanopyAttachmentPoints(maxCount: Int): List<Triple<Float, Float, Float>> {
        val result = ArrayList<Triple<Float, Float, Float>>(maxCount)
        for (dir in PRIMARY_APPLE_DIRS) {
            if (result.size >= maxCount) break
            result.add(projectOntoOuterCanopy(dir.first, dir.second, dir.third))
        }
        val goldenAngle = 2.3999632
        var idx = 0
        while (result.size < maxCount && idx < 400) {
            val t = ((idx % 48) + 0.5) / 48.0
            val phi = idx * goldenAngle + 1.85
            val yNorm = 0.86 - 1.32 * t
            val ringR = kotlin.math.sqrt((1.0 - yNorm * yNorm).coerceAtLeast(0.06))
            val cand = projectOntoOuterCanopy(
                (cos(phi) * ringR).toFloat(),
                yNorm.toFloat(),
                (sin(phi) * ringR).toFloat(),
            )
            val tooClose = result.any { existing ->
                val ddx = existing.first - cand.first
                val ddy = existing.second - cand.second
                val ddz = existing.third - cand.third
                (ddx * ddx + ddy * ddy + ddz * ddz) < (0.155f * 0.155f)
            }
            if (!tooClose) {
                result.add(cand)
            }
            idx++
        }
        return result
    }

    fun companionProportionScale(companion: CompanionType): Float = when (companion) {
        CompanionType.BUNNY -> 0.62f
        CompanionType.CAT -> 0.64f
        CompanionType.FOX -> 0.66f
    }

    fun drawShadowDisc(
        shader: Toy3DShader,
        x: Float,
        y: Float,
        z: Float,
        radiusX: Float,
        radiusZ: Float = radiusX,
        alpha: Float = 0.22f,
    ) {
        val m = shader.buildModel(tx = x, ty = y, tz = z, sx = radiusX, sy = 1f, sz = radiusZ)
        shader.draw(
            SolaceMeshes.disc, m,
            r = 0.12f, g = 0.24f, b = 0.10f,
            alpha = alpha, specular = 0f, rimStrength = 0f, depthWrite = false,
        )
    }

    fun drawFloatingIsland(
        shader: Toy3DShader,
        radius: Float,
        turfHeight: Float,
        timeSec: Float,
        isNight: Boolean,
    ) {
        // Subtle rocky earthy island base underneath
        val baseM = shader.buildModel(tx = 0f, ty = 0f, tz = 0f, sx = radius, sy = radius * 0.92f, sz = radius)
        shader.draw(
            SolaceMeshes.islandBase, baseM,
            r = if (isNight) 0.36f else 0.56f,
            g = if (isNight) 0.28f else 0.40f,
            b = if (isNight) 0.24f else 0.26f,
            specular = 0.04f, rimStrength = 0.14f,
        )

        // Lush layered 3D turf mound
        val turfRim = shader.buildModel(tx = 0f, ty = -0.02f, tz = 0f, sx = radius * 1.01f, sy = turfHeight, sz = radius * 1.01f)
        shader.draw(
            SolaceMeshes.sphere, turfRim,
            r = if (isNight) 0.22f else 0.38f,
            g = if (isNight) 0.44f else 0.72f,
            b = if (isNight) 0.26f else 0.35f,
            specular = 0.05f, rimStrength = 0.18f,
        )

        // Secondary gentle rolling meadow hill at back-left
        val backMound = shader.buildModel(
            tx = -radius * 0.28f, ty = turfHeight * 0.35f, tz = -radius * 0.25f,
            sx = radius * 0.62f, sy = turfHeight * 1.25f, sz = radius * 0.52f,
        )
        shader.draw(
            SolaceMeshes.sphere, backMound,
            r = if (isNight) 0.25f else 0.45f,
            g = if (isNight) 0.49f else 0.78f,
            b = if (isNight) 0.29f else 0.40f,
            specular = 0.04f, rimStrength = 0.16f,
        )
    }

    fun drawGardenPathAndFence(shader: Toy3DShader, isNight: Boolean) {
        // Stepping stones curving from cottage door toward companion & tree
        val stones = listOf(
            Triple(-0.62f, 0.26f, 0.18f),
            Triple(-0.42f, 0.44f, 0.16f),
            Triple(-0.18f, 0.58f, 0.17f),
            Triple(0.08f, 0.64f, 0.15f),
            Triple(0.32f, 0.60f, 0.16f),
            Triple(0.55f, 0.50f, 0.14f),
        )
        for ((sx, sz, sr) in stones) {
            val m = shader.buildModel(tx = sx, ty = 0.145f, tz = sz, sx = sr, sy = 0.032f, sz = sr * 0.85f)
            shader.draw(
                SolaceMeshes.sphere, m,
                r = if (isNight) 0.52f else 0.90f,
                g = if (isNight) 0.50f else 0.84f,
                b = if (isNight) 0.44f else 0.70f,
                specular = 0.12f,
            )
        }

        // Cute white wooden garden fence behind left meadow
        val posts = listOf(
            -1.22f to -0.45f,
            -1.05f to -0.62f,
            -0.86f to -0.76f,
            -0.65f to -0.86f,
        )
        for ((px, pz) in posts) {
            val postM = shader.buildModel(tx = px, ty = 0.20f, tz = pz, sx = 0.045f, sy = 0.22f, sz = 0.045f)
            shader.draw(SolaceMeshes.box, postM, r = 0.96f, g = 0.94f, b = 0.88f, specular = 0.12f)
            val capM = shader.buildModel(tx = px, ty = 0.31f, tz = pz, sx = 0.032f, sy = 0.045f, sz = 0.032f)
            shader.draw(SolaceMeshes.pyramid4, capM, r = 0.96f, g = 0.94f, b = 0.88f, specular = 0.12f)
        }
        // Horizontal fence rails
        for (i in 0 until posts.size - 1) {
            val (x0, z0) = posts[i]
            val (x1, z1) = posts[i + 1]
            val mx = (x0 + x1) * 0.5f
            val mz = (z0 + z1) * 0.5f
            val dx = x1 - x0
            val dz = z1 - z0
            val len = kotlin.math.sqrt(dx * dx + dz * dz)
            val ang = Math.toDegrees(kotlin.math.atan2(-dz.toDouble(), dx.toDouble())).toFloat()
            for (ry in listOf(0.16f, 0.24f)) {
                val railM = shader.buildModel(tx = mx, ty = ry, tz = mz, ry = ang, sx = len, sy = 0.025f, sz = 0.022f)
                shader.draw(SolaceMeshes.box, railM, r = 0.94f, g = 0.92f, b = 0.85f)
            }
        }
    }

    fun drawCozyHouse(
        shader: Toy3DShader,
        x: Float,
        y: Float,
        z: Float,
        scale: Float,
        ryDeg: Float,
        isNight: Boolean,
        upgraded: Boolean,
        timeSec: Float,
    ) {
        drawShadowDisc(shader, x, y + 0.01f, z, 0.52f * scale, 0.44f * scale, 0.22f)
        val root = shader.buildModel(tx = x, ty = y, tz = z, ry = ryDeg, sx = scale, sy = scale, sz = scale)

        // Stone base plinth
        val plinth = shader.buildModel(tx = 0f, ty = 0.04f, tz = 0f, sx = 0.78f, sy = 0.08f, sz = 0.64f, parent = root)
        shader.draw(SolaceMeshes.box, plinth, r = 0.80f, g = 0.76f, b = 0.67f)

        // Cream cottage walls
        val walls = shader.buildModel(tx = 0f, ty = 0.29f, tz = 0f, sx = 0.72f, sy = 0.42f, sz = 0.58f, parent = root)
        shader.draw(SolaceMeshes.box, walls, r = 1.00f, g = 0.96f, b = 0.84f, specular = 0.08f)

        // Pitched terracotta/caramel roof overhang
        val roof = shader.buildModel(tx = 0f, ty = 0.48f, tz = 0f, ry = 90f, sx = 0.72f, sy = 0.36f, sz = 0.86f, parent = root)
        shader.draw(SolaceMeshes.gableRoof, roof, r = 0.85f, g = 0.55f, b = 0.30f, specular = 0.14f)

        // Roof ridge beam
        val ridge = shader.buildModel(tx = 0f, ty = 0.84f, tz = 0f, sx = 0.88f, sy = 0.045f, sz = 0.055f, parent = root)
        shader.draw(SolaceMeshes.box, ridge, r = 0.64f, g = 0.39f, b = 0.19f)

        // Chimney
        val chimney = shader.buildModel(tx = 0.22f, ty = 0.74f, tz = -0.10f, sx = 0.11f, sy = 0.28f, sz = 0.11f, parent = root)
        shader.draw(SolaceMeshes.box, chimney, r = 0.74f, g = 0.69f, b = 0.62f)
        val chimTop = shader.buildModel(tx = 0.22f, ty = 0.89f, tz = -0.10f, sx = 0.14f, sy = 0.04f, sz = 0.14f, parent = root)
        shader.draw(SolaceMeshes.box, chimTop, r = 0.62f, g = 0.57f, b = 0.51f)

        // Animated 3D chimney smoke puffs when upgraded (sessionCount >= 3)
        if (upgraded) {
            for (i in 0 until 3) {
                val p = (timeSec * 0.42f + i * 0.33f) % 1f
                val puffR = 0.042f + p * 0.048f
                val puffY = 0.94f + p * 0.46f
                val puffX = 0.22f + sin((timeSec * 1.4f + i * 2f).toDouble()).toFloat() * 0.04f + p * 0.06f
                val alpha = (1f - p) * 0.68f
                val puffM = shader.buildModel(tx = puffX, ty = puffY, tz = -0.10f, sx = puffR, sy = puffR * 0.85f, sz = puffR, parent = root)
                shader.draw(SolaceMeshes.sphere, puffM, r = 0.97f, g = 0.98f, b = 1.0f, alpha = alpha, specular = 0.02f)
            }
        }

        // Front door (+Z)
        val door = shader.buildModel(tx = -0.14f, ty = 0.21f, tz = 0.295f, sx = 0.18f, sy = 0.28f, sz = 0.03f, parent = root)
        shader.draw(SolaceMeshes.box, door, r = 0.54f, g = 0.35f, b = 0.20f, specular = 0.18f)
        val knob = shader.buildModel(tx = -0.08f, ty = 0.21f, tz = 0.315f, sx = 0.018f, sy = 0.018f, sz = 0.018f, parent = root)
        shader.draw(SolaceMeshes.sphere, knob, r = 1.0f, g = 0.84f, b = 0.32f, emissive = 0.25f, specular = 0.6f)

        // Stone doorstep
        val step = shader.buildModel(tx = -0.14f, ty = 0.03f, tz = 0.35f, sx = 0.24f, sy = 0.05f, sz = 0.10f, parent = root)
        shader.draw(SolaceMeshes.box, step, r = 0.78f, g = 0.74f, b = 0.66f)

        // Front window + Side windows + Back window (glowing warm gold at night!)
        val winR = if (isNight) 1.00f else 0.58f
        val winG = if (isNight) 0.85f else 0.85f
        val winB = if (isNight) 0.42f else 0.96f
        val winEmissive = if (isNight) 0.85f else 0.12f

        // Front window frame + glass
        val fwFrame = shader.buildModel(tx = 0.15f, ty = 0.28f, tz = 0.292f, sx = 0.21f, sy = 0.17f, sz = 0.026f, parent = root)
        shader.draw(SolaceMeshes.box, fwFrame, r = 0.58f, g = 0.38f, b = 0.22f)
        val fwGlass = shader.buildModel(tx = 0.15f, ty = 0.28f, tz = 0.304f, sx = 0.16f, sy = 0.12f, sz = 0.016f, parent = root)
        shader.draw(SolaceMeshes.box, fwGlass, r = winR, g = winG, b = winB, emissive = winEmissive, specular = 0.6f)

        // Side & back windows for 360° orbit completeness
        for (sxSign in listOf(-1f, 1f)) {
            val swFrame = shader.buildModel(tx = sxSign * 0.362f, ty = 0.28f, tz = 0f, sx = 0.026f, sy = 0.16f, sz = 0.18f, parent = root)
            shader.draw(SolaceMeshes.box, swFrame, r = 0.58f, g = 0.38f, b = 0.22f)
            val swGlass = shader.buildModel(tx = sxSign * 0.372f, ty = 0.28f, tz = 0f, sx = 0.016f, sy = 0.11f, sz = 0.13f, parent = root)
            shader.draw(SolaceMeshes.box, swGlass, r = winR, g = winG, b = winB, emissive = winEmissive, specular = 0.6f)
        }
        val bwFrame = shader.buildModel(tx = 0f, ty = 0.28f, tz = -0.292f, sx = 0.22f, sy = 0.16f, sz = 0.026f, parent = root)
        shader.draw(SolaceMeshes.box, bwFrame, r = 0.58f, g = 0.38f, b = 0.22f)
        val bwGlass = shader.buildModel(tx = 0f, ty = 0.28f, tz = -0.304f, sx = 0.17f, sy = 0.11f, sz = 0.016f, parent = root)
        shader.draw(SolaceMeshes.box, bwGlass, r = winR, g = winG, b = winB, emissive = winEmissive, specular = 0.6f)

        // Flower planter box + blossoms under front window when upgraded
        if (upgraded) {
            val boxM = shader.buildModel(tx = 0.15f, ty = 0.17f, tz = 0.32f, sx = 0.22f, sy = 0.05f, sz = 0.06f, parent = root)
            shader.draw(SolaceMeshes.box, boxM, r = 0.56f, g = 0.36f, b = 0.20f)
            for ((idx, bx) in listOf(0.08f, 0.15f, 0.22f).withIndex()) {
                val col = when (idx) {
                    0 -> Triple(1.0f, 0.58f, 0.74f)
                    1 -> Triple(1.0f, 0.84f, 0.36f)
                    else -> Triple(1.0f, 0.54f, 0.42f)
                }
                val flM = shader.buildModel(tx = bx, ty = 0.21f, tz = 0.325f, sx = 0.028f, sy = 0.028f, sz = 0.028f, parent = root)
                shader.draw(SolaceMeshes.sphere, flM, r = col.first, g = col.second, b = col.third)
            }
            // Porch lantern hanging right of the door
            val pLantern = shader.buildModel(tx = -0.01f, ty = 0.33f, tz = 0.32f, sx = 0.024f, sy = 0.032f, sz = 0.024f, parent = root)
            shader.draw(SolaceMeshes.sphere, pLantern, r = 1.0f, g = 0.86f, b = 0.42f, emissive = if (isNight) 0.9f else 0.45f)
        }
    }

    fun drawCompanion3D(
        shader: Toy3DShader,
        companion: CompanionType,
        x: Float,
        y: Float,
        z: Float,
        scale: Float,
        ryDeg: Float,
        isPaused: Boolean,
        cheerAmt: Float,
        timeSec: Float,
        walkHopY: Float = 0f,
        sipPitchDeg: Float = 0f,
        walkRollDeg: Float = 0f,
    ) {
        val effScale = scale * companionProportionScale(companion)
        val cheerHopY = abs(sin(cheerAmt * PI * 3.0)).toFloat() * 0.24f * (if (cheerAmt > 0.01f) 1f else 0f)
        val totalHopY = cheerHopY + walkHopY
        val shadowScale = (1f - totalHopY * 1.1f).coerceIn(0.6f, 1f)
        drawShadowDisc(shader, x, y + 0.008f, z, 0.22f * effScale * shadowScale, 0.20f * effScale * shadowScale, 0.24f)

        val breath = 1f + sin((timeSec * 3.4f).toDouble()).toFloat() * (if (isPaused) 0.018f else 0.038f)
        val tailWag = sin((timeSec * (if (isPaused) 1.8f else 4.8f)).toDouble()).toFloat() * (if (isPaused) 6f else 18f)
        val blink = ((timeSec * 0.28f) % 1f) > 0.94f
        val eyeScaleY = when {
            isPaused -> 0.16f
            blink -> 0.14f
            else -> 1f
        }
        val squashX = if (cheerHopY > 0.04f) 0.94f else 1f
        val stretchY = if (cheerHopY > 0.04f) 1.08f else 1f
        val sipLift = if (sipPitchDeg > 0f) 0.05f * sin(Math.toRadians(sipPitchDeg.toDouble())).toFloat() * effScale else 0f

        val root = shader.buildModel(
            tx = x, ty = y + totalHopY + sipLift, tz = z,
            rx = sipPitchDeg, ry = ryDeg, rz = walkRollDeg,
            sx = effScale * squashX, sy = effScale * stretchY, sz = effScale * squashX,
        )

        when (companion) {
            CompanionType.BUNNY -> drawBunny3D(shader, root, breath, tailWag, eyeScaleY, cheerAmt, timeSec)
            CompanionType.CAT -> drawCat3D(shader, root, breath, tailWag, eyeScaleY, cheerAmt, timeSec)
            CompanionType.FOX -> drawFox3D(shader, root, breath, tailWag, eyeScaleY, cheerAmt, timeSec)
        }

        if (isPaused) {
            for (i in 0 until 3) {
                val p = (timeSec * 0.38f + i * 0.33f) % 1f
                val zx = 0.14f + p * 0.18f
                val zy = 0.56f + p * 0.32f
                val zs = 0.042f + (1f - p) * 0.025f
                val alpha = (1f - p) * 0.9f
                val zm = shader.buildModel(tx = zx, ty = zy, tz = 0.05f, ry = p * 25f, rz = 12f, sx = zs, sy = zs, sz = zs * 0.45f, parent = root)
                shader.draw(SolaceMeshes.box, zm, r = 0.54f, g = 0.64f, b = 0.95f, alpha = alpha, emissive = 0.35f)
            }
        }
    }

    private fun drawBunny3D(
        shader: Toy3DShader,
        root: FloatArray,
        breath: Float,
        tailWag: Float,
        eyeScaleY: Float,
        cheerAmt: Float,
        timeSec: Float,
    ) {
        // Plump body
        val body = shader.buildModel(tx = 0f, ty = 0.16f * breath, tz = 0f, sx = 0.19f, sy = 0.17f * breath, sz = 0.18f, parent = root)
        shader.draw(SolaceMeshes.sphere, body, r = 0.99f, g = 0.98f, b = 0.96f, specular = 0.12f, rimStrength = 0.30f)

        // Belly highlight
        val belly = shader.buildModel(tx = 0f, ty = 0.15f, tz = 0.10f, sx = 0.11f, sy = 0.11f, sz = 0.09f, parent = root)
        shader.draw(SolaceMeshes.sphere, belly, r = 1.0f, g = 0.95f, b = 0.96f, specular = 0.05f)

        // Hind feet
        for (s in listOf(-1f, 1f)) {
            val foot = shader.buildModel(tx = s * 0.10f, ty = 0.045f, tz = 0.09f, ry = s * 14f, sx = 0.065f, sy = 0.045f, sz = 0.10f, parent = root)
            shader.draw(SolaceMeshes.sphere, foot, r = 0.99f, g = 0.98f, b = 0.96f)
            val paw = shader.buildModel(tx = s * 0.08f, ty = 0.15f, tz = 0.16f, sx = 0.042f, sy = 0.042f, sz = 0.045f, parent = root)
            shader.draw(SolaceMeshes.sphere, paw, r = 0.99f, g = 0.98f, b = 0.96f)
        }

        // Fluffy cotton tail
        val tail = shader.buildModel(
            tx = sin((tailWag * 0.05f).toDouble()).toFloat() * 0.025f,
            ty = 0.11f, tz = -0.18f,
            sx = 0.072f, sy = 0.072f, sz = 0.072f, parent = root,
        )
        shader.draw(SolaceMeshes.sphere, tail, r = 1f, g = 1f, b = 1f)

        // Head
        val headY = 0.37f + (breath - 1f) * 0.25f
        val head = shader.buildModel(tx = 0f, ty = headY, tz = 0.03f, sx = 0.165f, sy = 0.15f, sz = 0.155f, parent = root)
        shader.draw(SolaceMeshes.sphere, head, r = 0.99f, g = 0.98f, b = 0.96f, specular = 0.14f, rimStrength = 0.32f)

        // Long 3D ears with pink inner capsules
        val earWiggle = if (cheerAmt > 0.01f) sin((timeSec * 18f).toDouble()).toFloat() * 14f else sin((timeSec * 2.1f).toDouble()).toFloat() * 3.5f
        for (s in listOf(-1f, 1f)) {
            val earM = shader.buildModel(
                tx = s * 0.075f, ty = headY + 0.22f, tz = 0.01f,
                rz = s * (-14f + earWiggle), rx = 8f,
                sx = 0.048f, sy = 0.155f, sz = 0.036f, parent = root,
            )
            shader.draw(SolaceMeshes.sphere, earM, r = 0.99f, g = 0.98f, b = 0.96f, rimStrength = 0.30f)
            val innerM = shader.buildModel(
                tx = s * 0.075f, ty = headY + 0.21f, tz = 0.028f,
                rz = s * (-14f + earWiggle), rx = 8f,
                sx = 0.025f, sy = 0.105f, sz = 0.022f, parent = root,
            )
            shader.draw(SolaceMeshes.sphere, innerM, r = 1.0f, g = 0.72f, b = 0.79f)
        }

        // Cheeks, eyes, nose
        for (s in listOf(-1f, 1f)) {
            val cheek = shader.buildModel(tx = s * 0.095f, ty = headY - 0.028f, tz = 0.135f, sx = 0.034f, sy = 0.022f, sz = 0.022f, parent = root)
            shader.draw(SolaceMeshes.sphere, cheek, r = 1.0f, g = 0.75f, b = 0.82f)
            val eye = shader.buildModel(tx = s * 0.058f, ty = headY + 0.018f, tz = 0.165f, sx = 0.023f, sy = 0.026f * eyeScaleY, sz = 0.018f, parent = root)
            shader.draw(SolaceMeshes.sphere, eye, r = 0.18f, g = 0.16f, b = 0.12f, specular = 0.8f, shininess = 64f)
        }
        val nose = shader.buildModel(tx = 0f, ty = headY - 0.018f, tz = 0.185f, sx = 0.024f, sy = 0.018f, sz = 0.018f, parent = root)
        shader.draw(SolaceMeshes.sphere, nose, r = 1.0f, g = 0.56f, b = 0.66f)
    }

    private fun drawCat3D(
        shader: Toy3DShader,
        root: FloatArray,
        breath: Float,
        tailWag: Float,
        eyeScaleY: Float,
        cheerAmt: Float,
        timeSec: Float,
    ) {
        // Orange tabby body + cream chest
        val body = shader.buildModel(tx = 0f, ty = 0.16f * breath, tz = 0f, sx = 0.18f, sy = 0.17f * breath, sz = 0.17f, parent = root)
        shader.draw(SolaceMeshes.sphere, body, r = 0.96f, g = 0.70f, b = 0.42f, rimStrength = 0.28f)
        val chest = shader.buildModel(tx = 0f, ty = 0.15f, tz = 0.105f, sx = 0.10f, sy = 0.11f, sz = 0.08f, parent = root)
        shader.draw(SolaceMeshes.sphere, chest, r = 1.0f, g = 0.95f, b = 0.87f)

        // Paws
        for (s in listOf(-1f, 1f)) {
            val foot = shader.buildModel(tx = s * 0.09f, ty = 0.042f, tz = 0.09f, sx = 0.058f, sy = 0.042f, sz = 0.075f, parent = root)
            shader.draw(SolaceMeshes.sphere, foot, r = 0.96f, g = 0.70f, b = 0.42f)
        }

        // Curved animated 3D tail
        val tailRoot = shader.buildModel(tx = 0f, ty = 0.10f, tz = -0.15f, ry = tailWag, parent = root)
        for (i in 0 until 4) {
            val t = i / 3f
            val seg = shader.buildModel(
                tx = sin((t * 1.6f).toDouble()).toFloat() * 0.06f,
                ty = t * 0.20f,
                tz = -t * 0.12f,
                sx = 0.042f, sy = 0.048f, sz = 0.042f, parent = tailRoot,
            )
            shader.draw(SolaceMeshes.sphere, seg, r = 0.91f, g = 0.59f, b = 0.29f)
        }

        // Head + muzzle
        val headY = 0.37f + (breath - 1f) * 0.25f
        val head = shader.buildModel(tx = 0f, ty = headY, tz = 0.025f, sx = 0.17f, sy = 0.15f, sz = 0.16f, parent = root)
        shader.draw(SolaceMeshes.sphere, head, r = 0.96f, g = 0.70f, b = 0.42f, rimStrength = 0.28f)
        val muzzle = shader.buildModel(tx = 0f, ty = headY - 0.035f, tz = 0.135f, sx = 0.085f, sy = 0.055f, sz = 0.065f, parent = root)
        shader.draw(SolaceMeshes.sphere, muzzle, r = 1.0f, g = 0.95f, b = 0.87f)

        // Pointed triangular ears
        for (s in listOf(-1f, 1f)) {
            val ear = shader.buildModel(tx = s * 0.105f, ty = headY + 0.11f, tz = 0.01f, rz = -s * 18f, sx = 0.065f, sy = 0.13f, sz = 0.045f, parent = root)
            shader.draw(SolaceMeshes.cone, ear, r = 0.96f, g = 0.70f, b = 0.42f)
            val inner = shader.buildModel(tx = s * 0.105f, ty = headY + 0.11f, tz = 0.035f, rz = -s * 18f, sx = 0.036f, sy = 0.082f, sz = 0.025f, parent = root)
            shader.draw(SolaceMeshes.cone, inner, r = 1.0f, g = 0.72f, b = 0.79f)
            val eye = shader.buildModel(tx = s * 0.065f, ty = headY + 0.012f, tz = 0.165f, sx = 0.024f, sy = 0.026f * eyeScaleY, sz = 0.018f, parent = root)
            shader.draw(SolaceMeshes.sphere, eye, r = 0.18f, g = 0.16f, b = 0.12f, specular = 0.8f, shininess = 64f)
        }
        // Forehead tabby stripes
        for (sxOff in listOf(-0.04f, 0f, 0.04f)) {
            val st = shader.buildModel(tx = sxOff, ty = headY + 0.11f, tz = 0.115f, rx = 30f, sx = 0.016f, sy = 0.045f, sz = 0.016f, parent = root)
            shader.draw(SolaceMeshes.box, st, r = 0.85f, g = 0.51f, b = 0.17f)
        }
        val nose = shader.buildModel(tx = 0f, ty = headY - 0.018f, tz = 0.195f, sx = 0.022f, sy = 0.016f, sz = 0.016f, parent = root)
        shader.draw(SolaceMeshes.sphere, nose, r = 1.0f, g = 0.56f, b = 0.66f)
    }

    private fun drawFox3D(
        shader: Toy3DShader,
        root: FloatArray,
        breath: Float,
        tailWag: Float,
        eyeScaleY: Float,
        cheerAmt: Float,
        timeSec: Float,
    ) {
        // Fox orange body + white chest + dark paws
        val body = shader.buildModel(tx = 0f, ty = 0.16f * breath, tz = 0f, sx = 0.17f, sy = 0.17f * breath, sz = 0.17f, parent = root)
        shader.draw(SolaceMeshes.sphere, body, r = 0.94f, g = 0.48f, b = 0.17f, rimStrength = 0.28f)
        val chest = shader.buildModel(tx = 0f, ty = 0.15f, tz = 0.10f, sx = 0.105f, sy = 0.115f, sz = 0.085f, parent = root)
        shader.draw(SolaceMeshes.sphere, chest, r = 1f, g = 1f, b = 1f)

        for (s in listOf(-1f, 1f)) {
            val foot = shader.buildModel(tx = s * 0.088f, ty = 0.042f, tz = 0.09f, sx = 0.056f, sy = 0.042f, sz = 0.075f, parent = root)
            shader.draw(SolaceMeshes.sphere, foot, r = 0.42f, g = 0.23f, b = 0.12f)
        }

        // Big fluffy fox tail with white tip
        val tailBase = shader.buildModel(tx = 0.04f, ty = 0.12f, tz = -0.17f, ry = 25f + tailWag, rx = -35f, parent = root)
        val tailBody = shader.buildModel(tx = 0f, ty = 0.11f, tz = -0.05f, sx = 0.078f, sy = 0.155f, sz = 0.078f, parent = tailBase)
        shader.draw(SolaceMeshes.sphere, tailBody, r = 0.94f, g = 0.48f, b = 0.17f)
        val tailTip = shader.buildModel(tx = 0f, ty = 0.24f, tz = -0.05f, sx = 0.052f, sy = 0.068f, sz = 0.052f, parent = tailBase)
        shader.draw(SolaceMeshes.sphere, tailTip, r = 1f, g = 1f, b = 1f)

        // Head + pointed fox snout + white cheek tufts
        val headY = 0.37f + (breath - 1f) * 0.25f
        val head = shader.buildModel(tx = 0f, ty = headY, tz = 0.025f, sx = 0.165f, sy = 0.145f, sz = 0.16f, parent = root)
        shader.draw(SolaceMeshes.sphere, head, r = 0.94f, g = 0.48f, b = 0.17f, rimStrength = 0.28f)
        val snout = shader.buildModel(tx = 0f, ty = headY - 0.032f, tz = 0.15f, rx = 86f, sx = 0.075f, sy = 0.11f, sz = 0.06f, parent = root)
        shader.draw(SolaceMeshes.cone, snout, r = 1f, g = 1f, b = 1f)
        for (s in listOf(-1f, 1f)) {
            val cheek = shader.buildModel(tx = s * 0.095f, ty = headY - 0.035f, tz = 0.10f, sx = 0.075f, sy = 0.048f, sz = 0.065f, parent = root)
            shader.draw(SolaceMeshes.sphere, cheek, r = 1f, g = 1f, b = 1f)
            val ear = shader.buildModel(tx = s * 0.105f, ty = headY + 0.105f, tz = 0.01f, rz = -s * 22f, sx = 0.068f, sy = 0.145f, sz = 0.045f, parent = root)
            shader.draw(SolaceMeshes.cone, ear, r = 0.94f, g = 0.48f, b = 0.17f)
            val inner = shader.buildModel(tx = s * 0.105f, ty = headY + 0.105f, tz = 0.036f, rz = -s * 22f, sx = 0.038f, sy = 0.092f, sz = 0.025f, parent = root)
            shader.draw(SolaceMeshes.cone, inner, r = 0.24f, g = 0.16f, b = 0.12f)
            val eye = shader.buildModel(tx = s * 0.064f, ty = headY + 0.015f, tz = 0.162f, sx = 0.023f, sy = 0.026f * eyeScaleY, sz = 0.018f, parent = root)
            shader.draw(SolaceMeshes.sphere, eye, r = 0.20f, g = 0.14f, b = 0.10f, specular = 0.8f, shininess = 64f)
        }
        val nose = shader.buildModel(tx = 0f, ty = headY - 0.034f, tz = 0.255f, sx = 0.025f, sy = 0.020f, sz = 0.020f, parent = root)
        shader.draw(SolaceMeshes.sphere, nose, r = 0.22f, g = 0.15f, b = 0.11f, specular = 0.6f)
    }

    fun drawAppleTree3D(
        shader: Toy3DShader,
        x: Float,
        y: Float,
        z: Float,
        scale: Float,
        swayDeg: Float,
        timeSec: Float,
        apples: List<Apple3DPlacement>,
        pickedId: String?,
        newlyGrownId: String?,
        showBasket: Boolean,
        viewportW: Int,
        viewportH: Int,
        outAppleHits: MutableList<Pair<Apple3DPlacement, ScreenPoint>>?,
    ) {
        drawShadowDisc(shader, x, y + 0.01f, z, 0.56f * scale, 0.56f * scale, 0.23f)
        val root = shader.buildModel(tx = x, ty = y, tz = z, sx = scale, sy = scale, sz = scale)

        // Tapered wooden trunk + 3 branches
        val trunk = shader.buildModel(tx = 0f, ty = 0f, tz = 0f, sx = 0.115f, sy = 0.68f, sz = 0.115f, parent = root)
        shader.draw(SolaceMeshes.taperedTrunk, trunk, r = 0.54f, g = 0.35f, b = 0.20f, specular = 0.06f)

        for (bAngle in listOf(0f, 120f, 240f)) {
            val branch = shader.buildModel(
                tx = 0f, ty = 0.52f, tz = 0f,
                ry = bAngle, rz = 36f,
                sx = 0.048f, sy = 0.26f, sz = 0.048f, parent = root,
            )
            shader.draw(SolaceMeshes.taperedTrunk, branch, r = 0.54f, g = 0.35f, b = 0.20f)
        }

        // Swaying volumetric 3D foliage cluster
        val canopyRoot = shader.buildModel(tx = 0f, ty = 0.58f, tz = 0f, rz = swayDeg, parent = root)
        for (b in TREE_CANOPY_BLOBS) {
            val bm = shader.buildModel(tx = b.cx, ty = b.cy, tz = b.cz, sx = b.rx, sy = b.ry, sz = b.rz, parent = canopyRoot)
            shader.draw(SolaceMeshes.sphere, bm, r = 0.31f, g = b.greenShade, b = 0.36f, specular = 0.08f, rimStrength = 0.26f)
        }

        // 3D Apples nested cleanly on the outer surface of the 3D canopy
        for (apple in apples) {
            val isPicked = apple.id == pickedId
            val age = apple.popAgeSec
            val animMult = when {
                age != null && age < 0.55f -> {
                    val t = (age / 0.55f).coerceIn(0f, 1f)
                    val tm1 = t - 1f
                    val c1 = 1.70158f
                    val c3 = c1 + 1f
                    (1f + c3 * tm1 * tm1 * tm1 + c1 * tm1 * tm1).coerceAtLeast(0.06f)
                }
                age != null && age < 0.95f -> {
                    val b = (age - 0.55f) / 0.40f
                    1f + sin(b * PI).toFloat() * 0.05f
                }
                else -> 1f
            }
            val popBounceY = if (age != null && age < 0.65f) {
                abs(sin((age / 0.65f) * PI * 2.0)).toFloat() * 0.032f * (1f - age / 0.65f)
            } else 0f
            val popScale = apple.scale * animMult

            val aM = shader.buildModel(
                tx = apple.wx, ty = apple.wy + popBounceY, tz = apple.wz,
                sx = popScale, sy = popScale, sz = popScale,
                parent = canopyRoot,
            )
            // Compute world center for exact 3D hit-testing
            if (outAppleHits != null) {
                val wx = aM[12]
                val wy = aM[13]
                val wz = aM[14]
                Mat4.projectToScreen(wx, wy, wz, shader.viewProjMatrix, viewportW.toFloat(), viewportH.toFloat())?.let { sp ->
                    outAppleHits.add(apple to sp)
                }
            }

            val isRipe = !apple.harvested
            val glowPulse = 0.5f + 0.5f * sin((timeSec * 2.4f + apple.wx * 3f).toDouble()).toFloat()

            // Glossy 3D apple sphere (with subtle warm glow when ripe)
            val bodyEmissive = when {
                isPicked -> 0.28f
                isRipe -> 0.14f + 0.10f * glowPulse
                else -> 0f
            }
            val bodyM = shader.buildModel(sx = 0.072f, sy = 0.068f, sz = 0.072f, parent = aM)
            shader.draw(
                SolaceMeshes.sphere, bodyM,
                r = apple.r, g = apple.g, b = apple.b,
                emissive = bodyEmissive,
                specular = 0.58f, shininess = 46f, rimStrength = 0.32f,
            )

            // Subtle, soft aura around ripe/picked apples (no hard white outline ring)
            if (isRipe || isPicked) {
                val auraR = if (isPicked) 0.088f else 0.084f + 0.004f * glowPulse
                val auraM = shader.buildModel(sx = auraR, sy = auraR * 0.94f, sz = auraR, parent = aM)
                shader.draw(
                    SolaceMeshes.sphere, auraM,
                    r = (apple.r * 0.60f + 0.40f).coerceAtMost(1f),
                    g = (apple.g * 0.60f + 0.36f).coerceAtMost(1f),
                    b = (apple.b * 0.60f + 0.16f).coerceAtMost(1f),
                    alpha = if (isPicked) 0.24f else 0.11f + 0.07f * glowPulse,
                    emissive = 0.72f,
                    specular = 0f,
                    rimStrength = 0f,
                    depthWrite = false,
                )
            }

            // Stem & tiny green leaf
            val stemM = shader.buildModel(tx = 0f, ty = 0.058f, tz = 0f, rz = -14f, sx = 0.008f, sy = 0.032f, sz = 0.008f, parent = aM)
            shader.draw(SolaceMeshes.cylinder, stemM, r = 0.42f, g = 0.27f, b = 0.14f)
            val leafM = shader.buildModel(tx = 0.004f, ty = 0.082f, tz = 0f, rz = 22f, sx = 0.042f, sy = 0.042f, sz = 0.042f, parent = aM)
            shader.draw(SolaceMeshes.leafBlade, leafM, r = 0.24f, g = 0.56f, b = 0.28f, cullFace = false)
        }

        // Overflow 3D wicker basket beside the trunk
        if (showBasket) {
            val bRoot = shader.buildModel(tx = 0.42f, ty = 0.0f, tz = 0.26f, parent = root)
            val basket = shader.buildModel(sx = 0.18f, sy = 0.14f, sz = 0.18f, parent = bRoot)
            shader.draw(SolaceMeshes.basketMesh, basket, r = 0.79f, g = 0.54f, b = 0.29f)
            val rim = shader.buildModel(tx = 0f, ty = 0.14f, tz = 0f, sx = 0.185f, sy = 0.18f, sz = 0.185f, parent = bRoot)
            shader.draw(SolaceMeshes.ring, rim, r = 0.66f, g = 0.41f, b = 0.18f)
            val basketApples = listOf(
                Triple(-0.06f, 0.14f, 0.02f) to Triple(0.95f, 0.70f, 0.24f),
                Triple(0.05f, 0.15f, -0.02f) to Triple(0.91f, 0.27f, 0.23f),
                Triple(0.0f, 0.17f, 0.05f) to Triple(1.0f, 0.48f, 0.66f),
            )
            for ((pos, col) in basketApples) {
                val bm = shader.buildModel(tx = pos.first, ty = pos.second, tz = pos.third, sx = 0.052f, sy = 0.048f, sz = 0.052f, parent = bRoot)
                shader.draw(SolaceMeshes.sphere, bm, r = col.first, g = col.second, b = col.third, specular = 0.55f)
            }
        }
    }

    fun drawDecorItem3D(
        shader: Toy3DShader,
        item: DecorItem,
        x: Float,
        y: Float,
        z: Float,
        scale: Float,
        isNight: Boolean,
        timeSec: Float,
    ) {
        val root = shader.buildModel(tx = x, ty = y, tz = z, sx = scale, sy = scale, sz = scale)
        when (item) {
            DecorItem.LANTERN -> {
                drawShadowDisc(shader, x, y + 0.01f, z, 0.13f * scale)
                val base = shader.buildModel(tx = 0f, ty = 0.03f, tz = 0f, sx = 0.16f, sy = 0.06f, sz = 0.16f, parent = root)
                shader.draw(SolaceMeshes.box, base, r = 0.60f, g = 0.58f, b = 0.52f)
                val post = shader.buildModel(tx = 0f, ty = 0.06f, tz = 0f, sx = 0.045f, sy = 0.20f, sz = 0.045f, parent = root)
                shader.draw(SolaceMeshes.cylinder, post, r = 0.66f, g = 0.64f, b = 0.57f)
                val boxFrame = shader.buildModel(tx = 0f, ty = 0.31f, tz = 0f, sx = 0.15f, sy = 0.12f, sz = 0.15f, parent = root)
                shader.draw(SolaceMeshes.box, boxFrame, r = 0.72f, g = 0.70f, b = 0.63f)
                val flame = shader.buildModel(tx = 0f, ty = 0.31f, tz = 0f, sx = 0.16f, sy = 0.08f, sz = 0.16f, parent = root)
                shader.draw(SolaceMeshes.box, flame, r = 1.0f, g = 0.84f, b = 0.38f, emissive = if (isNight) 0.95f else 0.55f)
                val roof = shader.buildModel(tx = 0f, ty = 0.37f, tz = 0f, sx = 0.16f, sy = 0.13f, sz = 0.16f, parent = root)
                shader.draw(SolaceMeshes.pyramid4, roof, r = 0.48f, g = 0.46f, b = 0.40f)
            }

            DecorItem.BENCH -> {
                drawShadowDisc(shader, x, y + 0.01f, z, 0.24f * scale, 0.12f * scale)
                for (lx in listOf(-0.16f, 0.16f)) {
                    for (lz in listOf(-0.07f, 0.07f)) {
                        val leg = shader.buildModel(tx = lx, ty = 0.065f, tz = lz, sx = 0.032f, sy = 0.13f, sz = 0.032f, parent = root)
                        shader.draw(SolaceMeshes.box, leg, r = 0.54f, g = 0.35f, b = 0.20f)
                    }
                    val backPost = shader.buildModel(tx = lx, ty = 0.19f, tz = -0.07f, sx = 0.032f, sy = 0.14f, sz = 0.032f, parent = root)
                    shader.draw(SolaceMeshes.box, backPost, r = 0.54f, g = 0.35f, b = 0.20f)
                }
                val seat = shader.buildModel(tx = 0f, ty = 0.13f, tz = 0f, sx = 0.42f, sy = 0.036f, sz = 0.18f, parent = root)
                shader.draw(SolaceMeshes.box, seat, r = 0.82f, g = 0.60f, b = 0.32f)
                val back = shader.buildModel(tx = 0f, ty = 0.23f, tz = -0.07f, sx = 0.42f, sy = 0.065f, sz = 0.032f, parent = root)
                shader.draw(SolaceMeshes.box, back, r = 0.73f, g = 0.50f, b = 0.25f)
            }

            DecorItem.SUNFLOWERS -> {
                val sway = sin((timeSec * 2.1f).toDouble()).toFloat() * 7f
                val specs = listOf(
                    Triple(-0.13f, 0.32f, 0.08f),
                    Triple(0.02f, 0.43f, 0.10f),
                    Triple(0.15f, 0.27f, 0.075f),
                )
                for ((idx, sp) in specs.withIndex()) {
                    val (fx, fh, fr) = sp
                    val flowerRoot = shader.buildModel(tx = fx, ty = 0f, tz = (idx - 1) * 0.05f, rz = sway * (if (idx % 2 == 0) 1f else -0.8f), parent = root)
                    val stem = shader.buildModel(sx = 0.015f, sy = fh, sz = 0.015f, parent = flowerRoot)
                    shader.draw(SolaceMeshes.cylinder, stem, r = 0.24f, g = 0.52f, b = 0.28f)
                    val head = shader.buildModel(tx = 0f, ty = fh, tz = 0.02f, rx = -14f, parent = flowerRoot)
                    val disc = shader.buildModel(sx = fr * 1.15f, sy = fr * 1.15f, sz = fr * 0.35f, parent = head)
                    shader.draw(SolaceMeshes.sphere, disc, r = 1.0f, g = 0.83f, b = 0.25f)
                    val center = shader.buildModel(tx = 0f, ty = 0f, tz = fr * 0.26f, sx = fr * 0.58f, sy = fr * 0.58f, sz = fr * 0.28f, parent = head)
                    shader.draw(SolaceMeshes.sphere, center, r = 0.48f, g = 0.29f, b = 0.13f)
                }
            }

            DecorItem.BLOSSOM -> {
                drawShadowDisc(shader, x, y + 0.01f, z, 0.30f * scale)
                val trunk = shader.buildModel(sx = 0.058f, sy = 0.44f, sz = 0.058f, parent = root)
                shader.draw(SolaceMeshes.taperedTrunk, trunk, r = 0.52f, g = 0.34f, b = 0.22f)
                val pinkBlobs = listOf(
                    Triple(0f, 0.58f, 0f) to 0.26f,
                    Triple(-0.18f, 0.46f, 0.08f) to 0.18f,
                    Triple(0.18f, 0.46f, -0.06f) to 0.18f,
                    Triple(0.02f, 0.48f, 0.17f) to 0.16f,
                    Triple(-0.06f, 0.68f, -0.04f) to 0.16f,
                )
                for ((idx, pair) in pinkBlobs.withIndex()) {
                    val (pos, rad) = pair
                    val pm = shader.buildModel(tx = pos.first, ty = pos.second, tz = pos.third, sx = rad, sy = rad * 0.88f, sz = rad, parent = root)
                    shader.draw(
                        SolaceMeshes.sphere, pm,
                        r = 1.0f,
                        g = if (idx % 2 == 0) 0.72f else 0.80f,
                        b = if (idx % 2 == 0) 0.82f else 0.87f,
                        rimStrength = 0.32f,
                    )
                }
                // Falling 3D sakura petals
                for (i in 0 until 5) {
                    val p = (timeSec * 0.35f + i * 0.2f) % 1f
                    val px = sin((p * 6f + i).toDouble()).toFloat() * 0.18f + (i - 2) * 0.06f
                    val py = 0.52f - p * 0.48f
                    val pz = cos((p * 5f + i).toDouble()).toFloat() * 0.14f
                    val alpha = sin(p * PI).toFloat().coerceIn(0f, 1f)
                    val petM = shader.buildModel(tx = px, ty = py, tz = pz, ry = p * 260f, rx = 35f, sx = 0.032f, sy = 0.032f, sz = 0.032f, parent = root)
                    shader.draw(SolaceMeshes.leafBlade, petM, r = 1.0f, g = 0.78f, b = 0.86f, alpha = alpha, cullFace = false)
                }
            }

            DecorItem.WINDMILL -> {
                drawShadowDisc(shader, x, y + 0.01f, z, 0.22f * scale)
                val tower = shader.buildModel(sx = 0.15f, sy = 0.56f, sz = 0.15f, parent = root)
                shader.draw(SolaceMeshes.taperedTower, tower, r = 0.96f, g = 0.91f, b = 0.78f)
                val roof = shader.buildModel(tx = 0f, ty = 0.56f, tz = 0f, sx = 0.125f, sy = 0.18f, sz = 0.125f, parent = root)
                shader.draw(SolaceMeshes.cone, roof, r = 0.85f, g = 0.50f, b = 0.35f)
                val door = shader.buildModel(tx = 0f, ty = 0.09f, tz = 0.12f, sx = 0.07f, sy = 0.15f, sz = 0.04f, parent = root)
                shader.draw(SolaceMeshes.box, door, r = 0.54f, g = 0.35f, b = 0.20f)
                val hub = shader.buildModel(tx = 0f, ty = 0.51f, tz = 0.125f, rz = timeSec * 52f, parent = root)
                val centerCap = shader.buildModel(sx = 0.035f, sy = 0.035f, sz = 0.04f, parent = hub)
                shader.draw(SolaceMeshes.sphere, centerCap, r = 0.72f, g = 0.52f, b = 0.23f)
                for (b in 0 until 4) {
                    val bladeRoot = shader.buildModel(rz = b * 90f, parent = hub)
                    val spar = shader.buildModel(tx = 0f, ty = 0.17f, tz = 0f, sx = 0.022f, sy = 0.34f, sz = 0.018f, parent = bladeRoot)
                    shader.draw(SolaceMeshes.box, spar, r = 0.72f, g = 0.52f, b = 0.23f)
                    val sail = shader.buildModel(tx = 0.052f, ty = 0.22f, tz = 0.008f, ry = 14f, sx = 0.088f, sy = 0.20f, sz = 0.012f, parent = bladeRoot)
                    shader.draw(SolaceMeshes.box, sail, r = 1.0f, g = 0.96f, b = 0.85f)
                }
            }

            DecorItem.BALLOON -> {
                val bob = sin((timeSec * 1.4f).toDouble()).toFloat() * 0.08f
                val bRoot = shader.buildModel(tx = 0f, ty = 0.25f + bob, tz = 0f, ry = timeSec * 12f, parent = root)
                val env = shader.buildModel(tx = 0f, ty = 0.34f, tz = 0f, sx = 0.22f, sy = 0.26f, sz = 0.22f, parent = bRoot)
                shader.draw(SolaceMeshes.sphere, env, r = 1.0f, g = 0.54f, b = 0.42f, specular = 0.22f, rimStrength = 0.35f)
                val stripe = shader.buildModel(tx = 0f, ty = 0.34f, tz = 0f, sx = 0.12f, sy = 0.265f, sz = 0.228f, parent = bRoot)
                shader.draw(SolaceMeshes.sphere, stripe, r = 1.0f, g = 0.83f, b = 0.37f)
                val stripe2 = shader.buildModel(tx = 0f, ty = 0.34f, tz = 0f, sx = 0.228f, sy = 0.265f, sz = 0.12f, parent = bRoot)
                shader.draw(SolaceMeshes.sphere, stripe2, r = 1.0f, g = 0.83f, b = 0.37f)
                // Ropes
                for (rx in listOf(-0.06f, 0.06f)) {
                    for (rz in listOf(-0.06f, 0.06f)) {
                        val rope = shader.buildModel(tx = rx * 0.8f, ty = 0.06f, tz = rz * 0.8f, sx = 0.01f, sy = 0.14f, sz = 0.01f, parent = bRoot)
                        shader.draw(SolaceMeshes.box, rope, r = 0.54f, g = 0.35f, b = 0.20f)
                    }
                }
                val basket = shader.buildModel(tx = 0f, ty = 0.0f, tz = 0f, sx = 0.13f, sy = 0.095f, sz = 0.13f, parent = bRoot)
                shader.draw(SolaceMeshes.box, basket, r = 0.73f, g = 0.50f, b = 0.25f)
            }
        }
    }

    fun drawPondAndDucks(
        shader: Toy3DShader,
        x: Float,
        y: Float,
        z: Float,
        timeSec: Float,
        showDucks: Boolean = true,
        visitorAtRightShore: Boolean = false,
        visitorAtLeftShore: Boolean = false,
    ) {
        val root = shader.buildModel(tx = x, ty = y, tz = z)
        // Glistening cyan water pond disc
        val pond = shader.buildModel(tx = 0f, ty = 0.008f, tz = 0f, sx = 0.42f, sy = 1f, sz = 0.28f, parent = root)
        shader.draw(SolaceMeshes.disc, pond, r = 0.46f, g = 0.82f, b = 0.95f, specular = 0.78f, shininess = 72f)

        // Smooth river pebbles around pond edge
        for (i in 0 until 12) {
            val a = (i * 2.0 * PI / 12.0).toFloat()
            val px = cos(a) * 0.42f
            val pz = sin(a) * 0.28f
            val pM = shader.buildModel(tx = px, ty = 0.017f, tz = pz, sx = 0.042f, sy = 0.022f, sz = 0.036f, parent = root)
            shader.draw(SolaceMeshes.sphere, pM, r = 0.74f, g = 0.75f, b = 0.72f)
        }

        // Cute green lilypads + lotus flower
        val lilySpots = listOf(Triple(-0.20f, 0.013f, -0.09f) to 0.055f, Triple(0.18f, 0.013f, 0.11f) to 0.044f)
        for ((pos, rad) in lilySpots) {
            val lm = shader.buildModel(tx = pos.first, ty = pos.second, tz = pos.third, sx = rad, sy = 1f, sz = rad, parent = root)
            shader.draw(SolaceMeshes.disc, lm, r = 0.36f, g = 0.72f, b = 0.38f)
        }
        val lotusM = shader.buildModel(tx = -0.20f, ty = 0.024f, tz = -0.09f, sx = 0.022f, sy = 0.018f, sz = 0.022f, parent = root)
        shader.draw(SolaceMeshes.sphere, lotusM, r = 1.0f, g = 0.72f, b = 0.84f)

        // Interactive pond water ripples & splash droplets when bunny or sheep drinks!
        fun drawSplashAt(rx: Float, rz: Float, phaseOffset: Float) {
            for (ringIdx in 0 until 2) {
                val p = (timeSec * 0.95f + phaseOffset + ringIdx * 0.5f) % 1f
                val rad = 0.03f + p * 0.13f
                val alpha = (1f - p) * 0.75f
                val rm = shader.buildModel(tx = rx, ty = 0.016f, tz = rz, sx = rad, sy = 0.28f, sz = rad, parent = root)
                shader.draw(SolaceMeshes.ring, rm, r = 0.90f, g = 0.97f, b = 1.0f, alpha = alpha, emissive = 0.45f, depthWrite = false)
            }
            for (drop in 0 until 3) {
                val dp = (timeSec * 1.8f + drop * 0.33f) % 1f
                val dy = 0.02f + sin(dp * PI).toFloat() * 0.075f
                val dx = rx + (drop - 1) * 0.028f * dp
                val dz = rz + (if (drop == 1) 0.02f else -0.018f) * dp
                val dm = shader.buildModel(tx = dx, ty = dy, tz = dz, sx = 0.012f, sy = 0.012f, sz = 0.012f, parent = root)
                shader.draw(SolaceMeshes.sphere, dm, r = 0.86f, g = 0.96f, b = 1.0f, alpha = 1f - dp * 0.7f, emissive = 0.35f)
            }
        }
        if (visitorAtRightShore) drawSplashAt(0.28f, -0.02f, 0.1f)
        if (visitorAtLeftShore) drawSplashAt(-0.27f, 0.02f, 0.4f)

        // Two smaller animated 3D ducks swimming & greeting pond visitors
        if (showDucks) {
            for (d in 0 until 2) {
                val phase = timeSec * 0.85f + d * 2.9f
                var dx = sin(phase.toDouble()).toFloat() * 0.17f
                var dz = cos((phase * 0.8f).toDouble()).toFloat() * 0.09f
                if (d == 0 && visitorAtRightShore) {
                    dx = 0.14f + sin((timeSec * 2f).toDouble()).toFloat() * 0.03f
                    dz = -0.02f + cos((timeSec * 2f).toDouble()).toFloat() * 0.03f
                } else if (d == 1 && visitorAtLeftShore) {
                    dx = -0.14f + sin((timeSec * 2f).toDouble()).toFloat() * 0.03f
                    dz = 0.02f + cos((timeSec * 2f).toDouble()).toFloat() * 0.03f
                }
                val facing = if (d == 0 && visitorAtRightShore) 0f
                else if (d == 1 && visitorAtLeftShore) 180f
                else Math.toDegrees(atan2Duck(cos(phase.toDouble()), -sin((phase * 0.8f).toDouble()))).toFloat()

                // Gentle swimming water wake ring
                val wakeP = (timeSec * 0.7f + d * 0.5f) % 1f
                val wakeR = 0.035f + wakeP * 0.06f
                val wakeM = shader.buildModel(tx = dx, ty = 0.015f, tz = dz, sx = wakeR, sy = 0.2f, sz = wakeR, parent = root)
                shader.draw(SolaceMeshes.ring, wakeM, r = 0.88f, g = 0.96f, b = 1.0f, alpha = (1f - wakeP) * 0.5f, depthWrite = false)

                val s = if (d == 0) 0.56f else 0.44f
                val bob = sin((timeSec * 3.5f + d).toDouble()).toFloat() * 0.005f
                val dRoot = shader.buildModel(tx = dx, ty = 0.025f + bob, tz = dz, ry = facing, sx = s, sy = s, sz = s, parent = root)
                val body = shader.buildModel(sx = 0.075f, sy = 0.045f, sz = 0.052f, parent = dRoot)
                shader.draw(SolaceMeshes.sphere, body, r = 1f, g = if (d == 0) 1f else 0.96f, b = if (d == 0) 1f else 0.79f)
                val head = shader.buildModel(tx = 0.058f, ty = 0.05f, tz = 0f, sx = 0.036f, sy = 0.036f, sz = 0.036f, parent = dRoot)
                shader.draw(SolaceMeshes.sphere, head, r = 1f, g = if (d == 0) 1f else 0.96f, b = if (d == 0) 1f else 0.79f)
                val beak = shader.buildModel(tx = 0.088f, ty = 0.048f, tz = 0f, rz = -90f, sx = 0.015f, sy = 0.035f, sz = 0.015f, parent = dRoot)
                shader.draw(SolaceMeshes.cone, beak, r = 1.0f, g = 0.70f, b = 0.28f)
            }
        }
    }

    private fun atan2Duck(dx: Double, dz: Double): Double = kotlin.math.atan2(-dz, dx)

    fun drawSheep3D(
        shader: Toy3DShader,
        x: Float,
        y: Float,
        z: Float,
        scale: Float,
        ryDeg: Float,
        timeSec: Float,
        isWalking: Boolean = false,
        sipPitchDeg: Float = 0f,
    ) {
        drawShadowDisc(shader, x, y + 0.006f, z, 0.115f * scale)
        val walkBob = if (isWalking) abs(sin((timeSec * 8.5f + x * 2f).toDouble())).toFloat() * 0.018f else sin((timeSec * 2.2f + x * 3f).toDouble()).toFloat() * 0.005f
        val sipLift = if (sipPitchDeg > 0f) 0.035f * sin(Math.toRadians(sipPitchDeg.toDouble())).toFloat() * scale else 0f
        val root = shader.buildModel(tx = x, ty = y + walkBob + sipLift, tz = z, rx = sipPitchDeg, ry = ryDeg, sx = scale, sy = scale, sz = scale)
        // Wool puffs oriented along +Z forward
        val puffs = listOf(
            Triple(0f, 0.095f, -0.045f) to 0.068f,
            Triple(0.02f, 0.105f, 0.025f) to 0.072f,
            Triple(-0.02f, 0.088f, 0.055f) to 0.060f,
            Triple(-0.015f, 0.125f, -0.01f) to 0.062f,
        )
        for ((pos, r) in puffs) {
            val m = shader.buildModel(tx = pos.first, ty = pos.second, tz = pos.third, sx = r, sy = r, sz = r, parent = root)
            shader.draw(SolaceMeshes.sphere, m, r = 0.99f, g = 0.98f, b = 0.95f)
        }
        // Head facing +Z
        val head = shader.buildModel(tx = 0f, ty = 0.115f, tz = 0.095f, sx = 0.042f, sy = 0.042f, sz = 0.048f, parent = root)
        shader.draw(SolaceMeshes.sphere, head, r = 0.29f, g = 0.26f, b = 0.22f)
        for (s in listOf(-1f, 1f)) {
            val ear = shader.buildModel(tx = s * 0.044f, ty = 0.120f, tz = 0.088f, rz = -s * 35f, sx = 0.022f, sy = 0.012f, sz = 0.014f, parent = root)
            shader.draw(SolaceMeshes.sphere, ear, r = 0.29f, g = 0.26f, b = 0.22f)
        }
        // Animated walking legs
        val swing = if (isWalking) sin((timeSec * 8.5f).toDouble()).toFloat() * 24f else 0f
        for ((lxIdx, lx) in listOf(-0.032f, 0.032f).withIndex()) {
            for ((lzIdx, lz) in listOf(-0.05f, 0.05f).withIndex()) {
                val legRot = if ((lxIdx + lzIdx) % 2 == 0) swing else -swing
                val leg = shader.buildModel(tx = lx, ty = 0.03f, tz = lz, rx = legRot, sx = 0.018f, sy = 0.058f, sz = 0.018f, parent = root)
                shader.draw(SolaceMeshes.box, leg, r = 0.29f, g = 0.26f, b = 0.22f)
            }
        }
    }

    fun drawWildflower3D(
        shader: Toy3DShader,
        x: Float,
        y: Float,
        z: Float,
        r: Float,
        g: Float,
        b: Float,
        swayDeg: Float,
    ) {
        val root = shader.buildModel(tx = x, ty = y, tz = z, rz = swayDeg)
        val stem = shader.buildModel(sx = 0.009f, sy = 0.09f, sz = 0.009f, parent = root)
        shader.draw(SolaceMeshes.cylinder, stem, r = 0.24f, g = 0.52f, b = 0.28f)
        val petal = shader.buildModel(tx = 0f, ty = 0.095f, tz = 0f, sx = 0.038f, sy = 0.018f, sz = 0.038f, parent = root)
        shader.draw(SolaceMeshes.sphere, petal, r = r, g = g, b = b)
        val center = shader.buildModel(tx = 0f, ty = 0.106f, tz = 0f, sx = 0.016f, sy = 0.014f, sz = 0.016f, parent = root)
        shader.draw(SolaceMeshes.sphere, center, r = 1.0f, g = 0.76f, b = 0.28f)
    }

    fun drawButterfly3D(shader: Toy3DShader, timeSec: Float, isPaused: Boolean) {
        val t = if (isPaused) 0.4f else timeSec * 0.55f
        val x = sin((t * 1.1f).toDouble()).toFloat() * 0.85f
        val y = 0.42f + sin((t * 2.6f).toDouble()).toFloat() * 0.14f
        val z = 0.52f + cos((t * 1.4f).toDouble()).toFloat() * 0.35f
        val flap = if (isPaused) 24f else sin((timeSec * 15f).toDouble()).toFloat() * 52f
        val root = shader.buildModel(tx = x, ty = y, tz = z, ry = (t * 45f) % 360f)
        val wL = shader.buildModel(tx = -0.03f, ty = 0f, tz = 0f, rz = flap, sx = 0.045f, sy = 0.006f, sz = 0.058f, parent = root)
        shader.draw(SolaceMeshes.sphere, wL, r = 1.0f, g = 0.60f, b = 0.76f)
        val wR = shader.buildModel(tx = 0.03f, ty = 0f, tz = 0f, rz = -flap, sx = 0.045f, sy = 0.006f, sz = 0.058f, parent = root)
        shader.draw(SolaceMeshes.sphere, wR, r = 1.0f, g = 0.72f, b = 0.42f)
    }
}

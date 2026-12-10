package com.example.threed

import androidx.compose.ui.graphics.Color
import com.example.data.CompanionType
import com.example.data.DecorItem
import com.example.data.FocusSession
import com.example.data.MoodOption
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class Meadow3DState(
    val progress: Float = 0.3f,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val sessionCount: Int = 0,
    val streak: Int = 0,
    val companion: CompanionType = CompanionType.BUNNY,
    val ownedDecorIds: List<String> = emptyList(),
    val recentAppleColors: List<Color> = emptyList(),
    val cheerTriggerTimeMs: Long = 0L,
)

class Meadow3DSceneRenderer : SolaceSceneRenderer {
    @Volatile var state: Meadow3DState = Meadow3DState()

    private val proj = Mat4.create()
    private val view = Mat4.create()

    override fun render(
        shader: Toy3DShader,
        width: Int,
        height: Int,
        timeSec: Float,
        yawDeg: Float,
        pitchDeg: Float,
        zoom: Float,
    ) {
        val s = state
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val isNight = hour >= 19 || hour < 6
        val effTime = if (s.isPaused) 0.5f else timeSec

        val prog = if (s.isRunning) s.progress.coerceIn(0f, 1f) else 0.30f
        val warmFactor = if (!isNight && s.isRunning) prog.pow(2f) else 0f

        // Clear sky color smoothly blending day -> golden hour or starry night
        val clearR = if (isNight) 0.14f else (0.58f + warmFactor * 0.25f).coerceAtMost(1f)
        val clearG = if (isNight) 0.20f else (0.83f - warmFactor * 0.16f).coerceIn(0f, 1f)
        val clearB = if (isNight) 0.44f else (0.96f - warmFactor * 0.30f).coerceIn(0f, 1f)

        val sunAngle = prog * PI
        val sunX = -1.9f + 3.8f * prog
        val sunY = 0.75f + sin(sunAngle).toFloat() * 1.45f
        val sunZ = -2.2f

        shader.beginFrame(
            clearR = clearR, clearG = clearG, clearB = clearB,
            lightX = sunX + 0.6f, lightY = sunY + 2.2f, lightZ = 2.6f,
            skyR = if (isNight) 0.58f else 0.96f,
            skyG = if (isNight) 0.64f else 0.97f,
            skyB = if (isNight) 0.88f else 1.00f,
            groundR = if (isNight) 0.28f else 0.56f,
            groundG = if (isNight) 0.35f else 0.66f,
            groundB = if (isNight) 0.45f else 0.50f,
        )

        val aspect = width.toFloat() / height.toFloat().coerceAtLeast(1f)
        Mat4.perspective(proj, 38f, aspect, 0.2f, 35f)
        val eye = Mat4.orbitEye(
            yawDeg = yawDeg,
            pitchDeg = pitchDeg,
            distance = (4.65f / zoom).coerceIn(2.6f, 7.2f),
            targetX = 0f, targetY = 0.42f, targetZ = 0f,
        )
        Mat4.lookAt(view, eye[0], eye[1], eye[2], 0f, 0.42f, 0f)
        Mat4.multiply(shader.viewProjMatrix, proj, view)

        // 1. 3D Sun or Moon + Halo
        val sunM = shader.buildModel(tx = sunX, ty = sunY, tz = sunZ, sx = 0.24f, sy = 0.24f, sz = 0.24f)
        shader.draw(
            SolaceMeshes.sphere, sunM,
            r = if (isNight) 0.94f else 1.0f,
            g = if (isNight) 0.96f else 0.86f,
            b = if (isNight) 1.0f else 0.42f,
            emissive = 0.95f,
        )
        val haloM = shader.buildModel(tx = sunX, ty = sunY, tz = sunZ, sx = 0.35f, sy = 0.35f, sz = 0.35f)
        shader.draw(
            SolaceMeshes.sphere, haloM,
            r = if (isNight) 0.78f else 1.0f,
            g = if (isNight) 0.84f else 0.90f,
            b = if (isNight) 1.0f else 0.52f,
            alpha = 0.28f, emissive = 0.9f, depthWrite = false,
        )

        // 2. Night Stars
        if (isNight) {
            for (i in 0 until 14) {
                val sx = -2.4f + ((i * 73) % 48) * 0.1f
                val sy = 1.0f + ((i * 29) % 15) * 0.1f
                val sz = -2.6f - (i % 3) * 0.3f
                val pulse = 0.55f + 0.45f * sin((timeSec * 2.3f + i).toDouble()).toFloat()
                val stM = shader.buildModel(tx = sx, ty = sy, tz = sz, sx = 0.032f, sy = 0.032f, sz = 0.032f)
                shader.draw(SolaceMeshes.sphere, stM, r = 1f, g = 0.98f, b = 0.88f, alpha = pulse, emissive = 1f)
            }
        }

        // 3. 3D Rainbow Arch (streak >= 3 in daytime)
        if (s.streak >= 3 && !isNight) {
            val rainbowColors = listOf(
                Triple(1.0f, 0.48f, 0.48f),
                Triple(1.0f, 0.70f, 0.36f),
                Triple(1.0f, 0.89f, 0.42f),
                Triple(0.56f, 0.86f, 0.48f),
                Triple(0.42f, 0.78f, 0.94f),
                Triple(0.55f, 0.54f, 0.95f),
            )
            rainbowColors.forEachIndexed { idx, col ->
                val rad = 1.85f - idx * 0.068f
                val rbM = shader.buildModel(tx = 0f, ty = 0.10f, tz = -1.15f, sx = rad, sy = rad, sz = 1.2f)
                shader.draw(
                    SolaceMeshes.rainbowArc, rbM,
                    r = col.first, g = col.second, b = col.third,
                    alpha = 0.62f, emissive = 0.35f, depthWrite = false,
                )
            }
        }

        // 4. Drifting 3D Fluffy Clouds
        val cloudOffsets = listOf(
            Triple(-2.1f + ((effTime * 0.14f) % 4.4f), 1.65f, -1.6f) to 1.0f,
            Triple(-2.3f + ((effTime * 0.10f + 1.9f) % 4.6f), 1.90f, -2.0f) to 0.85f,
            Triple(-2.0f + ((effTime * 0.08f + 3.1f) % 4.2f), 1.45f, -1.35f) to 0.72f,
        )
        for ((pos, sc) in cloudOffsets) {
            drawCloud3D(shader, pos.first, pos.second, pos.third, sc, isNight)
        }

        // 5. Hot Air Balloon (owned shop decor, floating in 3D sky)
        if (DecorItem.BALLOON.id in s.ownedDecorIds) {
            Solace3DParts.drawDecorItem3D(
                shader, DecorItem.BALLOON,
                x = -1.18f, y = 1.15f, z = -0.70f,
                scale = 0.85f, isNight = isNight, timeSec = effTime,
            )
        }

        // 6. Floating 3D Meadow Island + Path + Fence
        Solace3DParts.drawFloatingIsland(
            shader = shader,
            radius = 1.55f,
            turfHeight = 0.16f,
            timeSec = effTime,
            isNight = isNight,
        )
        Solace3DParts.drawGardenPathAndFence(shader, isNight)

        // 7. Distant miniature 3D Village (25+ sessions)
        if (s.sessionCount >= 25) {
            drawMiniVillage3D(shader, isNight)
        }

        // 8. 3D Cozy Garden House (always visible, upgraded at 3+ sessions with smoke, flowers & lantern)
        Solace3DParts.drawCozyHouse(
            shader = shader,
            x = -0.66f, y = 0.14f, z = -0.18f,
            scale = 0.82f, ryDeg = 18f,
            isNight = isNight,
            upgraded = s.sessionCount >= 3,
            timeSec = effTime,
        )

        // 9. 3D Apple Tree with Apples on the right meadow
        val treeScale = 0.68f + min(s.sessionCount, 20) / 50f
        val sway = if (s.isPaused) 0f else sin((effTime * 1.3f).toDouble()).toFloat() * 2.2f
        val meadowApples = rememberMeadowApples(s.sessionCount, s.recentAppleColors)
        Solace3DParts.drawAppleTree3D(
            shader = shader,
            x = 0.72f, y = 0.13f, z = -0.22f,
            scale = treeScale,
            swayDeg = sway,
            timeSec = effTime,
            apples = meadowApples,
            pickedId = null,
            newlyGrownId = null,
            showBasket = false,
            viewportW = width,
            viewportH = height,
            outAppleHits = null,
        )

        // 10. Compute animal garden walking & pond interaction poses
        val elapsedCheerSec = (System.currentTimeMillis() - s.cheerTriggerTimeMs) / 1000f
        val cheerAmt = if (s.cheerTriggerTimeMs > 0L && elapsedCheerSec in 0f..1.15f) {
            1f - (elapsedCheerSec / 1.15f)
        } else 0f

        val companionPose = evaluateWalkLoop(
            waypoints = COMPANION_LOOP,
            timeSec = if (s.isPaused) 0.2f else effTime,
            isPaused = s.isPaused || cheerAmt > 0.05f,
            pondCenterX = -0.14f,
            pondCenterZ = 0.80f,
        )
        val sheep1Pose = evaluateWalkLoop(
            waypoints = SHEEP1_LOOP,
            timeSec = if (s.isPaused) 0.5f else effTime,
            isPaused = s.isPaused,
            pondCenterX = -0.14f,
            pondCenterZ = 0.80f,
        )
        val sheep2Pose = evaluateWalkLoop(
            waypoints = SHEEP2_LOOP,
            timeSec = if (s.isPaused) 1.5f else effTime + 7.5f,
            isPaused = s.isPaused,
            pondCenterX = -0.14f,
            pondCenterZ = 0.80f,
        )

        val anyAtRightPond = companionPose.isPondVisit
        val anyAtLeftPond = sheep1Pose.isPondVisit || sheep2Pose.isPondVisit

        // 3D Pond with Ducks, Lilypads & Interactive Ripples
        Solace3DParts.drawPondAndDucks(
            shader = shader,
            x = -0.14f, y = 0.122f, z = 0.80f,
            timeSec = effTime,
            showDucks = true,
            visitorAtRightShore = anyAtRightPond,
            visitorAtLeftShore = anyAtLeftPond,
        )

        // 11. Two larger 3D Fluffy Sheep walking & drinking at pond
        Solace3DParts.drawSheep3D(
            shader = shader,
            x = sheep1Pose.x, y = surfaceHeightAt(sheep1Pose.x, sheep1Pose.z), z = sheep1Pose.z,
            scale = 1.12f, ryDeg = sheep1Pose.yawDeg,
            timeSec = effTime,
            isWalking = sheep1Pose.isMoving,
            sipPitchDeg = if (sheep1Pose.isPondVisit) 14f + sin((effTime * 4.5f).toDouble()).toFloat() * 5f else 0f,
        )
        Solace3DParts.drawSheep3D(
            shader = shader,
            x = sheep2Pose.x, y = surfaceHeightAt(sheep2Pose.x, sheep2Pose.z), z = sheep2Pose.z,
            scale = 0.94f, ryDeg = sheep2Pose.yawDeg,
            timeSec = effTime + 1.4f,
            isWalking = sheep2Pose.isMoving,
            sipPitchDeg = if (sheep2Pose.isPondVisit) 14f + sin((effTime * 4.8f).toDouble()).toFloat() * 5f else 0f,
        )

        // 12. 3D Wildflowers (at least 4 starter flowers + 2 per session up to 16)
        val flowerCount = min(16, maxOf(4, s.sessionCount * 2))
        val fColors = listOf(
            Triple(1.0f, 0.60f, 0.76f),
            Triple(1.0f, 1.0f, 1.0f),
            Triple(1.0f, 0.84f, 0.36f),
            Triple(1.0f, 0.54f, 0.42f),
        )
        for (i in 0 until flowerCount) {
            val angle = i * 2.39996 + 0.6
            val rad = 0.58f + (i % 4) * 0.21f
            val fx = cos(angle).toFloat() * rad
            val fz = sin(angle).toFloat() * rad
            // Avoid placing inside house or pond footprint
            if (fx < -0.25f && fz in -0.52f..0.15f) continue
            if (hypot((fx + 0.14f) / 0.48f, (fz - 0.80f) / 0.34f) < 1f) continue
            val fy = surfaceHeightAt(fx, fz)
            val fSway = if (s.isPaused) 0f else sin((effTime * 2.4f + i).toDouble()).toFloat() * 8f
            val col = fColors[i % fColors.size]
            Solace3DParts.drawWildflower3D(shader, fx, fy, fz, col.first, col.second, col.third, fSway)
        }

        // 13. Owned 3D Shop Decorations on the Island
        if (DecorItem.BLOSSOM.id in s.ownedDecorIds) {
            Solace3DParts.drawDecorItem3D(shader, DecorItem.BLOSSOM, -1.16f, 0.13f, -0.46f, 0.76f, isNight, effTime)
        }
        if (DecorItem.WINDMILL.id in s.ownedDecorIds) {
            Solace3DParts.drawDecorItem3D(shader, DecorItem.WINDMILL, 0.06f, 0.19f, -0.82f, 0.85f, isNight, effTime)
        }
        if (DecorItem.LANTERN.id in s.ownedDecorIds) {
            Solace3DParts.drawDecorItem3D(shader, DecorItem.LANTERN, 0.24f, 0.145f, 0.26f, 0.78f, isNight, effTime)
        }
        if (DecorItem.BENCH.id in s.ownedDecorIds) {
            Solace3DParts.drawDecorItem3D(shader, DecorItem.BENCH, -1.04f, surfaceHeightAt(-1.04f, 0.58f), 0.58f, 0.78f, isNight, effTime)
        }
        if (DecorItem.SUNFLOWERS.id in s.ownedDecorIds) {
            Solace3DParts.drawDecorItem3D(shader, DecorItem.SUNFLOWERS, 1.08f, surfaceHeightAt(1.08f, 0.42f), 0.42f, 0.85f, isNight, effTime)
        }

        // 14. 3D Companion (Bunny / Cat / Fox) walking & interacting with pond
        val walkHopY = if (companionPose.isMoving) {
            val amp = if (s.companion == CompanionType.BUNNY) 0.040f else 0.014f
            abs(sin((timeSec * 9.5f).toDouble())).toFloat() * amp
        } else 0f
        val walkRoll = if (companionPose.isMoving) sin((timeSec * 9.5f).toDouble()).toFloat() * 5.0f else 0f
        val sipPitch = if (companionPose.isPondVisit && cheerAmt < 0.05f) {
            14f + sin((timeSec * 4.2f).toDouble()).toFloat() * 5f
        } else 0f

        Solace3DParts.drawCompanion3D(
            shader = shader,
            companion = s.companion,
            x = companionPose.x,
            y = surfaceHeightAt(companionPose.x, companionPose.z),
            z = companionPose.z,
            scale = 0.43f,
            ryDeg = companionPose.yawDeg,
            isPaused = s.isPaused,
            cheerAmt = cheerAmt,
            timeSec = timeSec,
            walkHopY = walkHopY,
            sipPitchDeg = sipPitch,
            walkRollDeg = walkRoll,
        )

        // 15. 3D Fluttering Butterfly
        Solace3DParts.drawButterfly3D(shader, timeSec, s.isPaused)

        // 16. Fireflies at night (streak >= 2)
        if (isNight && s.streak >= 2) {
            for (i in 0 until 9) {
                val fx = -1.0f + i * 0.25f + sin((timeSec * 1.4f + i).toDouble()).toFloat() * 0.14f
                val fy = 0.34f + (i % 3) * 0.18f + cos((timeSec * 1.9f + i).toDouble()).toFloat() * 0.08f
                val fz = -0.5f + ((i * 37) % 10) * 0.12f
                val a = abs(sin((timeSec * 2.2f + i * 0.6f).toDouble())).toFloat()
                val ffM = shader.buildModel(tx = fx, ty = fy, tz = fz, sx = 0.025f, sy = 0.025f, sz = 0.025f)
                shader.draw(SolaceMeshes.sphere, ffM, r = 1.0f, g = 0.96f, b = 0.62f, alpha = a, emissive = 1f)
            }
        }
    }

    private fun surfaceHeightAt(x: Float, z: Float): Float {
        val turfR = 1.55f * 1.01f
        val ratioSq = ((x * x + z * z) / (turfR * turfR)).coerceIn(0f, 0.96f)
        return (-0.02f + 0.16f * sqrt(1f - ratioSq)).coerceAtLeast(0.02f)
    }

    private data class WalkWaypoint(
        val x: Float,
        val z: Float,
        val moveSec: Float,
        val pauseSec: Float,
        val isPondVisit: Boolean = false,
    )

    private data class WalkPose(
        val x: Float,
        val z: Float,
        val yawDeg: Float,
        val isMoving: Boolean,
        val isPondVisit: Boolean,
    )

    private fun evaluateWalkLoop(
        waypoints: List<WalkWaypoint>,
        timeSec: Float,
        isPaused: Boolean,
        pondCenterX: Float,
        pondCenterZ: Float,
    ): WalkPose {
        val totalCycle = waypoints.sumOf { (it.moveSec + it.pauseSec).toDouble() }.toFloat().coerceAtLeast(1f)
        var t = (timeSec % totalCycle + totalCycle) % totalCycle
        for (i in waypoints.indices) {
            val cur = waypoints[i]
            val next = waypoints[(i + 1) % waypoints.size]
            if (t < cur.moveSec) {
                val u = (t / cur.moveSec).coerceIn(0f, 1f)
                val smooth = u * u * (3f - 2f * u)
                val px = cur.x + (next.x - cur.x) * smooth
                val pz = cur.z + (next.z - cur.z) * smooth
                val yaw = Math.toDegrees(kotlin.math.atan2((next.x - cur.x).toDouble(), (next.z - cur.z).toDouble())).toFloat()
                return WalkPose(px, pz, yaw, !isPaused, false)
            }
            t -= cur.moveSec
            if (t < cur.pauseSec) {
                val yaw = if (next.isPondVisit) {
                    Math.toDegrees(kotlin.math.atan2((pondCenterX - next.x).toDouble(), (pondCenterZ - next.z).toDouble())).toFloat()
                } else {
                    val after = waypoints[(i + 2) % waypoints.size]
                    Math.toDegrees(kotlin.math.atan2((after.x - next.x).toDouble(), (after.z - next.z).toDouble())).toFloat()
                }
                return WalkPose(next.x, next.z, yaw, false, !isPaused && next.isPondVisit)
            }
            t -= cur.pauseSec
        }
        val first = waypoints.first()
        return WalkPose(first.x, first.z, 0f, false, false)
    }

    companion object {
        private val COMPANION_LOOP = listOf(
            WalkWaypoint(0.52f, 0.44f, moveSec = 2.6f, pauseSec = 3.2f), // walks to pond right shore
            WalkWaypoint(0.35f, 0.76f, moveSec = 2.2f, pauseSec = 1.4f, isPondVisit = true),
            WalkWaypoint(-0.04f, 0.44f, moveSec = 2.4f, pauseSec = 1.6f),
            WalkWaypoint(-0.44f, 0.32f, moveSec = 2.5f, pauseSec = 1.2f),
            WalkWaypoint(0.06f, 0.22f, moveSec = 2.4f, pauseSec = 1.6f),
            WalkWaypoint(0.56f, 0.16f, moveSec = 2.2f, pauseSec = 1.5f),
        )

        private val SHEEP1_LOOP = listOf(
            WalkWaypoint(-0.78f, 0.28f, moveSec = 2.8f, pauseSec = 3.2f),
            WalkWaypoint(-0.66f, 0.74f, moveSec = 2.5f, pauseSec = 1.8f, isPondVisit = true),
            WalkWaypoint(-0.72f, 0.44f, moveSec = 2.6f, pauseSec = 2.0f),
        )

        private val SHEEP2_LOOP = listOf(
            WalkWaypoint(-0.82f, 0.92f, moveSec = 2.6f, pauseSec = 3.0f),
            WalkWaypoint(-0.44f, 1.14f, moveSec = 2.8f, pauseSec = 1.8f, isPondVisit = true),
            WalkWaypoint(-0.66f, 1.02f, moveSec = 2.4f, pauseSec = 2.2f),
        )
    }

    private fun drawCloud3D(shader: Toy3DShader, x: Float, y: Float, z: Float, scale: Float, isNight: Boolean) {
        val root = shader.buildModel(tx = x, ty = y, tz = z, sx = scale, sy = scale, sz = scale)
        val r = if (isNight) 0.72f else 1.0f
        val g = if (isNight) 0.77f else 1.0f
        val b = if (isNight) 0.92f else 1.0f
        val puffs = listOf(
            Triple(0f, 0.04f, 0f) to 0.18f,
            Triple(-0.16f, 0f, 0.02f) to 0.13f,
            Triple(0.16f, 0f, -0.02f) to 0.14f,
            Triple(0.06f, 0.10f, 0.03f) to 0.12f,
        )
        for ((pos, rad) in puffs) {
            val m = shader.buildModel(tx = pos.first, ty = pos.second, tz = pos.third, sx = rad * 1.25f, sy = rad * 0.82f, sz = rad, parent = root)
            shader.draw(SolaceMeshes.sphere, m, r = r, g = g, b = b, alpha = 0.92f, specular = 0.02f)
        }
    }

    private fun drawMiniVillage3D(shader: Toy3DShader, isNight: Boolean) {
        val houses = listOf(
            Triple(-0.56f, 0.21f, -0.82f) to Triple(0.88f, 0.47f, 0.35f),
            Triple(-0.34f, 0.22f, -0.92f) to Triple(0.85f, 0.66f, 0.35f),
            Triple(-0.12f, 0.20f, -0.96f) to Triple(0.42f, 0.65f, 0.85f),
            Triple(0.32f, 0.18f, -0.90f) to Triple(0.88f, 0.47f, 0.35f),
        )
        for ((pos, roofCol) in houses) {
            val root = shader.buildModel(tx = pos.first, ty = pos.second, tz = pos.third, ry = 10f)
            val wall = shader.buildModel(tx = 0f, ty = 0.06f, tz = 0f, sx = 0.14f, sy = 0.12f, sz = 0.12f, parent = root)
            shader.draw(SolaceMeshes.box, wall, r = 1.0f, g = 0.96f, b = 0.84f)
            val roof = shader.buildModel(tx = 0f, ty = 0.12f, tz = 0f, sx = 0.16f, sy = 0.09f, sz = 0.14f, parent = root)
            shader.draw(SolaceMeshes.gableRoof, roof, r = roofCol.first, g = roofCol.second, b = roofCol.third)
            if (isNight) {
                val win = shader.buildModel(tx = 0f, ty = 0.06f, tz = 0.062f, sx = 0.045f, sy = 0.045f, sz = 0.01f, parent = root)
                shader.draw(SolaceMeshes.box, win, r = 1.0f, g = 0.88f, b = 0.44f, emissive = 0.95f)
            }
        }
    }

    private fun rememberMeadowApples(sessionCount: Int, recentColors: List<Color>): List<Apple3DPlacement> {
        val count = min(10, maxOf(3, sessionCount))
        val spots = Solace3DParts.CANOPY_ATTACHMENT_POINTS
        return List(count) { i ->
            val sp = spots[i]
            val col = recentColors.getOrNull(i) ?: when (i % 3) {
                0 -> MoodOption.GOOD.appleColor
                1 -> MoodOption.OKAY.appleColor
                else -> MoodOption.ON_FIRE.appleColor
            }
            Apple3DPlacement(
                id = "m_$i",
                wx = sp.first, wy = sp.second, wz = sp.third,
                r = col.red, g = col.green, b = col.blue,
                harvested = i >= sessionCount,
                scale = 0.88f,
            )
        }
    }
}

data class TreeAppleHit(
    val session: FocusSession,
    val screenX: Float,
    val screenY: Float,
    val ndcZ: Float,
)

class AppleTree3DSceneRenderer : SolaceSceneRenderer {
    @Volatile var sessions: List<FocusSession> = emptyList()
    @Volatile var pickedSessionId: String? = null
    @Volatile var newlyGrownId: String? = null
    @Volatile var basketCount: Int = 0

    @Volatile private var latestHits: List<TreeAppleHit> = emptyList()
    private var initializedSeen = false
    private val seenAppleIds = HashSet<String>()
    private val spawnTimesSec = HashMap<String, Float>()

    private val proj = Mat4.create()
    private val view = Mat4.create()

    fun findHitApple(tapX: Float, tapY: Float, radiusPx: Float): FocusSession? {
        return latestHits
            .filter { hypot(tapX - it.screenX, tapY - it.screenY) <= radiusPx }
            .minByOrNull { it.ndcZ }
            ?.session
    }

    override fun render(
        shader: Toy3DShader,
        width: Int,
        height: Int,
        timeSec: Float,
        yawDeg: Float,
        pitchDeg: Float,
        zoom: Float,
    ) {
        val list = sessions
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val isNight = hour >= 19 || hour < 6

        shader.beginFrame(
            clearR = if (isNight) 0.16f else 0.62f,
            clearG = if (isNight) 0.22f else 0.84f,
            clearB = if (isNight) 0.45f else 0.96f,
            lightX = 1.6f, lightY = 3.4f, lightZ = 2.4f,
        )

        val aspect = width.toFloat() / height.toFloat().coerceAtLeast(1f)
        Mat4.perspective(proj, 38f, aspect, 0.2f, 35f)
        val eye = Mat4.orbitEye(
            yawDeg = yawDeg,
            pitchDeg = pitchDeg,
            distance = (3.75f / zoom).coerceIn(2.2f, 5.8f),
            targetX = 0f, targetY = 0.86f, targetZ = 0f,
        )
        Mat4.lookAt(view, eye[0], eye[1], eye[2], 0f, 0.86f, 0f)
        Mat4.multiply(shader.viewProjMatrix, proj, view)

        // Sun & drifting cloud
        val sunM = shader.buildModel(tx = 1.3f, ty = 2.0f, tz = -1.8f, sx = 0.20f, sy = 0.20f, sz = 0.20f)
        shader.draw(SolaceMeshes.sphere, sunM, r = 1.0f, g = 0.88f, b = 0.44f, emissive = 0.95f)

        // Grassy knoll island
        Solace3DParts.drawFloatingIsland(shader, radius = 1.15f, turfHeight = 0.13f, timeSec = timeSec, isNight = isNight)

        // Decorative wildflowers at tree base
        for (i in 0 until 6) {
            val a = i * (2.0 * PI / 6.0) + 0.4
            val fx = cos(a).toFloat() * 0.72f
            val fz = sin(a).toFloat() * 0.72f
            val sway = sin((timeSec * 2.2f + i).toDouble()).toFloat() * 7f
            Solace3DParts.drawWildflower3D(shader, fx, 0.09f, fz, 1.0f, 0.84f, 0.38f, sway)
        }

        // Track newly grown apple entrance timestamps so scale-up & bounce runs once smoothly
        val newId = newlyGrownId
        if (!initializedSeen) {
            for (sess in list) {
                if (sess.id != newId) {
                    seenAppleIds.add(sess.id)
                }
            }
            initializedSeen = true
        }
        for (sess in list) {
            if (sess.id !in seenAppleIds) {
                seenAppleIds.add(sess.id)
                spawnTimesSec[sess.id] = timeSec
            } else if (sess.id == newId && sess.id !in spawnTimesSec) {
                spawnTimesSec[sess.id] = timeSec
            }
        }

        // Compute outer canopy attachment points for each apple session (up to 60)
        val placements = buildOuterCanopyApples(list, timeSec)
        val rawHits = ArrayList<Pair<Apple3DPlacement, ScreenPoint>>(placements.size)
        val swayDeg = sin((timeSec * 1.15f).toDouble()).toFloat() * 1.8f

        Solace3DParts.drawAppleTree3D(
            shader = shader,
            x = 0f, y = 0.10f, z = 0f,
            scale = 1.28f,
            swayDeg = swayDeg,
            timeSec = timeSec,
            apples = placements,
            pickedId = pickedSessionId,
            newlyGrownId = newId,
            showBasket = basketCount > 0,
            viewportW = width,
            viewportH = height,
            outAppleHits = rawHits,
        )

        // Map projections back to FocusSession for instant tap hit-testing
        val byId = list.associateBy { it.id }
        latestHits = rawHits.mapNotNull { (pl, sp) ->
            val sess = byId[pl.id] ?: return@mapNotNull null
            TreeAppleHit(sess, sp.x, sp.y, sp.ndcZ)
        }
    }

    private fun buildOuterCanopyApples(list: List<FocusSession>, timeSec: Float): List<Apple3DPlacement> {
        val spots = Solace3DParts.CANOPY_ATTACHMENT_POINTS
        return list.mapIndexed { i, sess ->
            val sp = spots[i % spots.size]
            val moodCol = MoodOption.fromIndex(sess.mood.toInt()).appleColor
            val age = spawnTimesSec[sess.id]?.let { start ->
                val dt = timeSec - start
                if (dt in 0f..1.05f) dt else null
            }
            Apple3DPlacement(
                id = sess.id,
                wx = sp.first, wy = sp.second, wz = sp.third,
                r = moodCol.red, g = moodCol.green, b = moodCol.blue,
                harvested = sess.harvested,
                scale = 0.96f,
                popAgeSec = age,
            )
        }
    }
}

sealed interface ShopPreviewTarget {
    data class Companion(val type: CompanionType) : ShopPreviewTarget
    data class Decor(val item: DecorItem) : ShopPreviewTarget
}

class ShopItem3DSceneRenderer : SolaceSceneRenderer {
    @Volatile var target: ShopPreviewTarget = ShopPreviewTarget.Companion(CompanionType.BUNNY)

    private val proj = Mat4.create()
    private val view = Mat4.create()

    override fun render(
        shader: Toy3DShader,
        width: Int,
        height: Int,
        timeSec: Float,
        yawDeg: Float,
        pitchDeg: Float,
        zoom: Float,
    ) {
        shader.beginFrame(
            clearR = 0.72f, clearG = 0.90f, clearB = 0.98f,
            lightX = 1.6f, lightY = 2.8f, lightZ = 2.5f,
        )
        val aspect = width.toFloat() / height.toFloat().coerceAtLeast(1f)
        Mat4.perspective(proj, 36f, aspect, 0.2f, 25f)

        val focusY = when (val t = target) {
            is ShopPreviewTarget.Decor -> when (t.item) {
                DecorItem.BALLOON -> 0.56f
                DecorItem.BLOSSOM, DecorItem.WINDMILL -> 0.42f
                else -> 0.28f
            }
            is ShopPreviewTarget.Companion -> 0.24f
        }
        val dist = when (val t = target) {
            is ShopPreviewTarget.Decor -> when (t.item) {
                DecorItem.BALLOON, DecorItem.WINDMILL, DecorItem.BLOSSOM -> 2.35f
                else -> 1.95f
            }
            is ShopPreviewTarget.Companion -> 1.85f
        }

        val eye = Mat4.orbitEye(yawDeg, pitchDeg, dist / zoom, 0f, focusY, 0f)
        Mat4.lookAt(view, eye[0], eye[1], eye[2], 0f, focusY, 0f)
        Mat4.multiply(shader.viewProjMatrix, proj, view)

        // Cute 3D grassy turntable pedestal
        Solace3DParts.drawFloatingIsland(shader, radius = 0.62f, turfHeight = 0.08f, timeSec = timeSec, isNight = false)

        when (val t = target) {
            is ShopPreviewTarget.Companion -> {
                Solace3DParts.drawCompanion3D(
                    shader = shader,
                    companion = t.type,
                    x = 0f, y = 0.06f, z = 0f,
                    scale = 1.28f, ryDeg = 0f,
                    isPaused = false, cheerAmt = 0f, timeSec = timeSec,
                )
            }
            is ShopPreviewTarget.Decor -> {
                val baseY = if (t.item == DecorItem.BALLOON) 0.16f else 0.06f
                Solace3DParts.drawDecorItem3D(
                    shader = shader,
                    item = t.item,
                    x = 0f, y = baseY, z = 0f,
                    scale = 1.18f, isNight = false, timeSec = timeSec,
                )
            }
        }
    }
}

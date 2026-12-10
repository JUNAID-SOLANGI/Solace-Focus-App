package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CompanionType
import com.example.data.FocusSession
import com.example.threed.AppleTree3DSceneRenderer
import com.example.threed.Meadow3DSceneRenderer
import com.example.threed.Meadow3DState
import com.example.threed.ShopItem3DSceneRenderer
import com.example.threed.ShopPreviewTarget
import com.example.threed.Solace3DViewport
import com.example.ui.theme.SolaceBevel
import com.example.ui.theme.SolaceForest
import com.example.ui.theme.SolaceInk
import com.example.ui.theme.SolaceWhite

@Composable
fun Meadow3DViewport(
    progress: Float,
    isRunning: Boolean,
    isPaused: Boolean,
    sessionCount: Int,
    streak: Int,
    companion: CompanionType,
    ownedDecorIds: List<String>,
    recentAppleColors: List<Color>,
    cheerPulse: Int,
    onPetTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val renderer = remember { Meadow3DSceneRenderer() }
    var cheerTriggerMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(cheerPulse) {
        if (cheerPulse > 0) {
            cheerTriggerMs = System.currentTimeMillis()
        }
    }

    renderer.state = Meadow3DState(
        progress = progress,
        isRunning = isRunning,
        isPaused = isPaused,
        sessionCount = sessionCount,
        streak = streak,
        companion = companion,
        ownedDecorIds = ownedDecorIds,
        recentAppleColors = recentAppleColors,
        cheerTriggerTimeMs = cheerTriggerMs,
    )

    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 5.dp)
            .testTag("meadow_scene_canvas"),
    ) {
        // 3D tactile extruded base lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = 5.dp)
                .background(SolaceBevel, shape),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(6.dp, shape, ambientColor = SolaceBevel, spotColor = SolaceBevel)
                .clip(shape)
                .border(3.dp, SolaceWhite, shape),
        ) {
            Solace3DViewport(
                renderer = renderer,
                initialYawDeg = -10f,
                initialPitchDeg = 20f,
                minPitchDeg = 6f,
                maxPitchDeg = 58f,
                onTap = { _, _, _, _ ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onPetTap()
                },
                modifier = Modifier.fillMaxSize(),
            )
            Text(
                text = "3D · Drag to orbit",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                color = SolaceInk,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .background(SolaceWhite.copy(alpha = 0.84f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
fun AppleTree3DViewport(
    sessions: List<FocusSession>,
    pickedSessionId: String?,
    newlyGrownId: String?,
    basketCount: Int,
    onTapApple: (FocusSession?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val hitRadiusPx = remember(density) { with(density) { 30.dp.toPx() } }
    val renderer = remember { AppleTree3DSceneRenderer() }

    renderer.sessions = sessions
    renderer.pickedSessionId = pickedSessionId
    renderer.newlyGrownId = newlyGrownId
    renderer.basketCount = basketCount

    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 5.dp)
            .testTag("apple_tree_canvas"),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = 5.dp)
                .background(SolaceBevel, shape),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(6.dp, shape, ambientColor = SolaceBevel, spotColor = SolaceBevel)
                .clip(shape)
                .border(3.dp, SolaceWhite, shape),
        ) {
            Solace3DViewport(
                renderer = renderer,
                initialYawDeg = 0f,
                initialPitchDeg = 14f,
                minPitchDeg = 4f,
                maxPitchDeg = 52f,
                onTap = { x, y, _, _ ->
                    val hit = renderer.findHitApple(x, y, hitRadiusPx)
                    if (hit != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onTapApple(hit)
                },
                modifier = Modifier.fillMaxSize(),
            )
            Text(
                text = "3D · Spin & tap apples",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                color = SolaceInk,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .background(SolaceWhite.copy(alpha = 0.84f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
            if (basketCount > 0) {
                Text(
                    text = "+$basketCount in basket",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = SolaceForest,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .background(SolaceWhite.copy(alpha = 0.88f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@Composable
fun ShopItem3DViewport(
    target: ShopPreviewTarget,
    modifier: Modifier = Modifier,
) {
    val renderer = remember { ShopItem3DSceneRenderer() }
    renderer.target = target

    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = 4.dp)
                .background(SolaceBevel, shape),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .border(2.5.dp, SolaceWhite, shape),
        ) {
            Solace3DViewport(
                renderer = renderer,
                initialYawDeg = 20f,
                initialPitchDeg = 16f,
                autoSpinSpeed = 28f,
                minPitchDeg = 4f,
                maxPitchDeg = 48f,
                modifier = Modifier.fillMaxSize(),
            )
            Text(
                text = "3D Preview · Drag to inspect",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                color = SolaceInk,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .background(SolaceWhite.copy(alpha = 0.84f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

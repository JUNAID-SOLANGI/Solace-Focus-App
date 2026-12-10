package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.PetalGold
import com.example.ui.theme.PetalGreen
import com.example.ui.theme.PetalOrange
import com.example.ui.theme.PetalPink
import com.example.ui.theme.PetalWhite
import com.example.ui.theme.SolaceBevel
import com.example.ui.theme.SolaceBorder
import com.example.ui.theme.SolaceDim
import com.example.ui.theme.SolaceForest
import com.example.ui.theme.SolaceInk
import com.example.ui.theme.SolaceLeaf
import com.example.ui.theme.SolaceLeafDark
import com.example.ui.theme.SolaceLeafLight
import com.example.ui.theme.SolacePaper
import com.example.ui.theme.SolaceSkyMid
import com.example.ui.theme.SolaceSkyTop
import com.example.ui.theme.SolaceSun
import com.example.ui.theme.SolaceSunBevel
import com.example.ui.theme.SolaceSunDeep
import com.example.ui.theme.SolaceSunRim
import com.example.ui.theme.SolaceWhite
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun SolaceCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    containerColor: Color = SolacePaper,
    bevelColor: Color = SolaceBevel,
    borderColor: Color = SolaceWhite,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape: Shape = RoundedCornerShape(cornerRadius)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.975f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "cardScale",
    )
    val tiltX by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 3.5f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cardTilt",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationX = tiltX
                cameraDistance = 14f * density
            }
            .padding(bottom = 5.dp)
            .background(color = bevelColor, shape = shape)
            .offset(y = (-5).dp)
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    listOf(
                        containerColor,
                        containerColor.copy(alpha = 0.96f),
                    )
                ),
                shape = shape,
            )
            .border(width = 2.dp, color = borderColor, shape = shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = androidx.compose.material3.ripple(),
                        onClick = onClick,
                    )
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
    ) {
        Column(content = content)
    }
}

@Composable
fun BouncyPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    soft: Boolean = false,
    enabled: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val pressOffset by animateDpAsState(
        targetValue = if (pressed && enabled) 5.dp else 0.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "btnPressOffset",
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.985f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "btnScale",
    )
    val tiltX by animateFloatAsState(
        targetValue = if (pressed && enabled) 5f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "btnTilt",
    )

    val shape = RoundedCornerShape(22.dp)
    val bevel = if (soft) SolaceBevel else SolaceSunBevel
    val border = if (soft) SolaceBorder else SolaceSunRim
    val bgBrush = if (soft) {
        Brush.verticalGradient(listOf(SolaceWhite, SolaceWhite))
    } else {
        Brush.verticalGradient(listOf(SolaceSun, SolaceSunDeep))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationX = tiltX
                cameraDistance = 12f * density
                alpha = if (enabled) 1f else 0.6f
            }
            .padding(top = 2.dp, bottom = 7.dp),
    ) {
        // Bottom 3D lip
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = 6.dp)
                .background(color = bevel, shape = shape)
        )
        // Tactile top face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = pressOffset)
                .clip(shape)
                .background(brush = bgBrush, shape = shape)
                .border(2.dp, border, shape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interaction,
                    indication = androidx.compose.material3.ripple(),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    },
                )
                .padding(vertical = 15.dp, horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                ),
                color = if (soft) SolaceInk else SolaceWhite,
            )
        }
    }
}

@Composable
fun BouncyChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val pressOffset by animateDpAsState(
        targetValue = if (pressed) 3.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "chipPress",
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) SolaceLeafLight else SolaceWhite,
        animationSpec = tween(220),
        label = "chipBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) SolaceLeaf else SolaceBorder,
        animationSpec = tween(220),
        label = "chipBorder",
    )
    val bevelColor by animateColorAsState(
        targetValue = if (selected) SolaceLeafDark else SolaceBevel,
        animationSpec = tween(220),
        label = "chipBevel",
    )
    val shape = RoundedCornerShape(15.dp)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .padding(bottom = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = 3.dp)
                .background(bevelColor, shape)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = pressOffset)
                .clip(shape)
                .background(bgColor, shape)
                .border(2.dp, borderColor, shape)
                .clickable(
                    interactionSource = interaction,
                    indication = androidx.compose.material3.ripple(),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    },
                )
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) SolaceWhite else SolaceInk,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun MiniActionPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    completed: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !completed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "miniScale",
    )
    val shape = RoundedCornerShape(14.dp)
    val bg = when {
        completed -> Brush.verticalGradient(listOf(Color(0xFFDFF1C8), Color(0xFFDFF1C8)))
        !enabled -> Brush.verticalGradient(listOf(SolaceBevel, SolaceBevel))
        else -> Brush.verticalGradient(listOf(SolaceSun, SolaceSunDeep))
    }
    val textColor = when {
        completed -> SolaceForest
        !enabled -> SolaceDim
        else -> SolaceWhite
    }

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .minimumInteractiveComponentSize()
            .then(
                if (!completed && enabled) {
                    Modifier.shadow(2.dp, shape)
                } else Modifier
            )
            .clip(shape)
            .background(bg, shape)
            .clickable(
                enabled = enabled && !completed,
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            color = textColor,
            maxLines = 1,
        )
    }
}

private data class PetalParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var rotation: Float,
    var vr: Float,
    var life: Float,
    val color: Color,
)

@Composable
fun PetalBurstOverlay(
    burstTrigger: Int,
    modifier: Modifier = Modifier,
) {
    val colors = remember { listOf(PetalPink, PetalGold, PetalGreen, PetalWhite, PetalOrange) }
    val particles = remember { mutableListOf<PetalParticle>() }
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(burstTrigger) {
        if (burstTrigger <= 0) return@LaunchedEffect
        val burst = List(58) { i ->
            val angle = Random.nextDouble(0.0, 2.0 * PI)
            val speed = Random.nextDouble(180.0, 740.0)
            PetalParticle(
                x = 0.5f,
                y = 0.42f,
                vx = (cos(angle) * speed).toFloat(),
                vy = (sin(angle) * speed - 440.0).toFloat(),
                rotation = Random.nextFloat() * 360f,
                vr = Random.nextFloat() * 360f - 180f,
                life = 2.1f,
                color = colors[i % colors.size],
            )
        }
        particles.addAll(burst)
        var lastNanos = withFrameNanos { it }
        while (particles.isNotEmpty()) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = now
            val iterator = particles.iterator()
            while (iterator.hasNext()) {
                val p = iterator.next()
                p.life -= dt
                if (p.life <= 0f) {
                    iterator.remove()
                } else {
                    p.vy += 880f * dt
                    p.vx *= 0.985f
                    p.x += p.vx * dt / 1000f
                    p.y += p.vy * dt / 1800f
                    p.rotation += p.vr * dt
                }
            }
            frameTick = now
        }
    }

    if (particles.isNotEmpty()) {
        Canvas(modifier = modifier.fillMaxSize()) {
            // Read frameTick so Canvas invalidates each animation frame
            val tick = frameTick
            if (tick < 0L) return@Canvas
            val w = size.width
            val h = size.height
            for (p in particles) {
                val px = p.x * w
                val py = p.y * h
                val alpha = min(1f, p.life).coerceIn(0f, 1f)
                rotate(degrees = p.rotation, pivot = Offset(px, py)) {
                    drawOval(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset(px - 11f, py - 5.5f),
                        size = Size(22f, 11f),
                    )
                }
            }
        }
    }
}

@Composable
fun SolaceToast(
    message: String?,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(tween(220)),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(200)),
        modifier = modifier,
    ) {
        if (message != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SolaceInk,
                shadowElevation = 10.dp,
                modifier = Modifier.padding(horizontal = 20.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = SolaceWhite,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (actionLabel != null && onAction != null) {
                        TextButton(
                            onClick = onAction,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("toast_action_button"),
                        ) {
                            Text(
                                text = actionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = SolaceSunRim,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SolaceSplashOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
) {
    val infinite = rememberInfiniteTransition(label = "splashBob")
    val bob by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "bobOffset",
    )
    val spin3d by infinite.animateFloat(
        initialValue = -9f,
        targetValue = 9f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "spin3d",
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(550)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFA9DCF3), SolaceSkyMid, Color(0xFFA8D88A))
                    )
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            SolaceCard(
                cornerRadius = 30.dp,
                contentPadding = PaddingValues(horizontal = 32.dp, vertical = 28.dp),
                modifier = Modifier
                    .padding(28.dp)
                    .graphicsLayer {
                        rotationY = spin3d * 0.5f
                        cameraDistance = 16f * density
                    },
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painter = painterResource(R.drawable.creator_avatar),
                        contentDescription = "Junaid Solangi",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(134.dp)
                            .offset(y = bob.dp)
                            .graphicsLayer {
                                rotationY = spin3d
                                cameraDistance = 14f * density
                            }
                            .shadow(18.dp, CircleShape)
                            .clip(CircleShape)
                            .border(5.dp, SolaceWhite, CircleShape),
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "Solace 3D",
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 34.sp),
                        color = SolaceForest,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "App developed by Junaid Solangi",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = SolaceInk,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

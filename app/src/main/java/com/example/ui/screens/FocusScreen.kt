package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CompanionType
import com.example.data.LocalTimerState
import com.example.data.MoodOption
import com.example.data.SoundMode
import com.example.data.formatDuration
import com.example.ui.components.BouncyChip
import com.example.ui.components.BouncyPrimaryButton
import com.example.ui.components.Meadow3DViewport
import com.example.ui.components.SolaceCard
import com.example.ui.theme.SolaceBevel
import com.example.ui.theme.SolaceBorder
import com.example.ui.theme.SolaceDim
import com.example.ui.theme.SolaceForest
import com.example.ui.theme.SolaceInk
import com.example.ui.theme.SolaceLeafLight
import com.example.ui.theme.SolacePaper
import com.example.ui.theme.SolaceSun
import com.example.ui.theme.SolaceWhite
import com.example.ui.viewmodel.SolaceUiModel
import java.util.Calendar
import kotlin.math.min

@Composable
fun FocusScreen(
    model: SolaceUiModel,
    timer: LocalTimerState?,
    nowMs: Long,
    remainingSec: Int,
    progress: Float,
    intentText: String,
    cheerPulse: Int,
    onIntentChange: (String) -> Unit,
    onSelectMinutes: (Int) -> Unit,
    onStartTimer: () -> Unit,
    onTogglePause: () -> Unit,
    onFinishEarly: () -> Unit,
    onDiscardTimer: () -> Unit,
    onCycleSound: () -> Unit,
    onChangeGoal: (Int) -> Unit,
    onPetTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    var showCustomMinutesDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    val hour = remember(nowMs / 60_000L) { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when {
        hour < 5 -> "Night owl"
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }

    val isRunning = timer != null
    val isPaused = timer?.paused == true
    val soundMode = SoundMode.fromId(model.profile.soundMode)
    val companion = CompanionType.fromId(model.profile.companion)
    val recentAppleColors = remember(model.sessions) {
        model.sessions.take(10).map { MoodOption.fromIndex(it.mood.toInt()).appleColor }
    }

    val timerPulse = rememberInfiniteTransition(label = "timerPulse")
    val runningScale by timerPulse.animateFloat(
        initialValue = 1f,
        targetValue = if (isRunning && !isPaused) 1.025f else 1f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "countdownBreath",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header row: Greeting + Coin/Streak pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.headlineLarge,
                    color = SolaceInk,
                )
                Text(
                    text = if (model.todayMinutes > 0) {
                        "${formatDuration(model.todayMinutes)} focused today"
                    } else {
                        "Let's get one session in"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = SolaceDim,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SolaceCard(
                    cornerRadius = 99.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                    modifier = Modifier.testTag("coin_pill"),
                ) {
                    AnimatedContent(
                        targetState = model.coins,
                        transitionSpec = {
                            (slideInVertically { -it } + fadeIn()) togetherWith (slideOutVertically { it } + fadeOut())
                        },
                        label = "coinCount",
                    ) { c ->
                        Text(
                            text = "\uD83E\uDE99 $c",
                            style = MaterialTheme.typography.labelLarge,
                            color = SolaceInk,
                        )
                    }
                }
                SolaceCard(
                    cornerRadius = 99.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                    modifier = Modifier.testTag("streak_pill"),
                ) {
                    Text(
                        text = "\uD83D\uDD25 ${model.stats.currentStreak}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SolaceInk,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Countdown display
        val mm = (remainingSec / 60).toString().padStart(2, '0')
        val ss = (remainingSec % 60).toString().padStart(2, '0')
        Text(
            text = "$mm:$ss",
            style = MaterialTheme.typography.displayLarge,
            color = SolaceForest,
            modifier = Modifier
                .graphicsLayer { scaleX = runningScale; scaleY = runningScale }
                .testTag("timer_display"),
        )
        Text(
            text = when {
                timer == null -> stringResource(R.string.ready_when_you_are)
                timer.paused -> stringResource(R.string.paused_napping)
                timer.intent.isNotBlank() -> timer.intent
                else -> stringResource(R.string.deep_focus)
            },
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
            color = SolaceDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive 3D Meadow Diorama + Floating Sound Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(265.dp),
        ) {
            Meadow3DViewport(
                progress = progress,
                isRunning = isRunning,
                isPaused = isPaused,
                sessionCount = model.stats.sessionCount,
                streak = model.stats.currentStreak,
                companion = companion,
                ownedDecorIds = model.profile.ownedItems,
                recentAppleColors = recentAppleColors,
                cheerPulse = cheerPulse,
                onPetTap = onPetTap,
                modifier = Modifier.fillMaxSize(),
            )
            // Floating Sound Toggle
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .minimumInteractiveComponentSize()
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(SolacePaper)
                    .border(2.dp, SolaceWhite, CircleShape)
                    .clickable(onClick = onCycleSound)
                    .testTag("sound_toggle_button"),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = soundMode.icon,
                    transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) },
                    label = "soundIcon",
                ) { icon ->
                    Text(text = icon, fontSize = 19.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Daily Goal Progress Bar
        val goalMin = model.profile.goalMinutes.toInt().coerceIn(10, 600)
        val goalPct by animateFloatAsState(
            targetValue = (model.todayMinutes.toFloat() / goalMin).coerceIn(0f, 1f),
            animationSpec = spring(dampingRatio = 0.75f),
            label = "goalFill",
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { showGoalDialog = true }
                .padding(vertical = 4.dp)
                .testTag("daily_goal_bar"),
        ) {
            Text(
                text = "Daily goal · ${min(model.todayMinutes, goalMin)} / $goalMin min" +
                    if (model.todayMinutes >= goalMin) " ✓" else "",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.ExtraBold),
                color = SolaceDim,
            )
            Spacer(modifier = Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(SolaceBevel),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(goalPct)
                        .height(10.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Brush.horizontalGradient(listOf(SolaceLeafLight, SolaceSun))),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Setup vs Running Controls with playful AnimatedContent morph
        AnimatedContent(
            targetState = isRunning,
            transitionSpec = {
                (fadeIn(tween(240)) + slideInVertically { it / 5 }) togetherWith
                    (fadeOut(tween(180)) + slideOutVertically { -it / 5 })
            },
            label = "timerControlsSwitch",
        ) { running ->
            if (!running) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    OutlinedTextField(
                        value = intentText,
                        onValueChange = onIntentChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.intent_placeholder),
                                color = SolaceDim,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SolaceWhite,
                            unfocusedContainerColor = SolaceWhite,
                            focusedBorderColor = SolaceLeafLight,
                            unfocusedBorderColor = SolaceBorder,
                            focusedTextColor = SolaceInk,
                            unfocusedTextColor = SolaceInk,
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("focus_intent_input"),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    val presets = listOf(15, 25, 45, 60)
                    val selectedMin = model.profile.minutes.toInt()
                    val isCustom = selectedMin !in presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        presets.forEach { m ->
                            BouncyChip(
                                label = "${m}m",
                                selected = selectedMin == m,
                                onClick = { onSelectMinutes(m) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("duration_chip_$m"),
                            )
                        }
                        BouncyChip(
                            label = if (isCustom) "${selectedMin}m" else "Custom",
                            selected = isCustom,
                            onClick = { showCustomMinutesDialog = true },
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("duration_chip_custom"),
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    BouncyPrimaryButton(
                        text = stringResource(R.string.start_focusing),
                        onClick = {
                            focusManager.clearFocus()
                            onStartTimer()
                        },
                        modifier = Modifier.testTag("start_focus_button"),
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BouncyPrimaryButton(
                            text = if (isPaused) stringResource(R.string.resume) else stringResource(R.string.pause),
                            onClick = onTogglePause,
                            soft = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pause_resume_button"),
                        )
                        BouncyPrimaryButton(
                            text = stringResource(R.string.finish),
                            onClick = onFinishEarly,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("finish_focus_button"),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = { showDiscardConfirm = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("discard_session_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.discard_session),
                            style = MaterialTheme.typography.labelLarge,
                            color = SolaceDim,
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        SolaceCard(
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.creator_avatar),
                    contentDescription = "Junaid Solangi",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .border(2.dp, SolaceWhite, CircleShape),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.developer_credit),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = SolaceInk,
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showCustomMinutesDialog) {
        NumberInputDialog(
            title = "Focus duration",
            label = "Minutes (1 to 180)",
            initialValue = model.profile.minutes.toInt(),
            minVal = 1,
            maxVal = 180,
            onDismiss = { showCustomMinutesDialog = false },
            onConfirm = {
                showCustomMinutesDialog = false
                onSelectMinutes(it)
            },
        )
    }

    if (showGoalDialog) {
        NumberInputDialog(
            title = "Daily focus goal",
            label = "Minutes per day (10 to 600)",
            initialValue = model.profile.goalMinutes.toInt(),
            minVal = 10,
            maxVal = 600,
            onDismiss = { showGoalDialog = false },
            onConfirm = {
                showGoalDialog = false
                onChangeGoal(it)
            },
        )
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("Discard this session?") },
            text = { Text("It will not be saved to your journal or apple tree.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirm = false
                        onDiscardTimer()
                    },
                ) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text("Keep going")
                }
            },
        )
    }
}

@Composable
fun NumberInputDialog(
    title: String,
    label: String,
    initialValue: Int,
    minVal: Int,
    maxVal: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var text by remember { mutableStateOf(initialValue.toString()) }
    val parsed = text.toIntOrNull()
    val valid = parsed != null && parsed in minVal..maxVal

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 4) text = it.filter(Char::isDigit) },
                label = { Text(label) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = text.isNotEmpty() && !valid,
            )
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = { parsed?.let(onConfirm) },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

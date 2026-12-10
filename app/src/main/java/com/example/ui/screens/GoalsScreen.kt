package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BADGE_DEFS
import com.example.data.WORLD_MILESTONES
import com.example.data.formatDuration
import com.example.ui.components.MiniActionPill
import com.example.ui.components.SolaceCard
import com.example.ui.theme.SolaceBevel
import com.example.ui.theme.SolaceDim
import com.example.ui.theme.SolaceInk
import com.example.ui.theme.SolaceLeafLight
import com.example.ui.theme.SolaceSun
import com.example.ui.viewmodel.QuestProgress
import com.example.ui.viewmodel.SolaceUiModel
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun GoalsScreen(
    model: SolaceUiModel,
    onChangeGoal: (Int) -> Unit,
    onClaimQuest: (QuestProgress) -> Unit,
    isBadgeUnlocked: (Int) -> Boolean,
    modifier: Modifier = Modifier,
) {
    var showGoalDialog by remember { mutableStateOf(false) }

    val goalMin = model.profile.goalMinutes.toInt().coerceIn(10, 600)
    val pct = (model.todayMinutes.toFloat() / goalMin).coerceIn(0f, 1f)
    val animPct by animateFloatAsState(
        targetValue = pct,
        animationSpec = spring(dampingRatio = 0.78f),
        label = "goalRingPct",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Text(
            text = stringResource(R.string.goals_title),
            style = MaterialTheme.typography.headlineLarge,
            color = SolaceInk,
        )
        Text(
            text = stringResource(R.string.goals_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = SolaceDim,
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Daily Goal Ring Card
        SolaceCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier.size(112.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 11.dp.toPx()
                        drawArc(
                            color = SolaceBevel,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeW),
                        )
                        drawArc(
                            color = if (pct >= 1f) SolaceLeafLight else SolaceSun,
                            startAngle = -90f,
                            sweepAngle = 360f * animPct,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                    }
                    Text(
                        text = "${(pct * 100).roundToInt()}%",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = SolaceInk,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daily goal",
                        style = MaterialTheme.typography.titleLarge,
                        color = SolaceInk,
                    )
                    Text(
                        text = "${formatDuration(model.todayMinutes)} of ${formatDuration(goalMin)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SolaceDim,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    MiniActionPill(
                        text = "Change goal",
                        onClick = { showGoalDialog = true },
                        modifier = Modifier.testTag("change_goal_button"),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "This week's quests",
            style = MaterialTheme.typography.titleMedium,
            color = SolaceInk,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            model.weeklyQuests.forEach { q ->
                val fillPct by animateFloatAsState(
                    targetValue = (q.progress.toFloat() / q.def.target).coerceIn(0f, 1f),
                    animationSpec = spring(dampingRatio = 0.78f),
                    label = "questBar_${q.def.id}",
                )
                SolaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = q.def.title,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = SolaceInk,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        MiniActionPill(
                            text = when {
                                q.claimed -> "Claimed ✓"
                                q.completed -> "Claim +${q.def.reward} \uD83E\uDE99"
                                else -> "+${q.def.reward} \uD83E\uDE99"
                            },
                            enabled = q.completed && !q.claimed,
                            completed = q.claimed,
                            onClick = { onClaimQuest(q) },
                            modifier = Modifier.testTag("quest_claim_${q.def.id}"),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(9.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(SolaceBevel),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fillPct)
                                .height(9.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(Brush.horizontalGradient(listOf(SolaceLeafLight, Color(0xFFFFD45E)))),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${min(q.progress, q.def.target)} / ${q.def.target}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SolaceDim,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = "Your growing meadow",
            style = MaterialTheme.typography.titleMedium,
            color = SolaceInk,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            WORLD_MILESTONES.forEach { w ->
                val unlocked = model.stats.sessionCount >= w.unlockAt
                MilestoneRow(
                    emoji = if (unlocked) w.emoji else "\uD83D\uDD12",
                    title = w.name,
                    subtitle = if (unlocked) {
                        "Unlocked"
                    } else {
                        "Unlocks at ${w.unlockAt} sessions (${max(0, w.unlockAt - model.stats.sessionCount)} to go)"
                    },
                    unlocked = unlocked,
                )
            }
            MilestoneRow(
                emoji = if (model.stats.currentStreak >= 3) "\uD83C\uDF08" else "\uD83D\uDD12",
                title = "Rainbow",
                subtitle = if (model.stats.currentStreak >= 3) "Active" else "Keep a 3-day streak",
                unlocked = model.stats.currentStreak >= 3,
            )
            MilestoneRow(
                emoji = if (model.stats.currentStreak >= 2) "✨" else "\uD83D\uDD12",
                title = "Fireflies",
                subtitle = if (model.stats.currentStreak >= 2) "Active" else "2-day streak, after dark",
                unlocked = model.stats.currentStreak >= 2,
            )
        }

        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = "Badges",
            style = MaterialTheme.typography.titleMedium,
            color = SolaceInk,
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BADGE_DEFS.indices.chunked(3).forEach { rowIndices ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowIndices.forEach { idx ->
                        val b = BADGE_DEFS[idx]
                        val unlocked = isBadgeUnlocked(idx)
                        SolaceCard(
                            modifier = Modifier
                                .weight(1f)
                                .alpha(if (unlocked) 1f else 0.45f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(text = b.emoji, fontSize = 30.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = b.title,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = SolaceInk,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = b.hint,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = SolaceDim,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                    repeat(3 - rowIndices.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showGoalDialog) {
        NumberInputDialog(
            title = "Daily focus goal",
            label = "Minutes per day (10 to 600)",
            initialValue = goalMin,
            minVal = 10,
            maxVal = 600,
            onDismiss = { showGoalDialog = false },
            onConfirm = {
                showGoalDialog = false
                onChangeGoal(it)
            },
        )
    }
}

@Composable
private fun MilestoneRow(
    emoji: String,
    title: String,
    subtitle: String,
    unlocked: Boolean,
) {
    SolaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (unlocked) 1f else 0.58f),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = emoji, fontSize = 24.sp)
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = SolaceInk,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = SolaceDim,
                )
            }
        }
    }
}

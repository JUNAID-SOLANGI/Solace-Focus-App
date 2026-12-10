package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FocusSession
import com.example.data.MoodOption
import com.example.data.dayKey
import com.example.data.formatDuration
import com.example.data.totalMinutes
import com.example.ui.components.AppleTree3DViewport
import com.example.ui.components.MiniActionPill
import com.example.ui.components.SolaceCard
import com.example.ui.theme.MoodGoodColor
import com.example.ui.theme.SolaceBevel
import com.example.ui.theme.SolaceDim
import com.example.ui.theme.SolaceForest
import com.example.ui.theme.SolaceInk
import com.example.ui.theme.SolaceLeaf
import com.example.ui.theme.SolaceLeafLight
import com.example.ui.theme.SolaceWhite
import com.example.ui.viewmodel.SolaceUiModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun TreeScreen(
    model: SolaceUiModel,
    newlyGrownId: String?,
    onClearNewlyGrown: () -> Unit = {},
    onHarvestApple: (FocusSession) -> Unit,
    onHarvestAll: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onWipeAll: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickedSessionId by remember { mutableStateOf<String?>(null) }
    var showWipeConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(newlyGrownId) {
        if (newlyGrownId != null) {
            delay(1800L)
            onClearNewlyGrown()
        }
    }

    val chronological = remember(model.sessions) { model.sessions.sortedBy { it.endTimeMs } }
    val shownApples = remember(chronological) { chronological.takeLast(60) }
    val basketCount = max(0, chronological.size - shownApples.size)
    val ripeCount = remember(model.sessions) { model.sessions.count { !it.harvested } }
    val pickedSession = remember(pickedSessionId, model.sessions) {
        model.sessions.firstOrNull { it.id == pickedSessionId }
    }

    val todayMins = remember(model.sessions) {
        val today = dayKey(System.currentTimeMillis())
        totalMinutes(model.sessions.filter { dayKey(it.endTimeMs) == today })
    }
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Text(
            text = stringResource(R.string.tree_title),
            style = MaterialTheme.typography.headlineLarge,
            color = SolaceInk,
        )
        Text(
            text = if (model.sessions.isNotEmpty()) {
                stringResource(R.string.tree_subtitle_has)
            } else {
                stringResource(R.string.tree_subtitle_empty)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = SolaceDim,
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive 3D Apple Tree
        AppleTree3DViewport(
            sessions = shownApples,
            pickedSessionId = pickedSessionId,
            newlyGrownId = newlyGrownId,
            basketCount = basketCount,
            onTapApple = { session ->
                if (session == null) {
                    pickedSessionId = null
                } else {
                    pickedSessionId = session.id
                    if (!session.harvested) {
                        onHarvestApple(session)
                    }
                }
            },
            modifier = Modifier.height(310.dp),
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Peek summary
        val peekText = when {
            pickedSession != null -> {
                val mood = MoodOption.fromIndex(pickedSession.mood.toInt())
                val durStr = formatDuration(max(1, (pickedSession.seconds / 60.0).roundToInt()))
                val snippet = (pickedSession.note.ifBlank { pickedSession.intent }.ifBlank { "Focused session" }).take(90)
                "${mood.emoji} ${dateFmt.format(Date(pickedSession.endTimeMs))} · $durStr · $snippet"
            }

            model.sessions.isNotEmpty() -> {
                val n = model.sessions.size
                "You showed up $n ${if (n == 1) "time" else "times"}. That counts. \uD83D\uDC9A"
            }

            else -> ""
        }
        Text(
            text = peekText,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = SolaceDim,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
        )

        if (ripeCount > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                MiniActionPill(
                    text = "Harvest all ($ripeCount ripe) · +$ripeCount \uD83E\uDE99",
                    onClick = onHarvestAll,
                    modifier = Modifier.testTag("harvest_all_button"),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Mood legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MoodOption.entries.forEach { mood ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(mood.appleColor),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = mood.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = SolaceDim,
                    )
                }
            }
        }
        Text(
            text = "✨ ripe: tap an apple to harvest",
            style = MaterialTheme.typography.labelSmall,
            color = SolaceDim,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 2x2 Stats Grid
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatCard(formatDuration(todayMins), "focused today", Modifier.weight(1f))
                StatCard("${model.stats.currentStreak} \uD83D\uDD25", "day streak", Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatCard("${model.sessions.size}", "sessions done", Modifier.weight(1f))
                StatCard(formatDuration(model.stats.totalMinutes), "all time", Modifier.weight(1f))
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Last 7 days bar chart
        SolaceCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Last 7 days",
                    style = MaterialTheme.typography.titleMedium,
                    color = SolaceInk,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "minutes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SolaceDim,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            val maxMin = max(30, model.last7Days.maxOfOrNull { it.minutes } ?: 30)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                model.last7Days.forEach { bar ->
                    val targetHeight = max(6f, (bar.minutes.toFloat() / maxMin) * 86f)
                    val animHeight by animateFloatAsState(
                        targetValue = targetHeight,
                        animationSpec = spring(dampingRatio = 0.7f),
                        label = "barHeight_${bar.label}",
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Text(
                            text = if (bar.minutes > 0) "${bar.minutes}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolaceDim,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(animHeight.dp)
                                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                .background(
                                    if (bar.minutes > 0) {
                                        Brush.verticalGradient(listOf(SolaceLeafLight, SolaceLeaf))
                                    } else {
                                        Brush.verticalGradient(listOf(SolaceBevel, SolaceBevel))
                                    }
                                ),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = bar.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = SolaceDim,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Backup, Restore & Delete actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            TextButton(onClick = onExportBackup, modifier = Modifier.testTag("export_backup_button")) {
                Text(stringResource(R.string.backup_export), color = SolaceDim, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onImportBackup, modifier = Modifier.testTag("import_backup_button")) {
                Text(stringResource(R.string.backup_import), color = SolaceDim, fontWeight = FontWeight.Bold)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            TextButton(onClick = { showWipeConfirm = true }, modifier = Modifier.testTag("wipe_sessions_button")) {
                Text(stringResource(R.string.wipe_entries), color = MoodGoodColor, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onSignOut, modifier = Modifier.testTag("sign_out_button")) {
                Text(stringResource(R.string.sign_out), color = SolaceDim, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Creator credit card
        SolaceCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.creator_avatar),
                    contentDescription = "Junaid Solangi",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .border(3.dp, SolaceWhite, CircleShape),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "${stringResource(R.string.app_name)} 3D",
                        style = MaterialTheme.typography.titleMedium,
                        color = SolaceInk,
                    )
                    Text(
                        text = stringResource(R.string.developer_credit),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SolaceDim,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            title = { Text("Delete ALL your sessions?") },
            text = { Text("Your coins and shop items stay. This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showWipeConfirm = false
                        onWipeAll()
                    },
                ) {
                    Text("Delete all", color = MoodGoodColor)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    SolaceCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 25.sp),
            color = SolaceForest,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
            color = SolaceDim,
        )
    }
}

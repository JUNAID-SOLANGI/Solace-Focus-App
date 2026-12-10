package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FocusSession
import com.example.data.MoodOption
import com.example.data.dayKey
import com.example.data.daysAgoNoonMs
import com.example.data.formatDuration
import com.example.data.totalMinutes
import com.example.ui.components.SolaceCard
import com.example.ui.theme.SolaceBadgeBg
import com.example.ui.theme.SolaceDim
import com.example.ui.theme.SolaceInk
import com.example.ui.theme.SolaceWarmCream
import com.example.ui.viewmodel.SolaceUiModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun JournalScreen(
    model: SolaceUiModel,
    onEditSession: (FocusSession) -> Unit,
    onDeleteSession: (FocusSession) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sessions = model.sessions
    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val dateFormatter = remember { SimpleDateFormat("EEEE, MMM d", Locale.getDefault()) }

    val groupedByDay = remember(sessions) {
        val todayKey = dayKey(daysAgoNoonMs(0))
        val yesterdayKey = dayKey(daysAgoNoonMs(1))
        sessions.groupBy { dayKey(it.endTimeMs) }.entries.map { (key, list) ->
            val label = when (key) {
                todayKey -> "Today"
                yesterdayKey -> "Yesterday"
                else -> dateFormatter.format(Date(list.first().endTimeMs))
            }
            Triple(key, label, list)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.journal_title),
                style = MaterialTheme.typography.headlineLarge,
                color = SolaceInk,
            )
            if (sessions.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.journal_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SolaceDim,
                )
            }
        }

        if (model.aWeekAgoSessions.isNotEmpty()) {
            item {
                val wkMins = totalMinutes(model.aWeekAgoSessions)
                val highlight = model.aWeekAgoSessions.firstOrNull { it.note.isNotBlank() }
                    ?: model.aWeekAgoSessions.first()
                SolaceCard(
                    containerColor = SolaceWarmCream,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "\uD83D\uDCC5 A week ago today you focused for ${formatDuration(wkMins)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = SolaceInk,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (highlight.note.isNotBlank()) {
                            "“${highlight.note.take(120)}”"
                        } else {
                            "You did ${model.aWeekAgoSessions.size} ${if (model.aWeekAgoSessions.size == 1) "session." else "sessions."}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = SolaceInk,
                    )
                }
            }
        }

        if (sessions.isEmpty()) {
            item {
                JournalEmptyState()
            }
        } else {
            groupedByDay.forEach { (key, dayLabel, dayList) ->
                item(key = "header_$key") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = SolaceDim,
                        )
                        Text(
                            text = formatDuration(totalMinutes(dayList)),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = SolaceDim,
                        )
                    }
                }
                itemsIndexed(dayList, key = { _, item -> item.id }) { index, session ->
                    JournalEntryCard(
                        session = session,
                        staggerIndex = index,
                        timeText = timeFormatter.format(Date(session.endTimeMs)),
                        onEdit = { onEditSession(session) },
                        onDelete = { onDeleteSession(session) },
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun JournalEntryCard(
    session: FocusSession,
    staggerIndex: Int,
    timeText: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(session.id) {
        visible = true
    }

    val mood = MoodOption.fromIndex(session.mood.toInt())
    val mins = max(1, (session.seconds / 60.0).roundToInt())

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(280, delayMillis = (staggerIndex * 40).coerceAtMost(240))) +
            slideInVertically(tween(280, delayMillis = (staggerIndex * 40).coerceAtMost(240))) { it / 4 },
    ) {
        SolaceCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("journal_entry_${session.id}"),
            contentPadding = PaddingValues(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SolaceBadgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width * 0.5f, size.height * 0.56f)
                        val r = size.minDimension * 0.36f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    lerp(mood.appleColor, Color.White, 0.55f),
                                    mood.appleColor,
                                    lerp(mood.appleColor, Color.Black, 0.28f),
                                ),
                                center = Offset(c.x - r * 0.35f, c.y - r * 0.35f),
                                radius = r * 1.4f,
                            ),
                            radius = r,
                            center = c,
                        )
                        drawLine(
                            color = Color(0xFF6B4423),
                            start = Offset(c.x, c.y - r * 0.85f),
                            end = Offset(c.x + r * 0.25f, c.y - r * 1.35f),
                            strokeWidth = 2.5f,
                            cap = StrokeCap.Round,
                        )
                    }
                    Text(text = mood.emoji, fontSize = 18.sp)
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatDuration(mins),
                        style = MaterialTheme.typography.titleMedium,
                        color = SolaceInk,
                    )
                    Text(
                        text = timeText + if (session.intent.isNotBlank()) " · ${session.intent}" else "",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
                        color = SolaceDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_entry_${session.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Edit entry",
                        tint = SolaceDim,
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_entry_${session.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete entry",
                        tint = SolaceDim,
                    )
                }
            }

            if (session.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                SelectionContainer {
                    Text(
                        text = session.note,
                        style = MaterialTheme.typography.bodyLarge,
                        color = SolaceInk,
                    )
                }
            }
        }
    }
}

@Composable
private fun JournalEmptyState() {
    val infinite = rememberInfiniteTransition(label = "emptyBob")
    val bob by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "bob",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(
            modifier = Modifier
                .size(72.dp)
                .offset(y = bob.dp),
        ) {
            val c = Offset(size.width * 0.5f, size.height * 0.58f)
            val r = size.minDimension * 0.36f
            val base = MoodOption.GOOD.appleColor
            drawOval(Color.Black.copy(alpha = 0.12f), topLeft = Offset(c.x - r * 0.8f, size.height * 0.90f), size = androidx.compose.ui.geometry.Size(r * 1.6f, r * 0.36f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(lerp(base, Color.White, 0.6f), base, lerp(base, Color.Black, 0.32f)),
                    center = Offset(c.x - r * 0.35f, c.y - r * 0.35f),
                    radius = r * 1.4f,
                ),
                radius = r,
                center = c,
            )
            drawLine(
                color = Color(0xFF6B4423),
                start = Offset(c.x, c.y - r * 0.85f),
                end = Offset(c.x + r * 0.25f, c.y - r * 1.35f),
                strokeWidth = 4f,
                cap = StrokeCap.Round,
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.journal_empty),
            style = MaterialTheme.typography.bodyLarge,
            color = SolaceDim,
            textAlign = TextAlign.Center,
        )
    }
}

package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MoodOption
import com.example.data.formatDuration
import com.example.ui.components.BouncyPrimaryButton
import com.example.ui.theme.MoodGoodColor
import com.example.ui.theme.SolaceBorder
import com.example.ui.theme.SolaceDim
import com.example.ui.theme.SolaceInk
import com.example.ui.theme.SolaceLeaf
import com.example.ui.theme.SolaceLeafLight
import com.example.ui.theme.SolaceMoodSelectedBg
import com.example.ui.theme.SolacePaper
import com.example.ui.theme.SolaceWhite
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReflectionBottomSheet(
    isEdit: Boolean,
    seconds: Long,
    intent: String,
    quote: String,
    initialNote: String,
    initialMood: Int,
    onDraftChange: ((String, Int) -> Unit)?,
    onSave: (String, Int) -> Unit,
    onDismissOrDiscard: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var note by remember(initialNote) { mutableStateOf(initialNote) }
    var selectedMood by remember(initialMood) { mutableIntStateOf(initialMood.coerceIn(0, 3)) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    val mins = max(1, (seconds / 60.0).roundToInt())

    ModalBottomSheet(
        onDismissRequest = {
            if (isEdit) onDismissOrDiscard() else showDiscardConfirm = true
        },
        sheetState = sheetState,
        containerColor = SolacePaper,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (isEdit) "Edit entry" else "Lovely work! \uD83C\uDF31",
                style = MaterialTheme.typography.headlineMedium,
                color = SolaceInk,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${formatDuration(mins)} of focus" + if (intent.isNotBlank()) " on $intent" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = SolaceDim,
                textAlign = TextAlign.Center,
            )
            if (!isEdit && quote.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "“$quote”",
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = SolaceDim,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = note,
                onValueChange = {
                    val trimmed = it.take(1000)
                    note = trimmed
                    onDraftChange?.invoke(trimmed, selectedMood)
                },
                placeholder = { Text("What did you do in this session?", color = SolaceDim) },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SolaceWhite,
                    unfocusedContainerColor = SolaceWhite,
                    focusedBorderColor = SolaceLeafLight,
                    unfocusedBorderColor = SolaceBorder,
                    focusedTextColor = SolaceInk,
                    unfocusedTextColor = SolaceInk,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reflection_note_input"),
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MoodOption.entries.forEach { moodOpt ->
                    val isSel = selectedMood == moodOpt.index
                    val lift by animateDpAsState(
                        targetValue = if (isSel) (-5).dp else 0.dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "moodLift",
                    )
                    val scale by animateFloatAsState(
                        targetValue = if (isSel) 1.06f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "moodScale",
                    )
                    val bg by animateColorAsState(
                        targetValue = if (isSel) SolaceMoodSelectedBg else SolaceWhite,
                        label = "moodBg",
                    )
                    val border by animateColorAsState(
                        targetValue = if (isSel) SolaceLeaf else SolaceBorder,
                        label = "moodBorder",
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .offset(y = lift)
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg)
                            .border(2.dp, border, RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = androidx.compose.material3.ripple(),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedMood = moodOpt.index
                                    onDraftChange?.invoke(note, moodOpt.index)
                                },
                            )
                            .padding(vertical = 8.dp)
                            .testTag("mood_option_${moodOpt.index}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = moodOpt.emoji, fontSize = 25.sp)
                            Text(
                                text = moodOpt.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
                                color = SolaceDim,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            BouncyPrimaryButton(
                text = "Save",
                onClick = { onSave(note, selectedMood) },
                modifier = Modifier.testTag("reflection_save_button"),
            )

            TextButton(
                onClick = {
                    if (isEdit) onDismissOrDiscard() else showDiscardConfirm = true
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("reflection_skip_button"),
            ) {
                Text(
                    text = if (isEdit) "Close without changes" else "Don't save this session",
                    style = MaterialTheme.typography.labelLarge,
                    color = SolaceDim,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("Throw away this session?") },
            text = { Text("It won't grow an apple or appear in your journal.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirm = false
                        onDismissOrDiscard()
                    },
                ) {
                    Text("Throw away", color = MoodGoodColor)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text("Keep editing")
                }
            },
        )
    }
}

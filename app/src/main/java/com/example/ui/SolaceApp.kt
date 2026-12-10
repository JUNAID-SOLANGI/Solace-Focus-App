package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.auth.signOutFromSolace
import com.example.ui.components.BouncyPrimaryButton
import com.example.ui.components.PetalBurstOverlay
import com.example.ui.components.SolaceCard
import com.example.ui.components.SolaceSplashOverlay
import com.example.ui.components.SolaceToast
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.ReflectionBottomSheet
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.TreeScreen
import com.example.ui.theme.SolaceBevel
import com.example.ui.theme.SolaceDim
import com.example.ui.theme.SolaceForest
import com.example.ui.theme.SolacePaper
import com.example.ui.theme.SolacePillActive
import com.example.ui.theme.SolaceSkyBottom
import com.example.ui.theme.SolaceSkyMid
import com.example.ui.theme.SolaceSkyTop
import com.example.ui.theme.SolaceWhite
import com.example.ui.viewmodel.SolaceTab
import com.example.ui.viewmodel.SolaceViewModel
import kotlinx.coroutines.delay

private data class NavDest(
    val tab: SolaceTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val NAV_DESTS = listOf(
    NavDest(SolaceTab.FOCUS, R.string.nav_focus, Icons.Filled.Timer, Icons.Outlined.Timer, "nav_focus"),
    NavDest(SolaceTab.JOURNAL, R.string.nav_journal, Icons.Filled.AutoStories, Icons.Outlined.AutoStories, "nav_journal"),
    NavDest(SolaceTab.TREE, R.string.nav_tree, Icons.Filled.Park, Icons.Outlined.Park, "nav_tree"),
    NavDest(SolaceTab.GOALS, R.string.nav_goals, Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents, "nav_goals"),
    NavDest(SolaceTab.SHOP, R.string.nav_shop, Icons.Filled.ShoppingBag, Icons.Outlined.ShoppingBag, "nav_shop"),
)

@Composable
fun SolaceApp(
    viewModel: SolaceViewModel,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val model by viewModel.uiModel.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val timer by viewModel.timerState.collectAsStateWithLifecycle()
    val pendingReflection by viewModel.pendingReflection.collectAsStateWithLifecycle()
    val editingSession by viewModel.editingSession.collectAsStateWithLifecycle()
    val nowMs by viewModel.nowMs.collectAsStateWithLifecycle()
    val intentText by viewModel.intentText.collectAsStateWithLifecycle()
    val burstPulse by viewModel.burstPulse.collectAsStateWithLifecycle()
    val cheerPulse by viewModel.cheerPulse.collectAsStateWithLifecycle()
    val toastEvent by viewModel.toastEvent.collectAsStateWithLifecycle()
    val newlyGrownId by viewModel.newlyGrownSessionId.collectAsStateWithLifecycle()
    val sheetQuote by viewModel.sheetQuote.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1450L)
        showSplash = false
    }

    // Back handler on non-Focus tabs returns smoothly to Focus tab
    BackHandler(enabled = selectedTab != SolaceTab.FOCUS) {
        viewModel.selectTab(SolaceTab.FOCUS)
    }

    // SAF launchers for backup export & restore
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.buildBackupJson().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                viewModel.showToast("Backup saved")
            }.onFailure {
                viewModel.showToast("Couldn't save backup")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { inp ->
                    inp.readBytes().toString(Charsets.UTF_8)
                }
            }.onSuccess { text ->
                if (!text.isNullOrBlank()) {
                    viewModel.importBackupJson(text)
                }
            }.onFailure {
                viewModel.showToast("Couldn't read backup file")
            }
        }
    }

    val remainingSec = viewModel.remainingSeconds(timer, model.profile.minutes.toInt(), nowMs)
    val progress = viewModel.progressFraction(timer, nowMs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(SolaceSkyTop, SolaceSkyMid, SolaceSkyBottom))),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!isWide) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            SolaceFloatingNavBar(
                                selectedTab = selectedTab,
                                onSelectTab = viewModel::selectTab,
                                modifier = Modifier.widthIn(max = 460.dp),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .statusBarsPadding(),
                ) {
                    if (isWide) {
                        NavigationRail(
                            containerColor = SolacePaper.copy(alpha = 0.92f),
                            modifier = Modifier
                                .fillMaxHeight()
                                .navigationBarsPadding(),
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            NAV_DESTS.forEach { dest ->
                                val selected = dest.tab == selectedTab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = SolaceForest,
                                        selectedTextColor = SolaceForest,
                                        indicatorColor = SolacePillActive,
                                        unselectedIconColor = SolaceDim,
                                        unselectedTextColor = SolaceDim,
                                    ),
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        when {
                            model.isLoading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(color = SolaceForest)
                                }
                            }

                            model.errorMessage != null -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    SolaceCard(modifier = Modifier.widthIn(max = 420.dp)) {
                                        Text(
                                            text = "Could not load your meadow",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = SolaceForest,
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = model.errorMessage ?: "Unknown error",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = SolaceDim,
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        BouncyPrimaryButton(
                                            text = stringResource(R.string.sign_out),
                                            soft = true,
                                            onClick = {
                                                signOutFromSolace(credentialManager, scope, onSignedOut)
                                            },
                                        )
                                    }
                                }
                            }

                            else -> {
                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = {
                                        (fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 18 }) togetherWith
                                            fadeOut(tween(170))
                                    },
                                    label = "tabTransition",
                                    modifier = Modifier
                                        .widthIn(max = 600.dp)
                                        .fillMaxSize(),
                                ) { tab ->
                                    when (tab) {
                                        SolaceTab.FOCUS -> FocusScreen(
                                            model = model,
                                            timer = timer,
                                            nowMs = nowMs,
                                            remainingSec = remainingSec,
                                            progress = progress,
                                            intentText = intentText,
                                            cheerPulse = cheerPulse,
                                            onIntentChange = viewModel::updateIntent,
                                            onSelectMinutes = viewModel::setDefaultMinutes,
                                            onStartTimer = viewModel::startTimer,
                                            onTogglePause = viewModel::togglePauseTimer,
                                            onFinishEarly = viewModel::finishTimerEarly,
                                            onDiscardTimer = viewModel::discardRunningTimer,
                                            onCycleSound = viewModel::cycleSoundMode,
                                            onChangeGoal = viewModel::setDailyGoal,
                                            onPetTap = viewModel::triggerPetCheer,
                                        )

                                        SolaceTab.JOURNAL -> JournalScreen(
                                            model = model,
                                            onEditSession = viewModel::openEditSession,
                                            onDeleteSession = viewModel::deleteSessionWithUndo,
                                        )

                                        SolaceTab.TREE -> TreeScreen(
                                            model = model,
                                            newlyGrownId = newlyGrownId,
                                            onClearNewlyGrown = viewModel::clearNewlyGrownId,
                                            onHarvestApple = viewModel::harvestSingleApple,
                                            onHarvestAll = viewModel::harvestAllRipe,
                                            onExportBackup = {
                                                try {
                                                    exportLauncher.launch("orbit-backup.json")
                                                } catch (_: Exception) {
                                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "application/json"
                                                        putExtra(Intent.EXTRA_TEXT, viewModel.buildBackupJson())
                                                    }
                                                    context.startActivity(Intent.createChooser(shareIntent, "Back up Solace data"))
                                                }
                                            },
                                            onImportBackup = {
                                                importLauncher.launch(arrayOf("application/json", "*/*"))
                                            },
                                            onWipeAll = viewModel::wipeAllSessions,
                                            onSignOut = {
                                                signOutFromSolace(credentialManager, scope, onSignedOut)
                                            },
                                        )

                                        SolaceTab.GOALS -> GoalsScreen(
                                            model = model,
                                            onChangeGoal = viewModel::setDailyGoal,
                                            onClaimQuest = viewModel::claimWeeklyQuest,
                                            isBadgeUnlocked = viewModel::isBadgeUnlocked,
                                        )

                                        SolaceTab.SHOP -> ShopScreen(
                                            model = model,
                                            onSelectOrBuyCompanion = viewModel::selectOrBuyCompanion,
                                            onBuyDecor = viewModel::buyDecor,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Petal celebration particles
        PetalBurstOverlay(burstTrigger = burstPulse)

        // Floating toast above nav bar
        SolaceToast(
            message = toastEvent?.message,
            actionLabel = toastEvent?.actionLabel,
            onAction = {
                toastEvent?.onAction?.invoke()
                viewModel.dismissToast()
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp),
        )

        // Reflection modal sheet (new completed session or edit existing)
        val pending = pendingReflection
        val editing = editingSession
        if (pending != null) {
            ReflectionBottomSheet(
                isEdit = false,
                seconds = pending.seconds,
                intent = pending.intent,
                quote = sheetQuote,
                initialNote = pending.note,
                initialMood = pending.mood,
                onDraftChange = viewModel::updatePendingDraft,
                onSave = viewModel::savePendingReflection,
                onDismissOrDiscard = viewModel::discardPendingReflection,
            )
        } else if (editing != null) {
            ReflectionBottomSheet(
                isEdit = true,
                seconds = editing.seconds,
                intent = editing.intent,
                quote = "",
                initialNote = editing.note,
                initialMood = editing.mood.toInt(),
                onDraftChange = null,
                onSave = { note, mood -> viewModel.saveEditedSession(editing, note, mood) },
                onDismissOrDiscard = viewModel::closeEditSession,
            )
        }

        // Animated startup splash
        SolaceSplashOverlay(
            visible = showSplash,
            onDismiss = { showSplash = false },
        )
    }
}

@Composable
private fun SolaceFloatingNavBar(
    selectedTab: SolaceTab,
    onSelectTab: (SolaceTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val barShape = RoundedCornerShape(28.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(10.dp, barShape, ambientColor = SolaceBevel, spotColor = SolaceBevel)
            .clip(barShape)
            .background(SolacePaper)
            .border(2.dp, SolaceWhite, barShape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NAV_DESTS.forEach { dest ->
            val selected = dest.tab == selectedTab
            val scale by animateFloatAsState(
                targetValue = if (selected) 1.02f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "navScale_${dest.tab.name}",
            )
            val pillShape = RoundedCornerShape(21.dp)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .clip(pillShape)
                    .background(if (selected) SolacePillActive else Color.Transparent)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = androidx.compose.material3.ripple(),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(dest.tab)
                        },
                    )
                    .padding(vertical = 7.dp)
                    .testTag(dest.testTag),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(
                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    contentDescription = stringResource(dest.labelRes),
                    tint = if (selected) SolaceForest else SolaceDim,
                    modifier = Modifier.size(21.dp),
                )
                Text(
                    text = stringResource(dest.labelRes),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = if (selected) SolaceForest else SolaceDim,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

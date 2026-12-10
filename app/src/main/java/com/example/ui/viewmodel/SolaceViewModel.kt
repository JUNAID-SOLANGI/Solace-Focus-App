package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SolaceAudioEngine
import com.example.data.BADGE_DEFS
import com.example.data.CompanionType
import com.example.data.DecorItem
import com.example.data.ENCOURAGING_QUOTES
import com.example.data.FocusSession
import com.example.data.LocalTimerState
import com.example.data.MoodOption
import com.example.data.PendingReflection
import com.example.data.SolaceRepository
import com.example.data.SolaceStats
import com.example.data.SoundMode
import com.example.data.TimerPreferencesStore
import com.example.data.UserProfile
import com.example.data.WEEKLY_QUESTS
import com.example.data.WORLD_MILESTONES
import com.example.data.WeeklyQuestDef
import com.example.data.coinsForSession
import com.example.data.computeStats
import com.example.data.dayKey
import com.example.data.daysAgoNoonMs
import com.example.data.itemPrice
import com.example.data.totalMinutes
import com.example.data.weekStartMs
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class SolaceTab { FOCUS, JOURNAL, TREE, GOALS, SHOP }

data class QuestProgress(
    val def: WeeklyQuestDef,
    val progress: Int,
    val key: String,
    val completed: Boolean,
    val claimed: Boolean,
)

data class DayBar(
    val label: String,
    val minutes: Int,
)

data class ToastEvent(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val id: Long = System.currentTimeMillis(),
)

data class SolaceUiModel(
    val profile: UserProfile = UserProfile(),
    val sessions: List<FocusSession> = emptyList(),
    val stats: SolaceStats = SolaceStats(),
    val coins: Int = 0,
    val todayMinutes: Int = 0,
    val weeklyQuests: List<QuestProgress> = emptyList(),
    val last7Days: List<DayBar> = emptyList(),
    val aWeekAgoSessions: List<FocusSession> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

class SolaceViewModel(
    private val repository: SolaceRepository,
    private val timerStore: TimerPreferencesStore,
    private val audioEngine: SolaceAudioEngine,
    private val currentUserId: String,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(SolaceTab.FOCUS)
    val selectedTab: StateFlow<SolaceTab> = _selectedTab.asStateFlow()

    private val _intentText = MutableStateFlow("")
    val intentText: StateFlow<String> = _intentText.asStateFlow()

    private val _nowMs = MutableStateFlow(System.currentTimeMillis())
    val nowMs: StateFlow<Long> = _nowMs.asStateFlow()

    private val _burstPulse = MutableStateFlow(0)
    val burstPulse: StateFlow<Int> = _burstPulse.asStateFlow()

    private val _cheerPulse = MutableStateFlow(0)
    val cheerPulse: StateFlow<Int> = _cheerPulse.asStateFlow()

    private val _toastEvent = MutableStateFlow<ToastEvent?>(null)
    val toastEvent: StateFlow<ToastEvent?> = _toastEvent.asStateFlow()

    private val _newlyGrownSessionId = MutableStateFlow<String?>(null)
    val newlyGrownSessionId: StateFlow<String?> = _newlyGrownSessionId.asStateFlow()

    private val _editingSession = MutableStateFlow<FocusSession?>(null)
    val editingSession: StateFlow<FocusSession?> = _editingSession.asStateFlow()

    private val _sheetQuote = MutableStateFlow(ENCOURAGING_QUOTES.first())
    val sheetQuote: StateFlow<String> = _sheetQuote.asStateFlow()

    val timerState: StateFlow<LocalTimerState?> = timerStore.timerFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val pendingReflection: StateFlow<PendingReflection?> = timerStore.pendingFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val profileState: StateFlow<UiState<UserProfile>> = repository.observeProfile(currentUserId)
        .map<UserProfile, UiState<UserProfile>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val sessionsState: StateFlow<UiState<List<FocusSession>>> = repository.observeSessions(currentUserId)
        .map<List<FocusSession>, UiState<List<FocusSession>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing sessions", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load sessions"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val uiModel: StateFlow<SolaceUiModel> = combine(profileState, sessionsState) { pState, sState ->
        if (pState is UiState.Loading || sState is UiState.Loading) {
            return@combine SolaceUiModel(isLoading = true)
        }
        val err = (pState as? UiState.Error)?.message ?: (sState as? UiState.Error)?.message
        if (err != null) {
            return@combine SolaceUiModel(isLoading = false, errorMessage = err)
        }
        val profile = (pState as UiState.Success).data
        val sessions = (sState as UiState.Success).data
        val stats = computeStats(sessions)

        val earnedFromSessions = sessions.sumOf { coinsForSession(it.seconds, it.note) }
        val spent = profile.ownedItems.sumOf { itemPrice(it) }
        val coins = max(0, earnedFromSessions + profile.extraCoins.toInt() - spent)

        val todayKey = dayKey(System.currentTimeMillis())
        val todayMinutes = totalMinutes(sessions.filter { dayKey(it.endTimeMs) == todayKey })

        val wkStart = weekStartMs()
        val weekSessions = sessions.filter { it.endTimeMs >= wkStart }
        val weekNum = (wkStart / (7L * 86_400_000L)).toInt()
        val quests = listOf(0, 1, 2).map { k ->
            val def = WEEKLY_QUESTS[(weekNum + k * 2) % WEEKLY_QUESTS.size]
            val prog = def.progressOf(weekSessions)
            val key = "$wkStart:${def.id}"
            QuestProgress(
                def = def,
                progress = prog,
                key = key,
                completed = prog >= def.target,
                claimed = key in profile.claimedQuests,
            )
        }

        val last7 = (6 downTo 0).map { ago ->
            val t = daysAgoNoonMs(ago)
            val dk = dayKey(t)
            val m = totalMinutes(sessions.filter { dayKey(it.endTimeMs) == dk })
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = t }
            val label = cal.getDisplayName(
                java.util.Calendar.DAY_OF_WEEK,
                java.util.Calendar.NARROW_FORMAT,
                java.util.Locale.getDefault(),
            ) ?: "?"
            DayBar(label = label, minutes = m)
        }

        val weekAgoKey = dayKey(daysAgoNoonMs(7))
        val weekAgo = sessions.filter { dayKey(it.endTimeMs) == weekAgoKey }

        SolaceUiModel(
            profile = profile,
            sessions = sessions,
            stats = stats,
            coins = coins,
            todayMinutes = todayMinutes,
            weeklyQuests = quests,
            last7Days = last7,
            aWeekAgoSessions = weekAgo,
            isLoading = false,
            errorMessage = null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SolaceUiModel(isLoading = true))

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId)
        }
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _nowMs.value = now
                val t = timerState.value
                if (t != null && !t.paused && (t.endAtMs - now) <= 0L) {
                    completeTimer(seconds = t.totalSeconds.toLong(), endMs = t.endAtMs, fullCompletion = true)
                }
                delay(250L)
            }
        }
        viewModelScope.launch {
            combine(timerState, uiModel) { timer, model ->
                val active = timer != null && !timer.paused
                val mode = SoundMode.fromId(model.profile.soundMode)
                active to mode
            }.collect { (active, mode) ->
                audioEngine.syncAmbient(active, mode)
            }
        }
    }

    fun selectTab(tab: SolaceTab) {
        _selectedTab.value = tab
    }

    fun updateIntent(text: String) {
        _intentText.value = text.take(80)
    }

    fun remainingSeconds(timer: LocalTimerState?, defaultMinutes: Int, now: Long): Int {
        if (timer == null) return defaultMinutes * 60
        val left = if (timer.paused) timer.leftSeconds else max(0.0, (timer.endAtMs - now) / 1000.0)
        return ceil(left).toInt().coerceAtLeast(0)
    }

    fun progressFraction(timer: LocalTimerState?, now: Long): Float {
        if (timer == null || timer.totalSeconds <= 0) return 0.3f
        val left = if (timer.paused) timer.leftSeconds else max(0.0, (timer.endAtMs - now) / 1000.0)
        return (1.0 - left / timer.totalSeconds).toFloat().coerceIn(0f, 1f)
    }

    fun setDefaultMinutes(minutes: Int) {
        val safe = minutes.coerceIn(1, 180)
        viewModelScope.launch {
            repository.updateMinutes(currentUserId, safe).onFailure {
                showToast("Couldn't update duration")
            }
        }
    }

    fun setDailyGoal(goalMinutes: Int) {
        val safe = goalMinutes.coerceIn(10, 600)
        viewModelScope.launch {
            repository.updateGoalMinutes(currentUserId, safe).onFailure {
                showToast("Couldn't update daily goal")
            }
        }
    }

    fun cycleSoundMode() {
        val next = SoundMode.fromId(uiModel.value.profile.soundMode).next()
        viewModelScope.launch {
            repository.updateSoundMode(currentUserId, next)
            val msg = if (next == SoundMode.OFF) {
                "Sounds off"
            } else {
                "Plays during your focus sessions: ${next.label}"
            }
            showToast(msg)
        }
    }

    fun startTimer() {
        val minutes = uiModel.value.profile.minutes.toInt().coerceIn(1, 180)
        val totalSec = minutes * 60
        val now = System.currentTimeMillis()
        val intent = _intentText.value.trim()
        viewModelScope.launch {
            timerStore.saveTimer(
                LocalTimerState(
                    totalSeconds = totalSec,
                    endAtMs = now + totalSec * 1000L,
                    startMs = now,
                    paused = false,
                    leftSeconds = totalSec.toDouble(),
                    intent = intent,
                )
            )
        }
    }

    fun togglePauseTimer() {
        val t = timerState.value ?: return
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            if (t.paused) {
                timerStore.saveTimer(
                    t.copy(
                        paused = false,
                        endAtMs = now + (t.leftSeconds * 1000.0).toLong(),
                    )
                )
            } else {
                val left = max(0.0, (t.endAtMs - now) / 1000.0)
                timerStore.saveTimer(
                    t.copy(
                        paused = true,
                        leftSeconds = left,
                    )
                )
            }
        }
    }

    fun finishTimerEarly() {
        val t = timerState.value ?: return
        val now = System.currentTimeMillis()
        val left = if (t.paused) t.leftSeconds else max(0.0, (t.endAtMs - now) / 1000.0)
        val done = (t.totalSeconds - left).roundToInt()
        if (done < 60) {
            showToast("Focus for at least 1 minute to log it")
            return
        }
        completeTimer(seconds = done.toLong(), endMs = now, fullCompletion = false)
    }

    fun discardRunningTimer() {
        viewModelScope.launch {
            timerStore.saveTimer(null)
            showToast("Session discarded")
        }
    }

    private fun completeTimer(seconds: Long, endMs: Long, fullCompletion: Boolean) {
        val t = timerState.value ?: return
        viewModelScope.launch {
            timerStore.saveTimer(null)
            _intentText.value = ""
            _sheetQuote.value = ENCOURAGING_QUOTES.random()
            timerStore.savePending(
                PendingReflection(
                    id = "sess_${endMs}",
                    startTimeMs = t.startMs.takeIf { it > 0L } ?: (endMs - seconds * 1000L),
                    endTimeMs = endMs,
                    seconds = seconds.coerceAtLeast(1L),
                    intent = t.intent,
                    note = "",
                    mood = 2,
                )
            )
            if (fullCompletion) {
                audioEngine.playCompletionChime()
                _burstPulse.value++
            }
            _cheerPulse.value++
        }
    }

    fun updatePendingDraft(note: String, mood: Int) {
        val p = pendingReflection.value ?: return
        viewModelScope.launch {
            timerStore.savePending(p.copy(note = note.take(1000), mood = mood.coerceIn(0, 3)))
        }
    }

    fun savePendingReflection(note: String, mood: Int) {
        val p = pendingReflection.value ?: return
        val beforeUnlocked = WORLD_MILESTONES.count { uiModel.value.stats.sessionCount >= it.unlockAt }
        viewModelScope.launch {
            val trimmed = note.trim().take(1000)
            val result = repository.addSession(
                userId = currentUserId,
                startTimeMs = p.startTimeMs,
                endTimeMs = p.endTimeMs,
                seconds = p.seconds,
                intent = p.intent,
                note = trimmed,
                mood = mood,
                harvested = false,
            )
            result.onSuccess { newId ->
                timerStore.savePending(null)
                _newlyGrownSessionId.value = newId
                _burstPulse.value++
                _cheerPulse.value++
                val earnedCoins = coinsForSession(p.seconds, trimmed)
                val newCount = uiModel.value.stats.sessionCount + 1
                val unlockedAfter = WORLD_MILESTONES.filter { newCount >= it.unlockAt }
                val msg = if (unlockedAfter.size > beforeUnlocked) {
                    val newest = unlockedAfter.last()
                    "+$earnedCoins \uD83E\uDE99 · New in your meadow: ${newest.name} ${newest.emoji}"
                } else {
                    "+$earnedCoins \uD83E\uDE99 · A new apple grew \uD83C\uDF4E"
                }
                showToast(msg)
            }.onFailure {
                showToast("Couldn't save session. Check connection.")
            }
        }
    }

    fun discardPendingReflection() {
        viewModelScope.launch {
            timerStore.savePending(null)
        }
    }

    fun openEditSession(session: FocusSession) {
        _editingSession.value = session
    }

    fun closeEditSession() {
        _editingSession.value = null
    }

    fun saveEditedSession(session: FocusSession, note: String, mood: Int) {
        viewModelScope.launch {
            repository.updateSessionReflection(currentUserId, session.id, note, mood)
                .onSuccess {
                    _editingSession.value = null
                    showToast("Entry updated")
                }
                .onFailure {
                    showToast("Couldn't update entry")
                }
        }
    }

    fun deleteSessionWithUndo(session: FocusSession) {
        viewModelScope.launch {
            repository.deleteSession(currentUserId, session.id)
                .onSuccess {
                    showToast("Entry deleted", actionLabel = "Undo") {
                        viewModelScope.launch {
                            repository.addSession(
                                userId = currentUserId,
                                startTimeMs = session.startTimeMs,
                                endTimeMs = session.endTimeMs,
                                seconds = session.seconds,
                                intent = session.intent,
                                note = session.note,
                                mood = session.mood.toInt(),
                                harvested = session.harvested,
                                customId = session.id,
                            )
                        }
                    }
                }
                .onFailure {
                    showToast("Couldn't delete entry")
                }
        }
    }

    fun harvestSingleApple(session: FocusSession) {
        if (session.harvested) return
        viewModelScope.launch {
            repository.harvestSession(currentUserId, session.id)
                .onSuccess {
                    showToast("+1 \uD83E\uDE99 apple harvested")
                }
                .onFailure {
                    showToast("Couldn't harvest apple")
                }
        }
    }

    fun harvestAllRipe() {
        val ripeIds = uiModel.value.sessions.filter { !it.harvested }.map { it.id }
        if (ripeIds.isEmpty()) return
        viewModelScope.launch {
            repository.harvestAllRipe(currentUserId, ripeIds)
                .onSuccess {
                    _burstPulse.value++
                    showToast("Harvested ${ripeIds.size} apples: +${ripeIds.size} \uD83E\uDE99")
                }
                .onFailure {
                    showToast("Couldn't harvest apples")
                }
        }
    }

    fun claimWeeklyQuest(quest: QuestProgress) {
        if (!quest.completed || quest.claimed) return
        val updated = (uiModel.value.profile.claimedQuests + quest.key).distinct()
        viewModelScope.launch {
            repository.claimQuest(currentUserId, updated, quest.def.reward)
                .onSuccess {
                    _burstPulse.value++
                    showToast("Quest complete! +${quest.def.reward} \uD83E\uDE99")
                }
                .onFailure {
                    showToast("Couldn't claim quest")
                }
        }
    }

    fun selectOrBuyCompanion(pet: CompanionType) {
        val model = uiModel.value
        val owned = pet == CompanionType.BUNNY || pet.id in model.profile.ownedItems
        if (model.profile.companion == pet.id) return
        if (!owned && model.coins < pet.price) {
            showToast("Not enough coins yet")
            return
        }
        val newOwned = if (owned) model.profile.ownedItems else (model.profile.ownedItems + pet.id).distinct()
        viewModelScope.launch {
            repository.equipOrBuyCompanion(
                userId = currentUserId,
                companion = pet,
                newOwnedItems = newOwned,
                purchased = !owned,
            ).onSuccess {
                _cheerPulse.value++
                if (!owned) {
                    _burstPulse.value++
                    showToast("You adopted the ${pet.displayName.lowercase()}! \uD83D\uDC9B")
                }
            }.onFailure {
                showToast("Couldn't update companion")
            }
        }
    }

    fun buyDecor(decor: DecorItem) {
        val model = uiModel.value
        if (decor.id in model.profile.ownedItems) return
        if (model.coins < decor.price) {
            showToast("Not enough coins yet")
            return
        }
        val newOwned = (model.profile.ownedItems + decor.id).distinct()
        viewModelScope.launch {
            repository.buyDecor(currentUserId, newOwned)
                .onSuccess {
                    _burstPulse.value++
                    showToast("${decor.displayName} added to your meadow!")
                }
                .onFailure {
                    showToast("Couldn't buy decoration")
                }
        }
    }

    fun triggerPetCheer() {
        _cheerPulse.value++
    }

    fun buildBackupJson(): String {
        val model = uiModel.value
        val profile = model.profile
        val sessionsArr = JSONArray()
        for (s in model.sessions) {
            sessionsArr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("start", s.startTimeMs)
                    put("end", s.endTimeMs)
                    put("seconds", s.seconds)
                    put("intent", s.intent)
                    put("note", s.note)
                    put("mood", s.mood.toInt())
                    put("h", if (s.harvested) 1 else 0)
                }
            )
        }
        val ownedArr = JSONArray(profile.ownedItems)
        val claimedObj = JSONObject()
        profile.claimedQuests.forEach { claimedObj.put(it, 1) }

        return JSONObject().apply {
            put("v", 2)
            put("sessions", sessionsArr)
            put("owned", ownedArr)
            put("companion", profile.companion)
            put("extra", profile.extraCoins)
            put("claimed", claimedObj)
            put("goal", profile.goalMinutes)
        }.toString(2)
    }

    fun importBackupJson(rawText: String) {
        viewModelScope.launch {
            try {
                val root = JSONObject(rawText)
                val inc = root.getJSONArray("sessions")
                val existingIds = uiModel.value.sessions.map { it.id }.toSet()
                val toImport = mutableListOf<FocusSession>()

                for (i in 0 until inc.length()) {
                    val obj = inc.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").trim()
                    val end = obj.optLong("end", 0L)
                    val sec = obj.optLong("seconds", 0L)
                    if (id.isEmpty() || id in existingIds || end <= 0L || sec <= 0L) continue
                    val start = obj.optLong("start", end).takeIf { it > 0L } ?: end
                    val moodVal = obj.optInt("mood", 2).coerceIn(0, 3).toLong()
                    toImport.add(
                        FocusSession(
                            id = id,
                            userId = currentUserId,
                            startTimeMs = start,
                            endTimeMs = end,
                            seconds = sec.coerceIn(1L, 86400L),
                            intent = obj.optString("intent", "").take(100),
                            note = obj.optString("note", "").take(1000),
                            mood = moodVal,
                            harvested = obj.optInt("h", 0) == 1,
                        )
                    )
                }

                val profile = uiModel.value.profile
                val mergedOwned = profile.ownedItems.toMutableSet()
                val mergedClaimed = profile.claimedQuests.toMutableSet()
                var companion = profile.companion
                var extra = profile.extraCoins
                var goal = profile.goalMinutes

                if (root.optInt("v", 1) == 2) {
                    val ownedArr = root.optJSONArray("owned")
                    if (ownedArr != null) {
                        for (i in 0 until ownedArr.length()) {
                            val id = ownedArr.optString(i)
                            if (DecorItem.findById(id) != null || CompanionType.entries.any { it.id == id }) {
                                mergedOwned.add(id)
                            }
                        }
                    }
                    val comp = root.optString("companion", "")
                    if (CompanionType.entries.any { it.id == comp } && (comp == "bunny" || comp in mergedOwned)) {
                        companion = comp
                    }
                    extra = max(extra, root.optLong("extra", 0L))
                    val claimedObj = root.optJSONObject("claimed")
                    if (claimedObj != null) {
                        val keys = claimedObj.keys()
                        while (keys.hasNext()) {
                            mergedClaimed.add(keys.next())
                        }
                    }
                    val g = root.optLong("goal", 0L)
                    if (g in 10L..600L) goal = g
                }

                repository.importBackup(
                    userId = currentUserId,
                    sessionsToAdd = toImport,
                    mergedOwned = mergedOwned.toList(),
                    companion = companion,
                    extraCoins = extra,
                    mergedClaimed = mergedClaimed.toList(),
                    goalMinutes = goal,
                ).onSuccess {
                    _cheerPulse.value++
                    showToast("Restored ${toImport.size} entries")
                }.onFailure {
                    showToast("Couldn't restore backup")
                }
            } catch (_: Exception) {
                showToast("That file isn't a backup")
            }
        }
    }

    fun wipeAllSessions() {
        val ids = uiModel.value.sessions.map { it.id }
        viewModelScope.launch {
            repository.deleteAllSessions(currentUserId, ids)
                .onSuccess {
                    showToast("All entries deleted")
                }
                .onFailure {
                    showToast("Couldn't delete entries")
                }
        }
    }

    fun clearNewlyGrownId() {
        _newlyGrownSessionId.value = null
    }

    fun showToast(message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        val event = ToastEvent(message = message, actionLabel = actionLabel, onAction = onAction)
        _toastEvent.value = event
        viewModelScope.launch {
            delay(if (actionLabel != null) 6000L else 3200L)
            if (_toastEvent.value?.id == event.id) {
                _toastEvent.value = null
            }
        }
    }

    fun dismissToast() {
        _toastEvent.value = null
    }

    fun isBadgeUnlocked(index: Int): Boolean {
        val model = uiModel.value
        return BADGE_DEFS[index].check(model.stats, model.sessions, model.profile.ownedItems)
    }

    fun moodOption(index: Int): MoodOption = MoodOption.fromIndex(index)

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }

    private companion object {
        const val TAG = "SolaceViewModel"
    }
}

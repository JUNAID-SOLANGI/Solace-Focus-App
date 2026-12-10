package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.solaceDataStore: DataStore<Preferences> by preferencesDataStore(name = "solace_local_state")

class TimerPreferencesStore(private val context: Context) {
    private object Keys {
        val HAS_TIMER = booleanPreferencesKey("has_timer")
        val TOTAL_SECONDS = intPreferencesKey("timer_total_seconds")
        val END_AT_MS = longPreferencesKey("timer_end_at_ms")
        val START_MS = longPreferencesKey("timer_start_ms")
        val PAUSED = booleanPreferencesKey("timer_paused")
        val LEFT_SECONDS = doublePreferencesKey("timer_left_seconds")
        val INTENT = stringPreferencesKey("timer_intent")

        val HAS_PENDING = booleanPreferencesKey("has_pending")
        val PENDING_ID = stringPreferencesKey("pending_id")
        val PENDING_START = longPreferencesKey("pending_start")
        val PENDING_END = longPreferencesKey("pending_end")
        val PENDING_SECONDS = longPreferencesKey("pending_seconds")
        val PENDING_INTENT = stringPreferencesKey("pending_intent")
        val PENDING_NOTE = stringPreferencesKey("pending_note")
        val PENDING_MOOD = intPreferencesKey("pending_mood")
    }

    val timerFlow: Flow<LocalTimerState?> = context.solaceDataStore.data.map { prefs ->
        if (prefs[Keys.HAS_TIMER] == true) {
            LocalTimerState(
                totalSeconds = prefs[Keys.TOTAL_SECONDS] ?: 1500,
                endAtMs = prefs[Keys.END_AT_MS] ?: 0L,
                startMs = prefs[Keys.START_MS] ?: 0L,
                paused = prefs[Keys.PAUSED] ?: false,
                leftSeconds = prefs[Keys.LEFT_SECONDS] ?: 0.0,
                intent = prefs[Keys.INTENT] ?: "",
            )
        } else {
            null
        }
    }

    val pendingFlow: Flow<PendingReflection?> = context.solaceDataStore.data.map { prefs ->
        if (prefs[Keys.HAS_PENDING] == true) {
            PendingReflection(
                id = prefs[Keys.PENDING_ID] ?: "",
                startTimeMs = prefs[Keys.PENDING_START] ?: 0L,
                endTimeMs = prefs[Keys.PENDING_END] ?: 0L,
                seconds = prefs[Keys.PENDING_SECONDS] ?: 0L,
                intent = prefs[Keys.PENDING_INTENT] ?: "",
                note = prefs[Keys.PENDING_NOTE] ?: "",
                mood = prefs[Keys.PENDING_MOOD] ?: 2,
            )
        } else {
            null
        }
    }

    suspend fun saveTimer(timer: LocalTimerState?) {
        context.solaceDataStore.edit { prefs ->
            if (timer == null) {
                prefs[Keys.HAS_TIMER] = false
            } else {
                prefs[Keys.HAS_TIMER] = true
                prefs[Keys.TOTAL_SECONDS] = timer.totalSeconds
                prefs[Keys.END_AT_MS] = timer.endAtMs
                prefs[Keys.START_MS] = timer.startMs
                prefs[Keys.PAUSED] = timer.paused
                prefs[Keys.LEFT_SECONDS] = timer.leftSeconds
                prefs[Keys.INTENT] = timer.intent
            }
        }
    }

    suspend fun savePending(pending: PendingReflection?) {
        context.solaceDataStore.edit { prefs ->
            if (pending == null) {
                prefs[Keys.HAS_PENDING] = false
            } else {
                prefs[Keys.HAS_PENDING] = true
                prefs[Keys.PENDING_ID] = pending.id
                prefs[Keys.PENDING_START] = pending.startTimeMs
                prefs[Keys.PENDING_END] = pending.endTimeMs
                prefs[Keys.PENDING_SECONDS] = pending.seconds
                prefs[Keys.PENDING_INTENT] = pending.intent
                prefs[Keys.PENDING_NOTE] = pending.note
                prefs[Keys.PENDING_MOOD] = pending.mood
            }
        }
    }
}

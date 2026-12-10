package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.MoodGoodColor
import com.example.ui.theme.MoodOkayColor
import com.example.ui.theme.MoodOnFireColor
import com.example.ui.theme.MoodToughColor
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import kotlin.math.max
import kotlin.math.roundToInt

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val minutes: Long = 25L,
    val goalMinutes: Long = 60L,
    val companion: String = "bunny",
    val ownedItems: List<String> = emptyList(),
    val extraCoins: Long = 0L,
    val claimedQuests: List<String> = emptyList(),
    val soundMode: String = "off",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FocusSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 0L,
    val seconds: Long = 0L,
    val intent: String = "",
    val note: String = "",
    val mood: Long = 2L,
    val harvested: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class MoodOption(
    val index: Int,
    val emoji: String,
    val label: String,
    val appleColor: Color,
) {
    TOUGH(0, "\uD83D\uDE35\u200D\uD83D\uDCAB", "Tough", MoodToughColor),
    OKAY(1, "\uD83D\uDE42", "Okay", MoodOkayColor),
    GOOD(2, "\uD83D\uDE0C", "Good", MoodGoodColor),
    ON_FIRE(3, "\uD83D\uDD25", "On fire", MoodOnFireColor);

    companion object {
        fun fromIndex(index: Int): MoodOption =
            entries.firstOrNull { it.index == index } ?: GOOD
    }
}

enum class SoundMode(
    val id: String,
    val icon: String,
    val label: String,
) {
    OFF("off", "\uD83D\uDD07", "off"),
    RAIN("rain", "\uD83C\uDF27\uFE0F", "rain"),
    WIND("wind", "\uD83C\uDF43", "wind"),
    BIRDS("birds", "\uD83D\uDC26", "birds");

    fun next(): SoundMode = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromId(id: String): SoundMode =
            entries.firstOrNull { it.id == id } ?: OFF
    }
}

enum class CompanionType(
    val id: String,
    val displayName: String,
    val price: Int,
) {
    BUNNY("bunny", "Bunny", 0),
    CAT("cat", "Cat", 30),
    FOX("fox", "Fox", 60);

    companion object {
        fun fromId(id: String): CompanionType =
            entries.firstOrNull { it.id == id } ?: BUNNY
    }
}

enum class DecorItem(
    val id: String,
    val displayName: String,
    val price: Int,
) {
    LANTERN("lantern", "Stone lantern", 10),
    BENCH("bench", "Garden bench", 15),
    SUNFLOWERS("sunflowers", "Sunflowers", 18),
    BLOSSOM("blossom", "Cherry blossom tree", 25),
    WINDMILL("windmill", "Windmill", 40),
    BALLOON("balloon", "Hot air balloon", 50);

    companion object {
        fun findById(id: String): DecorItem? = entries.firstOrNull { it.id == id }
    }
}

data class WorldMilestone(
    val id: String,
    val unlockAt: Int,
    val name: String,
    val emoji: String,
)

val WORLD_MILESTONES = listOf(
    WorldMilestone("flowers", 1, "Wildflowers", "\uD83C\uDF3C"),
    WorldMilestone("house", 3, "A cozy house", "\uD83C\uDFE1"),
    WorldMilestone("pond", 8, "A pond with ducks", "\uD83E\uDD86"),
    WorldMilestone("sheep", 15, "Fluffy sheep", "\uD83D\uDC11"),
    WorldMilestone("village", 25, "A little village", "\uD83C\uDFD8\uFE0F"),
)

data class WeeklyQuestDef(
    val id: String,
    val title: String,
    val target: Int,
    val reward: Int,
    val progressOf: (List<FocusSession>) -> Int,
)

val WEEKLY_QUESTS = listOf(
    WeeklyQuestDef("s5", "Complete 5 sessions", 5, 10) { it.size },
    WeeklyQuestDef("m150", "Focus for 150 minutes", 150, 15) { totalMinutes(it) },
    WeeklyQuestDef("am3", "3 sessions before noon", 3, 12) { list ->
        list.count { hourOf(it.endTimeMs) < 12 }
    },
    WeeklyQuestDef("d4", "Focus on 4 different days", 4, 12) { list ->
        list.map { dayKey(it.endTimeMs) }.distinct().size
    },
    WeeklyQuestDef("long", "Finish a 45-minute session", 1, 10) { list ->
        if (list.any { it.seconds >= 2700L }) 1 else 0
    },
    WeeklyQuestDef("pm2", "2 sessions after 6 PM", 2, 8) { list ->
        list.count { hourOf(it.endTimeMs) >= 18 }
    },
    WeeklyQuestDef("note4", "Write notes in 4 sessions", 4, 8) { list ->
        list.count { it.note.isNotBlank() }
    },
)

data class BadgeDef(
    val emoji: String,
    val title: String,
    val hint: String,
    val check: (SolaceStats, List<FocusSession>, List<String>) -> Boolean,
)

val BADGE_DEFS = listOf(
    BadgeDef("\uD83C\uDF31", "First step", "Finish a session") { s, _, _ -> s.sessionCount >= 1 },
    BadgeDef("\u23F1\uFE0F", "First hour", "60 min in total") { s, _, _ -> s.totalMinutes >= 60 },
    BadgeDef("\uD83C\uDF4E", "Apple picker", "10 sessions") { s, _, _ -> s.sessionCount >= 10 },
    BadgeDef("\uD83D\uDD25", "On a roll", "3-day streak") { s, _, _ -> s.bestStreak >= 3 },
    BadgeDef("\uD83C\uDF1F", "Super streak", "7-day streak") { s, _, _ -> s.bestStreak >= 7 },
    BadgeDef("\uD83C\uDF33", "Orchard", "25 sessions") { s, _, _ -> s.sessionCount >= 25 },
    BadgeDef("\uD83C\uDF05", "Early bird", "Session before 8 AM") { _, all, _ ->
        all.any { hourOf(it.endTimeMs) < 8 }
    },
    BadgeDef("\uD83C\uDF19", "Night owl", "Session after 10 PM") { _, all, _ ->
        all.any { hourOf(it.endTimeMs) >= 22 }
    },
    BadgeDef("\uD83C\uDFC5", "Ten hours", "600 min in total") { s, _, _ -> s.totalMinutes >= 600 },
    BadgeDef("\uD83C\uDFC6", "Centurion", "100 sessions") { s, _, _ -> s.sessionCount >= 100 },
    BadgeDef("\uD83E\uDD8A", "Fox friend", "Own the fox") { _, _, owned -> "fox" in owned },
)

val ENCOURAGING_QUOTES = listOf(
    "Small steps still move you forward.",
    "You showed up. That's the hard part.",
    "Calm mind, steady hands.",
    "One good session can change a whole day.",
    "Be proud of the time you gave yourself.",
    "Slow and steady grows the tallest trees.",
    "Every minute of focus is a seed.",
    "You're doing better than you think.",
    "Rest well. You earned it.",
    "Progress, not perfection.",
    "Today's effort is tomorrow's ease.",
    "Look at you, growing something good.",
)

data class SolaceStats(
    val sessionCount: Int = 0,
    val totalMinutes: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
)

data class LocalTimerState(
    val totalSeconds: Int = 0,
    val endAtMs: Long = 0L,
    val startMs: Long = 0L,
    val paused: Boolean = false,
    val leftSeconds: Double = 0.0,
    val intent: String = "",
)

data class PendingReflection(
    val id: String = "",
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 0L,
    val seconds: Long = 0L,
    val intent: String = "",
    val note: String = "",
    val mood: Int = 2,
)

fun coinsForSession(seconds: Long, note: String): Int =
    max(1, (seconds / 300.0).roundToInt()) + if (note.isNotBlank()) 1 else 0

fun itemPrice(id: String): Int =
    DecorItem.findById(id)?.price
        ?: CompanionType.entries.firstOrNull { it.id == id }?.price
        ?: 0

fun totalMinutes(sessions: List<FocusSession>): Int =
    (sessions.sumOf { it.seconds } / 60.0).roundToInt()

fun formatDuration(minutes: Int): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0 -> "${minutes / 60}h"
    else -> "${minutes / 60}h ${minutes % 60}m"
}

fun dayKey(epochMs: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
    return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH) + 1}-${cal.get(Calendar.DAY_OF_MONTH)}"
}

fun daysAgoNoonMs(n: Int): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 12)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
    add(Calendar.DAY_OF_YEAR, -n)
}.timeInMillis

fun weekStartMs(): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
    val dayOffset = (get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
    add(Calendar.DAY_OF_YEAR, -dayOffset)
}.timeInMillis

fun hourOf(epochMs: Long): Int = Calendar.getInstance().apply {
    timeInMillis = epochMs
}.get(Calendar.HOUR_OF_DAY)

fun computeStats(sessions: List<FocusSession>): SolaceStats {
    if (sessions.isEmpty()) return SolaceStats()
    val dayKeys = sessions.map { dayKey(it.endTimeMs) }.toSet()
    var current = 0
    var offset = if (dayKey(daysAgoNoonMs(0)) in dayKeys) 0 else 1
    while (dayKey(daysAgoNoonMs(offset++)) in dayKeys) {
        current++
    }
    val noonTimes = sessions.map {
        Calendar.getInstance().apply {
            timeInMillis = it.endTimeMs
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }.distinct().sorted()

    var best = 0
    var run = 0
    var prev: Long? = null
    for (t in noonTimes) {
        val consecutive = prev != null && ((t - prev) / 86_400_000.0).roundToInt() == 1
        run = if (consecutive) run + 1 else 1
        best = max(best, run)
        prev = t
    }
    return SolaceStats(
        sessionCount = sessions.size,
        totalMinutes = totalMinutes(sessions),
        currentStreak = current,
        bestStreak = best,
    )
}

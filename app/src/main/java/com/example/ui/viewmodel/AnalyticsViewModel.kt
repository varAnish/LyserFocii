package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.FocusRepository
import com.example.data.local.BlockedAppEntity
import com.example.data.local.FocusSessionEntity
import com.example.data.local.FocusTagEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DailyFocusStat(
    val dayLabel: String,
    val minutes: Int,
    val isToday: Boolean,
    val goalMinutes: Int = 60
) {
    val hasFocus: Boolean get() = minutes > 0
    val metGoal: Boolean get() = minutes >= goalMinutes && goalMinutes > 0
}

data class TagBreakdownStat(
    val tagName: String,
    val colorHex: String,
    val minutes: Int,
    val fraction: Float
)

data class StreakSummary(
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val activeDaysLast7: Int,
    val goalMetDaysLast7: Int,
    val streakExtendedDays: Int = 0,
    val wasExtendedViaGrace: Boolean = false
)

object FocusStreakCalculator {

    fun calculateStreaks(
        completedSessions: List<FocusSessionEntity>,
        dailyGoalMinutes: Int,
        nowMs: Long = System.currentTimeMillis()
    ): StreakSummary {
        if (completedSessions.isEmpty()) {
            return StreakSummary(
                currentStreakDays = 0,
                longestStreakDays = 0,
                activeDaysLast7 = 0,
                goalMetDaysLast7 = 0,
                streakExtendedDays = 0,
                wasExtendedViaGrace = false
            )
        }

        // Map day-epoch-index -> total focused seconds on that local calendar day
        val secondsByDayIndex = mutableMapOf<Long, Int>()
        completedSessions.forEach { session ->
            val dayIdx = toLocalDayIndex(session.startedAt)
            secondsByDayIndex[dayIdx] = (secondsByDayIndex[dayIdx] ?: 0) + session.actualSeconds
        }

        val activeDayIndices = secondsByDayIndex
            .filterValues { it > 0 }
            .keys
            .sorted()

        val activeSet = activeDayIndices.toHashSet()
        val todayIdx = toLocalDayIndex(nowMs)

        // Current streak with 1-day miss extension:
        // Starts from today, yesterday, or 2 days ago (if 1 day was missed so far),
        // and continues across consecutive days OR a single missed day (gap == 2).
        val startProbeIdx = when {
            todayIdx in activeSet -> todayIdx
            (todayIdx - 1L) in activeSet -> todayIdx - 1L
            (todayIdx - 2L) in activeSet -> todayIdx - 2L
            else -> null
        }

        var currentStreak = 0
        var extendedMissCount = 0
        if (startProbeIdx != null) {
            if (startProbeIdx == todayIdx - 2L) {
                extendedMissCount++
            }
            var probeIdx: Long = startProbeIdx
            while (true) {
                if (probeIdx in activeSet) {
                    currentStreak++
                    probeIdx = when {
                        (probeIdx - 1L) in activeSet -> probeIdx - 1L
                        (probeIdx - 2L) in activeSet -> {
                            extendedMissCount++
                            probeIdx - 2L
                        }
                        else -> break
                    }
                } else {
                    break
                }
            }
        }

        // Longest historical streak (also preserving 1-day miss extension)
        var longestStreak = 0
        var runningStreak = 0
        var previousIdx: Long? = null
        for (dayIdx in activeDayIndices) {
            val gap = if (previousIdx != null) dayIdx - previousIdx else Long.MAX_VALUE
            runningStreak = if (gap in 1L..2L) {
                runningStreak + 1
            } else {
                1
            }
            if (runningStreak > longestStreak) {
                longestStreak = runningStreak
            }
            previousIdx = dayIdx
        }

        var activeLast7 = 0
        var goalMetLast7 = 0
        for (offset in 0..6) {
            val idx = todayIdx - offset
            val mins = (secondsByDayIndex[idx] ?: 0) / 60
            if ((secondsByDayIndex[idx] ?: 0) > 0) activeLast7++
            if (dailyGoalMinutes > 0 && mins >= dailyGoalMinutes) goalMetLast7++
        }

        return StreakSummary(
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            activeDaysLast7 = activeLast7,
            goalMetDaysLast7 = goalMetLast7,
            streakExtendedDays = extendedMissCount,
            wasExtendedViaGrace = extendedMissCount > 0
        )
    }

    private fun toLocalDayIndex(timestampMs: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestampMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Convert local midnight to UTC-normalized day index safely across DST
        val offsetMs = cal.timeZone.getOffset(cal.timeInMillis)
        return (cal.timeInMillis + offsetMs) / 86_400_000L
    }
}

data class AnalyticsUiState(
    val totalFocusMinutes: Int = 0,
    val todayFocusMinutes: Int = 0,
    val dailyGoalMinutes: Int = 60,
    val dailyGoalProgress: Float = 0f,
    val isDailyGoalMet: Boolean = false,
    val completedTrees: Int = 0,
    val witheredTrees: Int = 0,
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val streakExtendedDays: Int = 0,
    val wasExtendedViaGrace: Boolean = false,
    val activeDaysLast7: Int = 0,
    val goalMetDaysLast7: Int = 0,
    val totalBlockedAttempts: Int = 0,
    val weeklyChart: List<DailyFocusStat> = emptyList(),
    val tagBreakdown: List<TagBreakdownStat> = emptyList(),
    val topDistractingApps: List<BlockedAppEntity> = emptyList(),
    val gardenSessions: List<FocusSessionEntity> = emptyList(),
    val availableTags: List<FocusTagEntity> = emptyList(),
    val selectedGardenTagFilter: String? = null
)

class AnalyticsViewModel(private val repository: FocusRepository) : ViewModel() {

    private val tagFilter = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AnalyticsUiState> = combine(
        repository.sessionsFlow,
        repository.tagsFlow,
        repository.blockedAppsFlow,
        repository.preferencesFlow,
        tagFilter
    ) { sessions, tags, blockedApps, prefs, selectedFilter ->
        val completed = sessions.filter { it.status == "COMPLETED" }
        val withered = sessions.filter { it.status == "WITHERED" }
        val dailyGoal = prefs.dailyFocusGoalMinutes.coerceIn(10, 480)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStart = cal.timeInMillis
        val todayMinutes = completed.filter { it.startedAt >= todayStart }.sumOf { it.actualSeconds } / 60
        val totalMinutes = completed.sumOf { it.actualSeconds } / 60
        val goalProgress = (todayMinutes.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)

        // Build 7-day focus chart & consistency strip
        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        val weekly = (6 downTo 0).map { offset ->
            val dayStartCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, -offset)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startMs = dayStartCal.timeInMillis
            val endMs = startMs + 86_400_000L
            val mins = completed
                .filter { it.startedAt in startMs until endMs }
                .sumOf { it.actualSeconds } / 60
            DailyFocusStat(
                dayLabel = dayFmt.format(Date(startMs)),
                minutes = mins,
                isToday = offset == 0,
                goalMinutes = dailyGoal
            )
        }

        val streaks = FocusStreakCalculator.calculateStreaks(
            completedSessions = completed,
            dailyGoalMinutes = dailyGoal
        )

        // Tag distribution
        val groupedByTag = completed.groupBy { it.tagName }
        val maxTagSec = groupedByTag.values.maxOfOrNull { list -> list.sumOf { it.actualSeconds } }
            ?.coerceAtLeast(1) ?: 1
        val tagStats = groupedByTag.entries.map { (name, list) ->
            val secs = list.sumOf { it.actualSeconds }
            TagBreakdownStat(
                tagName = name,
                colorHex = list.firstOrNull()?.tagColorHex ?: "#16A34A",
                minutes = (secs / 60).coerceAtLeast(if (secs > 0) 1 else 0),
                fraction = (secs.toFloat() / maxTagSec).coerceIn(0.08f, 1f)
            )
        }.sortedByDescending { it.minutes }

        val topApps = blockedApps
            .filter { it.blockAttemptsCount > 0 }
            .sortedByDescending { it.blockAttemptsCount }
            .take(5)

        val filteredGarden = if (selectedFilter == null) {
            sessions
        } else {
            sessions.filter { it.tagId == selectedFilter }
        }

        AnalyticsUiState(
            totalFocusMinutes = totalMinutes,
            todayFocusMinutes = todayMinutes,
            dailyGoalMinutes = dailyGoal,
            dailyGoalProgress = goalProgress,
            isDailyGoalMet = todayMinutes >= dailyGoal,
            completedTrees = completed.size,
            witheredTrees = withered.size,
            currentStreakDays = streaks.currentStreakDays,
            longestStreakDays = streaks.longestStreakDays,
            streakExtendedDays = streaks.streakExtendedDays,
            wasExtendedViaGrace = streaks.wasExtendedViaGrace,
            activeDaysLast7 = streaks.activeDaysLast7,
            goalMetDaysLast7 = streaks.goalMetDaysLast7,
            totalBlockedAttempts = blockedApps.sumOf { it.blockAttemptsCount },
            weeklyChart = weekly,
            tagBreakdown = tagStats,
            topDistractingApps = topApps,
            gardenSessions = filteredGarden,
            availableTags = tags,
            selectedGardenTagFilter = selectedFilter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AnalyticsUiState()
    )

    fun setGardenTagFilter(tagId: String?) {
        tagFilter.value = tagId
    }

    fun updateDailyFocusGoal(minutes: Int) {
        viewModelScope.launch {
            repository.setDailyFocusGoalMinutes(minutes)
        }
    }

    class Factory(private val repository: FocusRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AnalyticsViewModel(repository) as T
    }
}

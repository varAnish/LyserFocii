package com.example

import com.example.data.local.FocusSessionEntity
import com.example.ui.viewmodel.FocusStreakCalculator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class FocusStreakCalculatorTest {

    private fun sessionAtDaysAgo(daysAgo: Int, durationMinutes: Int, nowCal: Calendar): FocusSessionEntity {
        val cal = (nowCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -daysAgo)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
        }
        val start = cal.timeInMillis
        val secs = durationMinutes * 60
        return FocusSessionEntity(
            id = "s_${daysAgo}_${durationMinutes}",
            userId = null,
            mode = "POMODORO",
            plannedSeconds = secs,
            actualSeconds = secs,
            status = "COMPLETED",
            speciesId = "emerald_oak",
            tagId = "tag_coding",
            tagName = "Coding",
            tagColorHex = "#16A34A",
            coinsEarned = durationMinutes * 2,
            startedAt = start,
            endedAt = start + secs * 1000L
        )
    }

    @Test
    fun `calculates current streak longest streak and goal met days accurately`() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 28, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Current 3-day streak (today 60m, yesterday 30m, 2 days ago 75m), gap 3 days ago,
        // earlier 4-day historical streak (10..13 days ago)
        val sessions = listOf(
            sessionAtDaysAgo(0, 60, nowCal),
            sessionAtDaysAgo(1, 30, nowCal),
            sessionAtDaysAgo(2, 75, nowCal),
            sessionAtDaysAgo(10, 60, nowCal),
            sessionAtDaysAgo(11, 60, nowCal),
            sessionAtDaysAgo(12, 60, nowCal),
            sessionAtDaysAgo(13, 60, nowCal)
        )

        val summary = FocusStreakCalculator.calculateStreaks(
            completedSessions = sessions,
            dailyGoalMinutes = 60,
            nowMs = nowCal.timeInMillis
        )

        assertEquals(3, summary.currentStreakDays)
        assertEquals(4, summary.longestStreakDays)
        assertEquals(3, summary.activeDaysLast7)
        assertEquals(2, summary.goalMetDaysLast7)
    }

    @Test
    fun `empty sessions returns zero streaks`() {
        val summary = FocusStreakCalculator.calculateStreaks(
            completedSessions = emptyList(),
            dailyGoalMinutes = 60
        )
        assertEquals(0, summary.currentStreakDays)
        assertEquals(0, summary.longestStreakDays)
        assertEquals(0, summary.activeDaysLast7)
        assertEquals(0, summary.goalMetDaysLast7)
    }

    @Test
    fun `single missed day extends study streak while two missed days reset it`() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, 28, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Focused today (0) and 2 days ago (2) and 3 days ago (3) -> 1 day missed (yesterday), streak extends to 3!
        val extendedSessions = listOf(
            sessionAtDaysAgo(0, 40, nowCal),
            sessionAtDaysAgo(2, 45, nowCal),
            sessionAtDaysAgo(3, 60, nowCal)
        )
        val extendedSummary = FocusStreakCalculator.calculateStreaks(
            completedSessions = extendedSessions,
            dailyGoalMinutes = 60,
            nowMs = nowCal.timeInMillis
        )
        assertEquals(3, extendedSummary.currentStreakDays)
        assertEquals(1, extendedSummary.streakExtendedDays)
        assertEquals(true, extendedSummary.wasExtendedViaGrace)

        // Focused today (0) and 3 days ago (3) -> 2 days missed, streak resets to 1
        val brokenSessions = listOf(
            sessionAtDaysAgo(0, 40, nowCal),
            sessionAtDaysAgo(3, 60, nowCal)
        )
        val brokenSummary = FocusStreakCalculator.calculateStreaks(
            completedSessions = brokenSessions,
            dailyGoalMinutes = 60,
            nowMs = nowCal.timeInMillis
        )
        assertEquals(1, brokenSummary.currentStreakDays)
        assertEquals(false, brokenSummary.wasExtendedViaGrace)
    }
}

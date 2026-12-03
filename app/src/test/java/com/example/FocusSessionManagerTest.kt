package com.example

import com.example.data.model.SessionPhase
import com.example.data.model.TimerMode
import com.example.service.ActiveTimerState
import com.example.service.BlockedAppAlert
import com.example.service.BotanicalGrowthEngine
import com.example.service.BotanicalGrowthState
import com.example.service.BotanicalTransitionResult
import com.example.service.UsageAccessEvent
import com.example.service.computeActiveElapsedSeconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusSessionManagerTest {

    @Test
    fun `wall clock helper preserves exact elapsed seconds across unblocked app background gap`() {
        val anchorMs = 1_000_000L
        // User uses an unblocked productive app for 15 minutes (900_000ms) while screen/app is backgrounded
        val afterUnblockedUseMs = anchorMs + 900_000L
        val elapsed = computeActiveElapsedSeconds(
            accumulatedActiveMs = 0L,
            anchorElapsedRealtimeMs = anchorMs,
            nowElapsedRealtimeMs = afterUnblockedUseMs,
            floorSeconds = 12
        )
        assertEquals(900, elapsed)

        // Pause after 5 minutes (300_000ms accumulated), then resume and run 10 more minutes (600_000ms)
        val afterPauseResume = computeActiveElapsedSeconds(
            accumulatedActiveMs = 300_000L,
            anchorElapsedRealtimeMs = 2_000_000L,
            nowElapsedRealtimeMs = 2_600_000L,
            floorSeconds = 300
        )
        assertEquals(900, afterPauseResume)
    }

    @Test
    fun `strict deep work session prevents early exit during active focus phase`() {
        val strictFocus = ActiveTimerState(
            isRunning = true,
            isStrictSession = true,
            mode = TimerMode.DEEP_WORK,
            phase = SessionPhase.FOCUS,
            plannedSeconds = 50 * 60,
            elapsedSeconds = 600
        )
        assertFalse(strictFocus.canExitEarly)
        assertEquals(40 * 60, strictFocus.remainingSeconds)

        // Non-strict deep work (default OFF) allows early exit
        val standardFocus = strictFocus.copy(isStrictSession = false)
        assertTrue(standardFocus.canExitEarly)

        // Idle or break state allows exit
        assertTrue(strictFocus.copy(isRunning = false).canExitEarly)
        assertTrue(strictFocus.copy(phase = SessionPhase.BREAK).canExitEarly)
    }

    @Test
    fun `strict shield lock intercepts blocked app even without overlay permission and emits alert`() {
        val engine = BotanicalGrowthEngine()
        val blocked = setOf("com.instagram.android")
        val event = UsageAccessEvent("com.instagram.android", isForegroundResume = true, timestampMs = 50_000L)

        // Active focus sessions immediately intercept blacklisted apps rather than silently unlocking
        val result = engine.evaluateUsageEvent(
            growthState = BotanicalGrowthState.PLANT_GROWING,
            event = event,
            blockedPackages = blocked,
            selfPackage = "com.aistudio.lyserfocii.k8m3px",
            hasOverlayPermission = false,
            nowMs = 50_000L,
            strictShieldLock = true
        )
        assertTrue(result is BotanicalTransitionResult.ShowShieldWarning)

        val alertState = ActiveTimerState(
            isRunning = true,
            isStrictSession = true,
            blockedAppAlert = BlockedAppAlert("Instagram", "com.instagram.android", 50_000L)
        )
        assertEquals("Instagram", alertState.blockedAppAlert?.appLabel)
    }
}

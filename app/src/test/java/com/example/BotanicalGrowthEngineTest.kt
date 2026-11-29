package com.example

import com.example.service.BotanicalGrowthEngine
import com.example.service.BotanicalGrowthState
import com.example.service.BotanicalTransitionResult
import com.example.service.UsageAccessEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BotanicalGrowthEngineTest {

    @Test
    fun `stays growing when user remains inside self or harmless apps`() {
        val engine = BotanicalGrowthEngine(graceWindowMs = 3_000L)
        val blocked = setOf("com.instagram.android", "com.google.android.youtube")

        val selfResult = engine.evaluateUsageEvent(
            growthState = BotanicalGrowthState.PLANT_GROWING,
            event = UsageAccessEvent("com.aistudio.lyserfocii.k8m3px", true, 1_000L),
            blockedPackages = blocked,
            selfPackage = "com.aistudio.lyserfocii.k8m3px",
            hasOverlayPermission = true,
            nowMs = 1_000L
        )
        assertEquals(BotanicalTransitionResult.KeepGrowing, selfResult)

        val harmlessResult = engine.evaluateUsageEvent(
            growthState = BotanicalGrowthState.PLANT_GROWING,
            event = UsageAccessEvent("com.android.settings", true, 2_000L),
            blockedPackages = blocked,
            selfPackage = "com.aistudio.lyserfocii.k8m3px",
            hasOverlayPermission = true,
            nowMs = 2_000L
        )
        assertEquals(BotanicalTransitionResult.KeepGrowing, harmlessResult)
    }

    @Test
    fun `shows shield warning first then withers plant after grace window on blocked app`() {
        val engine = BotanicalGrowthEngine(graceWindowMs = 3_000L)
        val blocked = setOf("com.instagram.android")
        val event = UsageAccessEvent("com.instagram.android", true, 10_000L)

        val warningResult = engine.evaluateUsageEvent(
            growthState = BotanicalGrowthState.PLANT_GROWING,
            event = event,
            blockedPackages = blocked,
            selfPackage = "com.aistudio.lyserfocii.k8m3px",
            hasOverlayPermission = true,
            nowMs = 10_000L
        )
        assertTrue(warningResult is BotanicalTransitionResult.ShowShieldWarning)

        val witherResult = engine.evaluateUsageEvent(
            growthState = BotanicalGrowthState.PLANT_GROWING,
            event = event,
            blockedPackages = blocked,
            selfPackage = "com.aistudio.lyserfocii.k8m3px",
            hasOverlayPermission = true,
            nowMs = 13_500L
        )
        assertTrue(witherResult is BotanicalTransitionResult.WitherPlant)
    }

    @Test
    fun `withers immediately when overlay permission is missing on blocked app usage`() {
        val engine = BotanicalGrowthEngine(graceWindowMs = 3_000L)
        val result = engine.evaluateUsageEvent(
            growthState = BotanicalGrowthState.PLANT_GROWING,
            event = UsageAccessEvent("com.zhiliaoapp.musically", true, 5_000L),
            blockedPackages = setOf("com.zhiliaoapp.musically"),
            selfPackage = "com.aistudio.lyserfocii.k8m3px",
            hasOverlayPermission = false,
            nowMs = 5_000L
        )
        assertTrue(result is BotanicalTransitionResult.WitherPlant)
    }

    @Test
    fun `strictShieldLock keeps shield warning active continuously while blocked app is open`() {
        val engine = BotanicalGrowthEngine(graceWindowMs = 3_000L)
        val blocked = setOf("com.instagram.android")
        val event = UsageAccessEvent("com.instagram.android", true, 10_000L)

        val first = engine.evaluateUsageEvent(
            growthState = BotanicalGrowthState.PLANT_GROWING,
            event = event,
            blockedPackages = blocked,
            selfPackage = "com.aistudio.lyserfocii.k8m3px",
            hasOverlayPermission = true,
            strictShieldLock = true,
            nowMs = 10_000L
        )
        assertTrue(first is BotanicalTransitionResult.ShowShieldWarning)

        val sustained = engine.evaluateUsageEvent(
            growthState = BotanicalGrowthState.PLANT_GROWING,
            event = event,
            blockedPackages = blocked,
            selfPackage = "com.aistudio.lyserfocii.k8m3px",
            hasOverlayPermission = true,
            strictShieldLock = true,
            nowMs = 45_000L
        )
        assertTrue(sustained is BotanicalTransitionResult.ShowShieldWarning)
    }
}

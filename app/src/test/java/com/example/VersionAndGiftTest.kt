package com.example

import com.example.data.model.DailyGiftEngine
import com.example.data.model.DailyGiftReward
import com.example.data.model.GlassThemeId
import com.example.data.model.SeasonHelper
import com.example.data.model.SoundscapeId
import com.example.data.remote.VersionComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class VersionAndGiftTest {

    @Test
    fun `version comparator detects newer GitHub versions accurately`() {
        assertTrue(VersionComparator.isNewerVersion("2.7.0", "2.6.7"))
        assertTrue(VersionComparator.isNewerVersion("v2.6.7", "2.6.0"))
        assertTrue(VersionComparator.isNewerVersion("v2.6.1", "2.6.0"))
        assertTrue(VersionComparator.isNewerVersion("3.0", "2.6.0"))
        assertFalse(VersionComparator.isNewerVersion("v2.6.7", "2.6.7"))
        assertFalse(VersionComparator.isNewerVersion("2.6.0", "2.6.0"))
        assertFalse(VersionComparator.isNewerVersion("v2.5.9", "2.6.0"))
    }

    @Test
    fun `daily gift engine enforces 80-10-10 drop distribution`() {
        val unlockedThemes = setOf(GlassThemeId.BOTANICAL.id)
        val unlockedSounds = setOf("none", "rain", "white_noise")

        // 0..79 -> 20 coins (80%)
        val commonDrop = DailyGiftEngine.rollReward(unlockedThemes, unlockedSounds, rollPercent = 0)
        assertEquals(DailyGiftReward.Coins(amount = 20, isJackpot = false), commonDrop)
        val commonUpper = DailyGiftEngine.rollReward(unlockedThemes, unlockedSounds, rollPercent = 79)
        assertEquals(DailyGiftReward.Coins(amount = 20, isJackpot = false), commonUpper)

        // 80..89 -> 100 coins (10%)
        val jackpotDrop = DailyGiftEngine.rollReward(unlockedThemes, unlockedSounds, rollPercent = 85)
        assertEquals(DailyGiftReward.Coins(amount = 100, isJackpot = true), jackpotDrop)

        // 90..99 -> random unowned theme or music (10%)
        val itemDrop = DailyGiftEngine.rollReward(unlockedThemes, unlockedSounds, rollPercent = 94)
        assertTrue(itemDrop is DailyGiftReward.UnlockedTheme || itemDrop is DailyGiftReward.UnlockedSound)

        // When all themes and sounds are unlocked, rare drop grants 100 bonus coins instead of empty
        val allThemes = GlassThemeId.entries.map { it.id }.toSet()
        val allSounds = SoundscapeId.entries.map { it.id }.toSet()
        val fallbackDrop = DailyGiftEngine.rollReward(allThemes, allSounds, rollPercent = 95)
        assertEquals(DailyGiftReward.Coins(amount = 100, isJackpot = true), fallbackDrop)
    }

    @Test
    fun `season helper computes 3-month calendar quarters accurately`() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            set(2026, Calendar.NOVEMBER, 28, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val info = SeasonHelper.currentQuarterInfo(cal.timeInMillis)
        assertEquals("2026-Q4", info.seasonId)
        assertEquals("2026 Q4 (Oct – Dec)", info.seasonLabel)
        assertTrue(info.daysRemaining in 33..35)
    }
}

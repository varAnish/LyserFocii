package com.example.data.model

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object SeasonHelper {
    fun currentQuarterInfo(nowMs: Long = System.currentTimeMillis()): QuarterInfo {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            timeInMillis = nowMs
        }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) // 0..11
        val quarter = (month / 3) + 1       // 1..4
        val startMonth = (quarter - 1) * 3

        val startCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, startMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = (startCal.clone() as Calendar).apply {
            add(Calendar.MONTH, 3)
        }

        val monthsRange = when (quarter) {
            1 -> "Jan – Mar"
            2 -> "Apr – Jun"
            3 -> "Jul – Sep"
            else -> "Oct – Dec"
        }
        val daysLeft = (((endCal.timeInMillis - nowMs).coerceAtLeast(0L)) / 86_400_000L).toInt() + 1

        return QuarterInfo(
            seasonId = "$year-Q$quarter",
            seasonLabel = "$year Q$quarter ($monthsRange)",
            startMs = startCal.timeInMillis,
            endMs = endCal.timeInMillis,
            daysRemaining = daysLeft
        )
    }

    fun currentSeasonId(nowMs: Long = System.currentTimeMillis()): String =
        currentQuarterInfo(nowMs).seasonId

    fun currentSeasonLabel(nowMs: Long = System.currentTimeMillis()): String =
        currentQuarterInfo(nowMs).seasonLabel

    fun currentQuarterStartMs(nowMs: Long = System.currentTimeMillis()): Long =
        currentQuarterInfo(nowMs).startMs

    fun daysRemainingInSeason(nowMs: Long = System.currentTimeMillis()): Int =
        currentQuarterInfo(nowMs).daysRemaining
}

data class QuarterInfo(
    val seasonId: String,
    val seasonLabel: String,
    val startMs: Long,
    val endMs: Long,
    val daysRemaining: Int
)

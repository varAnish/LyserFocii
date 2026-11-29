package com.example.blocker

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import com.example.service.UsageAccessEvent

class UsageStatsMonitor(private val context: Context) {
    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    fun getLatestForegroundEvent(): UsageAccessEvent? {
        if (!InstalledAppsHelper.hasUsageStatsPermission(context)) return null
        val manager = usageStatsManager ?: return null
        val endTime = System.currentTimeMillis()
        val startTime = endTime - 15_000L
        val events = manager.queryEvents(startTime, endTime) ?: return null
        val event = UsageEvents.Event()
        var latestPackage: String? = null
        var latestTimestamp = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            @Suppress("DEPRECATION")
            val isForegroundEvent = event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND ||
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            if (isForegroundEvent && event.timeStamp >= latestTimestamp) {
                latestTimestamp = event.timeStamp
                latestPackage = event.packageName
            }
        }
        return latestPackage?.let {
            UsageAccessEvent(
                packageName = it,
                isForegroundResume = true,
                timestampMs = latestTimestamp
            )
        }
    }

    fun getForegroundPackage(): String? = getLatestForegroundEvent()?.packageName
}

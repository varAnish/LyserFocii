package com.example.blocker

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import com.example.service.UsageAccessEvent

class UsageStatsMonitor(private val context: Context) {
    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    @Volatile
    private var lastKnownEvent: UsageAccessEvent? = null

    fun clearCachedEvent() {
        lastKnownEvent = null
    }

    fun getLatestForegroundEvent(): UsageAccessEvent? {
        if (!InstalledAppsHelper.hasUsageStatsPermission(context)) return null
        val manager = usageStatsManager ?: return lastKnownEvent
        val endTime = System.currentTimeMillis()
        val startTime = endTime - 60_000L
        val events = manager.queryEvents(startTime, endTime) ?: return lastKnownEvent
        val event = UsageEvents.Event()
        var latestPackage: String? = null
        var latestTimestamp = lastKnownEvent?.timestampMs ?: 0L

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
        if (latestPackage != null) {
            lastKnownEvent = UsageAccessEvent(
                packageName = latestPackage,
                isForegroundResume = true,
                timestampMs = latestTimestamp
            )
        }
        return lastKnownEvent
    }

    fun getForegroundPackage(): String? = getLatestForegroundEvent()?.packageName
}

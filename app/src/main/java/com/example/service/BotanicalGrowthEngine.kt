package com.example.service

enum class BotanicalGrowthState(val label: String) {
    IDLE("Ready to Plant"),
    PLANT_GROWING("Plant Growing"),
    PLANT_WITHERED("Plant Withered"),
    PLANT_MATURED("Plant Matured")
}

data class UsageAccessEvent(
    val packageName: String,
    val isForegroundResume: Boolean,
    val timestampMs: Long
)

sealed class BotanicalTransitionResult {
    data object KeepGrowing : BotanicalTransitionResult()
    data class ShowShieldWarning(val packageName: String) : BotanicalTransitionResult()
    data class WitherPlant(val packageName: String, val reason: String) : BotanicalTransitionResult()
}

/**
 * Evaluates system UsageStats events against the active focus session's block list
 * to transition the botanical growth state between PLANT_GROWING and PLANT_WITHERED.
 */
class BotanicalGrowthEngine(
    private val graceWindowMs: Long = 3_000L
) {
    private var activeViolationPkg: String? = null
    private var violationStartedAtMs: Long = 0L
    private var violationCount: Int = 0

    fun reset() {
        activeViolationPkg = null
        violationStartedAtMs = 0L
        violationCount = 0
    }

    fun evaluateUsageEvent(
        growthState: BotanicalGrowthState,
        event: UsageAccessEvent?,
        blockedPackages: Set<String>,
        selfPackage: String,
        hasOverlayPermission: Boolean,
        nowMs: Long = System.currentTimeMillis(),
        strictShieldLock: Boolean = false
    ): BotanicalTransitionResult {
        if (growthState != BotanicalGrowthState.PLANT_GROWING || event == null) {
            return BotanicalTransitionResult.KeepGrowing
        }

        val pkg = event.packageName
        if (pkg == selfPackage) {
            activeViolationPkg = null
            violationStartedAtMs = 0L
            return BotanicalTransitionResult.KeepGrowing
        }

        if (pkg !in blockedPackages) {
            // User switched away from a blocked app (e.g., launcher or harmless utility)
            activeViolationPkg = null
            violationStartedAtMs = 0L
            return BotanicalTransitionResult.KeepGrowing
        }

        // Strict Mode Enhancement: Keep the shield overlay pinned continuously whenever a
        // blacklisted app is opened during a focus session so the user cannot enter/use it.
        if (strictShieldLock && hasOverlayPermission) {
            activeViolationPkg = pkg
            if (violationStartedAtMs == 0L) {
                violationStartedAtMs = nowMs
            }
            return BotanicalTransitionResult.ShowShieldWarning(packageName = pkg)
        }

        // Non-strict fallback: after staying beyond grace window (or repeated attempts), wither plant.
        if (activeViolationPkg != pkg) {
            activeViolationPkg = pkg
            violationStartedAtMs = nowMs
            violationCount++
        }

        val elapsedInBlockedApp = nowMs - violationStartedAtMs
        if (!hasOverlayPermission || elapsedInBlockedApp >= graceWindowMs || violationCount >= 3) {
            return BotanicalTransitionResult.WitherPlant(
                packageName = pkg,
                reason = "Opened distracting app while your plant was growing."
            )
        }

        return BotanicalTransitionResult.ShowShieldWarning(packageName = pkg)
    }
}

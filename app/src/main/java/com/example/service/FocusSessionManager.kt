package com.example.service

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.example.data.FocusRepository
import com.example.data.local.FocusTagEntity
import com.example.data.model.SessionPhase
import com.example.data.model.SoundscapeId
import com.example.data.model.TimerMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CompletedSessionOutcome(
    val status: String, // COMPLETED, WITHERED
    val speciesId: String,
    val actualSeconds: Int,
    val coinsEarned: Int,
    val tagName: String,
    val reason: String? = null
)

data class BlockedAppAlert(
    val appLabel: String,
    val packageName: String,
    val triggeredAtMs: Long
)

data class ActiveTimerState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isStrictSession: Boolean = false,
    val growthState: BotanicalGrowthState = BotanicalGrowthState.IDLE,
    val mode: TimerMode = TimerMode.POMODORO,
    val phase: SessionPhase = SessionPhase.FOCUS,
    val plannedSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val pomodoroCycle: Int = 1,
    val speciesId: String = "emerald_oak",
    val activeTag: FocusTagEntity = FocusTagEntity("tag_coding", null, "Coding", "#16A34A", true),
    val soundscapeId: SoundscapeId = SoundscapeId.RAIN,
    val soundPlaying: Boolean = false,
    val startedAt: Long = 0L,
    val sessionId: String = "",
    val lastBlockedAppName: String? = null,
    val blockedAppAlert: BlockedAppAlert? = null,
    val lastOutcome: CompletedSessionOutcome? = null
) {
    val canExitEarly: Boolean
        get() = !(isRunning && isStrictSession && phase == SessionPhase.FOCUS)

    val remainingSeconds: Int
        get() = if (mode == TimerMode.STOPWATCH) elapsedSeconds else (plannedSeconds - elapsedSeconds).coerceAtLeast(0)

    val progress: Float
        get() = when (mode) {
            TimerMode.STOPWATCH -> ((elapsedSeconds % 1800) / 1800f).coerceIn(0.05f, 1f)
            else -> if (plannedSeconds > 0) (elapsedSeconds.toFloat() / plannedSeconds).coerceIn(0f, 1f) else 0f
        }
}

class FocusSessionManager(
    private val context: Context,
    private val repository: FocusRepository,
    private val elapsedRealtimeProvider: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val growthEngine = BotanicalGrowthEngine()

    private val _state = MutableStateFlow(ActiveTimerState())
    val state: StateFlow<ActiveTimerState> = _state.asStateFlow()

    @Volatile
    private var anchorElapsedRealtimeMs: Long = 0L

    @Volatile
    private var accumulatedActiveMs: Long = 0L

    @Volatile
    private var isCompletingSession: Boolean = false

    fun startSession(
        mode: TimerMode,
        plannedSeconds: Int,
        speciesId: String,
        tag: FocusTagEntity,
        soundscapeId: SoundscapeId,
        isStrictSession: Boolean = false
    ) {
        val nowWall = System.currentTimeMillis()
        isCompletingSession = false
        accumulatedActiveMs = 0L
        anchorElapsedRealtimeMs = elapsedRealtimeProvider()
        growthEngine.reset()
        _state.value = ActiveTimerState(
            isRunning = true,
            isPaused = false,
            isStrictSession = isStrictSession,
            growthState = BotanicalGrowthState.PLANT_GROWING,
            mode = mode,
            phase = SessionPhase.FOCUS,
            plannedSeconds = plannedSeconds,
            elapsedSeconds = 0,
            pomodoroCycle = 1,
            speciesId = speciesId,
            activeTag = tag,
            soundscapeId = soundscapeId,
            soundPlaying = soundscapeId != SoundscapeId.NONE,
            startedAt = nowWall,
            sessionId = "sess_$nowWall",
            lastBlockedAppName = null,
            blockedAppAlert = null,
            lastOutcome = null
        )
        startForegroundService()
    }

    fun togglePause() {
        val nowRealtime = elapsedRealtimeProvider()
        _state.update { current ->
            if (!current.isRunning) {
                current
            } else if (!current.isPaused) {
                accumulatedActiveMs += (nowRealtime - anchorElapsedRealtimeMs).coerceAtLeast(0L)
                val syncedSeconds = (accumulatedActiveMs / 1000L).toInt()
                current.copy(isPaused = true, elapsedSeconds = syncedSeconds)
            } else {
                anchorElapsedRealtimeMs = nowRealtime
                current.copy(isPaused = false)
            }
        }
        sendServiceAction(FocusForegroundService.ACTION_SYNC_AUDIO)
    }

    fun toggleSound(soundId: SoundscapeId) {
        _state.update { current ->
            val playing = soundId != SoundscapeId.NONE
            current.copy(soundscapeId = soundId, soundPlaying = playing)
        }
        if (_state.value.isRunning) {
            sendServiceAction(FocusForegroundService.ACTION_SYNC_AUDIO)
        }
    }

    fun tickOneSecond() {
        syncFromClock()
    }

    /**
     * Computes elapsed focus seconds from monotonic elapsedRealtime so backgrounding
     * into unblocked productive apps never pauses or stalls the timer.
     */
    fun syncFromClock() {
        val current = _state.value
        if (!current.isRunning || current.isPaused || isCompletingSession) return

        val nextElapsed = computeActiveElapsedSeconds(
            accumulatedActiveMs = accumulatedActiveMs,
            anchorElapsedRealtimeMs = anchorElapsedRealtimeMs,
            nowElapsedRealtimeMs = elapsedRealtimeProvider(),
            floorSeconds = current.elapsedSeconds
        )

        if (current.mode != TimerMode.STOPWATCH && nextElapsed >= current.plannedSeconds) {
            isCompletingSession = true
            val finalElapsed = current.plannedSeconds
            if (current.mode == TimerMode.POMODORO && current.phase == SessionPhase.FOCUS) {
                completeFocusAndOptionallyBreak(current, finalElapsed)
            } else if (current.mode == TimerMode.POMODORO && current.phase == SessionPhase.BREAK) {
                growthEngine.reset()
                accumulatedActiveMs = 0L
                _state.update {
                    it.copy(
                        isRunning = false,
                        isPaused = false,
                        isStrictSession = false,
                        growthState = BotanicalGrowthState.IDLE,
                        phase = SessionPhase.FOCUS,
                        elapsedSeconds = 0,
                        soundPlaying = false,
                        blockedAppAlert = null
                    )
                }
                isCompletingSession = false
                stopForegroundService()
            } else {
                finishSession(current, "COMPLETED", BotanicalGrowthState.PLANT_MATURED, finalElapsed, reason = null)
            }
        } else if (nextElapsed != current.elapsedSeconds) {
            _state.update { it.copy(elapsedSeconds = nextElapsed) }
        }
    }

    private fun completeFocusAndOptionallyBreak(current: ActiveTimerState, actualSeconds: Int) {
        scope.launch {
            val coins = repository.recordSession(
                mode = current.mode.name,
                plannedSeconds = current.plannedSeconds,
                actualSeconds = actualSeconds,
                status = "COMPLETED",
                speciesId = current.speciesId,
                tag = current.activeTag,
                startedAt = current.startedAt,
                endedAt = System.currentTimeMillis()
            )
            accumulatedActiveMs = 0L
            isCompletingSession = false
            _state.update {
                it.copy(
                    isRunning = false,
                    isPaused = false,
                    isStrictSession = false,
                    growthState = BotanicalGrowthState.PLANT_MATURED,
                    elapsedSeconds = actualSeconds,
                    soundPlaying = false,
                    blockedAppAlert = null,
                    lastOutcome = CompletedSessionOutcome(
                        status = "COMPLETED",
                        speciesId = current.speciesId,
                        actualSeconds = actualSeconds,
                        coinsEarned = coins,
                        tagName = current.activeTag.name
                    )
                )
            }
            stopForegroundService()
        }
    }

    fun startPomodoroBreak(breakMinutes: Int) {
        val current = _state.value
        isCompletingSession = false
        accumulatedActiveMs = 0L
        anchorElapsedRealtimeMs = elapsedRealtimeProvider()
        growthEngine.reset()
        _state.value = current.copy(
            isRunning = true,
            isPaused = false,
            isStrictSession = false,
            growthState = BotanicalGrowthState.IDLE,
            mode = TimerMode.POMODORO,
            phase = SessionPhase.BREAK,
            plannedSeconds = breakMinutes * 60,
            elapsedSeconds = 0,
            soundPlaying = false,
            blockedAppAlert = null,
            lastOutcome = null
        )
        startForegroundService()
    }

    fun finishStopwatchSession() {
        val current = _state.value
        if (!current.isRunning || current.mode != TimerMode.STOPWATCH || isCompletingSession) return
        syncFromClock()
        val updated = _state.value
        if (!updated.isRunning) return
        isCompletingSession = true
        val isComplete = updated.elapsedSeconds >= 60
        val status = if (isComplete) "COMPLETED" else "WITHERED"
        val growth = if (isComplete) BotanicalGrowthState.PLANT_MATURED else BotanicalGrowthState.PLANT_WITHERED
        val reason = if (!isComplete) "Stopwatch sessions under 1 minute wither." else null
        finishSession(updated, status, growth, updated.elapsedSeconds, reason)
    }

    fun abandonWithWither(reason: String = "You ended the session early before your plant matured.") {
        val current = _state.value
        if (!current.isRunning || isCompletingSession) return
        // Strict Deep Work Session lock: prevent exiting focus session early.
        if (current.isStrictSession && current.phase == SessionPhase.FOCUS) return

        if (current.phase == SessionPhase.BREAK) {
            accumulatedActiveMs = 0L
            _state.update {
                it.copy(
                    isRunning = false,
                    isStrictSession = false,
                    growthState = BotanicalGrowthState.IDLE,
                    phase = SessionPhase.FOCUS,
                    elapsedSeconds = 0,
                    blockedAppAlert = null
                )
            }
            stopForegroundService()
            return
        }
        syncFromClock()
        val latest = _state.value
        if (!latest.isRunning) return
        isCompletingSession = true
        finishSession(latest, "WITHERED", BotanicalGrowthState.PLANT_WITHERED, latest.elapsedSeconds, reason)
    }

    private fun finishSession(
        current: ActiveTimerState,
        status: String,
        newGrowthState: BotanicalGrowthState,
        actualSeconds: Int,
        reason: String?
    ) {
        scope.launch {
            val coins = repository.recordSession(
                mode = current.mode.name,
                plannedSeconds = current.plannedSeconds,
                actualSeconds = actualSeconds,
                status = status,
                speciesId = current.speciesId,
                tag = current.activeTag,
                startedAt = current.startedAt,
                endedAt = System.currentTimeMillis()
            )
            accumulatedActiveMs = 0L
            isCompletingSession = false
            _state.update {
                it.copy(
                    isRunning = false,
                    isPaused = false,
                    isStrictSession = false,
                    growthState = newGrowthState,
                    elapsedSeconds = actualSeconds,
                    soundPlaying = false,
                    blockedAppAlert = null,
                    lastOutcome = CompletedSessionOutcome(
                        status = status,
                        speciesId = current.speciesId,
                        actualSeconds = actualSeconds,
                        coinsEarned = coins,
                        tagName = current.activeTag.name,
                        reason = reason
                    )
                )
            }
            stopForegroundService()
        }
    }

    fun recordBlockedAppDetection(appLabel: String) {
        _state.update { it.copy(lastBlockedAppName = appLabel) }
    }

    fun notifyBlockedAppIntercepted(appLabel: String, packageName: String) {
        _state.update {
            it.copy(
                lastBlockedAppName = appLabel,
                blockedAppAlert = BlockedAppAlert(
                    appLabel = appLabel,
                    packageName = packageName,
                    triggeredAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    fun dismissBlockedAppAlert() {
        _state.update { it.copy(blockedAppAlert = null) }
    }

    fun dismissOutcome() {
        growthEngine.reset()
        accumulatedActiveMs = 0L
        isCompletingSession = false
        _state.update {
            it.copy(
                lastOutcome = null,
                elapsedSeconds = 0,
                isStrictSession = false,
                blockedAppAlert = null,
                growthState = BotanicalGrowthState.IDLE
            )
        }
    }

    private fun startForegroundService() {
        runCatching {
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                action = FocusForegroundService.ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    private fun sendServiceAction(action: String) {
        runCatching {
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                this.action = action
            }
            context.startService(intent)
        }
    }

    private fun stopForegroundService() {
        runCatching {
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                action = FocusForegroundService.ACTION_STOP
            }
            context.startService(intent)
        }
    }
}

internal fun computeActiveElapsedSeconds(
    accumulatedActiveMs: Long,
    anchorElapsedRealtimeMs: Long,
    nowElapsedRealtimeMs: Long,
    floorSeconds: Int
): Int {
    val activeDeltaMs = (nowElapsedRealtimeMs - anchorElapsedRealtimeMs).coerceAtLeast(0L)
    val totalActiveMs = accumulatedActiveMs.coerceAtLeast(0L) + activeDeltaMs
    return (totalActiveMs / 1000L).toInt().coerceAtLeast(floorSeconds)
}

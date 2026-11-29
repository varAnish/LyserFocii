package com.example.service

import android.content.Context
import android.content.Intent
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

data class ActiveTimerState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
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
    val lastOutcome: CompletedSessionOutcome? = null
) {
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
    private val repository: FocusRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val growthEngine = BotanicalGrowthEngine()

    private val _state = MutableStateFlow(ActiveTimerState())
    val state: StateFlow<ActiveTimerState> = _state.asStateFlow()

    fun startSession(
        mode: TimerMode,
        plannedSeconds: Int,
        speciesId: String,
        tag: FocusTagEntity,
        soundscapeId: SoundscapeId
    ) {
        val now = System.currentTimeMillis()
        growthEngine.reset()
        _state.value = ActiveTimerState(
            isRunning = true,
            isPaused = false,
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
            startedAt = now,
            sessionId = "sess_$now",
            lastBlockedAppName = null,
            lastOutcome = null
        )
        startForegroundService()
    }

    fun togglePause() {
        _state.update { current ->
            if (!current.isRunning) current else current.copy(isPaused = !current.isPaused)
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
        val current = _state.value
        if (!current.isRunning || current.isPaused) return

        val nextElapsed = current.elapsedSeconds + 1
        if (current.mode != TimerMode.STOPWATCH && nextElapsed >= current.plannedSeconds) {
            if (current.mode == TimerMode.POMODORO && current.phase == SessionPhase.FOCUS) {
                completeFocusAndOptionallyBreak(current, nextElapsed)
            } else if (current.mode == TimerMode.POMODORO && current.phase == SessionPhase.BREAK) {
                growthEngine.reset()
                _state.update {
                    it.copy(
                        isRunning = false,
                        isPaused = false,
                        growthState = BotanicalGrowthState.IDLE,
                        phase = SessionPhase.FOCUS,
                        elapsedSeconds = 0,
                        soundPlaying = false
                    )
                }
                stopForegroundService()
            } else {
                finishSession(current, "COMPLETED", BotanicalGrowthState.PLANT_MATURED, nextElapsed, reason = null)
            }
        } else {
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
            _state.update {
                it.copy(
                    isRunning = false,
                    isPaused = false,
                    growthState = BotanicalGrowthState.PLANT_MATURED,
                    elapsedSeconds = actualSeconds,
                    soundPlaying = false,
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
        growthEngine.reset()
        _state.value = current.copy(
            isRunning = true,
            isPaused = false,
            growthState = BotanicalGrowthState.IDLE,
            mode = TimerMode.POMODORO,
            phase = SessionPhase.BREAK,
            plannedSeconds = breakMinutes * 60,
            elapsedSeconds = 0,
            soundPlaying = false,
            lastOutcome = null
        )
        startForegroundService()
    }

    fun finishStopwatchSession() {
        val current = _state.value
        if (!current.isRunning || current.mode != TimerMode.STOPWATCH) return
        val isComplete = current.elapsedSeconds >= 60
        val status = if (isComplete) "COMPLETED" else "WITHERED"
        val growth = if (isComplete) BotanicalGrowthState.PLANT_MATURED else BotanicalGrowthState.PLANT_WITHERED
        val reason = if (!isComplete) "Stopwatch sessions under 1 minute wither." else null
        finishSession(current, status, growth, current.elapsedSeconds, reason)
    }

    fun abandonWithWither(reason: String = "You ended the session early before your plant matured.") {
        val current = _state.value
        if (!current.isRunning) return
        if (current.phase == SessionPhase.BREAK) {
            _state.update {
                it.copy(
                    isRunning = false,
                    growthState = BotanicalGrowthState.IDLE,
                    phase = SessionPhase.FOCUS,
                    elapsedSeconds = 0
                )
            }
            stopForegroundService()
            return
        }
        finishSession(current, "WITHERED", BotanicalGrowthState.PLANT_WITHERED, current.elapsedSeconds, reason)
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
            _state.update {
                it.copy(
                    isRunning = false,
                    isPaused = false,
                    growthState = newGrowthState,
                    elapsedSeconds = actualSeconds,
                    soundPlaying = false,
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

    fun dismissOutcome() {
        growthEngine.reset()
        _state.update {
            it.copy(
                lastOutcome = null,
                elapsedSeconds = 0,
                growthState = BotanicalGrowthState.IDLE
            )
        }
    }

    private fun startForegroundService() {
        val intent = Intent(context, FocusForegroundService::class.java).apply {
            action = FocusForegroundService.ACTION_START
        }
        ContextCompat.startForegroundService(context, intent)
    }

    private fun sendServiceAction(action: String) {
        val intent = Intent(context, FocusForegroundService::class.java).apply {
            this.action = action
        }
        runCatching { context.startService(intent) }
    }

    private fun stopForegroundService() {
        val intent = Intent(context, FocusForegroundService::class.java).apply {
            action = FocusForegroundService.ACTION_STOP
        }
        runCatching { context.startService(intent) }
    }
}

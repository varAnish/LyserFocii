package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundscapeEngine
import com.example.data.DailyGiftClaimResult
import com.example.data.FocusRepository
import com.example.data.local.AppPreferences
import com.example.data.local.FocusTagEntity
import com.example.data.model.SoundscapeId
import com.example.data.model.TimerMode
import com.example.service.ActiveTimerState
import com.example.service.FocusSessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FocusUiState(
    val timerState: ActiveTimerState = ActiveTimerState(),
    val preferences: AppPreferences = AppPreferences(),
    val tags: List<FocusTagEntity> = emptyList(),
    val selectedTagId: String = "tag_coding",
    val selectedMode: TimerMode = TimerMode.POMODORO,
    val unlockedSpeciesIds: Set<String> = setOf("emerald_oak"),
    val unlockedSoundIds: Set<String> = setOf("none", "rain", "white_noise"),
    val blockedAppCount: Int = 0,
    val canClaimDailyGift: Boolean = false,
    val dailyGiftMessage: String? = null,
    val claimedDailyGift: DailyGiftClaimResult.Claimed? = null
)

class FocusViewModel(
    private val repository: FocusRepository,
    private val sessionManager: FocusSessionManager,
    private val soundscapeEngine: SoundscapeEngine
) : ViewModel() {

    private val selectedMode = MutableStateFlow(TimerMode.POMODORO)
    private val selectedTagId = MutableStateFlow("tag_coding")
    private val dailyGiftMessage = MutableStateFlow<String?>(null)
    private val claimedDailyGift = MutableStateFlow<DailyGiftClaimResult.Claimed?>(null)

    val uiState: StateFlow<FocusUiState> = combine(
        sessionManager.state,
        repository.preferencesFlow,
        repository.tagsFlow,
        repository.unlockedItemsFlow,
        repository.blockedAppsFlow,
        selectedMode,
        selectedTagId,
        dailyGiftMessage,
        claimedDailyGift
    ) { values ->
        val timer = values[0] as ActiveTimerState
        val prefs = values[1] as AppPreferences
        @Suppress("UNCHECKED_CAST")
        val tags = values[2] as List<FocusTagEntity>
        @Suppress("UNCHECKED_CAST")
        val unlocks = values[3] as List<com.example.data.local.UnlockedItemEntity>
        @Suppress("UNCHECKED_CAST")
        val apps = values[4] as List<com.example.data.local.BlockedAppEntity>
        val mode = values[5] as TimerMode
        val tagId = values[6] as String
        val giftMsg = values[7] as String?
        val giftClaimed = values[8] as DailyGiftClaimResult.Claimed?

        val resolvedTagId = if (tags.any { it.id == tagId }) tagId else tags.firstOrNull()?.id ?: "tag_coding"
        FocusUiState(
            timerState = timer,
            preferences = prefs,
            tags = tags,
            selectedTagId = resolvedTagId,
            selectedMode = mode,
            unlockedSpeciesIds = unlocks.filter { it.itemType == "SPECIES" }.map { it.itemId }.toSet() + "emerald_oak",
            unlockedSoundIds = unlocks.filter { it.itemType == "SOUND" }.map { it.itemId }.toSet() +
                setOf("none", "rain", "white_noise"),
            blockedAppCount = apps.count { it.isBlocked },
            canClaimDailyGift = prefs.lastDailyGiftDayIndex != repository.currentLocalDayIndex(),
            dailyGiftMessage = giftMsg,
            claimedDailyGift = giftClaimed
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FocusUiState()
    )

    fun selectMode(mode: TimerMode) {
        selectedMode.value = mode
    }

    fun selectTag(tagId: String) {
        selectedTagId.value = tagId
    }

    fun selectSpecies(speciesId: String) {
        viewModelScope.launch { repository.selectSpecies(speciesId) }
    }

    fun selectSoundscape(soundId: SoundscapeId) {
        viewModelScope.launch {
            repository.selectSound(soundId.id)
            sessionManager.toggleSound(soundId)
        }
    }

    fun updateSoundVolume(volume: Float) {
        soundscapeEngine.setVolume(volume)
        viewModelScope.launch { repository.setSoundVolume(volume) }
    }

    fun updatePomodoroWorkMinutes(minutes: Int) {
        val breakMin = uiState.value.preferences.pomodoroBreakMin
        viewModelScope.launch { repository.setPomodoroDurations(minutes, breakMin) }
    }

    fun updatePomodoroBreakMinutes(minutes: Int) {
        val workMin = uiState.value.preferences.pomodoroWorkMin
        viewModelScope.launch { repository.setPomodoroDurations(workMin, minutes) }
    }

    fun updateDeepWorkMinutes(minutes: Int) {
        viewModelScope.launch { repository.setDeepWorkDuration(minutes) }
    }

    fun setStrictDeepWorkSession(enabled: Boolean) {
        viewModelScope.launch { repository.setStrictDeepWorkSession(enabled) }
    }

    fun createTag(name: String, colorHex: String) {
        viewModelScope.launch { repository.createCustomTag(name, colorHex) }
    }

    fun deleteTag(tagId: String) {
        viewModelScope.launch { repository.deleteTag(tagId) }
    }

    fun startFocusSession() {
        val current = uiState.value
        val activeTag = current.tags.firstOrNull { it.id == current.selectedTagId }
            ?: FocusTagEntity("tag_coding", null, "Coding", "#16A34A", true)
        val plannedSeconds = when (current.selectedMode) {
            TimerMode.POMODORO -> current.preferences.pomodoroWorkMin * 60
            TimerMode.DEEP_WORK -> current.preferences.deepWorkMin * 60
            TimerMode.STOPWATCH -> 0
        }
        val strictSession = current.selectedMode == TimerMode.DEEP_WORK && current.preferences.strictDeepWorkSession
        sessionManager.startSession(
            mode = current.selectedMode,
            plannedSeconds = plannedSeconds,
            speciesId = current.preferences.activeSpeciesId,
            tag = activeTag,
            soundscapeId = SoundscapeId.fromId(current.preferences.activeSoundId),
            isStrictSession = strictSession
        )
    }

    fun togglePause() = sessionManager.togglePause()

    fun syncTimerFromClock() = sessionManager.syncFromClock()

    fun finishStopwatch() = sessionManager.finishStopwatchSession()

    fun abandonSession() = sessionManager.abandonWithWither()

    fun dismissBlockedAppAlert() = sessionManager.dismissBlockedAppAlert()

    fun startBreak() {
        sessionManager.dismissOutcome()
        sessionManager.startPomodoroBreak(uiState.value.preferences.pomodoroBreakMin)
    }

    fun dismissOutcome() = sessionManager.dismissOutcome()

    fun claimDailyGift() {
        viewModelScope.launch {
            when (val res = repository.claimDailyGift()) {
                is DailyGiftClaimResult.Claimed -> claimedDailyGift.value = res
                is DailyGiftClaimResult.AlreadyClaimed -> dailyGiftMessage.value = res.message
            }
        }
    }

    fun dismissDailyGiftMessage() {
        dailyGiftMessage.value = null
    }

    fun dismissClaimedDailyGift() {
        claimedDailyGift.value = null
    }

    class Factory(
        private val repository: FocusRepository,
        private val sessionManager: FocusSessionManager,
        private val soundscapeEngine: SoundscapeEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            FocusViewModel(repository, sessionManager, soundscapeEngine) as T
    }
}

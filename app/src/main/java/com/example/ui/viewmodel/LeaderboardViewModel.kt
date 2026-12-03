package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.FocusRepository
import com.example.data.local.AppPreferences
import com.example.data.local.FocusSessionEntity
import com.example.data.local.StudyGroupMemberEntity
import com.example.data.model.SeasonHelper
import com.example.data.remote.HallOfFameWinnerDto
import com.example.data.remote.LeaderboardEntryDto
import com.example.data.remote.PublicUserProfileDto
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RankedScholar(
    val rank: Int,
    val userId: String,
    val username: String,
    val avatarData: String? = null,
    val avatarPath: String? = null,
    val activeFrameId: String = "none",
    val totalFocusMinutes: Int = 0,
    val activeSpeciesId: String = "emerald_oak",
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val recentFocusStream: String = "",
    val isCurrentUser: Boolean = false
)

data class LeaderboardUiState(
    val preferences: AppPreferences = AppPreferences(),
    val seasonId: String = SeasonHelper.currentSeasonId(),
    val seasonLabel: String = SeasonHelper.currentSeasonLabel(),
    val daysRemainingInSeason: Int = SeasonHelper.daysRemainingInSeason(),
    val rankedScholars: List<RankedScholar> = emptyList(),
    val hallOfFameWinners: List<HallOfFameWinnerDto> = emptyList(),
    val currentUserRank: Int? = null,
    val currentUserMinutes: Int = 0,
    val isRefreshing: Boolean = false,
    val statusMessage: String? = null,
    val hallOfFameMessage: String? = null,
    val isError: Boolean = false,
    val needsSqlSetup: Boolean = false,
    val selectedScholarProfile: PublicUserProfileDto? = null,
    val selectedScholarFallbackName: String? = null,
    val isProfileLoading: Boolean = false
)

class LeaderboardViewModel(
    private val repository: FocusRepository
) : ViewModel() {

    private val remoteEntries = MutableStateFlow<List<LeaderboardEntryDto>>(emptyList())
    private val hallOfFame = MutableStateFlow<List<HallOfFameWinnerDto>>(emptyList())
    private val isRefreshing = MutableStateFlow(false)
    private val statusMsg = MutableStateFlow<Triple<String, Boolean, Boolean>?>(null)
    private val hallOfFameMsg = MutableStateFlow<String?>(null)
    private val selectedProfile = MutableStateFlow<PublicUserProfileDto?>(null)
    private val selectedFallbackName = MutableStateFlow<String?>(null)
    private val isProfileLoading = MutableStateFlow(false)

    val uiState: StateFlow<LeaderboardUiState> = combine(
        repository.preferencesFlow,
        repository.sessionsFlow,
        repository.groupMembersFlow,
        remoteEntries,
        hallOfFame,
        isRefreshing,
        statusMsg,
        hallOfFameMsg,
        selectedProfile,
        selectedFallbackName,
        isProfileLoading
    ) { values ->
        val prefs = values[0] as AppPreferences
        @Suppress("UNCHECKED_CAST")
        val sessions = values[1] as List<FocusSessionEntity>
        @Suppress("UNCHECKED_CAST")
        val groupMembers = values[2] as List<StudyGroupMemberEntity>
        @Suppress("UNCHECKED_CAST")
        val remote = values[3] as List<LeaderboardEntryDto>
        @Suppress("UNCHECKED_CAST")
        val winners = values[4] as List<HallOfFameWinnerDto>
        val refreshing = values[5] as Boolean
        @Suppress("UNCHECKED_CAST")
        val msg = values[6] as Triple<String, Boolean, Boolean>?
        val hofMessage = values[7] as String?
        val pubProfile = values[8] as PublicUserProfileDto?
        val fallbackName = values[9] as String?
        val loadingProf = values[10] as Boolean

        val quarterInfo = SeasonHelper.currentQuarterInfo()
        val completedSessions = sessions.filter { it.status == "COMPLETED" }
        val localSeasonMinutes = completedSessions
            .filter { it.startedAt >= quarterInfo.startMs }
            .sumOf { it.actualSeconds } / 60
        val selfStreaks = FocusStreakCalculator.calculateStreaks(
            completedSessions = completedSessions,
            dailyGoalMinutes = prefs.dailyFocusGoalMinutes
        )
        val selfStream = completedSessions
            .take(4)
            .joinToString(" • ") { s -> "${s.tagName} ${(s.actualSeconds / 60).coerceAtLeast(1)}m" }

        val mergedMap = linkedMapOf<String, RankedScholar>()

        // 1. Seed from 3-month seasonal cloud leaderboard RPC
        remote.forEach { dto ->
            val cleanName = dto.username.trim().ifEmpty { "Scholar" }
            val seasonScore = if (dto.seasonId == quarterInfo.seasonId || dto.seasonId.isBlank()) {
                maxOf(dto.seasonFocusMinutes, dto.totalFocusMinutes).coerceAtLeast(0)
            } else {
                0
            }
            mergedMap[dto.userId] = RankedScholar(
                rank = 0,
                userId = dto.userId,
                username = cleanName,
                avatarData = dto.avatarData,
                activeFrameId = dto.activeFrameId.ifBlank { "none" },
                totalFocusMinutes = seasonScore,
                activeSpeciesId = dto.activeSpeciesId.ifBlank { "emerald_oak" },
                currentStreakDays = dto.currentStreakDays,
                longestStreakDays = dto.longestStreakDays,
                recentFocusStream = dto.recentFocusStream,
                isCurrentUser = dto.userId == prefs.supabaseUserId
            )
        }

        // 2. Fallback: include cached group members if cloud RPC hasn't loaded them yet
        groupMembers.forEach { member ->
            val existing = mergedMap[member.userId]
            val cleanName = member.username.trim().ifEmpty { existing?.username ?: "Scholar" }
            if (existing == null) {
                mergedMap[member.userId] = RankedScholar(
                    rank = 0,
                    userId = member.userId,
                    username = cleanName,
                    avatarData = member.avatarData,
                    totalFocusMinutes = 0,
                    isCurrentUser = member.userId == prefs.supabaseUserId
                )
            }
        }

        // 3. Always ensure current user reflects live current-quarter local focus time, streak & stream
        val myId = prefs.supabaseUserId ?: "local_current_user"
        val myUsername = prefs.username?.trim()?.takeIf { it.isNotEmpty() } ?: "You"
        val existingSelf = mergedMap[myId]
        mergedMap[myId] = RankedScholar(
            rank = 0,
            userId = myId,
            username = myUsername,
            avatarData = prefs.avatarBase64 ?: existingSelf?.avatarData,
            avatarPath = prefs.avatarPath,
            activeFrameId = prefs.activeFrameId,
            totalFocusMinutes = maxOf(localSeasonMinutes, existingSelf?.totalFocusMinutes ?: 0),
            activeSpeciesId = prefs.activeSpeciesId.ifBlank { existingSelf?.activeSpeciesId ?: "emerald_oak" },
            currentStreakDays = maxOf(selfStreaks.currentStreakDays, existingSelf?.currentStreakDays ?: 0),
            longestStreakDays = maxOf(selfStreaks.longestStreakDays, existingSelf?.longestStreakDays ?: 0),
            recentFocusStream = selfStream.ifBlank { existingSelf?.recentFocusStream.orEmpty() },
            isCurrentUser = true
        )

        val sorted = mergedMap.values
            .sortedWith(
                compareByDescending<RankedScholar> { it.totalFocusMinutes }
                    .thenByDescending { it.isCurrentUser }
                    .thenBy { it.username.lowercase() }
            )
            .mapIndexed { index, scholar -> scholar.copy(rank = index + 1) }

        val selfRanked = sorted.firstOrNull { it.isCurrentUser }

        LeaderboardUiState(
            preferences = prefs,
            seasonId = quarterInfo.seasonId,
            seasonLabel = quarterInfo.seasonLabel,
            daysRemainingInSeason = quarterInfo.daysRemaining,
            rankedScholars = sorted,
            hallOfFameWinners = winners,
            currentUserRank = selfRanked?.rank,
            currentUserMinutes = selfRanked?.totalFocusMinutes ?: localSeasonMinutes,
            isRefreshing = refreshing,
            statusMessage = msg?.first,
            hallOfFameMessage = hofMessage,
            isError = msg?.second ?: false,
            needsSqlSetup = msg?.third ?: false,
            selectedScholarProfile = pubProfile,
            selectedScholarFallbackName = fallbackName,
            isProfileLoading = loadingProf
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LeaderboardUiState()
    )

    fun refreshLeaderboard() {
        viewModelScope.launch {
            isRefreshing.value = true
            val lbDeferred = async { repository.fetchLeaderboard(limit = 50) }
            val hofDeferred = async { repository.fetchHallOfFame(limit = 60) }
            val lbResult = lbDeferred.await()
            val hofResult = hofDeferred.await()

            if (lbResult.entries.isNotEmpty()) {
                remoteEntries.value = lbResult.entries
            }
            if (lbResult.message.isNotBlank()) {
                statusMsg.value = Triple(lbResult.message, lbResult.isError, lbResult.needsSqlSetup)
            }
            hallOfFame.value = hofResult.winners
            if (hofResult.message.isNotBlank()) {
                hallOfFameMsg.value = hofResult.message
            }
            isRefreshing.value = false
        }
    }

    fun openScholarProfile(scholar: RankedScholar) {
        selectedFallbackName.value = scholar.username
        // Pre-populate immediately from ranked row while refreshing latest profile from cloud
        selectedProfile.value = PublicUserProfileDto(
            userId = scholar.userId,
            username = scholar.username,
            avatarData = scholar.avatarData,
            activeSpeciesId = scholar.activeSpeciesId,
            activeFrameId = scholar.activeFrameId,
            totalFocusMinutes = scholar.totalFocusMinutes,
            seasonFocusMinutes = scholar.totalFocusMinutes,
            currentStreakDays = scholar.currentStreakDays,
            longestStreakDays = scholar.longestStreakDays,
            recentFocusStream = scholar.recentFocusStream
        )
        isProfileLoading.value = true
        viewModelScope.launch {
            val remote = repository.fetchPublicUserProfile(
                if (scholar.isCurrentUser) (uiState.value.preferences.supabaseUserId ?: "local") else scholar.userId
            )
            if (remote != null) {
                selectedProfile.value = remote
            }
            isProfileLoading.value = false
        }
    }

    fun dismissScholarProfile() {
        selectedFallbackName.value = null
        selectedProfile.value = null
        isProfileLoading.value = false
    }

    class Factory(private val repository: FocusRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LeaderboardViewModel(repository) as T
    }
}

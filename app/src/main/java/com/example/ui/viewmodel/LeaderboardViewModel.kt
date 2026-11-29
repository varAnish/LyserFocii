package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.FocusRepository
import com.example.data.local.AppPreferences
import com.example.data.local.FocusSessionEntity
import com.example.data.local.StudyGroupMemberEntity
import com.example.data.remote.LeaderboardEntryDto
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
    val totalFocusMinutes: Int = 0,
    val activeSpeciesId: String = "emerald_oak",
    val isCurrentUser: Boolean = false
)

data class LeaderboardUiState(
    val preferences: AppPreferences = AppPreferences(),
    val rankedScholars: List<RankedScholar> = emptyList(),
    val currentUserRank: Int? = null,
    val currentUserMinutes: Int = 0,
    val isRefreshing: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val needsSqlSetup: Boolean = false
)

class LeaderboardViewModel(
    private val repository: FocusRepository
) : ViewModel() {

    private val remoteEntries = MutableStateFlow<List<LeaderboardEntryDto>>(emptyList())
    private val isRefreshing = MutableStateFlow(false)
    private val statusMsg = MutableStateFlow<Triple<String, Boolean, Boolean>?>(null)

    val uiState: StateFlow<LeaderboardUiState> = combine(
        repository.preferencesFlow,
        repository.sessionsFlow,
        repository.groupMembersFlow,
        remoteEntries,
        isRefreshing,
        statusMsg
    ) { values ->
        val prefs = values[0] as AppPreferences
        @Suppress("UNCHECKED_CAST")
        val sessions = values[1] as List<FocusSessionEntity>
        @Suppress("UNCHECKED_CAST")
        val groupMembers = values[2] as List<StudyGroupMemberEntity>
        @Suppress("UNCHECKED_CAST")
        val remote = values[3] as List<LeaderboardEntryDto>
        val refreshing = values[4] as Boolean
        @Suppress("UNCHECKED_CAST")
        val msg = values[5] as Triple<String, Boolean, Boolean>?

        val localMinutes = sessions
            .filter { it.status == "COMPLETED" }
            .sumOf { it.actualSeconds } / 60

        val mergedMap = linkedMapOf<String, RankedScholar>()

        // 1. Seed from global cloud leaderboard RPC
        remote.forEach { dto ->
            val cleanName = dto.username.trim().ifEmpty { "Scholar" }
            mergedMap[dto.userId] = RankedScholar(
                rank = 0,
                userId = dto.userId,
                username = cleanName,
                avatarData = dto.avatarData,
                totalFocusMinutes = dto.totalFocusMinutes.coerceAtLeast(0),
                activeSpeciesId = dto.activeSpeciesId.ifBlank { "emerald_oak" },
                isCurrentUser = dto.userId == prefs.supabaseUserId
            )
        }

        // 2. Merge cached study group members if not already loaded or if member record has higher minutes
        groupMembers.forEach { member ->
            val existing = mergedMap[member.userId]
            val cleanName = member.username.trim().ifEmpty { existing?.username ?: "Scholar" }
            if (existing == null) {
                mergedMap[member.userId] = RankedScholar(
                    rank = 0,
                    userId = member.userId,
                    username = cleanName,
                    avatarData = member.avatarData,
                    totalFocusMinutes = member.focusMinutes.coerceAtLeast(0),
                    isCurrentUser = member.userId == prefs.supabaseUserId
                )
            } else if (member.focusMinutes > existing.totalFocusMinutes) {
                mergedMap[member.userId] = existing.copy(
                    totalFocusMinutes = member.focusMinutes,
                    avatarData = existing.avatarData ?: member.avatarData
                )
            }
        }

        // 3. Always ensure current user reflects live local study time & latest avatar/username
        val myId = prefs.supabaseUserId ?: "local_current_user"
        val myUsername = prefs.username?.trim()?.takeIf { it.isNotEmpty() } ?: "You"
        val existingSelf = mergedMap[myId]
        mergedMap[myId] = RankedScholar(
            rank = 0,
            userId = myId,
            username = myUsername,
            avatarData = prefs.avatarBase64 ?: existingSelf?.avatarData,
            avatarPath = prefs.avatarPath,
            totalFocusMinutes = maxOf(localMinutes, existingSelf?.totalFocusMinutes ?: 0),
            activeSpeciesId = prefs.activeSpeciesId.ifBlank { existingSelf?.activeSpeciesId ?: "emerald_oak" },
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
            rankedScholars = sorted,
            currentUserRank = selfRanked?.rank,
            currentUserMinutes = selfRanked?.totalFocusMinutes ?: localMinutes,
            isRefreshing = refreshing,
            statusMessage = msg?.first,
            isError = msg?.second ?: false,
            needsSqlSetup = msg?.third ?: false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LeaderboardUiState()
    )

    fun refreshLeaderboard() {
        viewModelScope.launch {
            isRefreshing.value = true
            val result = repository.fetchLeaderboard(limit = 50)
            if (result.entries.isNotEmpty()) {
                remoteEntries.value = result.entries
            }
            if (result.message.isNotBlank()) {
                statusMsg.value = Triple(result.message, result.isError, result.needsSqlSetup)
            }
            isRefreshing.value = false
        }
    }

    class Factory(private val repository: FocusRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LeaderboardViewModel(repository) as T
    }
}

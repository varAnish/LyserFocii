package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.FocusRepository
import com.example.data.SyncResult
import com.example.data.local.AppPreferences
import com.example.data.local.StudyGroupEntity
import com.example.data.local.StudyGroupMemberEntity
import com.example.data.remote.PublicUserProfileDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StudyGroupsUiState(
    val preferences: AppPreferences = AppPreferences(),
    val groups: List<StudyGroupEntity> = emptyList(),
    val membersByGroup: Map<String, List<StudyGroupMemberEntity>> = emptyMap(),
    val totalFocusMinutes: Int = 0,
    val isRefreshing: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val selectedMemberProfile: PublicUserProfileDto? = null,
    val selectedMemberFallbackName: String? = null,
    val isProfileLoading: Boolean = false
) {
    val isOwner: Boolean get() = preferences.isOwner
}

class StudyGroupsViewModel(
    private val repository: FocusRepository
) : ViewModel() {

    private val isRefreshing = MutableStateFlow(false)
    private val statusMsg = MutableStateFlow<Pair<String, Boolean>?>(null)
    private val selectedProfile = MutableStateFlow<PublicUserProfileDto?>(null)
    private val selectedFallbackName = MutableStateFlow<String?>(null)
    private val isProfileLoading = MutableStateFlow(false)

    val uiState: StateFlow<StudyGroupsUiState> = combine(
        repository.preferencesFlow,
        repository.studyGroupsFlow,
        repository.groupMembersFlow,
        repository.sessionsFlow,
        isRefreshing,
        statusMsg,
        selectedProfile,
        selectedFallbackName,
        isProfileLoading
    ) { values ->
        val prefs = values[0] as AppPreferences
        @Suppress("UNCHECKED_CAST")
        val groups = values[1] as List<StudyGroupEntity>
        @Suppress("UNCHECKED_CAST")
        val members = values[2] as List<StudyGroupMemberEntity>
        @Suppress("UNCHECKED_CAST")
        val sessions = values[3] as List<com.example.data.local.FocusSessionEntity>
        val refreshing = values[4] as Boolean
        @Suppress("UNCHECKED_CAST")
        val msg = values[5] as Pair<String, Boolean>?
        val pubProfile = values[6] as PublicUserProfileDto?
        val fallbackName = values[7] as String?
        val loadingProf = values[8] as Boolean

        val focusMin = sessions.filter { it.status == "COMPLETED" }.sumOf { it.actualSeconds } / 60
        StudyGroupsUiState(
            preferences = prefs,
            groups = groups,
            membersByGroup = members.groupBy { it.groupId },
            totalFocusMinutes = focusMin,
            isRefreshing = refreshing,
            statusMessage = msg?.first,
            isError = msg?.second ?: false,
            selectedMemberProfile = pubProfile,
            selectedMemberFallbackName = fallbackName,
            isProfileLoading = loadingProf
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudyGroupsUiState()
    )

    fun refreshGroups() {
        viewModelScope.launch {
            isRefreshing.value = true
            when (val res = repository.refreshStudyGroups()) {
                is SyncResult.Success -> statusMsg.value = res.message to false
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
            isRefreshing.value = false
        }
    }

    fun createGroup(name: String, description: String, subjectTag: String) {
        viewModelScope.launch {
            when (val res = repository.createStudyGroup(name, description, subjectTag)) {
                is SyncResult.Success -> statusMsg.value = res.message to false
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
        }
    }

    fun deleteGroup(groupId: String) {
        viewModelScope.launch {
            when (val res = repository.deleteStudyGroup(groupId)) {
                is SyncResult.Success -> statusMsg.value = res.message to false
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
        }
    }

    fun addMemberToGroup(groupId: String, userIdentifier: String) {
        viewModelScope.launch {
            isRefreshing.value = true
            when (val res = repository.addMemberToGroup(groupId, userIdentifier)) {
                is SyncResult.Success -> statusMsg.value = res.message to false
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
            isRefreshing.value = false
        }
    }

    fun removeMemberFromGroup(groupId: String, userId: String, username: String) {
        viewModelScope.launch {
            isRefreshing.value = true
            when (val res = repository.removeMemberFromGroup(groupId, userId, username)) {
                is SyncResult.Success -> statusMsg.value = res.message to false
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
            isRefreshing.value = false
        }
    }

    fun openMemberProfile(userId: String, fallbackName: String) {
        selectedFallbackName.value = fallbackName
        selectedProfile.value = null
        isProfileLoading.value = true
        viewModelScope.launch {
            selectedProfile.value = repository.fetchPublicUserProfile(userId)
            isProfileLoading.value = false
        }
    }

    fun dismissMemberProfile() {
        selectedFallbackName.value = null
        selectedProfile.value = null
        isProfileLoading.value = false
    }

    fun giftCoins(recipientIdentifier: String, amount: Int, note: String) {
        viewModelScope.launch {
            isRefreshing.value = true
            when (val res = repository.giftCoinsToUser(recipientIdentifier, amount, note)) {
                is SyncResult.Success -> statusMsg.value = res.message to false
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
            isRefreshing.value = false
        }
    }

    class Factory(private val repository: FocusRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            StudyGroupsViewModel(repository) as T
    }
}

package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.blocker.InstalledAppsHelper
import com.example.data.FocusRepository
import com.example.data.local.BlockedAppEntity
import com.example.data.local.DistractionLogEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BlockerUiState(
    val apps: List<BlockedAppEntity> = emptyList(),
    val recentLogs: List<DistractionLogEntity> = emptyList(),
    val searchQuery: String = "",
    val strictBlockingEnabled: Boolean = true,
    val hasUsageStatsPermission: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val isLoadingApps: Boolean = false
) {
    val filteredApps: List<BlockedAppEntity>
        get() = if (searchQuery.isBlank()) {
            apps
        } else {
            apps.filter {
                it.appLabel.contains(searchQuery, ignoreCase = true) ||
                    it.category.contains(searchQuery, ignoreCase = true)
            }
        }
}

class BlockerViewModel(
    private val repository: FocusRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val permissionSnapshot = MutableStateFlow(Triple(false, false, false))
    private val isLoadingApps = MutableStateFlow(false)

    val uiState: StateFlow<BlockerUiState> = combine(
        repository.blockedAppsFlow,
        repository.distractionLogsFlow,
        repository.preferencesFlow,
        searchQuery,
        permissionSnapshot,
        isLoadingApps
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val apps = values[0] as List<BlockedAppEntity>
        @Suppress("UNCHECKED_CAST")
        val logs = values[1] as List<DistractionLogEntity>
        val prefs = values[2] as com.example.data.local.AppPreferences
        val query = values[3] as String
        @Suppress("UNCHECKED_CAST")
        val perms = values[4] as Triple<Boolean, Boolean, Boolean>
        val loading = values[5] as Boolean

        BlockerUiState(
            apps = apps,
            recentLogs = logs,
            searchQuery = query,
            strictBlockingEnabled = prefs.strictBlockingEnabled,
            hasUsageStatsPermission = perms.first,
            hasOverlayPermission = perms.second,
            hasNotificationPermission = perms.third,
            isLoadingApps = loading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BlockerUiState()
    )

    fun refreshState(context: Context) {
        permissionSnapshot.value = Triple(
            InstalledAppsHelper.hasUsageStatsPermission(context),
            InstalledAppsHelper.hasOverlayPermission(context),
            InstalledAppsHelper.hasNotificationPermission(context)
        )
        viewModelScope.launch(Dispatchers.IO) {
            isLoadingApps.value = true
            val installed = InstalledAppsHelper.loadInstalledLaunchableApps(context)
            repository.syncInstalledApps(installed)
            isLoadingApps.value = false
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun toggleAppBlocked(packageName: String, blocked: Boolean) {
        viewModelScope.launch { repository.setAppBlocked(packageName, blocked) }
    }

    fun blockSocialQuickPreset() {
        viewModelScope.launch {
            uiState.value.apps
                .filter { it.category == "Social & Reels" || it.category == "Video & Streaming" }
                .forEach { repository.setAppBlocked(it.packageName, true) }
        }
    }

    fun toggleStrictBlocking(enabled: Boolean) {
        viewModelScope.launch { repository.setStrictBlocking(enabled) }
    }

    class Factory(private val repository: FocusRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            BlockerViewModel(repository) as T
    }
}

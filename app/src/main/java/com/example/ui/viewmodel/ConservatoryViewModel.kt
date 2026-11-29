package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.FocusRepository
import com.example.data.SyncResult
import com.example.data.local.AppPreferences
import com.example.data.local.UnlockedItemEntity
import com.example.data.remote.SupabaseConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ConservatoryUiState(
    val preferences: AppPreferences = AppPreferences(),
    val unlockedSpeciesIds: Set<String> = setOf("emerald_oak"),
    val unlockedSoundIds: Set<String> = setOf("none", "rain", "white_noise"),
    val unlockedThemeIds: Set<String> = setOf("botanical"),
    val isSupabaseConfigured: Boolean = SupabaseConfig.isConfigured,
    val isAuthBusy: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false
)

class ConservatoryViewModel(
    private val repository: FocusRepository
) : ViewModel() {

    private val isBusy = MutableStateFlow(false)
    private val statusMsg = MutableStateFlow<Pair<String, Boolean>?>(null)

    val uiState: StateFlow<ConservatoryUiState> = combine(
        repository.preferencesFlow,
        repository.unlockedItemsFlow,
        isBusy,
        statusMsg
    ) { prefs, unlocks, busy, msg ->
        ConservatoryUiState(
            preferences = prefs,
            unlockedSpeciesIds = unlocks.filter { it.itemType == "SPECIES" }.map { it.itemId }.toSet() + "emerald_oak",
            unlockedSoundIds = unlocks.filter { it.itemType == "SOUND" }.map { it.itemId }.toSet() +
                setOf("none", "rain", "white_noise"),
            unlockedThemeIds = unlocks.filter { it.itemType == "THEME" }.map { it.itemId }.toSet() + "botanical",
            isSupabaseConfigured = SupabaseConfig.isConfigured,
            isAuthBusy = busy,
            statusMessage = msg?.first,
            isError = msg?.second ?: false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ConservatoryUiState()
    )

    fun setThemeMode(mode: String) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun purchaseOrSelectItem(itemId: String, itemType: String, priceCoins: Int, isUnlocked: Boolean) {
        viewModelScope.launch {
            if (isUnlocked) {
                when (itemType) {
                    "SPECIES" -> repository.selectSpecies(itemId)
                    "SOUND" -> repository.selectSound(itemId)
                    "THEME" -> repository.selectGlassTheme(itemId)
                }
                statusMsg.value = "Equipped!" to false
            } else {
                val ok = repository.purchaseAndUnlockItem(itemId, itemType, priceCoins)
                if (ok) {
                    statusMsg.value = "Unlocked and equipped!" to false
                } else {
                    statusMsg.value = "Earn more coins from focus sessions to unlock." to true
                }
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.syncWithSupabase()) {
                is SyncResult.Success -> statusMsg.value = res.message to false
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
            isBusy.value = false
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            statusMsg.value = "Signed out. Offline Room cache remains intact." to false
        }
    }

    fun giftCoins(recipientIdentifier: String, amount: Int, note: String) {
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.giftCoinsToUser(recipientIdentifier, amount, note)) {
                is SyncResult.Success -> statusMsg.value = res.message to false
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
            isBusy.value = false
        }
    }

    fun clearMessage() {
        statusMsg.value = null
    }

    class Factory(private val repository: FocusRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ConservatoryViewModel(repository) as T
    }
}

package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.FocusRepository
import com.example.data.SyncResult
import com.example.data.local.AppPreferences
import com.example.data.remote.SupabaseConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AuthFlowStep {
    SIGN_IN,
    SIGN_UP,
    VERIFY_EMAIL_LINK,
    RECOVER_SEND,
    RECOVER_SET_PASSWORD
}

data class AccountUiState(
    val preferences: AppPreferences = AppPreferences(),
    val authStep: AuthFlowStep = AuthFlowStep.SIGN_IN,
    val pendingVerificationEmail: String = "",
    val pendingUsername: String = "",
    val pendingRecoveryEmail: String = "",
    val openModalFromDeepLink: Boolean = false,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val isSupabaseConfigured: Boolean = SupabaseConfig.isConfigured,
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val recentFocusStream: List<String> = emptyList()
)

class AccountViewModel(
    private val repository: FocusRepository
) : ViewModel() {

    private val authStep = MutableStateFlow(AuthFlowStep.SIGN_IN)
    private val pendingEmail = MutableStateFlow("")
    private val pendingUsername = MutableStateFlow("")
    private var pendingSignUpPassword: String = ""
    private val pendingRecoveryEmail = MutableStateFlow("")
    private var recoveryAccessToken: String = ""
    private var recoveryRefreshToken: String? = null
    private val openModalTrigger = MutableStateFlow(false)
    private val isBusy = MutableStateFlow(false)
    private val statusMsg = MutableStateFlow<Pair<String, Boolean>?>(null)

    val uiState: StateFlow<AccountUiState> = combine(
        repository.preferencesFlow,
        repository.sessionsFlow,
        authStep,
        pendingEmail,
        pendingUsername,
        pendingRecoveryEmail,
        openModalTrigger,
        isBusy,
        statusMsg
    ) { values ->
        val prefs = values[0] as AppPreferences
        @Suppress("UNCHECKED_CAST")
        val sessions = values[1] as List<com.example.data.local.FocusSessionEntity>
        val step = values[2] as AuthFlowStep
        val pEmail = values[3] as String
        val pUser = values[4] as String
        val pRec = values[5] as String
        val openModal = values[6] as Boolean
        val busy = values[7] as Boolean
        @Suppress("UNCHECKED_CAST")
        val msg = values[8] as Pair<String, Boolean>?

        val completed = sessions.filter { it.status == "COMPLETED" }
        val streaks = FocusStreakCalculator.calculateStreaks(
            completedSessions = completed,
            dailyGoalMinutes = prefs.dailyFocusGoalMinutes
        )
        val stream = completed.take(4).map { s ->
            "${s.tagName} ${(s.actualSeconds / 60).coerceAtLeast(1)}m"
        }

        AccountUiState(
            preferences = prefs,
            authStep = step,
            pendingVerificationEmail = pEmail,
            pendingUsername = pUser,
            pendingRecoveryEmail = pRec,
            openModalFromDeepLink = openModal,
            isBusy = busy,
            statusMessage = msg?.first,
            isError = msg?.second ?: false,
            isSupabaseConfigured = SupabaseConfig.isConfigured,
            currentStreakDays = streaks.currentStreakDays,
            longestStreakDays = streaks.longestStreakDays,
            recentFocusStream = stream
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AccountUiState()
    )

    fun setAuthStep(step: AuthFlowStep) {
        authStep.value = step
        statusMsg.value = null
    }

    fun consumeDeepLinkModalTrigger() {
        openModalTrigger.value = false
    }

    fun signIn(identifier: String, password: String) {
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.signIn(identifier, password)) {
                is SyncResult.Success -> statusMsg.value = res.message to false
                is SyncResult.Error -> {
                    statusMsg.value = res.message to true
                    if (res.message.contains("not verified", ignoreCase = true) && identifier.contains("@")) {
                        pendingEmail.value = identifier.trim()
                        authStep.value = AuthFlowStep.VERIFY_EMAIL_LINK
                    }
                }
            }
            isBusy.value = false
        }
    }

    fun createAccount(username: String, email: String, password: String) {
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.createAccount(username, email, password)) {
                is SyncResult.Success -> {
                    statusMsg.value = res.message to false
                    if (res.requiresEmailVerification) {
                        pendingEmail.value = email.trim()
                        pendingUsername.value = username.trim()
                        pendingSignUpPassword = password
                        authStep.value = AuthFlowStep.VERIFY_EMAIL_LINK
                    }
                }
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
            isBusy.value = false
        }
    }

    fun completeVerificationAfterLinkClick() {
        val email = pendingEmail.value
        val pwd = pendingSignUpPassword
        if (email.isBlank() || pwd.isBlank()) {
            authStep.value = AuthFlowStep.SIGN_IN
            return
        }
        signIn(email, pwd)
    }

    fun resendVerificationLink() {
        val email = pendingEmail.value
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.resendVerificationLink(email)) {
                is SyncResult.Success -> statusMsg.value = res.message to false
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
            isBusy.value = false
        }
    }

    fun sendRecoveryLink(identifier: String) {
        viewModelScope.launch {
            isBusy.value = true
            val (res, resolvedEmail) = repository.sendRecoveryLink(identifier)
            when (res) {
                is SyncResult.Success -> {
                    pendingRecoveryEmail.value = resolvedEmail ?: identifier.trim()
                    statusMsg.value = res.message to false
                }
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
            isBusy.value = false
        }
    }

    fun handleAuthCallback(uri: Uri) {
        if (uri.scheme != "lyserfocii" || uri.host != "auth-callback") return
        val params = parseUriParams(uri)
        val errorDesc = params["error_description"] ?: params["error"]
        if (!errorDesc.isNullOrBlank()) {
            statusMsg.value = errorDesc.replace('+', ' ') to true
            openModalTrigger.value = true
            return
        }
        val accessToken = params["access_token"] ?: return
        val refreshToken = params["refresh_token"]
        val type = params["type"]

        viewModelScope.launch {
            isBusy.value = true
            val result = repository.completeAuthFromDeepLink(accessToken, refreshToken, type)
            when (val res = result.syncResult) {
                is SyncResult.Success -> {
                    statusMsg.value = res.message to false
                    if (result.isRecoveryFlow) {
                        recoveryAccessToken = result.accessToken ?: accessToken
                        recoveryRefreshToken = result.refreshToken ?: refreshToken
                        authStep.value = AuthFlowStep.RECOVER_SET_PASSWORD
                    } else {
                        authStep.value = AuthFlowStep.SIGN_IN
                    }
                    openModalTrigger.value = true
                }
                is SyncResult.Error -> {
                    statusMsg.value = res.message to true
                    openModalTrigger.value = true
                }
            }
            isBusy.value = false
        }
    }

    fun resetPasswordAfterRecoveryLink(newPassword: String) {
        val token = recoveryAccessToken
        if (token.isBlank()) {
            statusMsg.value = "Recovery session expired. Request a new recovery link." to true
            authStep.value = AuthFlowStep.RECOVER_SEND
            return
        }
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.updatePasswordWithToken(token, recoveryRefreshToken, newPassword)) {
                is SyncResult.Success -> {
                    recoveryAccessToken = ""
                    recoveryRefreshToken = null
                    statusMsg.value = res.message to false
                    authStep.value = AuthFlowStep.SIGN_IN
                }
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
            isBusy.value = false
        }
    }

    private fun parseUriParams(uri: Uri): Map<String, String> {
        val map = mutableMapOf<String, String>()
        uri.queryParameterNames.forEach { name ->
            uri.getQueryParameter(name)?.let { map[name] = it }
        }
        val fragment = uri.encodedFragment
        if (!fragment.isNullOrBlank()) {
            fragment.split("&").forEach { pair ->
                val parts = pair.split("=", limit = 2)
                if (parts.size == 2) {
                    val key = Uri.decode(parts[0])
                    val value = Uri.decode(parts[1])
                    map[key] = value
                }
            }
        }
        return map
    }

    fun uploadAvatar(context: Context, uri: Uri) {
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.uploadProfilePicture(context, uri)) {
                is SyncResult.Success -> statusMsg.value = res.message to false
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
            isBusy.value = false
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
            pendingSignUpPassword = ""
            recoveryAccessToken = ""
            recoveryRefreshToken = null
            authStep.value = AuthFlowStep.SIGN_IN
            statusMsg.value = "Signed out." to false
        }
    }

    fun clearMessage() {
        statusMsg.value = null
    }

    class Factory(private val repository: FocusRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AccountViewModel(repository) as T
    }
}

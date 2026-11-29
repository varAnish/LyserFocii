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
    VERIFY_EMAIL_OTP,
    RECOVER_SEND,
    RECOVER_VERIFY
}

data class AccountUiState(
    val preferences: AppPreferences = AppPreferences(),
    val authStep: AuthFlowStep = AuthFlowStep.SIGN_IN,
    val pendingVerificationEmail: String = "",
    val pendingUsername: String = "",
    val pendingRecoveryEmail: String = "",
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val isSupabaseConfigured: Boolean = SupabaseConfig.isConfigured
)

class AccountViewModel(
    private val repository: FocusRepository
) : ViewModel() {

    private val authStep = MutableStateFlow(AuthFlowStep.SIGN_IN)
    private val pendingEmail = MutableStateFlow("")
    private val pendingUsername = MutableStateFlow("")
    private var pendingSignUpPassword: String = ""
    private val pendingRecoveryEmail = MutableStateFlow("")
    private val isBusy = MutableStateFlow(false)
    private val statusMsg = MutableStateFlow<Pair<String, Boolean>?>(null)

    val uiState: StateFlow<AccountUiState> = combine(
        repository.preferencesFlow,
        authStep,
        pendingEmail,
        pendingUsername,
        pendingRecoveryEmail,
        isBusy,
        statusMsg
    ) { values ->
        val prefs = values[0] as AppPreferences
        val step = values[1] as AuthFlowStep
        val pEmail = values[2] as String
        val pUser = values[3] as String
        val pRec = values[4] as String
        val busy = values[5] as Boolean
        @Suppress("UNCHECKED_CAST")
        val msg = values[6] as Pair<String, Boolean>?

        AccountUiState(
            preferences = prefs,
            authStep = step,
            pendingVerificationEmail = pEmail,
            pendingUsername = pUser,
            pendingRecoveryEmail = pRec,
            isBusy = busy,
            statusMessage = msg?.first,
            isError = msg?.second ?: false,
            isSupabaseConfigured = SupabaseConfig.isConfigured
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

    fun signIn(identifier: String, password: String) {
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.signIn(identifier, password)) {
                is SyncResult.Success -> statusMsg.value = res.message to false
                is SyncResult.Error -> {
                    statusMsg.value = res.message to true
                    if (res.message.contains("not verified", ignoreCase = true) && identifier.contains("@")) {
                        pendingEmail.value = identifier.trim()
                        authStep.value = AuthFlowStep.VERIFY_EMAIL_OTP
                    }
                }
            }
            isBusy.value = false
        }
    }

    fun createAccount(username: String, emailOptional: String, password: String) {
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.createAccount(username, emailOptional, password)) {
                is SyncResult.Success -> {
                    statusMsg.value = res.message to false
                    if (res.requiresEmailVerification) {
                        pendingEmail.value = emailOptional.trim()
                        pendingUsername.value = username.trim()
                        pendingSignUpPassword = password
                        authStep.value = AuthFlowStep.VERIFY_EMAIL_OTP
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

    fun verifyEmailOtp(otpCode: String) {
        val email = pendingEmail.value
        val username = pendingUsername.value
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.verifyEmailOtp(email, otpCode, username)) {
                is SyncResult.Success -> {
                    statusMsg.value = res.message to false
                    authStep.value = AuthFlowStep.SIGN_IN
                }
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
            isBusy.value = false
        }
    }

    fun resendVerificationOtp() {
        val email = pendingEmail.value
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.resendVerificationOtp(email)) {
                is SyncResult.Success -> statusMsg.value = res.message to false
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
            isBusy.value = false
        }
    }

    fun sendRecoveryOtp(identifier: String) {
        viewModelScope.launch {
            isBusy.value = true
            val (res, resolvedEmail) = repository.sendRecoveryOtp(identifier)
            when (res) {
                is SyncResult.Success -> {
                    pendingRecoveryEmail.value = resolvedEmail ?: identifier.trim()
                    statusMsg.value = res.message to false
                    authStep.value = AuthFlowStep.RECOVER_VERIFY
                }
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
            isBusy.value = false
        }
    }

    fun verifyRecoveryAndReset(otpCode: String, newPassword: String) {
        val email = pendingRecoveryEmail.value
        viewModelScope.launch {
            isBusy.value = true
            when (val res = repository.verifyRecoveryAndResetPassword(email, otpCode, newPassword)) {
                is SyncResult.Success -> {
                    statusMsg.value = res.message to false
                    authStep.value = AuthFlowStep.SIGN_IN
                }
                is SyncResult.Error -> statusMsg.value = res.message to true
            }
            isBusy.value = false
        }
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

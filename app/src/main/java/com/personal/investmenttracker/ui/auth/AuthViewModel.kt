package com.personal.investmenttracker.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.investmenttracker.data.cloud.AuthRepository
import com.personal.investmenttracker.data.cloud.CloudSyncCoordinator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val cloudSyncCoordinator: CloudSyncCoordinator,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onEmailChange(v: String) = _uiState.update { it.copy(email = v, errorMessage = null) }
    fun onPasswordChange(v: String) = _uiState.update { it.copy(password = v, errorMessage = null) }

    fun signIn() = authenticate { authRepository.signIn(_uiState.value.email, _uiState.value.password) }

    fun signUp() = authenticate { authRepository.signUp(_uiState.value.email, _uiState.value.password) }

    fun signOut() {
        cloudSyncCoordinator.onUserSignedOut()
        authRepository.signOut()
    }

    private fun authenticate(block: suspend () -> Unit) {
        val email = _uiState.value.email.trim()
        val password = _uiState.value.password
        if (email.isEmpty() || !email.contains('@')) {
            _uiState.update { it.copy(errorMessage = "Enter a valid email.") }
            return
        }
        if (password.length < 6) {
            _uiState.update { it.copy(errorMessage = "Password must be at least 6 characters.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                block()
                cloudSyncCoordinator.onUserSignedIn()
                _uiState.update { it.copy(isLoading = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = friendlyAuthError(e))
                }
            }
        }
    }

    private fun friendlyAuthError(e: Exception): String {
        val msg = e.message.orEmpty()
        if (msg.contains("API key", ignoreCase = true) || msg.contains("internal error", ignoreCase = true)) {
            return "Firebase is not set up on this install. In Firebase Console, add the Android app, download " +
                "google-services.json into app/, rebuild, and install again. See docs/FIREBASE_SETUP.md in the project."
        }
        return e.message ?: "Authentication failed."
    }
}
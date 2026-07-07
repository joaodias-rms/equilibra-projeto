package com.project.equilibra.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.project.equilibra.auth.data.AuthRepository
import com.project.equilibra.auth.domain.AuthUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val user: AuthUser? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
) {
    val isAuthenticated: Boolean = user != null
}

class AuthViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        AuthUiState(user = authRepository.currentUser()),
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun signIn() {
        authenticate { email, password -> authRepository.signIn(email, password) }
    }

    fun signUp() {
        authenticate { email, password -> authRepository.signUp(email, password) }
    }

    fun signOut() {
        authRepository.signOut()
        _uiState.update { AuthUiState() }
    }

    private fun authenticate(block: suspend (email: String, password: String) -> AuthUser) {
        val email = _uiState.value.email.trim()
        val password = _uiState.value.password

        if (email.isBlank() || password.length < MIN_PASSWORD_LENGTH) {
            _uiState.update {
                it.copy(errorMessage = "Informe e-mail e senha com pelo menos 6 caracteres.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { block(email, password) }
                .onSuccess { user ->
                    _uiState.update {
                        it.copy(
                            user = user,
                            isLoading = false,
                            password = "",
                            errorMessage = null,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Não foi possível autenticar.",
                        )
                    }
                }
        }
    }

    class Factory(
        private val authRepository: AuthRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                return AuthViewModel(authRepository) as T
            }
            throw IllegalArgumentException("ViewModel desconhecida: ${modelClass.name}")
        }
    }

    private companion object {
        const val MIN_PASSWORD_LENGTH = 6
    }
}

package com.securesyncvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.securesyncvault.data.repository.AuthRepository
import com.securesyncvault.data.repository.VaultRepository
import com.securesyncvault.domain.model.AuthState
import com.securesyncvault.domain.model.User
import com.securesyncvault.logs.ActivityLogManager
import com.securesyncvault.domain.model.LogAction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val vaultRepository: VaultRepository,
    private val logManager: ActivityLogManager
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Unauthenticated)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        checkAuthState()
    }

    private fun checkAuthState() {
        viewModelScope.launch {
            val loggedIn = authRepository.isLoggedIn()
            val biometricEnabled = authRepository.isBiometricEnabled()
            _authState.value = when {
                !loggedIn -> AuthState.Unauthenticated
                biometricEnabled -> AuthState.BiometricRequired
                else -> {
                    // Restore user from local DB if logged in
                    AuthState.Unauthenticated // Will be set after biometric/password check
                }
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            val sanitizedEmail = email.trim().lowercase()
            val result = authRepository.login(sanitizedEmail, password)
            result.onSuccess { user ->
                logManager.log(LogAction.LOGIN)
                _authState.value = AuthState.Authenticated(user)
            }.onFailure { e ->
                _errorMessage.value = e.message ?: "Login failed"
            }
            _isLoading.value = false
        }
    }

    fun register(email: String, password: String, displayName: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            val sanitizedEmail = email.trim().lowercase()
            val sanitizedName = displayName.trim()
            val result = authRepository.register(sanitizedEmail, password, sanitizedName)
            result.onSuccess { user ->
                logManager.log(LogAction.LOGIN)
                _authState.value = AuthState.Authenticated(user)
            }.onFailure { e ->
                _errorMessage.value = e.message ?: "Registration failed"
            }
            _isLoading.value = false
        }
    }

    private var failedAttempts = 0
    private val _intruderCaptureTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val intruderCaptureTrigger = _intruderCaptureTrigger.asSharedFlow()

    fun onBiometricSuccess() {
        viewModelScope.launch {
            failedAttempts = 0
            logManager.log(LogAction.BIOMETRIC_AUTH)
            // Retrieve current user from local storage
            _authState.value = AuthState.Authenticated(
                User(
                    id = "local",
                    email = "",
                    displayName = "User",
                    createdAt = java.util.Date(),
                    lastLoginAt = java.util.Date()
                )
            )
        }
    }

    private fun handleFailedAttempt() {
        failedAttempts++
        if (failedAttempts >= 3) {
            _intruderCaptureTrigger.tryEmit(Unit)
        }
        if (failedAttempts >= 10) {
            viewModelScope.launch {
                vaultRepository.wipeAllData()
                _authState.value = AuthState.Unauthenticated
                _errorMessage.value = "Vault destroyed due to excessive fail attempts"
                failedAttempts = 0
            }
        }
    }

    fun onBiometricFailure(message: String) {
        _errorMessage.value = message
        if (_authState.value is AuthState.Error) {
            _authState.value = AuthState.BiometricRequired
        }
        handleFailedAttempt()
    }

    fun verifyMasterPassword(password: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val valid = authRepository.verifyMasterPassword(password)
            if (valid) {
                failedAttempts = 0
                _authState.value = AuthState.Authenticated(
                    User("local", "", "User", java.util.Date(), java.util.Date())
                )
            } else {
                _errorMessage.value = "Invalid master password"
                handleFailedAttempt()
            }
            _isLoading.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            logManager.log(LogAction.LOGOUT)
            authRepository.logout()
            _authState.value = AuthState.Unauthenticated
        }
    }

    fun lockVault() {
        if (_authState.value is AuthState.Authenticated) {
            _authState.value = AuthState.BiometricRequired
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }
}

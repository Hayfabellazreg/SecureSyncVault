package com.securesyncvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.securesyncvault.logs.ActivityLogManager
import com.securesyncvault.utils.PreferencesManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val biometricEnabled: Boolean = false,
    val autoLockTimeout: Int = 5,
    val isDarkTheme: Boolean = true,
    val lastSyncTimestamp: Long? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesManager: PreferencesManager,
    private val logManager: ActivityLogManager
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesManager.biometricEnabled,
        preferencesManager.autoLockTimeout,
        preferencesManager.isDarkTheme,
        preferencesManager.lastSyncTimestamp
    ) { biometric, autoLock, darkTheme, lastSync ->
        SettingsUiState(
            biometricEnabled = biometric,
            autoLockTimeout = autoLock,
            isDarkTheme = darkTheme,
            lastSyncTimestamp = lastSync
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.setBiometricEnabled(enabled)
        }
    }

    fun setAutoLockTimeout(minutes: Int) {
        viewModelScope.launch {
            preferencesManager.setAutoLockTimeout(minutes)
        }
    }

    fun setDarkTheme(dark: Boolean) {
        viewModelScope.launch {
            preferencesManager.setDarkTheme(dark)
        }
    }

    fun getRecentLogs(limit: Int = 50) = logManager.getRecentLogs(limit)

    fun clearOldLogs(daysToKeep: Int = 30) {
        logManager.clearOldLogs(daysToKeep)
    }
}

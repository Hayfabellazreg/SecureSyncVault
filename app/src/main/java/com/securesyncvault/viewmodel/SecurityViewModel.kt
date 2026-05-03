package com.securesyncvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.securesyncvault.utils.PreferencesManager
import com.securesyncvault.utils.TotpManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TotpSetupState(
    val secret: String? = null,
    val qrUri: String? = null
)

@HiltViewModel
class SecurityViewModel @Inject constructor(
    private val preferencesManager: PreferencesManager,
    private val totpManager: TotpManager
) : ViewModel() {

    private val _totpSetupState = MutableStateFlow(TotpSetupState())
    val totpSetupState: StateFlow<TotpSetupState> = _totpSetupState.asStateFlow()

    private val _isVerifyingTotp = MutableStateFlow(false)
    val isVerifyingTotp: StateFlow<Boolean> = _isVerifyingTotp.asStateFlow()

    private val _totpErrorMessage = MutableStateFlow<String?>(null)
    val totpErrorMessage: StateFlow<String?> = _totpErrorMessage.asStateFlow()

    val totpEnabled: StateFlow<Boolean> = preferencesManager.totpEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        generateTotpSecret()
    }

    private fun generateTotpSecret() {
        viewModelScope.launch {
            val email = preferencesManager.userEmail.first() ?: "user@securesyncvault.local"
            val secret = totpManager.generateSecret()
            val qrUri = totpManager.getQrCodeUri(email, secret)
            _totpSetupState.value = TotpSetupState(secret, qrUri)
        }
    }

    fun enableTotp(code: String) {
        viewModelScope.launch {
            _isVerifyingTotp.value = true
            _totpErrorMessage.value = null
            
            val secret = _totpSetupState.value.secret ?: return@launch
            
            if (totpManager.isValid(secret, code)) {
                preferencesManager.saveTotpSecret(secret)
                preferencesManager.setTotpEnabled(true)
                _totpErrorMessage.value = null
            } else {
                _totpErrorMessage.value = "Code de vérification invalide"
            }
            _isVerifyingTotp.value = false
        }
    }

    fun disableTotp() {
        viewModelScope.launch {
            preferencesManager.setTotpEnabled(false)
        }
    }
}

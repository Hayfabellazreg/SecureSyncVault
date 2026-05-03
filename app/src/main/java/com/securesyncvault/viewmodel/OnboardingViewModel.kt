package com.securesyncvault.viewmodel

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.securesyncvault.utils.dataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val HAS_SEEN_ONBOARDING = booleanPreferencesKey("has_seen_onboarding")

    val hasSeenOnboarding: StateFlow<Boolean?> = context.dataStore.data
        .onStart { android.util.Log.d("Vault_Debug", "DataStore flow starting") }
        .map { prefs -> 
            val seen = prefs[HAS_SEEN_ONBOARDING] ?: false
            android.util.Log.d("Vault_Debug", "DataStore emit: has_seen_onboarding=$seen")
            seen
        }
        .catch { e -> 
            android.util.Log.e("Vault_Debug", "DataStore error: ${e.message}", e)
            emit(false) 
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun markOnboardingSeen() {
        viewModelScope.launch {
            context.dataStore.edit { prefs ->
                prefs[HAS_SEEN_ONBOARDING] = true
            }
        }
    }
}

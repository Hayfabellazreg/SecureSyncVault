package com.securesyncvault.utils

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "secure_vault_prefs")

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.dataStore

    // Keys
    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val TOKEN_EXPIRES_AT = longPreferencesKey("token_expires_at")
        val MASTER_PASSWORD_HASH = stringPreferencesKey("master_password_hash")
        val MASTER_PASSWORD_SALT = stringPreferencesKey("master_password_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val AUTO_LOCK_TIMEOUT = intPreferencesKey("auto_lock_timeout_minutes")
        val LAST_SYNC_TIMESTAMP = longPreferencesKey("last_sync_timestamp")
        val FCM_TOKEN = stringPreferencesKey("fcm_token")
        val IS_FIRST_LAUNCH = booleanPreferencesKey("is_first_launch")
        val THEME_DARK = booleanPreferencesKey("theme_dark")
        val TOTP_SECRET = stringPreferencesKey("totp_secret")
        val TOTP_ENABLED = booleanPreferencesKey("totp_enabled")
    }

    // ─── TOTP ────────────────────────────────────────────────────────────

    suspend fun saveTotpSecret(secret: String) {
        dataStore.edit { it[Keys.TOTP_SECRET] = secret }
    }

    val totpSecret: Flow<String?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.TOTP_SECRET] }

    suspend fun setTotpEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TOTP_ENABLED] = enabled }
    }

    val totpEnabled: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.TOTP_ENABLED] ?: false }

    // ─── Auth ────────────────────────────────────────────────────────────

    suspend fun saveAuthTokens(accessToken: String, refreshToken: String, expiresAt: Long) {
        dataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = accessToken
            prefs[Keys.REFRESH_TOKEN] = refreshToken
            prefs[Keys.TOKEN_EXPIRES_AT] = expiresAt
        }
    }

    val accessToken: Flow<String?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.ACCESS_TOKEN] }

    val refreshToken: Flow<String?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.REFRESH_TOKEN] }

    val tokenExpiresAt: Flow<Long?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.TOKEN_EXPIRES_AT] }

    suspend fun clearAuthTokens() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.TOKEN_EXPIRES_AT)
        }
    }

    // ─── Master Password ─────────────────────────────────────────────────

    suspend fun saveMasterPassword(hash: String, salt: String) {
        dataStore.edit { prefs ->
            prefs[Keys.MASTER_PASSWORD_HASH] = hash
            prefs[Keys.MASTER_PASSWORD_SALT] = salt
        }
    }

    val masterPasswordHash: Flow<String?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.MASTER_PASSWORD_HASH] }

    val masterPasswordSalt: Flow<String?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.MASTER_PASSWORD_SALT] }

    // ─── User ────────────────────────────────────────────────────────────

    suspend fun saveUser(userId: String, email: String) {
        dataStore.edit { prefs ->
            prefs[Keys.USER_ID] = userId
            prefs[Keys.USER_EMAIL] = email
        }
    }

    val userId: Flow<String?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.USER_ID] }

    val userEmail: Flow<String?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.USER_EMAIL] }

    // ─── Settings ────────────────────────────────────────────────────────

    val biometricEnabled: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.BIOMETRIC_ENABLED] ?: false }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    val autoLockTimeout: Flow<Int> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.AUTO_LOCK_TIMEOUT] ?: 5 }

    suspend fun setAutoLockTimeout(minutes: Int) {
        dataStore.edit { it[Keys.AUTO_LOCK_TIMEOUT] = minutes }
    }

    val lastSyncTimestamp: Flow<Long?> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.LAST_SYNC_TIMESTAMP] }

    suspend fun updateLastSyncTimestamp(timestamp: Long = System.currentTimeMillis()) {
        dataStore.edit { it[Keys.LAST_SYNC_TIMESTAMP] = timestamp }
    }

    suspend fun saveFcmToken(token: String) {
        dataStore.edit { it[Keys.FCM_TOKEN] = token }
    }

    val isDarkTheme: Flow<Boolean> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.THEME_DARK] ?: true }

    suspend fun setDarkTheme(dark: Boolean) {
        dataStore.edit { it[Keys.THEME_DARK] = dark }
    }

    suspend fun clearAll() {
        dataStore.edit { it.clear() }
    }
}

package com.securesyncvault.data.repository

import com.securesyncvault.data.local.dao.UserDao
import com.securesyncvault.data.local.entities.UserEntity
import com.securesyncvault.data.remote.api.SecureVaultApiService
import com.securesyncvault.data.remote.dto.LoginRequest
import com.securesyncvault.data.remote.dto.RegisterRequest
import com.securesyncvault.domain.model.AuthState
import com.securesyncvault.domain.model.AuthToken
import com.securesyncvault.domain.model.User
import com.securesyncvault.utils.CryptoManager
import com.securesyncvault.utils.HashedPassword
import com.securesyncvault.utils.PreferencesManager
import kotlinx.coroutines.flow.first
import java.util.Date
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val api: SecureVaultApiService,
    private val userDao: UserDao,
    private val preferencesManager: PreferencesManager,
    private val cryptoManager: CryptoManager
) {

    // ─── Register ─────────────────────────────────────────────────────────────
    // Tries the remote API first; falls back to local-only registration when
    // there is no network or the server is unreachable.

    suspend fun register(email: String, password: String, displayName: String): Result<User> {
        return try {
            val hashed = cryptoManager.hashPassword(password)

            // Try remote registration
            try {
                val response = api.register(RegisterRequest(email, hashed.hash, displayName))
                if (response.isSuccessful) {
                    val body = response.body()!!
                    val user = User(
                        id = body.user.id,
                        email = body.user.email,
                        displayName = body.user.displayName,
                        createdAt = Date(body.user.createdAt),
                        lastLoginAt = body.user.lastLoginAt?.let { Date(it) }
                    )
                    saveSession(body.accessToken, body.refreshToken, body.expiresIn, hashed, user)
                    return Result.success(user)
                }
                // Non-2xx but server reachable: surface the real error
                return Result.failure(Exception("Registration failed: ${response.code()}"))
            } catch (_: Exception) {
                // Network unavailable — proceed with local-only account
            }

            // ── Local fallback ────────────────────────────────────────────────
            // Check that the email is not already taken locally
            val existing = userDao.getUserByEmail(email)
            if (existing != null) {
                return Result.failure(Exception("Un compte avec cet email existe déjà"))
            }

            val userId = UUID.randomUUID().toString()
            val now = Date()
            val user = User(
                id = userId,
                email = email,
                displayName = displayName,
                createdAt = now,
                lastLoginAt = now
            )

            // Generate a local token so the session logic works the same way
            val localToken = "local_${UUID.randomUUID()}"
            val expiresIn = 365L * 24 * 3600 // 1 year (effectively permanent offline)
            saveSession(localToken, localToken, expiresIn, hashed, user)
            Result.success(user)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─── Login ────────────────────────────────────────────────────────────────
    // Tries remote first; falls back to local credential verification.

    suspend fun login(email: String, password: String): Result<User> {
        return try {
            val hashed = cryptoManager.hashPassword(password)

            // Try remote login
            try {
                val response = api.login(LoginRequest(email, hashed.hash))
                if (response.isSuccessful) {
                    val body = response.body()!!
                    val user = User(
                        id = body.user.id,
                        email = body.user.email,
                        displayName = body.user.displayName,
                        createdAt = Date(body.user.createdAt),
                        lastLoginAt = body.user.lastLoginAt?.let { Date(it) }
                    )
                    saveSession(body.accessToken, body.refreshToken, body.expiresIn, hashed, user)
                    return Result.success(user)
                }
                return Result.failure(Exception("Login failed: ${response.code()}"))
            } catch (_: Exception) {
                // Network unavailable — try local verification
            }

            // ── Local fallback ────────────────────────────────────────────────
            val localUser = userDao.getUserByEmail(email)
                ?: return Result.failure(Exception("Compte introuvable. Créez un compte d'abord."))

            val storedHash = preferencesManager.masterPasswordHash.first()
            val storedSalt = preferencesManager.masterPasswordSalt.first()

            if (storedHash == null || storedSalt == null) {
                return Result.failure(Exception("Données d'authentification introuvables"))
            }

            val verified = cryptoManager.verifyPassword(password, HashedPassword(storedHash, storedSalt))
            if (!verified) {
                return Result.failure(Exception("Mot de passe incorrect"))
            }

            val user = User(
                id = localUser.id,
                email = localUser.email,
                displayName = localUser.displayName,
                createdAt = localUser.createdAt,
                lastLoginAt = Date()
            )

            // Refresh local session token
            val localToken = "local_${UUID.randomUUID()}"
            val expiresIn = 365L * 24 * 3600
            val expiresAt = System.currentTimeMillis() + (expiresIn * 1000)
            preferencesManager.saveAuthTokens(localToken, localToken, expiresAt)
            preferencesManager.saveUser(user.id, user.email)
            userDao.insertUser(
                UserEntity(
                    id = user.id,
                    email = user.email,
                    displayName = user.displayName,
                    createdAt = user.createdAt,
                    lastLoginAt = user.lastLoginAt
                )
            )
            Result.success(user)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─── Other ────────────────────────────────────────────────────────────────

    suspend fun verifyMasterPassword(password: String): Boolean {
        val hash = preferencesManager.masterPasswordHash.first() ?: return false
        val salt = preferencesManager.masterPasswordSalt.first() ?: return false
        return cryptoManager.verifyPassword(password, HashedPassword(hash, salt))
    }

    suspend fun logout() {
        try {
            val token = preferencesManager.accessToken.first()
            if (token != null && !token.startsWith("local_")) {
                api.logout("Bearer $token")
            }
        } catch (_: Exception) {}
        preferencesManager.clearAuthTokens()
    }

    suspend fun getValidToken(): String? {
        val token = preferencesManager.accessToken.first() ?: return null
        val expiresAt = preferencesManager.tokenExpiresAt.first() ?: return null
        // Local tokens are always valid
        if (token.startsWith("local_")) return token
        if (System.currentTimeMillis() < expiresAt) return token
        return refreshToken()
    }

    private suspend fun refreshToken(): String? {
        return try {
            val refresh = preferencesManager.refreshToken.first() ?: return null
            if (refresh.startsWith("local_")) return refresh
            val response = api.refreshToken(com.securesyncvault.data.remote.dto.RefreshTokenRequest(refresh))
            if (response.isSuccessful) {
                val body = response.body()!!
                val expiresAt = System.currentTimeMillis() + (body.expiresIn * 1000)
                preferencesManager.saveAuthTokens(body.accessToken, body.refreshToken, expiresAt)
                body.accessToken
            } else null
        } catch (e: Exception) { null }
    }

    private suspend fun saveSession(
        accessToken: String,
        refreshToken: String,
        expiresIn: Long,
        hashedPassword: HashedPassword,
        user: User
    ) {
        val expiresAt = System.currentTimeMillis() + (expiresIn * 1000)
        preferencesManager.saveAuthTokens(accessToken, refreshToken, expiresAt)
        preferencesManager.saveMasterPassword(hashedPassword.hash, hashedPassword.salt)
        preferencesManager.saveUser(user.id, user.email)
        userDao.insertUser(
            UserEntity(
                id = user.id,
                email = user.email,
                displayName = user.displayName,
                createdAt = user.createdAt,
                lastLoginAt = user.lastLoginAt
            )
        )
    }

    suspend fun isLoggedIn(): Boolean =
        preferencesManager.accessToken.first() != null

    suspend fun isBiometricEnabled(): Boolean =
        preferencesManager.biometricEnabled.first()
}

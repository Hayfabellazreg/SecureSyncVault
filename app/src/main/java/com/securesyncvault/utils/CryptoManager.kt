package com.securesyncvault.utils

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CryptoManager @Inject constructor() {

    private val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    // ─── Key Management ─────────────────────────────────────────────────

    fun getOrCreateSecretKey(keyAlias: String): SecretKey {
        return if (keyStore.containsAlias(keyAlias)) {
            (keyStore.getEntry(keyAlias, null) as KeyStore.SecretKeyEntry).secretKey
        } else {
            createSecretKey(keyAlias)
        }
    }

    private fun createSecretKey(keyAlias: String): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(false)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun deleteKey(keyAlias: String) {
        if (keyStore.containsAlias(keyAlias)) {
            keyStore.deleteEntry(keyAlias)
        }
    }

    // ─── AES-GCM Encryption ─────────────────────────────────────────────

    fun encrypt(plaintext: String, keyAlias: String = VAULT_KEY_ALIAS): EncryptedData {
        val secretKey = getOrCreateSecretKey(keyAlias)
        val cipher = Cipher.getInstance(AES_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val encryptedBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return EncryptedData(
            ciphertext = Base64.encodeToString(encryptedBytes, Base64.NO_WRAP),
            iv = Base64.encodeToString(iv, Base64.NO_WRAP)
        )
    }

    fun decrypt(encryptedData: EncryptedData, keyAlias: String = VAULT_KEY_ALIAS): String {
        val secretKey = getOrCreateSecretKey(keyAlias)
        val cipher = Cipher.getInstance(AES_TRANSFORMATION)
        val iv = Base64.decode(encryptedData.iv, Base64.NO_WRAP)
        val spec = GCMParameterSpec(128, iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)
        val decryptedBytes = cipher.doFinal(Base64.decode(encryptedData.ciphertext, Base64.NO_WRAP))
        return String(decryptedBytes, Charsets.UTF_8)
    }

    fun encryptToString(plaintext: String, keyAlias: String = VAULT_KEY_ALIAS): String {
        val data = encrypt(plaintext, keyAlias)
        return "${data.iv}:${data.ciphertext}"
    }

    fun decryptFromString(combined: String, keyAlias: String = VAULT_KEY_ALIAS): String {
        val parts = combined.split(":")
        require(parts.size == 2) { "Invalid encrypted data format" }
        return decrypt(EncryptedData(iv = parts[0], ciphertext = parts[1]), keyAlias)
    }

    // ─── SHA-256 Hashing ────────────────────────────────────────────────

    fun hashPassword(password: String, salt: String? = null): HashedPassword {
        val actualSalt = salt ?: generateSalt()
        val input = "$password$actualSalt"
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        val hash = Base64.encodeToString(hashBytes, Base64.NO_WRAP)
        return HashedPassword(hash = hash, salt = actualSalt)
    }

    fun verifyPassword(password: String, hashedPassword: HashedPassword): Boolean {
        val computed = hashPassword(password, hashedPassword.salt)
        return computed.hash == hashedPassword.hash
    }

    private fun generateSalt(): String {
        val random = SecureRandom()
        val saltBytes = ByteArray(32)
        random.nextBytes(saltBytes)
        return Base64.encodeToString(saltBytes, Base64.NO_WRAP)
    }

    // ─── Password Generator ─────────────────────────────────────────────

    fun generateSecurePassword(
        length: Int = 16,
        includeLowercase: Boolean = true,
        includeUppercase: Boolean = true,
        includeDigits: Boolean = true,
        includeSpecial: Boolean = true
    ): String {
        val charset = buildString {
            if (includeLowercase) append("abcdefghijklmnopqrstuvwxyz")
            if (includeUppercase) append("ABCDEFGHIJKLMNOPQRSTUVWXYZ")
            if (includeDigits) append("0123456789")
            if (includeSpecial) append("!@#\$%^&*()-_=+[]{}|;:,.<>?")
        }
        require(charset.isNotEmpty()) { "At least one character set must be selected" }
        val random = SecureRandom()
        return (1..length).map { charset[random.nextInt(charset.length)] }.joinToString("")
    }

    fun evaluatePasswordStrength(password: String): com.securesyncvault.domain.model.PasswordStrength {
        var score = 0
        if (password.length >= 8) score++
        if (password.length >= 12) score++
        if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
        if (password.any { it.isDigit() }) score++
        if (password.any { !it.isLetterOrDigit() }) score++

        return when {
            score <= 1 -> com.securesyncvault.domain.model.PasswordStrength.VERY_WEAK
            score == 2 -> com.securesyncvault.domain.model.PasswordStrength.WEAK
            score == 3 -> com.securesyncvault.domain.model.PasswordStrength.FAIR
            score == 4 -> com.securesyncvault.domain.model.PasswordStrength.STRONG
            else -> com.securesyncvault.domain.model.PasswordStrength.VERY_STRONG
        }
    }

    companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val VAULT_KEY_ALIAS = "secure_sync_vault_key"
        const val AUTH_KEY_ALIAS = "secure_sync_auth_key"
        private const val AES_TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

data class EncryptedData(val ciphertext: String, val iv: String)
data class HashedPassword(val hash: String, val salt: String)

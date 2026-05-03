package com.securesyncvault.utils

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for CryptoManager — covers password hashing, strength evaluation,
 * and secure password generation (no Android Keystore used in unit tests;
 * encrypt/decrypt require instrumented tests).
 */
class CryptoManagerTest {

    private lateinit var cryptoManager: CryptoManager

    @Before
    fun setUp() {
        cryptoManager = CryptoManager()
    }

    // ─── Password hashing ─────────────────────────────────────────────────

    @Test
    fun `hashPassword produces deterministic result with same salt`() {
        val hashed = cryptoManager.hashPassword("MyS3cur3P@ss", salt = "fixed_salt")
        val hashed2 = cryptoManager.hashPassword("MyS3cur3P@ss", salt = "fixed_salt")
        assertEquals(hashed.hash, hashed2.hash)
    }

    @Test
    fun `hashPassword with different salts produces different hashes`() {
        val h1 = cryptoManager.hashPassword("password", salt = "salt1")
        val h2 = cryptoManager.hashPassword("password", salt = "salt2")
        assertNotEquals(h1.hash, h2.hash)
    }

    @Test
    fun `verifyPassword returns true for correct password`() {
        val hashed = cryptoManager.hashPassword("correct_password")
        assertTrue(cryptoManager.verifyPassword("correct_password", hashed))
    }

    @Test
    fun `verifyPassword returns false for wrong password`() {
        val hashed = cryptoManager.hashPassword("correct_password")
        assertFalse(cryptoManager.verifyPassword("wrong_password", hashed))
    }

    // ─── Password strength ────────────────────────────────────────────────

    @Test
    fun `evaluatePasswordStrength returns VERY_WEAK for short simple password`() {
        val strength = cryptoManager.evaluatePasswordStrength("abc")
        assertEquals(com.securesyncvault.domain.model.PasswordStrength.VERY_WEAK, strength)
    }

    @Test
    fun `evaluatePasswordStrength returns VERY_STRONG for complex long password`() {
        val strength = cryptoManager.evaluatePasswordStrength("MyP@ssw0rd!isVeryL0ng")
        assertEquals(com.securesyncvault.domain.model.PasswordStrength.VERY_STRONG, strength)
    }

    @Test
    fun `evaluatePasswordStrength FAIR for 8+ chars with upper and lower only`() {
        val strength = cryptoManager.evaluatePasswordStrength("AbcdefGh")
        assertTrue(strength.score >= 2)
    }

    // ─── Password generator ───────────────────────────────────────────────

    @Test
    fun `generateSecurePassword respects length`() {
        val pwd = cryptoManager.generateSecurePassword(length = 24)
        assertEquals(24, pwd.length)
    }

    @Test
    fun `generateSecurePassword contains only lowercase when others disabled`() {
        val pwd = cryptoManager.generateSecurePassword(
            length = 32,
            includeLowercase = true,
            includeUppercase = false,
            includeDigits = false,
            includeSpecial = false
        )
        assertTrue(pwd.all { it.isLowerCase() })
    }

    @Test
    fun `generateSecurePassword includes special chars when requested`() {
        // Generate enough to statistically guarantee a special char appears
        val pwd = cryptoManager.generateSecurePassword(
            length = 64,
            includeLowercase = true,
            includeUppercase = true,
            includeDigits = true,
            includeSpecial = true
        )
        val specialChars = "!@#\$%^&*()-_=+[]{}|;:,.<>?"
        assertTrue(pwd.any { it in specialChars })
    }

    @Test(expected = IllegalArgumentException::class)
    fun `generateSecurePassword throws when all charsets disabled`() {
        cryptoManager.generateSecurePassword(
            includeLowercase = false,
            includeUppercase = false,
            includeDigits = false,
            includeSpecial = false
        )
    }

    @Test
    fun `two generated passwords are not equal (randomness check)`() {
        val p1 = cryptoManager.generateSecurePassword(20)
        val p2 = cryptoManager.generateSecurePassword(20)
        // Statistically impossible to collide on 20-char passwords
        assertNotEquals(p1, p2)
    }
}

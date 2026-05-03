package com.securesyncvault.test

import com.securesyncvault.utils.CryptoManager
import com.securesyncvault.domain.model.PasswordStrength
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for password strength evaluation and hash verification
 * (the parts of CryptoManager testable without Android Keystore).
 */
class PasswordStrengthTest {

    private lateinit var crypto: CryptoManager

    @Before
    fun setUp() {
        crypto = CryptoManager()
    }

    @Test fun `very weak — 3 chars lowercase`() {
        assertEquals(PasswordStrength.VERY_WEAK, crypto.evaluatePasswordStrength("abc"))
    }

    @Test fun `very weak — 6 chars lowercase only`() {
        assertEquals(PasswordStrength.VERY_WEAK, crypto.evaluatePasswordStrength("abcdef"))
    }

    @Test fun `weak — 8 chars lowercase only`() {
        val s = crypto.evaluatePasswordStrength("abcdefgh")
        assertTrue(s.score <= 1) // 8 chars = +1, but no upper/digit/special
    }

    @Test fun `fair — 8 chars mixed case`() {
        val s = crypto.evaluatePasswordStrength("AbCdEfGh")
        assertEquals(PasswordStrength.FAIR, s)
    }

    @Test fun `strong — 12 chars mixed case with digit`() {
        val s = crypto.evaluatePasswordStrength("AbCdEfGh1234")
        assertEquals(PasswordStrength.STRONG, s)
    }

    @Test fun `very strong — all categories long password`() {
        val s = crypto.evaluatePasswordStrength("MyP@ssw0rd!isVeryL0ng")
        assertEquals(PasswordStrength.VERY_STRONG, s)
    }

    @Test fun `empty string is very weak`() {
        val s = crypto.evaluatePasswordStrength("")
        assertEquals(PasswordStrength.VERY_WEAK, s)
    }

    @Test fun `score ordering is correct`() {
        assertTrue(PasswordStrength.VERY_WEAK.score < PasswordStrength.WEAK.score)
        assertTrue(PasswordStrength.WEAK.score < PasswordStrength.FAIR.score)
        assertTrue(PasswordStrength.FAIR.score < PasswordStrength.STRONG.score)
        assertTrue(PasswordStrength.STRONG.score < PasswordStrength.VERY_STRONG.score)
    }

    // ─── Generator edge cases ─────────────────────────────────────────────

    @Test fun `generator length 8 minimum`() {
        val p = crypto.generateSecurePassword(8, true, false, false, false)
        assertEquals(8, p.length)
    }

    @Test fun `generator length 64 maximum`() {
        val p = crypto.generateSecurePassword(64)
        assertEquals(64, p.length)
    }

    @Test fun `generator uppercase only`() {
        val p = crypto.generateSecurePassword(32, false, true, false, false)
        assertTrue(p.all { it.isUpperCase() })
    }

    @Test fun `generator digits only`() {
        val p = crypto.generateSecurePassword(20, false, false, true, false)
        assertTrue(p.all { it.isDigit() })
    }

    // ─── Hash consistency ─────────────────────────────────────────────────

    @Test fun `same input same salt same hash`() {
        val h1 = crypto.hashPassword("test", "salt123")
        val h2 = crypto.hashPassword("test", "salt123")
        assertEquals(h1.hash, h2.hash)
    }

    @Test fun `verify true for matching password`() {
        val h = crypto.hashPassword("correct_horse_battery_staple")
        assertTrue(crypto.verifyPassword("correct_horse_battery_staple", h))
    }

    @Test fun `verify false for wrong password`() {
        val h = crypto.hashPassword("correct")
        assertFalse(crypto.verifyPassword("incorrect", h))
    }

    @Test fun `hash is not stored in plaintext`() {
        val h = crypto.hashPassword("my_password")
        assertFalse(h.hash.contains("my_password"))
    }

    @Test fun `different passwords different hashes`() {
        val h1 = crypto.hashPassword("password1", "same_salt")
        val h2 = crypto.hashPassword("password2", "same_salt")
        assertNotEquals(h1.hash, h2.hash)
    }
}

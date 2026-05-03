package com.securesyncvault.utils

import dev.turingcomplete.kotlinonetimepassword.GoogleAuthenticator
import dev.turingcomplete.kotlinonetimepassword.RandomSecretGenerator
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TotpManager @Inject constructor() {

    private val base32Chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    /**
     * Generates a new Base32 encoded secret.
     */
    fun generateSecret(): String {
        val bytes = RandomSecretGenerator().createRandomSecret(20)
        return encodeBase32(bytes)
    }

    private fun encodeBase32(bytes: ByteArray): String {
        var i = 0
        var index = 0
        var digit = 0
        var currByte: Int
        var nextByte: Int
        val base32 = StringBuilder((bytes.size + 7) * 8 / 5)

        while (i < bytes.size) {
            currByte = if (bytes[i] >= 0) bytes[i].toInt() else bytes[i].toInt() + 256
            if (index > 3) {
                if (i + 1 < bytes.size) {
                    nextByte = if (bytes[i + 1] >= 0) bytes[i + 1].toInt() else bytes[i + 1].toInt() + 256
                } else {
                    nextByte = 0
                }
                digit = currByte and (0xFF shr index)
                index = (index + 5) % 8
                digit = digit shl index
                digit = digit or (nextByte shr (8 - index))
                i++
            } else {
                digit = (currByte shr (8 - (index + 5))) and 0x1F
                index = (index + 5) % 8
                if (index == 0) i++
            }
            base32.append(base32Chars[digit])
        }
        return base32.toString()
    }

    fun getQrCodeUri(email: String, secret: String, issuer: String = "SecureSyncVault"): String {
        val encodedEmail = URLEncoder.encode(email, "UTF-8")
        val encodedIssuer = URLEncoder.encode(issuer, "UTF-8")
        // The secret in the URI must be Base32
        return "otpauth://totp/$encodedIssuer:$encodedEmail?secret=$secret&issuer=$encodedIssuer"
    }

    /**
     * Validates the provided code against the secret.
     */
    fun isValid(secret: String, code: String): Boolean {
        return try {
            val auth = GoogleAuthenticator(secret)
            auth.isValid(code)
        } catch (e: Exception) {
            false
        }
    }
}

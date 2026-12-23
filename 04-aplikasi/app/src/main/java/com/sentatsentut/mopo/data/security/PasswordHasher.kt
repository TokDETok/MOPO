package com.sentatsentut.mopo.data.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class PasswordHashResult(
    val hashHex: String,
    val saltHex: String
)

/**
 * Cryptographic password hashing compatible 100% with 04-backend-lokal/server.py:
 * PBKDF2WithHmacSHA256, 120_000 iterations, 256-bit (32-byte / 64 hex chars) key,
 * 16-byte (32 hex chars) cryptographically random salt, constant-time verification.
 * Fully supported natively on Android 8.0+ (minSdk = 26).
 */
object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    const val ITERATIONS = 120_000
    const val KEY_LENGTH_BITS = 256
    const val SALT_BYTES = 16

    private val secureRandom = SecureRandom()

    fun generateSaltHex(): String {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        return bytesToHex(salt)
    }

    fun hashPassword(password: String, saltHex: String = generateSaltHex()): PasswordHashResult {
        val saltBytes = hexToBytes(saltHex)
        val spec = PBEKeySpec(password.toCharArray(), saltBytes, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            val hashBytes = factory.generateSecret(spec).encoded
            PasswordHashResult(
                hashHex = bytesToHex(hashBytes),
                saltHex = saltHex.lowercase()
            )
        } finally {
            spec.clearPassword()
        }
    }

    fun verifyPassword(password: String, storedHashHex: String, storedSaltHex: String): Boolean {
        if (password.isEmpty() || storedHashHex.isBlank() || storedSaltHex.isBlank()) {
            return false
        }
        return runCatching {
            val computed = hashPassword(password, storedSaltHex).hashHex
            MessageDigest.isEqual(
                computed.lowercase().toByteArray(Charsets.UTF_8),
                storedHashHex.lowercase().toByteArray(Charsets.UTF_8)
            )
        }.getOrDefault(false)
    }

    private fun bytesToHex(bytes: ByteArray): String {
        val hexChars = CharArray(bytes.size * 2)
        val digits = "0123456789abcdef"
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            hexChars[i * 2] = digits[v ushr 4]
            hexChars[i * 2 + 1] = digits[v and 0x0F]
        }
        return String(hexChars)
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim()
        require(clean.length % 2 == 0) { "Invalid hex length" }
        val result = ByteArray(clean.length / 2)
        for (i in result.indices) {
            val hi = Character.digit(clean[i * 2], 16)
            val lo = Character.digit(clean[i * 2 + 1], 16)
            require(hi >= 0 && lo >= 0) { "Invalid hex character" }
            result[i] = ((hi shl 4) + lo).toByte()
        }
        return result
    }
}

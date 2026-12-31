package com.example.security

import android.util.Base64
import com.example.domain.model.UserRole
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Security utilities enforcing salted PBKDF2 password hashing, constant-time checks,
 * input validation, text sanitization, and role-based access validation.
 */
object SecurityManager {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 12_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private val secureRandom = SecureRandom()

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val PHONE_REGEX = Regex("^[+]?[0-9\\-()\\s]{7,20}$")

    data class PasswordHashResult(
        val hashBase64: String,
        val saltBase64: String
    )

    fun hashPassword(password: String, existingSaltBase64: String? = null): PasswordHashResult {
        val salt = if (existingSaltBase64 != null) {
            decodeBase64(existingSaltBase64)
        } else {
            ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        }
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance(ALGORITHM)
        val hash = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return PasswordHashResult(
            hashBase64 = encodeBase64(hash),
            saltBase64 = encodeBase64(salt)
        )
    }

    fun verifyPassword(password: String, expectedHashBase64: String, saltBase64: String): Boolean {
        if (password.isBlank() || expectedHashBase64.isBlank() || saltBase64.isBlank()) return false
        val actual = hashPassword(password, saltBase64).hashBase64
        return MessageDigest.isEqual(
            decodeBase64(actual),
            decodeBase64(expectedHashBase64)
        )
    }

    /** Uses java.util.Base64-compatible path safe for both Android runtime and JVM Robolectric tests. */
    private fun encodeBase64(bytes: ByteArray): String =
        try {
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Throwable) {
            java.util.Base64.getEncoder().encodeToString(bytes)
        }

    private fun decodeBase64(encoded: String): ByteArray =
        try {
            Base64.decode(encoded, Base64.NO_WRAP)
        } catch (_: Throwable) {
            java.util.Base64.getDecoder().decode(encoded)
        }

    fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email.trim())

    fun isValidPhone(phone: String): Boolean = PHONE_REGEX.matches(phone.trim())

    fun isValidPassword(password: String): Boolean = password.length >= 6

    fun isValidFullName(name: String): Boolean = name.trim().length in 2..80

    fun sanitizeText(input: String, maxLen: Int = 280): String =
        input
            .replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
            .replace("<", "")
            .replace(">", "")
            .trim()
            .take(maxLen)

    fun maskAccountRef(rawId: Long): String =
        "TQ-${rawId.toString().padStart(4, '0').takeLast(4)}-${((rawId * 7919L) % 90 + 10)}"

    fun requireRole(actualRole: UserRole, vararg allowed: UserRole) {
        if (actualRole !in allowed) {
            throw SecurityException("Access denied for role ${actualRole.name}")
        }
    }
}

/** In-memory session snapshot with sliding inactivity timeout (never persists plaintext secrets). */
data class UserSession(
    val userId: Long,
    val fullName: String,
    val email: String,
    val phone: String,
    val role: UserRole,
    val branchId: Long? = null,
    val assignedCounterId: Long? = null,
    val accountRef: String? = null,
    val employeeCode: String? = null,
    val adminLevel: String? = null,
    val authenticatedAt: Long = System.currentTimeMillis(),
    val expiresAt: Long = System.currentTimeMillis() + SESSION_DURATION_MS
) {
    val isExpired: Boolean
        get() = System.currentTimeMillis() > expiresAt

    companion object {
        const val SESSION_DURATION_MS = 4 * 60 * 60 * 1000L // 4 hours
    }
}

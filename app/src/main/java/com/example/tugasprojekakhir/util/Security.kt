package com.tokoberas.app.util

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** SEC-01: PIN disimpan sebagai hash PBKDF2 ber-salt, tidak pernah sebagai teks biasa. */
object PinHasher {
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256

    /** @return pasangan (hash, salt) dalam Base64. */
    fun hash(pin: String): Pair<String, String> {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return derive(pin, salt) to Base64.getEncoder().encodeToString(salt)
    }

    fun verify(pin: String, saltB64: String, hashB64: String): Boolean {
        val salt = Base64.getDecoder().decode(saltB64)
        return MessageDigest.isEqual(derive(pin, salt).toByteArray(), hashB64.toByteArray())
    }

    private fun derive(pin: String, salt: ByteArray): String {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return Base64.getEncoder().encodeToString(bytes)
    }
}

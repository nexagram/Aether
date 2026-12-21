package com.example.engine

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.math.log2

/**
 * Hardware-backed AES-256-GCM encryption engine for Aether's Password Vault,
 * plus cryptographically secure password generation and local strength/breach check.
 */
object CryptoVault {

    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "aether_vault_aes256_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    private val commonWeakPatterns = setOf(
        "123456", "password", "qwerty", "12345678", "111111", "admin",
        "letmein", "welcome", "monkey", "dragon", "abc123", "iloveyou",
        "123123", "000000", "passw0rd", "qwerty123", "football", "shadow",
    )

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    data class EncryptedPayload(val ciphertextBase64: String, val ivBase64: String)

    fun encrypt(plaintext: String): EncryptedPayload {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return EncryptedPayload(
            ciphertextBase64 = Base64.encodeToString(encrypted, Base64.NO_WRAP),
            ivBase64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP),
        )
    }

    fun decrypt(ciphertextBase64: String, ivBase64: String): String {
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val ct = Base64.decode(ciphertextBase64, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ct), Charsets.UTF_8)
        }.getOrDefault("•••••••• (зашифровано на другом устройстве)")
    }

    fun generatePassword(
        length: Int = 20,
        includeUpper: Boolean = true,
        includeDigits: Boolean = true,
        includeSymbols: Boolean = true,
    ): String {
        val lower = "abcdefghijkmnopqrstuvwxyz"
        val upper = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        val digits = "23456789"
        val symbols = "!@#$%^&*-_=+?"
        val pool = buildString {
            append(lower)
            if (includeUpper) append(upper)
            if (includeDigits) append(digits)
            if (includeSymbols) append(symbols)
        }
        val random = SecureRandom()
        val chars = CharArray(length.coerceIn(8, 64))
        var idx = 0
        chars[idx++] = lower[random.nextInt(lower.length)]
        if (includeUpper && idx < chars.size) chars[idx++] = upper[random.nextInt(upper.length)]
        if (includeDigits && idx < chars.size) chars[idx++] = digits[random.nextInt(digits.length)]
        if (includeSymbols && idx < chars.size) chars[idx++] = symbols[random.nextInt(symbols.length)]
        while (idx < chars.size) {
            chars[idx++] = pool[random.nextInt(pool.length)]
        }
        // Fisher-Yates shuffle
        for (i in chars.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        return String(chars)
    }

    fun evaluateStrength(password: String): Int {
        if (password.isEmpty()) return 0
        val lower = password.lowercase()
        if (commonWeakPatterns.any { lower == it || (it.length >= 6 && lower.contains(it)) }) {
            return 18
        }
        var pool = 0
        if (password.any { it.isLowerCase() }) pool += 26
        if (password.any { it.isUpperCase() }) pool += 26
        if (password.any { it.isDigit() }) pool += 10
        if (password.any { !it.isLetterOrDigit() }) pool += 24
        val entropy = if (pool > 0) password.length * log2(pool.toDouble()) else 0.0
        return ((entropy / 90.0) * 100.0).toInt().coerceIn(5, 100)
    }

    fun isCommonLeak(password: String): Boolean {
        val lower = password.lowercase().trim()
        return commonWeakPatterns.contains(lower) || lower.length < 8
    }
}

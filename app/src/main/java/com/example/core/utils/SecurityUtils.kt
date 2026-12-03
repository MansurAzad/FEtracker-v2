package com.example.core.utils

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Serializable
data class EncryptedBackupEnvelope(
    val app: String = "firoza_incentive_tracker",
    val encrypted: Boolean = true,
    val v: Int = 1,
    val salt: String,
    val iv: String,
    val cipher: String
)

object SecurityUtils {
    private const val PBKDF2_ITERATIONS = 12_000
    private const val AES_KEY_BITS = 256
    private const val GCM_TAG_BITS = 128

    private val random = SecureRandom()
    private val json = Json { ignoreUnknownKeys = true }

    fun sha256Hex(text: String): String = sha256Hex(text.toByteArray(Charsets.UTF_8))

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun generateSaltBase64(numBytes: Int = 16): String {
        val bytes = ByteArray(numBytes)
        random.nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hashPin(pin: String, saltBase64: String): String {
        val salt = Base64.getDecoder().decode(saltBase64)
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return Base64.getEncoder().encodeToString(derived)
    }

    fun verifyPin(pin: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (pin.isBlank() || saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
        val actual = hashPin(pin, saltBase64)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHashBase64.toByteArray(Charsets.UTF_8)
        )
    }

    fun isEncryptedBackup(rawText: String): Boolean {
        val trimmed = rawText.trim()
        if (!trimmed.startsWith("{")) return false
        return runCatching {
            val env = json.decodeFromString<EncryptedBackupEnvelope>(trimmed)
            env.encrypted && env.cipher.isNotBlank() && env.salt.isNotBlank() && env.iv.isNotBlank()
        }.getOrDefault(false)
    }

    fun encryptBackupJson(plainJson: String, password: String): String {
        require(password.length >= 4) { "পাসওয়ার্ড কমপক্ষে ৪ অক্ষরের হতে হবে।" }
        val saltBytes = ByteArray(16).also { random.nextBytes(it) }
        val ivBytes = ByteArray(12).also { random.nextBytes(it) }
        val key = deriveAesKey(password, saltBytes)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, ivBytes))
        val encryptedBytes = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))

        val encoder = Base64.getEncoder()
        val envelope = EncryptedBackupEnvelope(
            salt = encoder.encodeToString(saltBytes),
            iv = encoder.encodeToString(ivBytes),
            cipher = encoder.encodeToString(encryptedBytes)
        )
        return json.encodeToString(envelope)
    }

    fun decryptBackupJson(rawEncrypted: String, password: String): Result<String> = runCatching {
        val env = json.decodeFromString<EncryptedBackupEnvelope>(rawEncrypted.trim())
        if (!env.encrypted) {
            return@runCatching rawEncrypted
        }
        if (password.isBlank()) {
            throw IllegalArgumentException("এই ব্যাকআপ ফাইলটি পাসওয়ার্ড-সুরক্ষিত। আনলক করতে পাসওয়ার্ড দিন।")
        }
        val decoder = Base64.getDecoder()
        val saltBytes = decoder.decode(env.salt)
        val ivBytes = decoder.decode(env.iv)
        val cipherBytes = decoder.decode(env.cipher)
        val key = deriveAesKey(password, saltBytes)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, ivBytes))
        val decrypted = try {
            cipher.doFinal(cipherBytes)
        } catch (_: Exception) {
            throw IllegalArgumentException("ভুল পাসওয়ার্ড বা নষ্ট এনক্রিপ্টেড ফাইল।")
        }
        String(decrypted, Charsets.UTF_8)
    }

    private fun deriveAesKey(password: String, saltBytes: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), saltBytes, PBKDF2_ITERATIONS, AES_KEY_BITS)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }
}

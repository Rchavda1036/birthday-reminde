package com.birthdayheadsup.app.backup

import kotlinx.serialization.json.Json
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts and decrypts portable full backup files (.bhu) using
 * PBKDF2WithHmacSHA256 (120,000 iterations) + AES-256-GCM authenticated encryption.
 *
 * File format:
 *   [4 bytes magic "BHU1"] [16 bytes salt] [12 bytes GCM IV] [ciphertext + 16 byte auth tag]
 */
object EncryptedBackupCodec {
    private val MAGIC = byteArrayOf('B'.code.toByte(), 'H'.code.toByte(), 'U'.code.toByte(), '1'.code.toByte())
    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val GCM_TAG_BITS = 128
    private const val KEY_BITS = 256
    private const val ITERATIONS = 120_000

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encrypt(payload: FullEncryptedBackupPayload, passphrase: String): ByteArray {
        require(passphrase.length >= 4) { "Passphrase must be at least 4 characters." }
        val plainBytes = json.encodeToString(FullEncryptedBackupPayload.serializer(), payload)
            .toByteArray(StandardCharsets.UTF_8)

        val salt = ByteArray(SALT_LEN).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { SecureRandom().nextBytes(it) }
        val key = deriveKey(passphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plainBytes)

        return ByteBuffer.allocate(MAGIC.size + salt.size + iv.size + ciphertext.size)
            .put(MAGIC)
            .put(salt)
            .put(iv)
            .put(ciphertext)
            .array()
    }

    fun decrypt(bytes: ByteArray, passphrase: String): FullEncryptedBackupPayload {
        require(bytes.size > MAGIC.size + SALT_LEN + IV_LEN + 16) {
            "Invalid or corrupted backup file."
        }
        val magicSlice = bytes.copyOfRange(0, MAGIC.size)
        require(magicSlice.contentEquals(MAGIC)) {
            "Unrecognized backup file format."
        }

        val salt = bytes.copyOfRange(MAGIC.size, MAGIC.size + SALT_LEN)
        val iv = bytes.copyOfRange(MAGIC.size + SALT_LEN, MAGIC.size + SALT_LEN + IV_LEN)
        val ciphertext = bytes.copyOfRange(MAGIC.size + SALT_LEN + IV_LEN, bytes.size)

        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plainBytes = try {
            cipher.doFinal(ciphertext)
        } catch (_: Exception) {
            throw IllegalArgumentException("Incorrect passphrase or corrupted backup file.")
        }

        val text = String(plainBytes, StandardCharsets.UTF_8)
        return json.decodeFromString(FullEncryptedBackupPayload.serializer(), text)
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val derived = factory.generateSecret(spec).encoded
        return SecretKeySpec(derived, "AES")
    }
}

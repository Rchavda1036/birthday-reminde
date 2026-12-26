package com.birthdayheadsup.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Generates and stores a 256-bit SQLCipher database passphrase wrapped by an
 * AES-256-GCM key held inside the hardware-backed Android Keystore.
 */
object DatabaseKeyManager {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "birthday_heads_up_db_master_key_v1"
    private const val PREFS_NAME = "bhu_keystore_prefs"
    private const val PREF_CIPHERTEXT = "wrapped_db_key_ct"
    private const val PREF_IV = "wrapped_db_key_iv"
    private const val GCM_TAG_BITS = 128

    fun getOrCreateDatabasePassphrase(context: Context): ByteArray {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val storedCt = prefs.getString(PREF_CIPHERTEXT, null)
        val storedIv = prefs.getString(PREF_IV, null)

        val masterKey = getOrCreateMasterKey()
        if (storedCt != null && storedIv != null) {
            return try {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                val spec = GCMParameterSpec(GCM_TAG_BITS, Base64.decode(storedIv, Base64.NO_WRAP))
                cipher.init(Cipher.DECRYPT_MODE, masterKey, spec)
                cipher.doFinal(Base64.decode(storedCt, Base64.NO_WRAP))
            } catch (_: Exception) {
                // Re-key only if Keystore entry was invalidated and cannot decrypt
                generateAndStorePassphrase(prefs, masterKey)
            }
        }
        return generateAndStorePassphrase(prefs, masterKey)
    }

    private fun generateAndStorePassphrase(
        prefs: android.content.SharedPreferences,
        masterKey: SecretKey
    ): ByteArray {
        val rawPassphrase = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, masterKey)
        val ciphertext = cipher.doFinal(rawPassphrase)
        val iv = cipher.iv
        prefs.edit()
            .putString(PREF_CIPHERTEXT, Base64.encodeToString(ciphertext, Base64.NO_WRAP))
            .putString(PREF_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
            .apply()
        return rawPassphrase
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }
}

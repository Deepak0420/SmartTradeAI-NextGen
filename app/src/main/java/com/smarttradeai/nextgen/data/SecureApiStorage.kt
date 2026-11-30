
package com.smarttradeai.nextgen.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class BinanceApiCredentials(
    val apiKey: String,
    val apiSecret: String
)

object SecureApiStorage {

    private const val PREFS = "smarttrade_secure_api"
    private const val KEY_API = "encrypted_api_key"
    private const val KEY_SECRET = "encrypted_api_secret"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "SmartTradeAI_Binance_Key"

    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAG_LENGTH = 128

    @Synchronized
    fun save(
        context: Context,
        apiKey: String,
        apiSecret: String
    ): Boolean {
        if (apiKey.isBlank() || apiSecret.isBlank()) {
            return false
        }

        return try {
            val encryptedKey = encrypt(apiKey)
            val encryptedSecret = encrypt(apiSecret)

            context.getSharedPreferences(
                PREFS,
                Context.MODE_PRIVATE
            ).edit()
                .putString(KEY_API, encryptedKey)
                .putString(KEY_SECRET, encryptedSecret)
                .commit()

        } catch (_: Exception) {
            false
        }
    }

    @Synchronized
    fun get(context: Context): BinanceApiCredentials? {
        return try {
            val prefs = context.getSharedPreferences(
                PREFS,
                Context.MODE_PRIVATE
            )

            val savedKey = prefs.getString(KEY_API, null)
                ?: return null

            val savedSecret = prefs.getString(KEY_SECRET, null)
                ?: return null

            BinanceApiCredentials(
                apiKey = decrypt(savedKey),
                apiSecret = decrypt(savedSecret)
            )

        } catch (_: Exception) {
            null
        }
    }

    @Synchronized
    fun clear(context: Context) {
        context.getSharedPreferences(
            PREFS,
            Context.MODE_PRIVATE
        ).edit()
            .remove(KEY_API)
            .remove(KEY_SECRET)
            .commit()
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)

        cipher.init(
            Cipher.ENCRYPT_MODE,
            getOrCreateSecretKey()
        )

        val encrypted = cipher.doFinal(
            value.toByteArray(Charsets.UTF_8)
        )

        val iv = Base64.encodeToString(
            cipher.iv,
            Base64.NO_WRAP
        )

        val data = Base64.encodeToString(
            encrypted,
            Base64.NO_WRAP
        )

        return "$iv.$data"
    }

    private fun decrypt(value: String): String {
        val parts = value.split(".", limit = 2)

        require(parts.size == 2) {
            "Invalid encrypted data"
        }

        val iv = Base64.decode(
            parts[0],
            Base64.NO_WRAP
        )

        val encrypted = Base64.decode(
            parts[1],
            Base64.NO_WRAP
        )

        val cipher = Cipher.getInstance(TRANSFORMATION)

        cipher.init(
            Cipher.DECRYPT_MODE,
            getOrCreateSecretKey(),
            GCMParameterSpec(TAG_LENGTH, iv)
        )

        return String(
            cipher.doFinal(encrypted),
            Charsets.UTF_8
        )
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(
            ANDROID_KEYSTORE
        )

        keyStore.load(null)

        val existingKey = keyStore.getKey(
            KEY_ALIAS,
            null
        ) as? SecretKey

        if (existingKey != null) {
            return existingKey
        }

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )

        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or
                KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(
                KeyProperties.BLOCK_MODE_GCM
            )
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()

        generator.init(spec)

        return generator.generateKey()
    }
}

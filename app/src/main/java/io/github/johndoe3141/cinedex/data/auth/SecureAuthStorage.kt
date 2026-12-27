package io.github.johndoe3141.cinedex.data.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Snapshot of a signed-in user's TMDB v4 credentials stored on device.
 */
data class StoredSession(
    val accessToken: String,
    val accountId: String,
    val username: String,
    val sessionIdV3: String? = null
)

/**
 * Persists TMDB user tokens encrypted at rest using an Android Keystore AES-256-GCM key.
 *
 * Why Android Keystore?
 * The symmetric encryption key lives inside Android's system Keystore (hardware-backed on modern
 * devices) and never gets written to disk alongside the SharedPreferences XML file.
 */
class SecureAuthStorage(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun savePendingRequestToken(requestToken: String) {
        prefs.edit()
            .putString(KEY_PENDING_REQUEST_TOKEN, encrypt(requestToken))
            .apply()
    }

    fun getPendingRequestToken(): String? {
        val raw = prefs.getString(KEY_PENDING_REQUEST_TOKEN, null) ?: return null
        return decrypt(raw)
    }

    fun clearPendingRequestToken() {
        prefs.edit().remove(KEY_PENDING_REQUEST_TOKEN).apply()
    }

    fun saveSession(session: StoredSession) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, encrypt(session.accessToken))
            .putString(KEY_ACCOUNT_ID, session.accountId)
            .putString(KEY_USERNAME, session.username)
            .apply {
                if (session.sessionIdV3 != null) {
                    putString(KEY_SESSION_ID_V3, encrypt(session.sessionIdV3))
                } else {
                    remove(KEY_SESSION_ID_V3)
                }
            }
            .remove(KEY_PENDING_REQUEST_TOKEN)
            .apply()
    }

    fun loadSession(): StoredSession? {
        val encryptedToken = prefs.getString(KEY_ACCESS_TOKEN, null) ?: return null
        val accountId = prefs.getString(KEY_ACCOUNT_ID, null) ?: return null
        val username = prefs.getString(KEY_USERNAME, null) ?: "TMDB User"
        val accessToken = decrypt(encryptedToken) ?: return null
        val sessionIdV3 = prefs.getString(KEY_SESSION_ID_V3, null)?.let(::decrypt)

        return StoredSession(
            accessToken = accessToken,
            accountId = accountId,
            username = username,
            sessionIdV3 = sessionIdV3
        )
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_ACCOUNT_ID)
            .remove(KEY_USERNAME)
            .remove(KEY_SESSION_ID_V3)
            .remove(KEY_PENDING_REQUEST_TOKEN)
            .apply()
    }

    // --- AES-256-GCM encryption via Android Keystore ---

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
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

    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String? {
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_LENGTH_BYTES) return null
            val iv = combined.copyOfRange(0, GCM_IV_LENGTH_BYTES)
            val ciphertext = combined.copyOfRange(GCM_IV_LENGTH_BYTES, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateSecretKey(),
                GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
            )
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }

    companion object {
        private const val PREFS_NAME = "cinedex_secure_auth"
        private const val KEY_ALIAS = "cinedex_tmdb_auth_aes_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH_BYTES = 12
        private const val GCM_TAG_LENGTH_BITS = 128

        private const val KEY_PENDING_REQUEST_TOKEN = "pending_request_token"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_ACCOUNT_ID = "account_id"
        private const val KEY_USERNAME = "username"
        private const val KEY_SESSION_ID_V3 = "session_id_v3"
    }
}

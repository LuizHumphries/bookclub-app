package com.bookclub.app.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object CredentialKey {
    const val SessionToken = "session_token"
    /** Firebase installation identifiers are credentials: keep them encrypted at rest. */
    const val FirebaseInstallationId = "firebase_installation_id"
    const val PushRegistrationPending = "push_registration_pending"
    const val PushRegistrationMutation = "push_registration_mutation"
    const val PushRegistrationAccount = "push_registration_account"
    /** Account for which the cached FID registration was last accepted by the API. */
    const val PushRegistrationSyncedAccount = "push_registration_synced_account"
    /** FID used by the pending upsert attempt, so its idempotency key is FID-scoped. */
    const val PushRegistrationInstallationId = "push_registration_installation_id"
    /** Creation time for the pending mutation, used to bound idempotency-key reuse. */
    const val PushRegistrationMutationTimestamp = "push_registration_mutation_timestamp"
    const val PushRegistrationTimestamp = "push_registration_timestamp"
    const val PushConsent = "push_consent"
    const val PushConsentAccount = "push_consent_account"
    const val PendingMutationJournal = "pending_mutation_journal"
}

interface CredentialStore {
    fun read(key: String): String?
    fun write(key: String, value: String)
    fun delete(key: String)
}

/**
 * AES/GCM ciphertext lives in private SharedPreferences; its non-exportable key lives in
 * Android Keystore. No credential is ever stored as preference plaintext.
 */
class AndroidKeystoreCredentialStore(context: Context) : CredentialStore {
    private val preferences = context.getSharedPreferences(PreferencesName, Context.MODE_PRIVATE)
    private val lock = Any()

    override fun read(key: String): String? = synchronized(lock) {
        val encoded = preferences.getString(key, null) ?: return@synchronized null
        try {
            val payload = Base64.decode(encoded, Base64.NO_WRAP)
            require(payload.size > HeaderSize)
            require(payload[0] == PayloadVersion)
            val iv = payload.copyOfRange(1, HeaderSize)
            val ciphertext = payload.copyOfRange(HeaderSize, payload.size)
            val cipher = Cipher.getInstance(Transformation)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(TagBits, iv))
            cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
        } catch (_: Exception) {
            // Corrupt/unreadable credential is safer as signed out than as a crash loop.
            preferences.edit().remove(key).apply()
            null
        }
    }

    override fun write(key: String, value: String) = synchronized(lock) {
        val cipher = Cipher.getInstance(Transformation)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey(), SecureRandom())
        val ciphertext = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val payload = byteArrayOf(PayloadVersion) + cipher.iv + ciphertext
        val encoded = Base64.encodeToString(payload, Base64.NO_WRAP)
        check(preferences.edit().putString(key, encoded).commit()) {
            "Protected credential persistence failed"
        }
    }

    override fun delete(key: String) = synchronized(lock) {
        preferences.edit().remove(key).commit()
        Unit
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KeyStoreName).apply { load(null) }
        (keyStore.getKey(KeyAlias, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KeyStoreName)
        generator.init(
            KeyGenParameterSpec.Builder(
                KeyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val PreferencesName = "bookclub.protected_credentials"
        const val KeyStoreName = "AndroidKeyStore"
        const val KeyAlias = "bookclub.credentials.aes.v1"
        const val Transformation = "AES/GCM/NoPadding"
        const val TagBits = 128
        const val IvBytes = 12
        const val HeaderSize = 1 + IvBytes
        const val PayloadVersion: Byte = 1
    }
}

/** Matches iOS ResilientTokenStore: a refused keystore write keeps this launch usable and visible. */
class ResilientCredentialStore(
    private val protectedStore: CredentialStore,
) : CredentialStore {
    private val memory = ConcurrentHashMap<String, String>()

    @Volatile
    var sessionIsMemoryOnly: Boolean = false
        private set

    override fun read(key: String): String? = memory[key] ?: protectedStore.read(key)

    override fun write(key: String, value: String) {
        try {
            protectedStore.write(key, value)
            memory.remove(key)
            if (key == CredentialKey.SessionToken) sessionIsMemoryOnly = false
        } catch (_: Exception) {
            memory[key] = value
            if (key == CredentialKey.SessionToken) sessionIsMemoryOnly = true
        }
    }

    override fun delete(key: String) {
        memory.remove(key)
        runCatching { protectedStore.delete(key) }
        if (key == CredentialKey.SessionToken) sessionIsMemoryOnly = false
    }
}

class InMemoryCredentialStore : CredentialStore {
    private val values = ConcurrentHashMap<String, String>()

    override fun read(key: String): String? = values[key]

    override fun write(key: String, value: String) {
        values[key] = value
    }

    override fun delete(key: String) {
        values.remove(key)
    }
}

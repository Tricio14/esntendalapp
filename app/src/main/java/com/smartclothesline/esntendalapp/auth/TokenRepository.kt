package com.smartclothesline.esntendalapp.auth

/** Minimal key-value persistence, so the token logic can be tested without Android. */
interface KeyValueStore {
    fun get(key: String): String?
    fun put(key: String, value: String)
    fun remove(key: String)
}

/**
 * Persists the auth token encrypted with [TokenCipher].
 *
 * - The decrypted token is cached in memory, because it is read on every API request.
 * - Tokens saved in plaintext by older app versions are encrypted transparently on first read.
 * - If the stored value cannot be decrypted (e.g. the Keystore key was lost after a
 *   restore or OS reset), it is deleted and the user simply has to log in again.
 * - If encryption itself fails, the token is kept in memory only: never written in plaintext.
 */
class TokenRepository(
    private val store: KeyValueStore,
    private val cipher: TokenCipher,
    private val onError: (String) -> Unit = {},
) {
    @Volatile private var cached: String? = null

    @Synchronized
    fun save(token: String) {
        cached = token
        try {
            store.put(KEY, cipher.encrypt(token))
        } catch (e: Exception) {
            store.remove(KEY)
            onError("Token encryption failed (${e.javaClass.simpleName}); keeping it in memory only")
        }
    }

    @Synchronized
    fun get(): String? {
        cached?.let { return it }
        val stored = store.get(KEY) ?: return null

        val token = if (TokenCipher.isEncrypted(stored)) {
            try { cipher.decrypt(stored) } catch (e: Exception) { null }
        } else {
            stored // legacy plaintext value: migrate below
        }

        if (token.isNullOrEmpty()) {
            store.remove(KEY)
            onError("Stored token could not be decrypted; it was discarded")
            return null
        }
        if (!TokenCipher.isEncrypted(stored)) save(token) // migrate legacy plaintext
        cached = token
        return token
    }

    @Synchronized
    fun clear() {
        cached = null
        store.remove(KEY)
    }

    companion object {
        const val KEY = "auth_token"
    }
}

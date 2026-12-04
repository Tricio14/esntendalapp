package com.smartclothesline.esntendalapp.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class TokenRepositoryTest {

    private class MapStore : KeyValueStore {
        val map = mutableMapOf<String, String>()
        override fun get(key: String) = map[key]
        override fun put(key: String, value: String) { map[key] = value }
        override fun remove(key: String) { map.remove(key) }
    }

    private fun newKey(): SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    private val key = newKey()
    private val store = MapStore()
    private val errors = mutableListOf<String>()
    private fun repo(cipher: TokenCipher = TokenCipher { key }) = TokenRepository(store, cipher) { errors += it }

    @Test
    fun savedTokenIsEncryptedAtRest() {
        repo().save("secret-token-123")
        val raw = store.map[TokenRepository.KEY]!!
        assertTrue(TokenCipher.isEncrypted(raw))
        assertFalse(raw.contains("secret-token-123"))
    }

    @Test
    fun tokenSurvivesProcessRestart() {
        repo().save("secret-token-123")
        assertEquals("secret-token-123", repo().get()) // fresh instance = no memory cache
    }

    @Test
    fun legacyPlaintextTokenIsMigrated() {
        store.map[TokenRepository.KEY] = "legacy-plain-token"
        assertEquals("legacy-plain-token", repo().get())
        val raw = store.map[TokenRepository.KEY]!!
        assertTrue("legacy value was not re-encrypted", TokenCipher.isEncrypted(raw))
        assertEquals("legacy-plain-token", repo().get())
    }

    @Test
    fun undecryptableTokenIsDiscarded() {
        repo().save("secret-token-123")
        val withNewKey = repo(TokenCipher { newKey() }) // e.g. Keystore key lost after a restore
        assertNull(withNewKey.get())
        assertNull(store.map[TokenRepository.KEY])
        assertEquals(1, errors.size)
    }

    @Test
    fun clearRemovesTokenFromMemoryAndDisk() {
        val r = repo()
        r.save("secret-token-123")
        r.clear()
        assertNull(r.get())
        assertTrue(store.map.isEmpty())
    }

    @Test
    fun encryptionFailureNeverFallsBackToPlaintext() {
        val broken = TokenCipher { throw IllegalStateException("keystore unavailable") }
        val r = repo(broken)
        r.save("secret-token-123")
        assertEquals("secret-token-123", r.get()) // session still works in memory
        assertNull(store.map[TokenRepository.KEY]) // but nothing written to disk
        assertEquals(1, errors.size)
        assertFalse(errors.single().contains("secret-token-123"))
    }

    @Test
    fun missingTokenReturnsNull() = assertNull(repo().get())
}

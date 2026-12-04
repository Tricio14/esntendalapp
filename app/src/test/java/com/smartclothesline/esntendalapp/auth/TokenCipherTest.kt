package com.smartclothesline.esntendalapp.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class TokenCipherTest {

    private fun newKey(): SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    private val key = newKey()
    private val cipher = TokenCipher { key }
    private val token = "9944b09199c62bcf9418ad846dd0e4bbdfc6ee4b"

    @Test
    fun roundTrip() = assertEquals(token, cipher.decrypt(cipher.encrypt(token)))

    @Test
    fun storedValueDoesNotContainThePlaintext() {
        val stored = cipher.encrypt(token)
        assertTrue(stored.startsWith(TokenCipher.PREFIX))
        assertFalse(stored.contains(token))
    }

    @Test
    fun eachEncryptionUsesAFreshIv() =
        assertNotEquals(cipher.encrypt(token), cipher.encrypt(token))

    @Test
    fun tamperedCiphertextIsRejected() {
        val stored = cipher.encrypt(token)
        val last = stored.last()
        val tampered = stored.dropLast(1) + (if (last == '0') '1' else '0')
        assertNull(cipher.decrypt(tampered))
    }

    @Test
    fun wrongKeyIsRejected() {
        val other = TokenCipher { newKey() }
        assertNull(other.decrypt(cipher.encrypt(token)))
    }

    @Test
    fun malformedValuesAreRejected() {
        listOf("", "v1:", "v1:zz:00", "v1:00", "v1:0011:", "plain-token", "v1:${"00".repeat(11)}:abcd")
            .forEach { assertNull("accepted '$it'", cipher.decrypt(it)) }
    }

    @Test
    fun unicodeSurvivesRoundTrip() = assertEquals("tökén✓", cipher.decrypt(cipher.encrypt("tökén✓")))
}

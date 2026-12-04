package com.smartclothesline.esntendalapp.security

import com.smartclothesline.esntendalapp.utils.SecurityUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class SecurityUtilsTest {
    @Test
    fun sha256MatchesKnownVectors() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", SecurityUtils.generateSHA256(""))
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", SecurityUtils.generateSHA256("abc"))
    }
}

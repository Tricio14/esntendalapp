package com.smartclothesline.esntendalapp.security

import com.smartclothesline.esntendalapp.utils.HttpLogPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HttpLogPolicyTest {

    @Test
    fun releaseBuildsLogNothing() =
        assertEquals(HttpLogPolicy.Level.NONE, HttpLogPolicy.levelFor(isDebugBuild = false))

    @Test
    fun debugBuildsLogHeadersOnly() =
        assertEquals(HttpLogPolicy.Level.HEADERS, HttpLogPolicy.levelFor(isDebugBuild = true))

    @Test
    fun policyHasNoBodyLevel() {
        // Bodies carry passwords and tokens; the policy must not even offer a body level.
        assertTrue(HttpLogPolicy.Level.values().none { it.name.contains("BODY") })
    }

    @Test
    fun authorizationAndCookiesAreRedacted() {
        val headers = HttpLogPolicy.redactedHeaders.map { it.lowercase() }
        listOf("authorization", "cookie", "set-cookie").forEach {
            assertTrue("$it must be redacted", it in headers)
        }
    }
}

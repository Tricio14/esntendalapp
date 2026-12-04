package com.smartclothesline.esntendalapp.security

import com.smartclothesline.esntendalapp.utils.LogSanitizer
import com.smartclothesline.esntendalapp.utils.LogSanitizer.MASK
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogSanitizerTest {

    private fun assertHidden(secret: String, input: String) {
        val out = LogSanitizer.sanitize(input)
        assertFalse("secret leaked in: $out", out.contains(secret))
        assertTrue("mask missing in: $out", out.contains(MASK))
    }

    @Test
    fun masksLoginRequestPassword() =
        assertHidden("hunter2!", """{"username":"ana","password":"hunter2!"}""")

    @Test
    fun masksRegisterPasswords() {
        val out = LogSanitizer.sanitize("""{"username":"ana","email":"a@b.pt","password1":"S3cret-1","password2":"S3cret-1"}""")
        assertFalse(out.contains("S3cret-1"))
        assertTrue(out.contains("\"username\":\"ana\""))
    }

    @Test
    fun masksTokenInLoginResponse() =
        assertHidden("9944b09199c62bcf9418ad846dd0e4bbdfc6ee4b", """{"token": "9944b09199c62bcf9418ad846dd0e4bbdfc6ee4b","username":"ana"}""")

    @Test
    fun masksPasswordWithEscapedQuotes() =
        assertHidden("a\\\"b", """{"password":"a\"b"}""")

    @Test
    fun keyMatchingIsCaseInsensitive() =
        assertHidden("topsecret", """{"Password":"topsecret"}""")

    @Test
    fun masksPairingCode() =
        assertHidden("481516", """{"serial_number":"ESP-01","pairing_code":"481516"}""")

    @Test
    fun masksAuthorizationHeaderLine() =
        assertHidden("abcdef123456", "Authorization: Token abcdef123456")

    @Test
    fun masksCookieHeaders() {
        assertHidden("sessionid=xyz", "Cookie: sessionid=xyz")
        assertHidden("csrftoken=abc", "Set-Cookie: csrftoken=abc; Path=/")
    }

    @Test
    fun masksBareTokenScheme() =
        assertHidden("abcdef1234567890", "sending header Token abcdef1234567890 to server")

    @Test
    fun masksFormEncodedFields() {
        val out = LogSanitizer.sanitize("username=ana&password=hunter2&next=/")
        assertEquals("username=ana&password=$MASK&next=/", out)
    }

    @Test
    fun masksWifiPassField() =
        assertHidden("minhapass", """{"ssid":"MEO-123","pass":"minhapass"}""")

    @Test
    fun leavesNonSensitiveContentUntouched() {
        val msg = """--> POST https://estendal.smartclothesline.org/api/device/mobile-control/ {"serial_number":"ESP-01","action":"open"}"""
        assertEquals(msg, LogSanitizer.sanitize(msg))
    }

    @Test
    fun doesNotMaskKeysThatOnlyContainASensitiveWord() {
        // "passport" / "bypass" must not be treated as "pass"
        val msg = "passport=PT123&bypass=1"
        assertEquals(msg, LogSanitizer.sanitize(msg))
    }

    @Test
    fun nullValuesAreLeftAlone() {
        val msg = """{"token":null}"""
        assertEquals(msg, LogSanitizer.sanitize(msg))
    }
}

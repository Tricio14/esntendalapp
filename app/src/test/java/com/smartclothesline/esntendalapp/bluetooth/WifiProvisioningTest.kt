package com.smartclothesline.esntendalapp.bluetooth

import com.smartclothesline.esntendalapp.bluetooth.WifiProvisioning.DeviceStatus
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiProvisioningTest {

    @Test
    fun acceptsTypicalCredentials() {
        assertNull(WifiProvisioning.validate("MEO-123ABC", "minhapass123"))
        assertNull(WifiProvisioning.validate("Casa do João", "p@ss w0rd!"))
    }

    @Test
    fun rejectsEmptySsid() = assertNotNull(WifiProvisioning.validate("", "password123"))

    @Test
    fun rejectsSsidLongerThan32Bytes() {
        assertNull(WifiProvisioning.validate("a".repeat(32), "password123"))
        assertNotNull(WifiProvisioning.validate("a".repeat(33), "password123"))
        // 16 x "ç" = 32 bytes in UTF-8 (ok), 17 = 34 bytes (too long)
        assertNull(WifiProvisioning.validate("ç".repeat(16), "password123"))
        assertNotNull(WifiProvisioning.validate("ç".repeat(17), "password123"))
    }

    @Test
    fun rejectsSeparatorAndControlCharsInSsid() {
        assertNotNull(WifiProvisioning.validate("rede:5G", "password123"))
        assertNotNull(WifiProvisioning.validate("rede\n", "password123"))
    }

    @Test
    fun enforcesWpaPassphraseRules() {
        assertFalse(WifiProvisioning.isValidWpaPassphrase("1234567"))          // too short
        assertTrue(WifiProvisioning.isValidWpaPassphrase("12345678"))
        assertTrue(WifiProvisioning.isValidWpaPassphrase("x".repeat(63)))
        assertFalse(WifiProvisioning.isValidWpaPassphrase("x".repeat(64)))     // 64 non-hex
        assertTrue(WifiProvisioning.isValidWpaPassphrase("aB".repeat(16) + "0f".repeat(16))) // 64 hex PSK
        assertFalse(WifiProvisioning.isValidWpaPassphrase("palavrapasseção"))  // non-ASCII
        assertFalse(WifiProvisioning.isValidWpaPassphrase("tab\tinside"))
    }

    @Test
    fun encodesLegacyFirmwareFormat() =
        assertArrayEquals("MEO-123:pass:word1".toByteArray(), WifiProvisioning.encode("MEO-123", "pass:word1"))

    @Test(expected = IllegalArgumentException::class)
    fun refusesToEncodeInvalidCredentials() {
        WifiProvisioning.encode("bad:ssid", "password123")
    }

    @Test
    fun parsesDeviceStatus() {
        assertEquals(DeviceStatus.WIFI_OK, WifiProvisioning.parseStatus("WIFI_OK".toByteArray()))
        assertEquals(DeviceStatus.WIFI_OK, WifiProvisioning.parseStatus("WIFI_OK\r\n".toByteArray()))
        assertEquals(DeviceStatus.WIFI_FAIL, WifiProvisioning.parseStatus("WIFI_FAIL".toByteArray()))
        assertEquals(DeviceStatus.UNKNOWN, WifiProvisioning.parseStatus("hello".toByteArray()))
        assertEquals(DeviceStatus.UNKNOWN, WifiProvisioning.parseStatus(null))
    }

    @Test
    fun recognisesCandidateDeviceNames() {
        assertTrue(WifiProvisioning.isCandidateDeviceName("Estendal-01"))
        assertTrue(WifiProvisioning.isCandidateDeviceName("ESP32"))
        assertFalse(WifiProvisioning.isCandidateDeviceName("Galaxy Buds"))
        assertFalse(WifiProvisioning.isCandidateDeviceName(null))
    }
}

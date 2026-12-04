package com.smartclothesline.esntendalapp.bluetooth

/**
 * Android-free rules of the current BLE Wi-Fi provisioning protocol, kept separate from
 * [Esp32BleManager] so they can be unit-tested.
 *
 * Wire format expected by the current ESP32 firmware: UTF-8 `"<ssid>:<password>"`, answered
 * with a `WIFI_OK` / `WIFI_FAIL` notification. This format is NOT encrypted; see
 * docs/security/BLE_WIFI_PROVISIONING.md for the planned replacement.
 */
object WifiProvisioning {

    enum class DeviceStatus { WIFI_OK, WIFI_FAIL, UNKNOWN }

    /** Max SSID length defined by IEEE 802.11. */
    const val MAX_SSID_BYTES = 32

    /** How long to wait for the device to report whether it joined the network. */
    const val STATUS_TIMEOUT_MS = 25_000L

    /** ATT MTU requested so a full SSID + passphrase fits in a single write. */
    const val PREFERRED_MTU = 185

    private val HEX_64 = Regex("^[0-9a-fA-F]{64}$")

    /**
     * Validates credentials before they are sent. Returns `null` when valid, otherwise a
     * user-facing message (pt-PT, like the rest of the UI).
     */
    fun validate(ssid: String, password: String): String? {
        val ssidBytes = ssid.toByteArray(Charsets.UTF_8).size
        return when {
            ssid.isEmpty() -> "Indica o nome da rede Wi-Fi (SSID)."
            ssidBytes > MAX_SSID_BYTES -> "O nome da rede Wi-Fi não pode ter mais de $MAX_SSID_BYTES bytes."
            ssid.any { it.isISOControl() } -> "O nome da rede Wi-Fi contém caracteres inválidos."
            // The legacy wire format uses ':' as separator, so it cannot appear in the SSID.
            ':' in ssid -> "Redes com ':' no nome ainda não são suportadas."
            !isValidWpaPassphrase(password) ->
                "A password do Wi-Fi deve ter entre 8 e 63 caracteres (ou 64 caracteres hexadecimais)."
            else -> null
        }
    }

    /** WPA/WPA2/WPA3-Personal: 8–63 printable ASCII characters, or a 64-hex-digit PSK. */
    fun isValidWpaPassphrase(password: String): Boolean =
        HEX_64.matches(password) || (password.length in 8..63 && password.all { it.code in 0x20..0x7E })

    /** Encodes credentials in the format understood by the current firmware. */
    fun encode(ssid: String, password: String): ByteArray {
        require(validate(ssid, password) == null) { "invalid Wi-Fi credentials" }
        return "$ssid:$password".toByteArray(Charsets.UTF_8)
    }

    fun parseStatus(value: ByteArray?): DeviceStatus =
        when (value?.toString(Charsets.UTF_8)?.trim()) {
            "WIFI_OK" -> DeviceStatus.WIFI_OK
            "WIFI_FAIL" -> DeviceStatus.WIFI_FAIL
            else -> DeviceStatus.UNKNOWN
        }

    /** Advertised names accepted as a clothesline during scanning. */
    fun isCandidateDeviceName(name: String?): Boolean =
        name != null && (name.contains("Estendal", ignoreCase = true) || name.contains("ESP32", ignoreCase = true))
}

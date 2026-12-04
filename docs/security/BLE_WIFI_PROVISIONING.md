# BLE Wi-Fi provisioning: review and proposed secure design

Status:
- **App-side fixes: done** (B4–B7 below). They stay compatible with the current firmware.
- **Encryption and device authentication (B1–B3, B8): proposal.** These need a firmware update on
  the ESP32, which lives in a separate repository.

## 1. Protocol of the current firmware

`bluetooth/Esp32BleManager.kt` + `ui/screens/PairDeviceScreen.kt`:

1. Scan for any BLE device whose advertised name contains `Estendal` **or `ESP32`**; the first match is used.
2. Connect (no bonding), discover service `4fafc201-…-c5c9c331914b`, characteristic `beb5483e-…-ea07361b26a8`.
3. Write the UTF-8 string `"<ssid>:<password>"` to that characteristic.
4. ~~As soon as the local write is accepted~~ After the device answers `WIFI_OK` (see B4), call the
   backend `POST api/pair/` with the `serial_number` and `pairing_code` typed by the user.

## 2. Findings

| # | Severity | Finding | Status |
|---|----------|---------|--------|
| B1 | **High** | The Wi-Fi password is sent in **plaintext** over an unauthenticated, unencrypted GATT link (no bonding, no encrypted-only characteristic permissions). Anyone within radio range with a cheap BLE sniffer (nRF52 dongle + Wireshark) can capture the home Wi-Fi password during setup. | Open (firmware) |
| B2 | **High** | **No device authentication.** Any device advertising a name containing `ESP32` (the default name of countless dev boards) is accepted. An attacker can advertise first ("evil twin") and receive the credentials. The device found over BLE is never checked against the serial number typed by the user. | Open (firmware) |
| B3 | Medium | The service/characteristic UUIDs are the ones from the public Arduino `BLE_server` example, so unrelated ESP32 devices nearby expose the same GATT layout, which makes B2 easier and causes accidental mis-pairing. | Open (firmware) |
| B4 | Medium | **Success is reported before the device joins Wi-Fi.** `onSuccess` fires when Android accepts the write, not when the device answers `WIFI_OK`. `wifiSuccessCallback`/`wifiFailCallback` are never assigned, so `WIFI_OK`/`WIFI_FAIL` are ignored and a wrong password still "succeeds". | **Fixed in app** |
| B5 | Medium | Notifications are only enabled locally (`setCharacteristicNotification`); the Client Characteristic Configuration Descriptor (0x2902) is never written, so a standard ESP32 GATT server will not send notifications at all. On Android 13+ only the 3-argument `onCharacteristicChanged` override is the supported one. | **Fixed in app** |
| B6 | Low | `:` as delimiter is ambiguous: an SSID containing `:` is split wrongly (passwords with `:` depend on how the firmware splits). No length validation (SSID ≤ 32 bytes, WPA2 passphrase 8–63). | **Mitigated in app** (validation; `:` rejected in SSID) |
| B7 | Low | No MTU negotiation; a 32-byte SSID + 63-byte password exceeds the default 20-byte ATT payload and relies on long-write support in the firmware. | **Fixed in app** (MTU 185 requested) |
| B8 | Info | The `pairing_code` (a per-device secret, presumably on a label) is only ever sent to the server, never used to prove to the *device* that the phone is authorised, nor to prove to the *phone* that it is talking to the right device. | Open (firmware) |

## 3. Recommended solution: Espressif Unified Provisioning, Security 2

Use Espressif's maintained provisioning stack instead of a custom characteristic:

- **Firmware:** ESP-IDF `wifi_provisioning` component (or the Arduino `WiFiProv` wrapper) with
  `WIFI_PROV_SECURITY_2`, transport BLE.
- **App:** Espressif's open-source Android library
  [`esp-idf-provisioning-android`](https://github.com/espressif/esp-idf-provisioning-android) (Apache-2.0),
  which implements the same protocol.

Why: Security 2 runs an **SRP6a** (password-authenticated key exchange) between phone and
device using a per-device *username + Proof of Possession (PoP)*, then encrypts all
provisioning messages with **AES-256-GCM** using the derived session key. This gives:

| Threat | Mitigation |
|--------|------------|
| Passive sniffing (B1) | All payloads AES-GCM encrypted with a fresh session key; sniffers see ciphertext only. PAKE means the PoP cannot be brute-forced offline from a capture. |
| Evil twin / wrong device (B2, B3, B8) | Only the real device knows the SRP verifier for its PoP, so a fake device cannot complete the handshake → the app aborts **before** sending credentials. |
| False success (B4, B5) | The library reports real states (`applying`, `connected`, `auth error`, `network not found`) after the device actually tries the network. |
| Framing / MTU (B6, B7) | Protobuf messages, chunking and MTU handled by the stack. |

### How it fits this product

1. **PoP = the existing `pairing_code`.** Print it (or a QR code with `{"name":"PROV_<serial>","pop":"<pairing_code>","transport":"ble","security":2}`)
   on the device label. The app already asks for it.
2. **Advertise `PROV_<serial>`** (or `Estendal-<last 4 of serial>`) and scan *only* for the
   name derived from the serial number the user entered/scanned, instead of `contains("ESP32")`.
3. Run SRP6a with the PoP → send SSID/password through the encrypted session → wait for the
   device's `connected` status → **only then** call `POST api/pair/`.
4. The backend keeps validating `serial_number` + `pairing_code` (second, independent check).
5. Disable the provisioning service once the device is provisioned (and on a timeout, e.g. 10 min
   after boot or after a long-press reset), so the attack window only exists during setup.

### If staying with a custom GATT service (fallback)

Minimum bar if Unified Provisioning cannot be adopted:

1. **LE Secure Connections with MITM protection** (Passkey Entry, passkey shown on the device or
   derived from the label) and characteristic permissions `ESP_GATT_PERM_WRITE_ENC_MITM` so the
   link is encrypted and authenticated by the controller. *Just Works* pairing is not enough (no MITM protection).
2. Application-layer encryption anyway (defence in depth): ephemeral ECDH P-256 per session,
   key = `HKDF-SHA256(ecdh_secret, salt = device_nonce ‖ app_nonce, info = "estendal-prov-v1" ‖ pairing_code)`,
   payload = `AES-256-GCM(key, nonce, TLV{ssid, password})` with explicit lengths (no `:` delimiter).
   The device confirms with an HMAC over the transcript so the app knows it is the genuine device before sending.
3. Fresh random UUIDs for the service/characteristics (not the Arduino example ones).
4. Request MTU ≥ 185; write the CCCD (0x2902) to enable notifications; implement the
   API 33+ `onCharacteristicChanged(gatt, characteristic, value)`; report success only on `WIFI_OK`.

Rolling your own crypto is error-prone; the Espressif stack is preferred.

## 4. Suggested rollout

1. Firmware: switch to `wifi_provisioning` + Security 2 with PoP = pairing code; new advertised name.
2. App: add `esp-idf-provisioning-android`, replace `Esp32BleManager` flow, scan by serial-derived name, QR scan of the label.
3. Backend: unchanged (still validates `pairing_code`); optionally rotate the pairing code after a successful pairing.
4. Tests: instrumented test against a dev board; negative tests (wrong PoP, fake device, wrong Wi-Fi password).

## 5. App-side fixes already implemented

These fix bugs but **do not** fix B1/B2, which need firmware support:

- All GATT callbacks are delivered on the main thread. Previously, UI Toasts were called from the binder thread, which could crash the app.
- The CCCD (0x2902) is written so notifications arrive; the API 33+ `onCharacteristicChanged` variant is implemented.
- Success is reported on `WIFI_OK`; `WIFI_FAIL` and lost connections are errors. For firmware without notifications
  (no CCCD), the acknowledged write is used, as before. If notifications are on but no status arrives within 25 s,
  the app proceeds as before, so onboarding does not break with existing devices.
- SSID (≤ 32 bytes, no control characters, no `:`) and WPA passphrase (8–63 printable ASCII, or 64 hex) are validated before sending.
- MTU 185 is requested; the Wi-Fi password field is masked; credentials are never logged.
- Logic is in `WifiProvisioning.kt` and covered by `WifiProvisioningTest`.

Still to do once the firmware exposes a naming convention: scan only for the exact advertised name
derived from the serial number, instead of any name containing `Estendal`/`ESP32`.

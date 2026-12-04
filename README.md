# Estendal Inteligente — Smart Clothesline Android App

[![Android CI](https://github.com/Tricio14/esntendalapp/actions/workflows/android.yml/badge.svg)](https://github.com/Tricio14/esntendalapp/actions/workflows/android.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-24-brightgreen)

Android companion app for **Estendal Inteligente**, an ESP32-based smart clothesline.
The app onboards a new clothesline over Bluetooth Low Energy, shows its sensors in real time,
opens and closes it remotely, shows the weather forecast and lets the owner share the device
with other household members.

> The UI is in Portuguese (pt-PT). The backend and the ESP32 firmware live in separate repositories.

## Contents

- [Features](#features)
- [Architecture](#architecture)
- [Tech stack](#tech-stack)
- [Getting started](#getting-started)
- [Testing and CI](#testing-and-ci)
- [Security](#security)
- [Project structure](#project-structure)
- [Known limitations and roadmap](#known-limitations-and-roadmap)
- [Authors](#authors) · [License](#license)

## Features

- **Accounts:** sign up (with password-strength rules), log in, password reset through the web portal (Custom Tab), profile editing, log out (which also clears the stored session token).
- **Device onboarding over BLE:** finds the clothesline, validates and sends the home Wi-Fi credentials to the ESP32, waits for the device to confirm it joined the network, then registers it on the backend with its serial number and pairing code.
- **Real-time dashboard:** open or closed state plus sensor readings: temperature, humidity, rain, light, drying status, pressure and altitude.
- **Remote control:** open or close the clothesline.
- **Weather forecast:** daily forecast for the device's location from [IPMA](https://api.ipma.pt/) open data (Portuguese weather service).
- **History:** temperature and humidity charts and recent events.
- **Multiple devices:** switch between, rename and remove clotheslines.
- **Shared access:** owners invite members by e-mail and can remove them; members can leave a shared device.

## Architecture

```mermaid
flowchart LR
    subgraph App["Android app (this repository)"]
        UI["ui/screens<br/>Jetpack Compose"] --> NAV["ui/navegation<br/>Navigation Compose"]
        UI --> API["api<br/>Retrofit + OkHttp"]
        UI --> BLE["bluetooth<br/>Esp32BleManager"]
        API --> AUTH["auth<br/>TokenRepository + Keystore"]
        API --> LOG["utils<br/>debug-only, sanitised logging"]
    end
    API -- "HTTPS + token auth" --> BE["Backend REST API"]
    API -- HTTPS --> IPMA["api.ipma.pt"]
    BLE -- "BLE GATT (onboarding)" --> ESP["ESP32 clothesline"]
    ESP -- "Wi-Fi / HTTPS" --> BE
```

- **Single activity**: `MainActivity` hosts a Navigation Compose graph with one composable per screen.
- **Networking**: `RetrofitClient` builds one OkHttp client. An interceptor adds `Authorization: Token <token>` to authenticated calls; HTTP logging is only installed in debug builds.
- **Session**: `TokenManager` → `TokenRepository` keeps the token encrypted at rest with an AES-256-GCM key held in the Android Keystore, with an in-memory cache.
- **Onboarding**: `Esp32BleManager` handles scanning, the GATT connection, MTU negotiation, status notifications and the Wi-Fi hand-off. The protocol rules (validation, encoding, status parsing) live in `WifiProvisioning`, which has no Android dependencies, so they are unit-tested on the JVM.

## Tech stack

| Area | Technology |
|------|------------|
| Language | Kotlin 2.0.21 |
| UI | Jetpack Compose (BOM 2024.09.00), Material 3, Material Icons Extended |
| Navigation | Navigation Compose 2.7.7 |
| Networking | Retrofit 2.9.0, Gson converter, OkHttp logging interceptor 4.11.0 (debug only) |
| Security | Android Keystore (AES-256-GCM), Network Security Config, backup exclusion rules, R8 |
| Hardware | Android BLE (GATT) ↔ ESP32 |
| Build | Gradle 8.13 (wrapper), Android Gradle Plugin 8.13.2, version catalog (`gradle/libs.versions.toml`) |
| SDK levels | `minSdk 24`, `targetSdk 36`, `compileSdk 36` |
| Quality | JUnit 4 unit tests, Android Lint, GitHub Actions CI, Gitleaks secret scanning, Dependabot |

## Getting started

### Prerequisites

- Android Studio (recent stable) with **Android SDK 36**
- JDK 17+ to run Gradle (Android Studio's bundled JBR works)
- Android 7.0 (API 24) or newer. **A physical device with Bluetooth is needed to onboard a clothesline**; emulators have no BLE.

### Build and run

```bash
git clone https://github.com/Tricio14/esntendalapp.git
cd esntendalapp
./gradlew assembleDebug     # build the debug APK
./gradlew installDebug      # install it on a connected device
```

Or open the project in Android Studio and run the `app` configuration.

### Configuration

The backend base URL is `BASE_URL` in `app/src/main/java/com/smartclothesline/esntendalapp/api/RetrofitClient.kt`.
Point it at your own backend instance if needed. **No API keys or secrets are needed to build the app.**

To build a signed release, create your own keystore and signing config locally. Keystores,
`keystore.properties`, `google-services.json` and `.env` files are git-ignored and must never be committed.

### Permissions

| Permission | Android version | Why |
|------------|-----------------|-----|
| `INTERNET`, `ACCESS_NETWORK_STATE` | all | Backend and IPMA requests |
| `BLUETOOTH_SCAN` (`neverForLocation`), `BLUETOOTH_CONNECT` | 12+ | Onboarding a clothesline |
| `BLUETOOTH`, `BLUETOOTH_ADMIN`, `ACCESS_FINE/COARSE_LOCATION` | ≤ 11 only | Required by the platform for BLE scanning on older versions |

## Testing and CI

```bash
./gradlew testDebugUnitTest            # JVM unit tests
./gradlew lintDebug                    # Android Lint
./gradlew connectedDebugAndroidTest    # instrumented tests (device/emulator)
```

| Test suite | What it covers |
|------------|----------------|
| `auth/TokenCipherTest`, `auth/TokenRepositoryTest` | Encryption round-trip, fresh IVs, tamper and wrong-key rejection, migration of legacy plaintext tokens, logout, no plaintext fallback |
| `bluetooth/WifiProvisioningTest` | SSID/WPA passphrase validation, firmware wire format, device status parsing |
| `security/LogSanitizerTest`, `security/HttpLogPolicyTest` | Passwords, tokens, pairing codes and auth headers never reach Logcat; no body logging |
| `security/SecurityConfigTest` | No cleartext traffic, token excluded from backups, permissions scoped to old Android versions, release minification, no raw `Log`/`println` calls |

**GitHub Actions** (`.github/workflows/android.yml`) runs on every push and pull request:
Gradle wrapper validation, unit tests, Lint, debug and release (R8) builds, and a
[Gitleaks](https://github.com/gitleaks/gitleaks) scan of the full Git history. Actions are pinned to commit SHAs,
and Dependabot keeps Gradle dependencies and actions up to date.

## Security

| Area | Measure |
|------|---------|
| Transport | HTTPS only: cleartext HTTP is blocked by `network_security_config.xml`; only system CAs are trusted. |
| Session token | Encrypted at rest (AES-256-GCM, non-exportable Android Keystore key), excluded from cloud backups and device transfers, deleted on logout. |
| Logging | Debug builds only. HTTP logs carry headers, never bodies, with `Authorization`/cookies redacted, and every line passes through `LogSanitizer`. Release builds also strip `Log.d/v/i` with R8. |
| Permissions | Location is only requested on Android ≤ 11, where the platform requires it for BLE scanning. |
| BLE onboarding | Credentials are validated before sending, never logged, and success is only reported once the device confirms. **The current firmware protocol is not encrypted**; see below. |
| Repository | No secrets in the code or Git history (verified, and enforced in CI by Gitleaks). |

Read more:
- [`docs/security/SECURITY_REVIEW.md`](docs/security/SECURITY_REVIEW.md): full pre-publication review and results.
- [`docs/security/BLE_WIFI_PROVISIONING.md`](docs/security/BLE_WIFI_PROVISIONING.md): BLE threat analysis and the proposed migration to Espressif Unified Provisioning (SRP6a + AES-GCM).
- [`SECURITY.md`](SECURITY.md): how to report a vulnerability.

## Project structure

```
app/src/main/java/com/smartclothesline/esntendalapp/
├── MainActivity.kt            # single activity, hosts the navigation graph
├── api/                       # Retrofit services, API models, TokenManager
├── auth/                      # TokenCipher, TokenRepository, KeystoreKeyProvider
├── bluetooth/                 # Esp32BleManager, WifiProvisioning (pure rules)
├── ui/
│   ├── navegation/            # AppNavigation (Navigation Compose)
│   ├── screens/               # one Compose screen per feature
│   └── theme/                 # Material 3 theme
└── utils/                     # AppLog, LogSanitizer, HttpLogPolicy, SecurityUtils
app/src/main/res/xml/          # network security config, backup rules
app/src/test/                  # JVM unit tests
docs/security/                 # security review and BLE design
.github/                       # CI workflow, Dependabot
```

## Known limitations and roadmap

- **BLE provisioning encryption**: migrate firmware and app to Espressif Unified Provisioning Security 2 (needs a firmware update; [design](docs/security/BLE_WIFI_PROVISIONING.md)).
- **Architecture**: screens call Retrofit directly. Next step: ViewModels + repositories, coroutines instead of callbacks, and dependency injection, to enable UI and integration tests.
- **Dependencies**: Compose BOM 2024.09 is pinned alongside a newer standalone Foundation version; align them (Dependabot will propose updates).
- Some dashboard values ("last action", "mode") are still static placeholders until the backend exposes them.
- Strings are hard-coded in Portuguese; moving them to `strings.xml` would enable localisation.

## Authors

- [@Tricio14](https://github.com/Tricio14)
- [@FranciscoF0nseca](https://github.com/FranciscoF0nseca)

## License

Released under the [MIT License](LICENSE). Copyright © 2026 Tricio14 and FranciscoF0nseca.

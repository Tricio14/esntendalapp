# Estendal Inteligente — Smart Clothesline Android App

Android companion app for **Estendal Inteligente**, an ESP32-based smart clothesline.
The app lets users set up a new clothesline over Bluetooth Low Energy, monitor its sensors
in real time, open or close it remotely, check the weather forecast and share the device
with other household members.

> The UI is in Portuguese (pt-PT). The backend and the ESP32 firmware live in separate repositories.

## Features

- **Account management:** sign up, log in, password reset (via the web portal in a Custom Tab), profile editing, log out.
- **Device onboarding:** finds the clothesline over BLE, sends the home Wi-Fi credentials to the ESP32 and registers the device on the backend with its serial number and pairing code.
- **Real-time dashboard:** current state (open or closed) and sensor readings: temperature, humidity, rain, light, drying status, pressure and altitude.
- **Remote control:** open or close the clothesline manually.
- **Weather forecast:** daily forecast for the device's location from the Portuguese weather service [IPMA](https://api.ipma.pt/) open data.
- **History:** temperature and humidity charts plus a list of recent events.
- **Multiple devices:** switch between, rename and remove clotheslines.
- **Shared access:** owners can invite members by e-mail and remove them; members can leave a shared device.

## Architecture

```
┌──────────────────────── Android app (this repo) ────────────────────────┐
│  ui/screens (Jetpack Compose)  ◄──  ui/navegation/AppNavigation          │
│        │                                                                 │
│        ├── api/RetrofitClient ── ApiService ──► HTTPS ─► Backend (REST)   │
│        │        └ TokenManager (auth token, SharedPreferences)          │
│        ├── api/IpmaClient ───────────────────► HTTPS ─► api.ipma.pt       │
│        └── bluetooth/Esp32BleManager ────────► BLE GATT ─► ESP32 device   │
│  utils/ (AppLog, LogSanitizer, HttpLogPolicy, SecurityUtils)             │
└──────────────────────────────────────────────────────────────────────────┘
                     Backend ◄── Wi-Fi/HTTPS ── ESP32 clothesline (sensors, motor)
```

| Package | Responsibility |
|---------|----------------|
| `ui.screens` | One Compose screen per feature: Login, Register, Dashboard, PairDevice, History, Settings, DeviceSettings, SharedMembers, Profile. |
| `ui.navegation` | Single-activity navigation graph (Navigation Compose). |
| `ui.theme` | Material 3 colours, typography and theme. |
| `api` | Retrofit interfaces and data models for the backend and IPMA; `TokenManager` keeps the session token; an OkHttp interceptor adds `Authorization: Token <token>` to authenticated requests. |
| `bluetooth` | `Esp32BleManager`: BLE scan, GATT connection and Wi-Fi credential hand-off to the ESP32. |
| `utils` | Debug-only, sanitised logging (`AppLog`, `LogSanitizer`, `HttpLogPolicy`) and hashing helpers. |

The app has a single `MainActivity`. Screens call the Retrofit services directly through callbacks.

## Tech stack

| Area | Technology |
|------|------------|
| Language | Kotlin 2.0.21 |
| UI | Jetpack Compose (BOM 2024.09.00), Material 3, Material Icons Extended |
| Navigation | Navigation Compose 2.7.7 |
| Networking | Retrofit 2.9.0, Gson converter, OkHttp logging interceptor 4.11.0 (debug builds only) |
| Web | AndroidX Browser (Custom Tabs) for the password-reset page |
| Hardware | Android BLE (GATT) ↔ ESP32 |
| Build | Gradle 8.13 (wrapper), Android Gradle Plugin 8.13.2, version catalog (`gradle/libs.versions.toml`) |
| SDK levels | `minSdk 24`, `targetSdk 36`, `compileSdk 36`, Java/Kotlin target 11 |
| Tests | JUnit 4 (local unit tests), AndroidX Test + Espresso (instrumented tests) |

## Getting started

### Prerequisites

- Android Studio (recent stable version) with **Android SDK 36** installed
- JDK 17 or newer to run Gradle (Android Studio's bundled JBR works)
- An Android device or emulator running Android 7.0 (API 24) or later. **A physical device with Bluetooth is needed to onboard a clothesline**; emulators have no BLE.

### Build and run

```bash
git clone https://github.com/Tricio14/esntendalapp.git
cd esntendalapp
./gradlew assembleDebug          # build the debug APK
./gradlew installDebug           # install it on a connected device
```

Or open the project in Android Studio and run the `app` configuration.

### Configuration

The backend base URL is defined in `app/src/main/java/com/smartclothesline/esntendalapp/api/RetrofitClient.kt`
(`BASE_URL`). Point it at your own backend instance if you are not using the project's server.
No API keys or secrets are needed to build the app.

### Permissions

| Permission | Why |
|------------|-----|
| `INTERNET`, `ACCESS_NETWORK_STATE` | Backend and IPMA requests |
| `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT` (Android 12+) | Finding and configuring the clothesline |
| `BLUETOOTH`, `BLUETOOTH_ADMIN`, `ACCESS_FINE/COARSE_LOCATION` (Android ≤ 11) | Required by the platform for BLE scanning on older versions |

## Testing

```bash
./gradlew testDebugUnitTest          # local JVM unit tests
./gradlew connectedDebugAndroidTest  # instrumented tests (device/emulator required)
```

The unit tests in `app/src/test/.../security` act as regression checks for the security configuration:
log sanitisation, debug-only HTTP logging, no cleartext traffic, and the auth token being excluded from Android backups.

## Security

- All traffic uses HTTPS; cleartext HTTP is blocked by `res/xml/network_security_config.xml`.
- HTTP logging only exists in debug builds, logs headers only (never bodies) and redacts `Authorization`/cookies; every debug log line is passed through `LogSanitizer`.
- The auth token is excluded from cloud backups and device-to-device transfers.
- The current BLE Wi-Fi hand-off is **not encrypted**. See [`docs/security/BLE_WIFI_PROVISIONING.md`](docs/security/BLE_WIFI_PROVISIONING.md) for the review and the proposed secure design.
- The full pre-publication review is in [`docs/security/SECURITY_REVIEW.md`](docs/security/SECURITY_REVIEW.md).

If you find a vulnerability, please contact the maintainers privately through GitHub instead of opening a public issue.

## Project status

Working prototype. Known limitations and planned improvements are listed in the security documents above.

## Authors

- [@Tricio14](https://github.com/Tricio14)
- FranciscoF0nseca

## License

No license has been chosen yet. Until the authors add one, all rights are reserved: you may view the
code, but you may not copy, modify or redistribute it.

# Pre-publication security review

Date: 2026-12-04 · Scope: whole repository (`main` @ `089ca4c`) plus the full Git history.
Purpose: decide whether the repository can be made public, and harden the app before it is.

## 1. Git history scan (all commits, including deleted files)

**Method**
- Remote refs: only `main` (no other branches or tags). 17 commits, 152 unique blobs (13 binary), no unreachable objects.
- Every blob reachable from any commit was scanned, including files that no longer exist
  (`ForgetPasswordScreen.kt`, removed in a later commit). Rules: private keys, AWS/Google/GitHub/Slack/Stripe tokens, JWTs,
  database connection strings, URLs with embedded credentials, Firebase config, `password=`/`token=`/`pin=`-style
  assignments, Android signing material (`*.jks`, `storePassword`), IPv4 addresses, e-mail addresses, local user paths,
  high-entropy strings, sensitive file names (`.env`, `local.properties`, `google-services.json`, keystores).
- Binary files (PNG/WebP/JAR) were checked for EXIF/XMP/text chunks and embedded paths.
- Commit messages were scanned with the same secret rules.

**Results**

| Finding | Where | Assessment |
|---------|-------|------------|
| No secrets, keys, tokens, keystores, `.env`, `local.properties` or `google-services.json` were ever committed | whole history | ✅ OK |
| `Log.d(..., "Email: '${email}' \| Pass: '${password}'")` | `LoginScreen.kt` in commit `2e99f9d`, removed in `cba4da4` | Code only, no real values. It printed users' passwords to Logcat in builds from that commit. No action needed on the repository. |
| Physical test-device serial (`serial=[redacted]`) | `.idea/deploymentTargetSelector.xml` (current + history) | Low sensitivity. Untracked and git-ignored in this PR; it stays in history. |
| Author e-mails `[student e-mail, removed]`, `[student e-mail, removed]` | commit metadata | Become public with the repo. Needs **both authors' agreement**; can only be removed by rewriting history (not done). |
| Backend domain `estendal.smartclothesline.org` and all API routes | `RetrofitClient.kt`, `ApiService.kt` | Expected for a client app; the server must not rely on the routes being unknown. |
| `logo.png` XMP metadata | `res/drawable/logo.png` | Only `CreatorTool = Adobe Photoshop 22.0 (Windows)`. Harmless. |
| BLE service/characteristic UUIDs | `Esp32BleManager.kt` | Public Arduino example UUIDs; not secret (see BLE doc). |
| No IP addresses, connection strings or local paths | whole history | ✅ OK |

**Verdict:** the history contains no credentials. History was **not** rewritten.

## 2. Risks found in the code, and what this PR does

| # | Risk | Severity | Change in this PR |
|---|------|----------|-------------------|
| R1 | `HttpLoggingInterceptor.Level.BODY` always on, in release too: login, register and profile-update **passwords** and the **auth token** were written to Logcat | High | Logging interceptor only installed when `BuildConfig.DEBUG`; level `HEADERS` (never bodies); `Authorization`, `Cookie`, `Set-Cookie`, `Proxy-Authorization`, `X-CSRFToken` redacted; every line passes through `LogSanitizer`. Release builds have no HTTP logging. |
| R2 | `android:usesCleartextTraffic="true"` although every endpoint is HTTPS | Medium | Set to `false` and added `network_security_config.xml` (cleartext refused for all domains, system CAs only). |
| R3 | Auth token in `SharedPreferences` with `allowBackup="true"` and empty backup rules, so the token went to Google cloud backups and device transfers | Medium | `smart_clothesline_prefs.xml` excluded in `backup_rules.xml` (API ≤ 30) and in both `cloud-backup` and `device-transfer` of `data_extraction_rules.xml` (API 31+). Users log in again after a restore. |
| R4 | `DeviceSettingsScreen` logged the user's **e-mail**; BLE manager logged raw device messages; all logs present in release | Low | New `AppLog` wrapper: debug-only plus sanitised. E-mail removed from the message; BLE only logs known status codes. |
| R5 | Kotlin daemon crash log committed (`.kotlin/errors/*.log`) | Low | File removed; `.kotlin/` ignored. |
| R6 | IDE file with device serial tracked | Low | `.idea/deploymentTargetSelector.xml` untracked and ignored. |
| R7 | No guard against committing signing keys or secrets in future | Low | `.gitignore` now covers `*.jks`, `*.keystore`, `*.p12`, `*.pem`, `keystore.properties`, `google-services.json`, `.env*`. |
| R8 | BLE Wi-Fi provisioning sends the Wi-Fi password in plaintext to any device named `*ESP32*` | **High** | **Not changed** (needs firmware). Full review and proposed design in [`BLE_WIFI_PROVISIONING.md`](BLE_WIFI_PROVISIONING.md). |

### Residual risks / follow-ups (not in this PR)

- R8 BLE provisioning (above): the most important remaining issue.
- Token is stored unencrypted in app-private storage. Acceptable on non-rooted devices; consider moving it to a
  Keystore-backed store. Note: `androidx.security:security-crypto` is deprecated, so prefer a small Keystore AES-GCM wrapper.
- `isMinifyEnabled = false` for release: no R8 shrinking/obfuscation. Enable it before publishing an APK.
- `Gson.setLenient()` accepts malformed JSON; harmless here but unnecessary.
- `gradle/wrapper/gradle-wrapper.jar` could not be checksum-verified offline. Add the
  `gradle/actions/wrapper-validation` GitHub Action once the repository has CI.
- Backend security (authorisation on `api/device/*`, rate limiting of `api/login/`, validation of `pairing_code`) is outside this repository and was not reviewed.

## 3. Licensing

No `LICENSE` file was added, by design: choosing a licence needs both authors' explicit agreement.
Without one, the public code stays "all rights reserved" (README states this).

## 4. Tests

Environment limitation: this review ran in a sandbox without the Android SDK and without network access to
Google Maven, Maven Central or the Gradle distribution server, so `./gradlew` could not be run. Instead:

- Unit tests were compiled with **kotlinc 2.0.21** (the project's Kotlin version, checksum-verified) and run with
  **JUnit 4.13.2** (the project's JUnit version), from `app/`, which is the working directory Gradle uses.
- `RetrofitClient.kt` and `AppLog.kt`, which depend on Android/OkHttp, were type-checked against
  minimal stubs that have the real API signatures (OkHttp 4.11, Retrofit 2.9, `android.util.Log`, `BuildConfig`).
- Instrumented tests (`ExampleInstrumentedTest`) need a device or emulator and were **not run**.

| Suite | Tests | Result |
|-------|-------|--------|
| `ExampleUnitTest` (existing) | 1 | ✅ pass |
| `LogSanitizerTest` (new) | 14 | ✅ pass |
| `HttpLogPolicyTest` (new) | 4 | ✅ pass |
| `SecurityConfigTest` (new: manifest, network config, backup rules, source scan for BODY logging / raw `Log` calls / `http://` URLs) | 8 | ✅ pass |
| `SecurityUtilsTest` (new) | 1 | ✅ pass |
| **Total** | **28** | **28 passed, 0 failed** |

Negative check: the same new tests run against the original `main` sources fail as expected (6 failures in
`SecurityConfigTest`: BODY/raw logging, cleartext ×2, backup ×3), so they detect regressions.

**Before merging, please run on a machine with the Android SDK:**

```bash
./gradlew clean testDebugUnitTest assembleDebug assembleRelease lintDebug
./gradlew connectedDebugAndroidTest   # with a device attached
```

Then do a manual smoke test: login, dashboard, open/close, pairing. In a debug build, Logcat should show request
lines and headers with `Authorization: ██`, and no bodies. In a release build, no `HTTP` logs should appear.

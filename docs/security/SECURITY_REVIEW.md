# Pre-publication security review

Date: 2026-12-04 · Scope: the whole Android app repository and its full Git history.
Goal: make the repository safe to publish and bring it to a professional standard.

## 1. Git history

### Method
- Every blob reachable from every ref was scanned, including files that were later deleted
  (e.g. an earlier `ForgetPasswordScreen.kt`), plus commit messages and author/committer metadata.
- Rules: private keys; AWS, Google, GitHub, Slack and Stripe tokens; JWTs; database connection strings;
  URLs with embedded credentials; Firebase config; `password=`/`token=`/`pin=`-style assignments;
  Android signing material; IP addresses; e-mail addresses; local user paths; high-entropy strings;
  sensitive file names (`.env`, `local.properties`, `google-services.json`, keystores).
- Binary files were checked for EXIF/XMP/text metadata and embedded paths.

### Findings and actions

| Finding | Action |
|---------|--------|
| **No credentials, keys, tokens, keystores or env files were ever committed.** | Nothing to revoke or rotate. |
| Commit author e-mails were institutional addresses that contain student numbers (personal data). | History rewritten with `git filter-repo --mailmap`: both authors now appear with their GitHub `noreply` addresses. Authorship, dates and the number of commits are unchanged. Done with both authors' authorisation, after a full backup bundle of the old history. |
| `.idea/deploymentTargetSelector.xml` contained the serial number of a physical test phone. | Removed from **every** commit and git-ignored. |
| A committed Kotlin daemon crash log (`.kotlin/errors/*.log`). | Removed from every commit; `.kotlin/` git-ignored. |
| An early commit contained a debug `Log.d` that printed the typed e-mail and password. | Source code only, no real values; removed in the next commit. Logging is now centrally sanitised (see R1). |
| `logo.png` XMP metadata | Only the editing tool name; harmless. |
| Backend domain and API routes are visible. | Expected for a client app; the backend must not rely on them being secret. |

After the rewrite, the scan finds **no personal e-mail addresses, device identifiers or secrets** in any
commit. CI now runs [Gitleaks](https://github.com/gitleaks/gitleaks) on the full history for every push and PR.

## 2. Application risks and fixes

| # | Risk (before) | Severity | Fix |
|---|---------------|----------|-----|
| R1 | OkHttp `Level.BODY` logging in **all** builds: passwords (login, register, profile) and the auth token were written to Logcat. | High | HTTP logging only in debug builds, headers only (no bodies), `Authorization`/cookies redacted, every line through `LogSanitizer`; `AppLog` wrapper for app logs; R8 strips `Log.d/v/i` in release. |
| R2 | Auth token stored in **plaintext** `SharedPreferences`. | Medium | AES-256-GCM encryption with a non-exportable Android Keystore key (`TokenCipher`, `TokenRepository`); legacy plaintext tokens migrated on first read; no plaintext fallback if the Keystore fails. |
| R3 | Token included in **cloud backups and device transfers**. | Medium | Preferences file excluded in `backup_rules.xml` and `data_extraction_rules.xml`. |
| R4 | **Logout did not delete the token**. | Medium | Logout clears the token (memory and disk) and session state. |
| R5 | `usesCleartextTraffic="true"`. | Medium | Cleartext disabled; `network_security_config.xml` allows HTTPS only and trusts system CAs only. |
| R6 | BLE: success reported before the device joined Wi-Fi; `WIFI_FAIL` ignored; notifications never enabled (no CCCD write). | Medium | Fixed: CCCD written, API 33+ callback, success only on `WIFI_OK`, errors on `WIFI_FAIL` and lost connections. Still compatible with existing firmware. |
| R7 | BLE GATT callbacks invoked UI code (Toasts) on a binder thread, which could crash the app. | Medium | All callbacks posted to the main thread. |
| R8 | Wi-Fi password field shown in clear text; no input validation. | Low | Masked field with show/hide; SSID and WPA passphrase validated before sending. |
| R9 | Location permission requested on all Android versions. | Low | Location and legacy Bluetooth permissions limited to Android ≤ 11 (`maxSdkVersion="30"`); BLE declared optional. |
| R10 | Release build not minified. | Low | R8 enabled with keep rules for Retrofit/Gson. |
| R11 | User e-mail written to Logcat in device settings. | Low | Removed. |
| R12 | Hard-coded fake values (app "v3.1.0", "Firmware v2.4.1"). | Low | Real `BuildConfig.VERSION_NAME`; fake firmware status removed. |
| R13 | **BLE Wi-Fi credentials sent unencrypted, without device authentication.** | **High** | **Open: needs a firmware update.** Design: Espressif Unified Provisioning Security 2 (SRP6a + AES-GCM) with the pairing code as proof of possession. See [`BLE_WIFI_PROVISIONING.md`](BLE_WIFI_PROVISIONING.md). |

### Residual risks and recommendations

- **R13 (BLE encryption)** is the main open item and requires the firmware repository.
- **Backend (out of scope)**: several endpoints receive the username/e-mail as a parameter. The server must
  authorise every request from the token, not from those parameters (IDOR risk), and rate-limit `api/login/`.
- Login and register trim leading/trailing spaces from passwords. This was kept for compatibility with existing
  accounts; changing it needs a coordinated backend change.
- Compose BOM 2024.09 is pinned next to a newer standalone Foundation version; align them (Dependabot will propose updates).
- `Gson.setLenient()` is unnecessary.

## 3. Repository hygiene

- **License**: MIT, copyright both authors, added with both authors' agreement.
- `.gitignore` covers build output, IDE per-user state, `.kotlin/`, keystores, `keystore.properties`,
  `google-services.json`, `.env*`.
- **CI** (`.github/workflows/android.yml`): Gradle wrapper checksum validation, unit tests, Lint, debug and
  release (R8) builds, Gitleaks full-history scan. Actions are pinned to commit SHAs; the token is read-only.
- **Dependabot** for Gradle and GitHub Actions; **SECURITY.md** with private vulnerability reporting.

## 4. Tests

The review sandbox had no Android SDK and no access to Google Maven or Maven Central, so Gradle could not run
there. The CI workflow runs the full Gradle build on GitHub. Locally:

- All JVM unit tests were compiled with **kotlinc 2.0.21** and run with **JUnit 4.13.2** (the project's versions),
  from `app/`, which is the working directory Gradle uses.
- Android-dependent code (`Esp32BleManager`, `TokenManager`, `KeystoreKeyProvider`, `RetrofitClient`, `AppLog`) was
  type-checked against Java stubs with the real Android SDK / OkHttp / Retrofit signatures: no errors, no warnings.
- Compose screens and instrumented tests need the Android toolchain and a device; these are covered by CI and manual testing.

| Suite | Tests |
|-------|-------|
| `auth.TokenCipherTest` | 7 |
| `auth.TokenRepositoryTest` | 7 |
| `bluetooth.WifiProvisioningTest` | 9 |
| `security.LogSanitizerTest` | 14 |
| `security.HttpLogPolicyTest` | 4 |
| `security.SecurityConfigTest` | 10 |
| `security.SecurityUtilsTest` | 1 |
| **Total** | **52, all passing** |

Negative check: the configuration tests fail on the original code (cleartext, backups, body logging), so they
guard against regressions.

### Manual checks before a release
1. CI green on `main` (build, lint, tests, Gitleaks).
2. Debug build: Logcat shows HTTP headers with `Authorization: ██` and no bodies.
3. Release build: login, dashboard, open/close, history, logout work (validates the R8 keep rules); no `HTTP` logs.
4. Onboard a clothesline with a correct and with a wrong Wi-Fi password (the wrong one must now show an error if the firmware sends `WIFI_FAIL`).

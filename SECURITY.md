# Security Policy

## Reporting a vulnerability

Please **do not open a public issue** for security problems.
Report them privately through GitHub's
[private vulnerability reporting](https://github.com/Tricio14/esntendalapp/security/advisories/new)
with a description, steps to reproduce and the affected version or commit.

You can expect an acknowledgement within 7 days. This is a small, volunteer-maintained
project, so fixes are best-effort.

## Scope

In scope: this Android app (network configuration, token storage, logging, BLE onboarding).
The backend server and the ESP32 firmware live in separate repositories.

## Known limitations

The BLE Wi-Fi onboarding protocol of the current firmware sends the Wi-Fi credentials
without encryption. The review and the planned fix are documented in
[`docs/security/BLE_WIFI_PROVISIONING.md`](docs/security/BLE_WIFI_PROVISIONING.md).

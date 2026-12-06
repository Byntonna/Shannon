# Security & Privacy Policy

## Privacy Principles

Shannon is built to diagnose network behavior strictly on your device:

- **No telemetry or analytics:** No usage tracking, crash reporting SDKs, or background data collection.
- **Minimal permissions:** Requests only `INTERNET`, `ACCESS_NETWORK_STATE`, and `ACCESS_WIFI_STATE`.
- **Safe report sharing:** Exported reports (JSON, Markdown, and plain text) redact local network identifiers (`SSID`, `BSSID`, private IPv4/IPv6 addresses, gateway, DNS servers, and carrier) by default. Including them requires toggling a setting and confirming an explicit warning dialog.
- **Backup disabled:** `android:allowBackup="false"` together with `backup_rules.xml` and `data_extraction_rules.xml` exclusions prevent Android cloud backup and device-to-device transfer from copying cached diagnostics or exported reports.
- **Ephemeral export cache:** Temporary share files stored under the app cache directory are automatically pruned by age and count.

## Reporting a Vulnerability

If you discover a security or privacy issue in Shannon:

1. **Private report (preferred):** Use GitHub's **Security Advisories** (*Security -> Advisories -> Report a vulnerability*) on the repository once enabled.
2. **Public issue:** If the issue does not expose user secrets or active exploits, open an issue in [Byntonna/Shannon](https://github.com/Byntonna/Shannon/issues) with reproduction steps and affected files.

Please avoid including real personal identifiers, private IPs, SSIDs, or tokens in public reports.

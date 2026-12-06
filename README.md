# Shannon

[English](README.md) · [Русский](README.ru.md)

An open-source Android network diagnostics toolkit for checking connectivity, DNS behavior, transport protocols, TLS/SNI interference, and network filtering — without root, ads, or telemetry.

- **Android:** 10+ (API 29+)
- **Application ID:** `io.github.byntonna.shannon`
- **Languages:** English, Русский (in-app switcher + Android per-app language)
- **License:** [MIT](LICENSE)

---

## Overview

Basic utilities like `ping` only show whether ICMP echoes return. Shannon combines multi-layer network probes in a single Material 3 app so you can quickly identify where a connection breaks — DNS resolution, TCP handshake, TLS/SNI filtering, UDP/QUIC blocking, or partial whitelist restrictions — and export a privacy-safe diagnostic report.

---

## Screenshots

<p align="center">
  <img src="docs/screenshots/home.jpg" width="24%" alt="Shannon home screen with network status summary and diagnostics tools" />
  <img src="docs/screenshots/sni_mitm.jpg" width="24%" alt="SNI filtering and MITM analysis screen" />
  <img src="docs/screenshots/website_accessibility.jpg" width="24%" alt="Website accessibility testing with presets and custom targets" />
  <img src="docs/screenshots/protocol_analysis.jpg" width="24%" alt="Protocol analysis results for HTTP/1.1, HTTP/2, HTTP/3, and WebSocket" />
</p>

---

## Features

- **Network Overview & Summary Card**
  - Displays connection type (Wi-Fi / Cellular / Ethernet / VPN), validation and metered state, link bandwidth, Wi-Fi RSSI/SSID/BSSID (when available from system transport info), local IPv4/IPv6, gateway, and DNS servers.
  - One-tap home summary check combining connectivity, website reachability, whitelist zone, and DNS checks, persisted locally in Room.
- **Step-by-Step Connectivity Test**
  - Measures `DNS -> TCP -> TLS -> HTTP` stages with Standard (Cloudflare / Google) and High-censorship presets.
- **DNS Analysis**
  - Queries the system resolver alongside public resolvers (`8.8.8.8`, `1.1.1.1`, `9.9.9.9`) using a custom bounds-checked wire codec (`DnsWireCodec`) over UDP and TCP fallback to highlight missing records, private/reserved IP injection, or resolver divergence.
- **Protocol Analysis**
  - Tests **HTTP/1.1**, **HTTP/2**, **HTTP/3 / QUIC** (via Google Play Services Cronet), and **WebSocket** upgrade behavior.
- **TLS Analysis**
  - Inspects negotiated TLS version, cipher suite, ALPN, certificate subject/issuer/validity/SHA-256 fingerprint, certificate chain, and protocol version support.
- **SNI Filtering & MITM Analysis**
  - Compares handshakes across Normal SNI, Alternative SNI, No SNI, and Random SNI variants with strict RFC 6125 hostname verification and system trust-store checks.
- **Website Accessibility & Whitelist Zone Check**
  - Tests sets of local control, foreign control, restricted, and user-defined domains (`Quick`, `Baseline`, `Extended`, `Custom`), plus a dedicated heuristic check for whitelist-only network restrictions.
- **Port Scan, Ping & Traceroute**
  - **Port Scan:** TCP and UDP probes over IPv4 or IPv6 for single ports or common port presets.
  - **Ping Diagnostics:** Real-time per-packet latency, loss, and jitter using system `ping` with TCP handshake fallback when ICMP is unavailable.
  - **Traceroute Diagnostics:** Hop-by-hop TTL probing built on system `ping`.
- **Privacy-First Report Export**
  - Exports diagnostics as **JSON**, **Markdown**, or **Plain Text** via the Android share sheet.
  - Sensitive network identifiers (`SSID`, `BSSID`, local IPs, gateway, DNS servers, carrier) are redacted (`[redacted]`) by default behind an explicit confirmation toggle.
- **Appearance & Language Settings**
  - System / Light / Dark theme modes, Material You dynamic color toggle (Android 12+) with fixed semantic status colors (green/amber/red statuses are never overridden by wallpaper accents), and instant in-app switching between System, English, and Russian.

---

## Diagnostic & Regional Notes

- **Heuristic indicators:** Network diagnostics in Shannon surface observable signals rather than legal or definitive censorship verdicts. For example, CDN and Anycast services legitimately return different IP addresses across resolvers (`CDN variation` status).
- **Regional presets:** Built-in target lists in **Website Accessibility** and **Whitelist Zone Check** include regional control domains tailored primarily to CIS/Russian network environments. You can always test arbitrary domains via **Custom** website targets, **DNS Analysis**, **Port Scan**, **Ping**, and **Traceroute**.

---

## Privacy & Security

- All diagnostics run locally on your device — no analytics, crash-reporting trackers, or third-party telemetry servers.
- Uses only `INTERNET`, `ACCESS_NETWORK_STATE`, and `ACCESS_WIFI_STATE` permissions.
- `android:allowBackup="false"` and strict backup exclusions prevent cloud/device transfer of local databases or cached reports.
- See [SECURITY.md](SECURITY.md) for details and vulnerability reporting instructions.

---

## Build & Test

### Requirements

- Android Studio (or Android SDK Platform 36 & Build-Tools)
- JDK 17+ (project targets JVM 11 bytecode)
- Gradle Wrapper (`./gradlew`, included)

### Commands

```bash
git clone https://github.com/Byntonna/Shannon.git
cd Shannon

# Run unit tests
./gradlew testDebugUnitTest

# Run Android Lint
./gradlew lintDebug

# Build debug APK
./gradlew assembleDebug

# Build minified & resource-shrunk release APK (unsigned)
./gradlew assembleRelease
```

The release build enables R8 (`isMinifyEnabled = true`, `isShrinkResources = true`).

---

## Architecture & Tech Stack

- **UI:** Kotlin, Jetpack Compose, Material 3, dynamic + semantic color tokens
- **Architecture:** Clean Architecture (`domain` models/use cases, `data` repositories/codecs/Room store, `presentation` UDF `ViewModel` + `StateFlow`)
- **Networking:** OkHttp 5, Cronet (`play-services-cronet` / `cronet-api`), `java.net.Socket` / `DatagramSocket`, custom binary DNS wire codec, RFC 6125 hostname verifier
- **Persistence:** Room 2.7 (`ShannonDatabase`) & `SharedPreferences`
- **Testing:** JUnit 4 unit tests covering DNS wire codec, input validation, RFC 6125 certificate verification, localization tokens, whitelist/home state logic, and settings parsing

---

## License

Released under the [MIT License](LICENSE). Copyright © 2026 Byntonna.

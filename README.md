# QaderVPN

Professional Android VPN Manager & **Call of Duty Mobile** Network Booster built with **Kotlin**, **Jetpack Compose**, and **Material 3** — featuring a cyberpunk obsidian & neon-blue interface with full **Persian (RTL)** and **English (LTR)** localization.

## Features

- **Multi-Protocol Config Parser & Vault**
  - Supports `WireGuard` (`.conf` INI & `wg://`), `VLESS`, `VMess` (Base64 JSON), `V2Ray` JSON, `Trojan`, `Shadowsocks` (`ss://` SIP002/legacy & SIP008 JSON), `SOCKS5`, and `OpenVPN` (`.ovpn`).
  - Import via **Clipboard**, **Android SAF File Picker** (zero storage permissions), or **Raw Text Paste** with live preview.
  - Sensitive payloads are encrypted locally using **Android Keystore AES-256-GCM** before saving in **Room Database**.
- **Configurable HTTPS Subscriptions**
  - Add, enable/disable, sync, and manage custom HTTPS subscription feeds (Base64, URI lists, WireGuard, SIP008/V2Ray JSON).
  - Automatic background refresh and TCP latency probing powered by **WorkManager** (configurable 6h / 12h / 24h).
  - Zero mock or hardcoded servers — only real user-imported endpoints are displayed.
- **CODM Gaming Booster**
  - Detects installed Call of Duty Mobile packages (`Global`, `Garena`, `VNG`) with one-tap launch.
  - Dedicated gaming profiles (`Low Latency`, `High Stability`, `Balanced`, `Battery Saver`), custom DNS presets, MTU tuning (1280–1500), and **CODM-only Split Tunneling**.
  - Pre-game TCP probe measuring **Ping**, **Jitter**, **Packet Loss**, and **Connection Stability Score**.
  - Hardware-based graphics quality recommendations.
- **Real-Time FPS & Hardware Monitor**
  - Live **FPS** sampled via Android's public `Choreographer` frame loop (Live / Avg / Min / Max + live chart).
  - Real **RAM usage** (`ActivityManager`), **Battery temperature** (`BatteryManager`), display refresh rate, SoC, and CPU core count (with honest OS-restricted CPU utilization notice on Android 8+).
- **Live Network Monitor**
  - Real-time download/upload throughput (`TrafficStats`), historical Ping/Jitter charts stored in Room, active transport details, and protocol breakdown.
- **10 Screens**
  1. Splash Screen
  2. Dashboard
  3. VPN Servers
  4. Import Config
  5. Subscriptions
  6. CODM Gaming Booster
  7. FPS Monitor
  8. Network Monitor
  9. Settings (Live Persian / English switcher)
  10. About QaderVPN

## Architecture & Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3 (Adaptive `NavigationBar` / `NavigationRail`, Edge-to-Edge)
- **Architecture:** MVVM + Repository Pattern (`ViewModel` + `StateFlow` / `collectAsStateWithLifecycle`)
- **Storage:** Room Database (KSP) + DataStore Preferences
- **Networking:** OkHttp + real TCP socket RTT probing
- **Background Jobs:** WorkManager
- **Security:** Android Keystore AES-256-GCM + `allowBackup="false"` + `usesCleartextTraffic="false"`
- **Fonts:** Bundled local `Vazirmatn`, `Space Grotesk`, and `JetBrains Mono`

## Transparent Technical Notes

- `QaderVpnService` manages a real Android `VpnService` TUN interface (DNS, MTU, Split Tunneling, foreground notification, `TrafficStats`). Native encrypted protocol engines (WireGuard-go, Xray, OpenVPN3) require external native core binaries and are transparently flagged in-app to comply with Google Play Dynamic Code Loading policy.
- Optimization focuses strictly on network routing (DNS/MTU/Split Tunneling) and low-latency server selection without altering game mechanics or hit registration.
- FPS telemetry is sampled via Android's `Choreographer` API without root access.

## Building Locally

1. Open the repository in **Android Studio** (Ladybug or newer with JDK 17).
2. Ensure `debug.keystore` exists in the project root (or generate one):
   ```bash
   keytool -genkeypair -v -keystore debug.keystore \
     -storepass android -alias androiddebugkey -keypass android \
     -keyalg RSA -keysize 2048 -validity 10000 \
     -dname "CN=Android Debug,O=Android,C=US"
   ```
3. Build the debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
4. For signed **Release** builds, provide `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` via environment variables / GitHub Actions Secrets and run:
   ```bash
   ./gradlew :app:assembleRelease
   ```

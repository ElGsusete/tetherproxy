# TetherProxy

**Local HTTP/HTTPS proxy for Android and PC.** Share your phone's or computer's connection with your laptop — no ads, no root, no bloat.

<p>
  <img src="docs/app-en.png" width="280" alt="TetherProxy (English)">
  &nbsp;&nbsp;
  <img src="docs/app-es.png" width="280" alt="TetherProxy (Español)">
</p>

[Read this in Spanish / Léelo en español](README.es.md)

## What it does

- Runs an HTTP/HTTPS proxy on port `8080` (configurable from `1024` to `65535`).
- Handles plain HTTP requests and HTTPS tunnels via `CONNECT` (it does not decrypt TLS).
- On Android it runs as a foreground service: you can close the app and the proxy keeps running, with a notification and a **Stop** action.
- The app shows the exact block to paste on the laptop (`HTTP_PROXY`, `HTTPS_PROXY`, `NO_PROXY`).
- **5 languages**, switchable from the top-right selector: English (default), Español, Français, Deutsch, Português. Your choice is remembered across restarts.
- A pure Python version of the same proxy is included for Windows/macOS/Linux PCs.
- No ads, no telemetry, no accounts, no weird permissions.

## Android (APK)

Download the APK: [`dist/TetherProxy.apk`](dist/TetherProxy.apk) — or grab it from **Releases**.

Requirements: Android 8.0+ (API 26+). The published APK is signed with a local development key; if you build it yourself, the signature will be different.

### Install

1. Copy `TetherProxy.apk` to the phone (USB, Downloads, Drive...).
2. Open it and allow installing from that app if Android asks.
3. Open **TetherProxy**.

### Use it from your laptop (same Wi-Fi or hotspot)

**Option A — same Wi-Fi network (recommended: no hotspot, less battery and heat).** Connect the phone and the laptop to the same trusted Wi-Fi. Your router must allow devices to talk to each other (client isolation off).

**Option B — phone hotspot.** Turn on mobile data and the phone's Wi-Fi hotspot, then connect the laptop to it.

Then:

1. In TetherProxy tap **Start proxy**. Allow notifications so the persistent status is visible.
2. Tap **Remove battery limits** and allow the app to run in the background. This prevents Android from cutting the proxy when the screen is locked.
3. Copy the block shown under **ON YOUR LAPTOP**, for example:
   ```bat
   HTTP_PROXY=http://192.168.1.50:8080
   HTTPS_PROXY=http://192.168.1.50:8080
   NO_PROXY=localhost,127.0.0.1
   ```
   The IP depends on your network (the phone's Wi-Fi IP, `192.168.43.1` on many hotspots); always use the one shown in the app.
4. On the laptop, edit `TetherProxy Laptop.cmd` with that IP and run it:
   ```bat
   @echo off
   set "HTTP_PROXY=http://192.168.1.50:8080"
   set "HTTPS_PROXY=http://192.168.1.50:8080"
   set "NO_PROXY=localhost,127.0.0.1"
   opencode
   ```
5. To stop, tap **Stop proxy** in the app or **Stop** in the notification.

### Language selector

Tap the flag pill in the top-right corner to open the language picker. The selected language is saved and also updates the running notification.

<img src="docs/language-picker.png" width="280" alt="Language picker">

### Battery and heat (v1.3)

Designed for long sessions with the screen locked:

- **Traffic-driven wake lock**: the CPU sleeps while no bytes are moving, even if HTTPS/WebSocket connections stay open idle. The partial wake lock is acquired when data flows and released 12 seconds after the last byte; it is re-acquired as soon as new data arrives.
- **Idle tunnels closed**: connections with no data for 10 minutes are closed to free sockets and threads.
- **Resource limits**: at most 64 simultaneous client connections; extra clients get `503 Service Unavailable` and are closed.
- **No high-performance Wi-Fi lock**: the Wi-Fi radio is not forced to stay at maximum performance.
- **No polling**: IP/network changes are handled with `ConnectivityManager` callbacks instead of a periodic timer.
- **No per-request logging** in release builds; notifications are only refreshed when something changes.
- Using the **same Wi-Fi network** avoids the hotspot access-point power draw entirely. The remaining consumption is the normal Wi-Fi/mobile standby plus the traffic itself; the proxy process is almost idle.

## PC (Python)

`pc/proxy.py` is a self-contained HTTP/HTTPS proxy (Python 3.9+, standard library only):

```powershell
python pc\proxy.py --host 0.0.0.0 --port 8080
```

- `--host` defaults to `0.0.0.0` (all interfaces). Use a specific local IP if you prefer.
- On Windows, allow port `8080` through the firewall when prompted.
- On the laptop use `pc\TetherProxy Laptop.cmd` with the PC's IP. `pc\TetherProxy PC.cmd` is a ready-made Windows launcher (edit the IP inside if needed).

<p>
  <img src="docs/architecture.svg" width="680" alt="TetherProxy: laptop -> proxy -> internet">
</p>

## Build the APK

No Gradle needed: it builds directly with Android SDK tools (`aapt2`, `javac`, `d8`, `zipalign`, `apksigner`).

Requirements:

- JDK 17 or newer (`JAVA_HOME`).
- Android SDK with `platforms/android-35` and `build-tools/35.0.0` (`ANDROID_SDK_ROOT`).

```powershell
$env:JAVA_HOME = "C:\path\to\jdk"
$env:ANDROID_SDK_ROOT = "C:\path\to\android-sdk"
powershell -ExecutionPolicy Bypass -File android\build-apk.ps1
```

Output: `dist/TetherProxy.apk`.

Optional variables for signing with your own key:

| Variable | Description | Default |
| --- | --- | --- |
| `TETHERPROXY_KEYSTORE` | Keystore path | `build-local/tetherproxy-release.jks` (auto-created) |
| `TETHERPROXY_KS_PASS` | Keystore password | `tetherproxy-local` |
| `TETHERPROXY_KEY_ALIAS` | Key alias | `tetherproxy` |

> The keystore is not committed. Keep yours safe if you want to ship updates that install over the previous version.

### Test the proxy core on the desktop JVM

```powershell
javac -encoding UTF-8 -d testclasses android\src\com\gsuse\tetherproxy\ProxyServer.java android\test\ProxyServerTest.java
java -cp testclasses ProxyServerTest 18080 30
# in another terminal:
curl.exe -x http://127.0.0.1:18080 https://example.com/
```

## Repository layout

```text
tetherproxy/
├── android/
│   ├── AndroidManifest.xml
│   ├── build-apk.ps1
│   ├── src/com/gsuse/tetherproxy/
│   │   ├── MainActivity.java
│   │   ├── LocaleHelper.java
│   │   ├── ProxyServer.java        # pure Java HTTP/HTTPS proxy
│   │   └── ProxyService.java       # foreground service
│   ├── res/                        # layouts, drawables, icons, 5 locales
│   └── test/ProxyServerTest.java
├── pc/
│   ├── proxy.py                    # HTTP/HTTPS proxy in Python
│   ├── TetherProxy PC.cmd
│   └── TetherProxy Laptop.cmd
├── dist/TetherProxy.apk
├── docs/
├── LICENSE
└── README.md / README.es.md
```

## Security and limitations

- **No authentication**: while the proxy is running, any device on your hotspot or LAN could use it. Use it only on your own hotspot or a trusted network, and stop it when you are done.
- **TCP only**: HTTP and HTTPS (`CONNECT`). No UDP, SOCKS or VPN.
- **No HTTPS inspection**: `CONNECT` is a blind TCP relay; TetherProxy never decrypts your traffic.
- **Hotspot**: the phone needs active mobile data and the laptop must be connected to the phone's hotspot or to the same network.
- **Battery**: some vendors may still kill the service unless notifications are allowed and battery optimization is removed for the app.
- **Port**: if `8080` is busy, change it in the app and in the laptop `.cmd`.
- Not published on Google Play; install it as a sideloaded APK.

## Tested

- Android 15 emulator (API 35, Google APIs, x86_64): install, start/stop from the app and from the notification, notification permission flow, battery-optimization flow, invalid port, custom port, live HTTP/HTTPS/POST traffic, 100 KB download, parallel requests, 400/502 errors.
- Languages: English (default), Spanish, French, German and Portuguese; switching at runtime, persistence after force-stop, and notification language update while running.
- Power behaviour (v1.3, emulator API 35): no `TetherProxy:traffic` wake lock while idle; with an open tunnel that sends no data the wake lock is acquired at first, released after 12 s while the tunnel stays open, and re-acquired when new data flows (verified with an echo round-trip); released 12 s after the last traffic; HTTP/HTTPS still worked with the screen off while idle locks stayed at 0; stopping the service removes notification and locks; Wi-Fi toggle while running refreshes the address without restarting the service.
- Limits and idle handling: connection 65 gets `503 Service Unavailable`, closing a slot lets the next connection through; idle tunnels are closed by timeout (validated with a shorter timeout on the desktop JVM).
- Proxy core on desktop JVM: HTTP, HTTPS, POST, concurrency, connection limit and clean shutdown.
- Not tested on a physical phone, real Doze or with carriers that restrict hotspot/tethering.

## License

MIT © 2026 Jesús Sanz ([ElGsusete](https://github.com/ElGsusete))

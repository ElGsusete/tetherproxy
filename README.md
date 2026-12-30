# TetherProxy

**Local HTTP/HTTPS proxy for Android and desktop.** Share your phone's or computer's connection with your laptop. No ads, no root, no bloat.

[Read this in Spanish / Léelo en español](README.es.md)

## Screenshots

**Android:** main screen, first-run interactive guide and language picker.

<p>
  <img src="docs/app-es.png" width="200" alt="TetherProxy for Android, active state (Español)">
  <img src="docs/app-en.png" width="200" alt="TetherProxy for Android, active state (English)">
  <img src="docs/tutorial-es.png" width="200" alt="First-run interactive guide highlighting the Start proxy button">
  <img src="docs/language-picker.png" width="200" alt="Language picker on Android">
</p>

**Desktop:** local control panel and language dialog.

<p>
  <img src="docs/desktop-es.png" width="300" alt="TetherProxy for desktop, active state (Español)">
  <img src="docs/desktop-en.png" width="300" alt="TetherProxy for desktop, active state (English)">
  <img src="docs/desktop-language.png" width="300" alt="Language dialog on desktop">
</p>

## What it does

- Runs an HTTP/HTTPS proxy on port `8080` (configurable from `1024` to `65535`).
- Handles plain HTTP requests and HTTPS tunnels via `CONNECT`; it does not decrypt TLS.
- **Android app:** foreground service with a notification and a **Stop** action, so the proxy keeps running with the screen off.
- **Desktop app:** one Go executable with an embedded local panel. No Python, Node or runtime install needed.
- **First-run interactive guide on Android:** the first time the app opens, the real controls are highlighted one at a time. Only the highlighted button (plus the close X) responds: you actually start the proxy and copy the configuration, and the guide advances as you do it. It is shown once and never again.
- Shows the exact block to paste on the machine that will use the proxy (`HTTP_PROXY`, `HTTPS_PROXY`, `NO_PROXY`) with a working **Copy** action.
- **5 languages**, switchable from the flag button: English (default), Español, Français, Deutsch, Português. The choice is remembered.
- Dark Signal interface: one orange accent, a large status readout, a straight link strip and no card stacks. On a 360x800 dp phone with 3-button navigation, the main screen fits without scrolling.
- Power behaviour tuned for Android: traffic-driven wake lock, idle tunnel cleanup, no polling, no high-performance Wi-Fi lock.
- A pure Python version is included as a lightweight fallback for PCs.

## Download

Grab files from [Releases](https://github.com/ElGsusete/tetherproxy/releases/latest), or use the APK in [`dist/TetherProxy.apk`](dist/TetherProxy.apk).

| Platform | File in Releases | Notes |
| --- | --- | --- |
| Android 8.0+ | `TetherProxy.apk` | Version 2.1 (versionCode 6). Signed with the same local key as 2.0 and 1.3. |
| Windows x64 | `TetherProxy-desktop-windows-amd64.exe` | Portable single executable. |
| Linux x64 | `TetherProxy-desktop-linux-amd64` | Mark as executable (`chmod +x`). |
| macOS Intel | `TetherProxy-desktop-macos-amd64` | Unsigned build; allow it in Gatekeeper if prompted. |
| macOS Apple silicon | `TetherProxy-desktop-macos-arm64` | Unsigned build; allow it in Gatekeeper if prompted. |

`SHA256SUMS.txt` is published with the release assets.

## Android (APK)

Requirements: Android 8.0 or newer (API 26+).

### Install and update

1. Copy `TetherProxy.apk` to the phone (USB, Downloads, Drive...).
2. Open it and allow installing from that app if Android asks.
3. Open **TetherProxy**.

Installing 2.1 over 2.0 or 1.3 works as a normal update: same package, same signing key and a higher version code. Settings such as language and port are kept. After updating, the interactive guide appears once if it has not been seen on that install.

### First-run interactive guide

The first time the app opens, a coaching overlay dims the screen and leaves only the control you need highlighted with an orange outline:

1. **Start proxy** is highlighted. Tap the real button to start the proxy. Other controls and the rest of the screen do not respond; only the button and the close X do. If Android asks for notification permission, allow it. When the service is running, the guide advances.
2. **Copy** is highlighted. Tap the real Copy action; the configuration block is copied to the clipboard and the guide advances.
3. The patch link is highlighted while the final tip explains how to paste the copied block on the laptop, that the proxy keeps running when you close the app, and where battery limits are removed. Tap **Got it** to finish.

The close X (or the system Back button) skips the guide at any time. Finishing or skipping stores a local flag, so the guide never appears again. If the port cannot be opened in step 1, the tip shows the error and lets you tap the button again. At 200% font size the tip body scrolls while its button stays visible.

### Use it from your laptop (same Wi-Fi or hotspot)

**Option A: same Wi-Fi network (recommended, no hotspot, less battery and heat).** Connect the phone and laptop to the same trusted Wi-Fi. The router must allow devices to talk to each other (client isolation off).

**Option B: phone hotspot.** Turn on mobile data and the phone's Wi-Fi hotspot, then connect the laptop to it.

Then:

1. In TetherProxy tap **Start proxy**. Allow notifications so the persistent status is visible.
2. Tap **Remove battery limits** (the underlined action in the Battery row) and allow the app to run in the background. This prevents Android from cutting the proxy when the screen is locked.
3. Copy the block under **ON YOUR LAPTOP**, for example:
   ```bat
   HTTP_PROXY=http://192.168.1.50:8080
   HTTPS_PROXY=http://192.168.1.50:8080
   NO_PROXY=localhost,127.0.0.1
   ```
   The IP depends on your network (the phone's Wi-Fi IP; `192.168.43.1` on many hotspots). Always use the one shown in the app.
4. On the laptop, use that address in your app or system proxy settings, or export it in a terminal:
   ```bat
   set HTTP_PROXY=http://192.168.1.50:8080
   set HTTPS_PROXY=http://192.168.1.50:8080
   set NO_PROXY=localhost,127.0.0.1
   ```
   On macOS or Linux use `export` instead of `set`.
5. To stop, tap **Stop proxy** in the app or **Stop** in the notification.

### Language selector

Tap the flag button in the top-right corner to open the language sheet. The selected language is saved and updates the running notification.

### Layout and scrolling

The main column was tightened in 2.1. On a 360x800 dp phone with 3-button navigation, all content from the top bar to the footer fits on screen and the ScrollView has nothing to scroll. It remains scrollable only when needed, for example at 200% font size or on shorter screens, and the overscroll glow is disabled.

### Battery and heat (Android)

Designed for long sessions with the screen locked:

- **Traffic-driven wake lock:** the CPU sleeps while no bytes are moving, even if HTTPS/WebSocket connections stay open idle. The partial wake lock is acquired when data flows and released 12 seconds after the last byte; it is re-acquired as soon as new data arrives.
- **Idle tunnels closed:** connections with no data for 10 minutes are closed to free sockets and threads.
- **Resource limits:** at most 64 simultaneous client connections; extra clients get `503 Service Unavailable` and are closed.
- **No high-performance Wi-Fi lock:** the Wi-Fi radio is not forced to stay at maximum performance.
- **No polling:** IP and network changes are handled with `ConnectivityManager` callbacks instead of a periodic timer.
- **No per-request logging** in release builds; notifications are only refreshed when something changes.
- Using the **same Wi-Fi network** avoids the hotspot access-point power draw entirely. The remaining consumption is normal Wi-Fi/mobile standby plus the traffic itself; the proxy process is almost idle.

## Desktop app (Go)

The desktop app is a standalone executable for Windows, Linux and macOS. It embeds its local web panel and IBM Plex fonts, and uses the same design, five languages and proxy limits as Android.

1. Download the file for your system from Releases and put it in any folder you can write to.
2. Run it. A console window opens and your default browser loads the local panel.
3. Pick the port (default `8080`) and click **Start proxy**. Allow the port through the system firewall if prompted.
4. Use the block under **ON THIS PC** on the same PC, or replace the address with this PC's LAN IP to share it with other devices on the network.
5. Click **Quit app** or close the console window to stop the proxy and exit. Closing the browser tab does not stop the proxy.

Details:

- The panel is served only on `127.0.0.1` on a random port with a random per-launch token. API calls require that token, so other devices on the LAN cannot control the desktop app.
- Settings (`port` and `lang`) are stored in `tetherproxy.config.json` next to the executable. Delete the file to reset to defaults.
- Flags: `-no-browser` prints the panel URL (`UI_URL=...`) instead of opening a browser, `-config <path>` selects another config file, `-host <address>` sets the proxy bind address (default `0.0.0.0`), and `-version` prints the version.
- The 2.1 desktop builds keep the same panel and behaviour as 2.0; only the version label changed.
- The desktop app has no Android-style wake locks; it relays with the same `CONNECT` handling, 64-connection cap and 10-minute idle timeout.
- Builds are not code-signed. On Windows, SmartScreen may ask for confirmation. On macOS, right-click the file and choose Open if Gatekeeper blocks it. On Linux, run `chmod +x` once.

## PC (Python fallback)

`pc/proxy.py` is a self-contained HTTP/HTTPS proxy (Python 3.9+, standard library only):

```powershell
python pc\proxy.py --host 0.0.0.0 --port 8080
```

- `--host` defaults to `0.0.0.0` (all interfaces). Use a specific local IP if you prefer.
- On Windows, allow port `8080` through the firewall when prompted.
- Point other devices at this PC's LAN IP and port `8080`, or use `127.0.0.1:8080` on the same machine.

<p>
  <img src="docs/architecture.svg" width="680" alt="Laptop or app to TetherProxy on port 8080 to the internet">
</p>

## Build and test

### Android APK

No Gradle needed: it builds directly with Android SDK tools (`aapt2`, `javac`, `d8`, `zipalign`, `apksigner`).

Requirements:

- JDK 17 or newer (`JAVA_HOME`).
- Android SDK with `platforms/android-35` and `build-tools/35.0.0` (`ANDROID_SDK_ROOT`).
- Python 3 on `PATH` for the small APK packaging step.

```powershell
$env:JAVA_HOME = "C:\path\to\jdk"
$env:ANDROID_SDK_ROOT = "C:\path\to\android-sdk"
powershell -ExecutionPolicy Bypass -File android\build-apk.ps1
```

Output: `dist/TetherProxy.apk` (version 2.1, versionCode 6).

Optional variables for signing with your own key:

| Variable | Description | Default |
| --- | --- | --- |
| `TETHERPROXY_KEYSTORE` | Keystore path | `build-local/tetherproxy-release.jks` (auto-created) |
| `TETHERPROXY_KS_PASS` | Keystore password | `tetherproxy-local` |
| `TETHERPROXY_KEY_ALIAS` | Key alias | `tetherproxy` |

> The keystore is not committed. Keep yours safe if you want to ship updates that install over the previous version.

Test the proxy core on the desktop JVM:

```powershell
javac -encoding UTF-8 -d testclasses android\src\com\gsuse\tetherproxy\ProxyServer.java android\test\ProxyServerTest.java
java -cp testclasses ProxyServerTest 18080 30
# in another terminal:
curl.exe -x http://127.0.0.1:18080 https://example.com/
```

### Desktop app

Requirements: Go 1.22 or newer. The module uses only the standard library.

```powershell
cd desktop
go vet ./...
go test ./...
go build -trimpath -ldflags "-s -w -X main.version=2.1" -o ..\dist\TetherProxy-desktop.exe .
```

Cross-compile from any system with `CGO_ENABLED=0` and `GOOS` / `GOARCH`, for example:

```powershell
$env:CGO_ENABLED = "0"; $env:GOOS = "linux"; $env:GOARCH = "amd64"
go build -trimpath -ldflags "-s -w -X main.version=2.1" -o ..\dist\TetherProxy-desktop-linux-amd64 .
```

The test suite covers plain HTTP proxying, `CONNECT` tunnels, self-loop rejection, the 64-connection cap with `503`, the idle timeout, malformed requests, config persistence, token-protected API routes, loopback-only UI, start/stop/quit and wildcard port conflicts.

### Continuous integration

`.github/workflows/ci.yml` builds and tests:

- Android APK on Windows, runs the JVM proxy core against HTTPS, and uploads the APK artifact.
- Desktop module on Ubuntu, Windows and macOS 15: `go vet`, `go test` and `go build`.

## Repository layout

```text
tetherproxy/
├── android/
│   ├── AndroidManifest.xml
│   ├── build-apk.ps1
│   ├── src/com/gsuse/tetherproxy/
│   │   ├── MainActivity.java
│   │   ├── LocaleHelper.java
│   │   ├── SegmentBarView.java
│   │   ├── LinkIndicatorView.java
│   │   ├── TutorialOverlay.java     # first-run spotlight coach marks
│   │   ├── ProxyServer.java         # pure Java HTTP/HTTPS proxy
│   │   └── ProxyService.java        # foreground service + power logic
│   ├── res/                         # layouts, drawables, icons, fonts, 5 locales
│   └── test/ProxyServerTest.java
├── desktop/
│   ├── go.mod
│   ├── main.go                      # flags, browser open, shutdown
│   ├── app.go                       # proxy lifecycle + persisted settings
│   ├── ui.go                        # loopback panel + token API
│   ├── internal/proxy/              # proxy core + Go tests
│   └── web/                         # embedded HTML, CSS, JS, flags, fonts
├── pc/
│   └── proxy.py                     # Python fallback
├── .github/workflows/ci.yml
├── dist/TetherProxy.apk
├── docs/
├── licenses/OFL-IBMPlex.txt
├── DESIGN.md
├── LICENSE
└── README.md / README.es.md
```

## Security and limitations

- **No proxy authentication:** while the proxy is running, any device that can reach it on your hotspot or LAN could use it. Use it only on your own network and stop it when you are done.
- **Desktop panel:** bound to `127.0.0.1` with a random port and per-launch token. Do not expose that port or share the URL with the token.
- **TCP only:** HTTP and HTTPS (`CONNECT`). No UDP, SOCKS or VPN.
- **No HTTPS inspection:** `CONNECT` is a blind TCP relay; TetherProxy never decrypts your traffic.
- **Hotspot:** the phone needs active mobile data and the laptop must be connected to the phone's hotspot or to the same network.
- **Battery:** some vendors may still kill the Android service unless notifications are allowed and battery optimization is removed for the app.
- **Port:** if `8080` is busy, change it in the app and in the client's proxy settings.
- **Signing:** release binaries are not code-signed or notarized; the Android APK uses a local development key.
- Not published on Google Play; install it as a sideloaded APK.

## Tested

- **Android 2.1, emulator API 35 (Android 15, x86_64), final build:** updated over 2.0 with settings kept; first-run interactive guide in all five languages; taps on dimmed controls are ignored; tapping the highlighted Start proxy button starts the service and advances to Copy; tapping the highlighted Copy action fills the clipboard and advances to the final tip; Got it closes the guide, marks it as seen and never shows it again; the X button and system Back also skip and store the flag. At 200% font size the tip fits or scrolls internally and the guide completes.
- **Android layout:** at 360x800 dp with 3-button navigation, the main screen has no scrollable node and the whole content including footer fits; the interactive guide and tooltip fit there too. The main ScrollView remains available for larger fonts and shorter screens.
- **Android power and limits (2.1, screen-off smoke + 2.0 build checks):** no `TetherProxy:traffic` wake lock after 13 s idle; HTTPS request with the screen off returns 200; after stopping, 0 locks and 0 service records; the 65th simultaneous connection gets `HTTP/1.1 503 Service Unavailable`; HTTP and HTTPS through the proxy return 200. Start/stop, invalid port, battery settings screen, language switching and persistence were also checked on the final build.
- **Proxy core on desktop JVM:** HTTP, HTTPS, POST, concurrency, 64-connection limit, idle tunnel timeout and clean shutdown (Java core unchanged from 1.3).
- **Desktop Go tests:** `go test ./...` passes for both packages, including HTTP forwarding, `CONNECT` echo, connection limit with slot reuse, idle timeout, self-loop rejection, malformed requests, config round-trip, token auth, error states, wildcard port conflicts and quit signalling.
- **Desktop 2.1 release on Windows x64 with Chrome, 390x844 viewport:** start/stop, exact config block copied to the clipboard, switch to Spanish while running, language dialog, copy feedback and Quit app; panel screenshots refreshed from this build. Hidden panel API, loopback-only binding and the 2.0 click-through checks (invalid port, busy port, loading, simulated network error with Retry, keyboard focus cycle, 1280x800 and 320x568 layouts) remain covered by the Go suite and the unchanged panel code.
- **Desktop proxy traffic:** HTTP and HTTPS through `127.0.0.1` and through the LAN address both return 200 (2.0 and 2.1 builds).
- **CI:** workflow builds Android and tests the Go module on Ubuntu, Windows and macOS 15; see the Actions tab for the latest run.
- **Not tested:** physical Android phone, real Doze or vendors that restrict background services; Linux and macOS desktop binaries are cross-compiled and built in CI, not run on those systems here.

## License

MIT © 2026 Jesús Sanz ([ElGsusete](https://github.com/ElGsusete))

# TetherProxy

**Local HTTP/HTTPS proxy for Android and desktop.** Share your phone's or computer's connection with your laptop. No ads, no root, no bloat.

[Read this in Spanish / Léelo en español](README.es.md)

## Screenshots

**Android:** main screen, welcome card, interactive guide highlighting the port step, and language picker.

<p>
  <img src="docs/app-es.png" width="160" alt="TetherProxy for Android, active state (Español)">
  <img src="docs/app-en.png" width="160" alt="TetherProxy for Android, active state (English)">
  <img src="docs/welcome-es.png" width="160" alt="Welcome card with Start tutorial and Skip options">
  <img src="docs/tutorial-es.png" width="160" alt="Interactive guide highlighting the port row">
  <img src="docs/language-picker.png" width="160" alt="Language picker on Android">
</p>

**Desktop:** local control panel in its two-column desktop layout (1280x800) and language dialog. The desktop app is a portable single executable with no installer.

<p>
  <img src="docs/desktop-es.png" width="420" alt="TetherProxy for desktop in its two-column layout, active state (Español)">
  <img src="docs/desktop-en.png" width="420" alt="TetherProxy for desktop in its two-column layout, active state (English)">
</p>
<p>
  <img src="docs/desktop-language.png" width="420" alt="Language dialog on desktop with the two-column panel behind">
</p>

## What it does

- Runs an HTTP/HTTPS proxy on port `8080` (configurable from `1024` to `65535`).
- Handles plain HTTP requests and HTTPS tunnels via `CONNECT`; it does not decrypt TLS.
- **Android app:** foreground service with a notification and a **Stop** action, so the proxy keeps running with the screen off.
- **Desktop app:** one portable Go executable with an embedded local panel. No installer, no admin prompt, and no Python, Node or runtime install needed.
- **Welcome card and first-run interactive guide on Android:** the first time the app opens (and once after updating to 2.3), a welcome card lets you choose **Start tutorial** or **Skip**. The tutorial is a 4-step coach-mark guide over the real screen: it first highlights the editable port field, then the real Start proxy and Copy controls, which you actually press. Only the highlighted control (plus the close X) responds, and the guide is shown once. Step changes animate the spotlight to the next control with a short fade and pulse.
- Shows the exact block to paste on the machine that will use the proxy (`HTTP_PROXY`, `HTTPS_PROXY`, `NO_PROXY`) with a working **Copy** action.
- **5 languages**, switchable from the flag button: English (default), Español, Français, Deutsch, Português. The choice is remembered.
- Dark Signal interface: one orange accent, a large status readout, a straight link strip and no card stacks. On a 360x800 dp phone with 3-button navigation, the main screen fits without scrolling.
- Power behaviour tuned for Android: traffic-driven wake lock, idle tunnel cleanup, no polling, no high-performance Wi-Fi lock.
- A pure Python version is included as a lightweight fallback for PCs.

## Download

Grab files from [Releases](https://github.com/ElGsusete/tetherproxy/releases/latest), or use the APK in [`dist/TetherProxy.apk`](dist/TetherProxy.apk).

| Platform | File in Releases | Notes |
| --- | --- | --- |
| Android 8.0+ | `TetherProxy.apk` | Version 2.3 (versionCode 8). Signed with the same local key as 2.2, 2.1, 2.0 and 1.3. |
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

Installing 2.3 over 2.2, 2.1, 2.0 or 1.3 works as a normal update: same package, same signing key and a higher version code. Settings such as language and port are kept. After updating from 2.1 or earlier, the welcome card and 4-step guide appear once; choose **Skip** if you already know the app.

### Welcome card and interactive guide

The first time the app opens after installing or updating to 2.3, a welcome card appears over the main screen with two choices:

- **Start tutorial** opens a 4-step interactive guide on the real screen. It dims everything, cuts out only the control for the current step with an orange outline, and blocks the rest of the interface:
  1. **Port:** the PORT row is highlighted. The tip explains that 8080 is the default and that you can change it in that field to any number from 1024 to 65535 before starting. Tap **Next** to continue.
  2. **Start proxy:** only the real Start proxy button (and the close X) responds. Tapping it actually starts the proxy; the guide advances when the service is running. If Android asks for notification permission, allow it. If the port cannot be opened, the tip shows the error and lets you retry on the same button.
  3. **Copy:** only the real Copy action responds. Tapping it actually copies the configuration block and advances.
  4. **Ready:** the patch link is highlighted and the final tip explains where to paste the copied block (laptop terminal or app proxy settings), that the proxy keeps running when the app is closed, and where battery limits are removed. Tap **Got it** to finish.
- **Skip**, the close X during the guide, the system Back button or tapping outside the welcome card closes onboarding without the guide.

When a step is accepted, the orange outline glides from the previous control to the next one (300 ms) with a single pulse ring, the tooltip fades out, and the new tooltip fades and slides in (about 200 ms). The first step opens the spotlight from the centre of the target and finishing fades the overlay out. These transitions run once per step, never loop, and are skipped instantly when Android has Remove animations enabled or animator scale 0.

The choice is stored, so neither the welcome nor the guide appears again; clear the app data or reinstall to see them again. At 200% font size the welcome card fits on screen and the guide tooltip caps its height, scrolls its text internally and keeps its action button visible.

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

The desktop app is a **portable single executable** for Windows, Linux and macOS: there is no installer, no admin prompt and no runtime to install. It embeds its local web panel and IBM Plex fonts, and uses the same design, five languages and proxy limits as Android.

1. Download the portable file for your system from Releases and put it in any folder you can write to.
2. Run it (double-click the `.exe` on Windows). A console window opens and your default browser loads the local panel.
3. Pick the port (default `8080`) and click **Start proxy**. Allow the port through the system firewall if prompted.
4. Use the block under **ON THIS PC** on the same PC, or replace the address with this PC's LAN IP to share it with other devices on the network.
5. Click **Quit app** or close the console window to stop the proxy and exit. Closing the browser tab does not stop the proxy.

Details:

- The panel is served only on `127.0.0.1` on a random port with a random per-launch token. API calls require that token, so other devices on the LAN cannot control the desktop app.
- Settings (`port` and `lang`) are stored in `tetherproxy.config.json` next to the executable. Delete the file to reset to defaults.
- Flags: `-no-browser` prints the panel URL (`UI_URL=...`) instead of opening a browser, `-config <path>` selects another config file, `-host <address>` sets the proxy bind address (default `0.0.0.0`), and `-version` prints the version.
- From 2.2, windows 960 px and wider use a two-column desktop layout: status, Start/Stop and patch link on the left; configuration block, port and Quit on the right. Narrower windows keep the single-column layout. The proxy behaviour is unchanged.
- The 2.3 desktop binaries are rebuilt with the 2.3 version label; panel and proxy logic are the same as 2.2.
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

Output: `dist/TetherProxy.apk` (version 2.3, versionCode 8).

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
go build -trimpath -ldflags "-s -w -X main.version=2.3" -o ..\dist\TetherProxy-desktop.exe .
```

Cross-compile from any system with `CGO_ENABLED=0` and `GOOS` / `GOARCH`, for example:

```powershell
$env:CGO_ENABLED = "0"; $env:GOOS = "linux"; $env:GOARCH = "amd64"
go build -trimpath -ldflags "-s -w -X main.version=2.3" -o ..\dist\TetherProxy-desktop-linux-amd64 .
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
│   │   ├── TutorialOverlay.java     # welcome + 4-step spotlight guide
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

- **Android 2.3, emulator API 35 (Android 15, x86_64), final build:** updated over 2.2 keeping settings. Fresh onboarding shows the welcome card; Skip closes it and stores the choice; reopening shows neither welcome nor guide. Start tutorial runs the 4-step flow with animated transitions: the PORT row is highlighted first and Next glides the spotlight to Start proxy; dimmed controls ignore taps; tapping the highlighted Start proxy button starts the service and advances; tapping the highlighted Copy action fills the clipboard and advances; final Got it fades the overlay out, stores the choice and keeps the proxy active; neither welcome nor guide returns after reopening. Spanish full flow checked; welcome and guide strings for all five languages are present in the APK resource table with correct encoding and no local script references.
- **Guide motion and accessibility:** with animations enabled, the spotlight glide, pulse ring, tooltip cross-fade and overlay fade were observed mid-transition and the full 4-step flow completes. With animator scale 0 the same steps appear and advance instantly without animation. At 200% font size the welcome card fits and the animated 4-step guide completes with the tooltip scrolling internally; at 360x800 dp with 3-button navigation the welcome card, port step and guide fit and the main screen has no scrollable node.
- **Android runtime and power (2.3 final build):** HTTP and HTTPS return 200; no `TetherProxy:traffic` wake lock after 13 s idle; HTTPS with the screen off returns 200; 65th simultaneous connection gets `HTTP/1.1 503 Service Unavailable`; after stopping, 0 locks and 0 service records; 0 crashes. Invalid port, battery settings screen and UI language switching were checked on the 2.1 and 2.2 builds with the same main-screen code.
- **Android limits preserved:** 64 simultaneous connections with 503, 12 s traffic wake-lock grace, 10 minute idle tunnels, no polling and no high-performance Wi-Fi lock; service code unchanged from 2.0/2.1.
- **Desktop Go tests:** `go test ./...` and `go vet ./...` pass for both packages, including HTTP forwarding, CONNECT echo, connection limit with slot reuse, idle timeout, self-loop rejection, malformed requests, config round-trip, token auth, error states, wildcard port conflicts and quit signalling.
- **Desktop 2.3 portable build on Windows x64 with Chrome:** no installer; run the executable directly. At 1280x800 the panel uses the two-column layout inside a 1040 px shell with no overflow; start/stop, exact config block copied, switch to Spanish while running, language dialog, copy feedback and Quit app work. At 390x844 and 320x568 it stays a stacked single column without horizontal overflow. Screenshots in docs were captured from the 2.3 build at 1280x800.
- **Desktop proxy traffic:** HTTP and HTTPS through 127.0.0.1 and through the LAN address returned 200 on 2.0/2.1 builds; proxy core and server wiring are unchanged in 2.3.
- **CI:** workflow builds Android and tests the Go module on Ubuntu, Windows and macOS 15; see the Actions tab for the latest run.
- **Not tested:** physical Android phone, real Doze or vendors that restrict background services; Linux and macOS desktop binaries are cross-compiled and built in CI, not run on those systems here.

## License

MIT © 2026 Jesús Sanz ([ElGsusete](https://github.com/ElGsusete))

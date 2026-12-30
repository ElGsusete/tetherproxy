# TetherProxy

**Local HTTP/HTTPS proxy for Android and desktop.** Share your phone's or computer's connection with your laptop. No ads, no root, no bloat.

[Read this in Spanish / Léelo en español](README.es.md)

## Screenshots

**Android:** main screen, Help with the session summary and connection test, laptop setup guide (PAC and manual steps), welcome card, interactive guide highlighting the port step, and language picker.

<p>
  <img src="docs/app-es.png" width="160" alt="TetherProxy for Android, active state (Español)">
  <img src="docs/app-en.png" width="160" alt="TetherProxy for Android, active state (English)">
  <img src="docs/help-es.png" width="160" alt="Help sheet with session summary, connection test and checklist (Español)">
  <img src="docs/guide-es.png" width="160" alt="Laptop setup guide with PAC URL and manual steps (Español)">
</p>
<p>
  <img src="docs/welcome-es.png" width="160" alt="Welcome card with Start tutorial and Skip options">
  <img src="docs/tutorial-es.png" width="160" alt="Interactive guide highlighting the port row">
  <img src="docs/language-picker.png" width="160" alt="Language picker on Android">
</p>

**Desktop:** local control panel in its two-column desktop layout (1280x800) with the embedded read-only console, and language dialog. The desktop app is a portable single executable with no installer; on Windows it opens only the panel, with no terminal window.

<p>
  <img src="docs/desktop-es.png" width="420" alt="TetherProxy for desktop in its two-column layout with embedded console, active state (Español)">
  <img src="docs/desktop-en.png" width="420" alt="TetherProxy for desktop in its two-column layout with embedded console, active state (English)">
</p>
<p>
  <img src="docs/desktop-language.png" width="420" alt="Language dialog on desktop with the two-column panel behind">
</p>

**App icon (2.4.2):** warm black adaptive icon with four cream corner brackets framing the orange link, plus a monochrome layer for Android 13+ themed icons. The same mark is used for the notification icon, the Windows executable icon and the desktop panel favicon.

<p>
  <img src="docs/icon.png" width="96" alt="TetherProxy app icon">
</p>

## What it does

- Runs an HTTP/HTTPS proxy on port `8080` (configurable from `1024` to `65535`).
- Handles plain HTTP requests and HTTPS tunnels via `CONNECT`; it does not decrypt TLS.
- **Android app:** foreground service with a notification and a **Stop** action, so the proxy keeps running with the screen off.
- **Desktop app:** one portable Go executable with an embedded local panel. No installer, no admin prompt, and no Python, Node or runtime install needed.
- **Desktop 2.5: embedded console and no terminal window on Windows:** the `.exe` is built as a GUI app, so double-clicking it opens only the browser panel. The panel adds a read-only live console between the columns and the footer: app start, proxy start/stop, busy-port errors, HTTP requests (method, URL, status, duration and bytes) and CONNECT tunnels (open/close with totals), with a **CLEAR** action. It keeps the last 120 lines in memory only, never writes them to disk, has no prompt or command input, and refreshes once per second while the tab is visible. Launching the `.exe` again reopens the existing panel instead of starting a second hidden instance.
- **New app icon (2.4.2):** the launcher icon is now an open cream frame (four corner brackets) around the orange link on warm black, with a monochrome layer for Android 13+ themed icons. The notification icon uses the same silhouette; the Windows executable and the desktop panel favicon carry the same artwork. The old blue swap-arrows icon and its legacy PNG mipmaps were removed.
- **Cleaner PORT row (2.4.2):** the short underline under the port number on Android was removed. Only the full-width hairline between PORT and BATTERY remains, and the value still edits in place when tapped.
- **Welcome card and first-run interactive guide on Android:** the first time the app opens (and once after updating from 2.1 or earlier; onboarding arrived in 2.3), a welcome card lets you choose **Start tutorial** or **Skip**. The tutorial is a 4-step coach-mark guide over the real screen: it first highlights the editable port field, then the real Start proxy and Copy controls, which you actually press. Only the highlighted control (plus the close X) responds, and the guide is shown once. Step changes animate the spotlight to the next control with a short fade and pulse. In 2.4 the final step also points to `?` for Help and to **GUIDE** for the laptop steps, and the guide can be replayed from Help.
- **Help and diagnostics on Android (2.4):** the `?` button in the top bar opens Help. It shows the **current session** summary (`CONNECTIONS n · DATA x MB · TIME x min`, reset on every proxy start and refreshed once per second only while Help is open), a **Test connection** button that sends one request to `https://example.com/` through the local proxy, a checklist for proxy, local network, notifications and battery with direct actions (open notification settings, request battery unrestricted), troubleshooting tips and **Show the guide again**.
- **Guided laptop setup and PAC (2.4):** **GUIDE** under the config block opens a single sheet with the automatic PAC URL (`http://PHONE_IP:PORT/proxy.pac`) and **COPY URL**, followed by manual steps for Windows, macOS, Linux and apps/terminal. The PAC file is served by the existing proxy listener on the same port (`GET`/`HEAD /proxy.pac`), so there is no extra port, service or background work; local names, private networks and the phone's own address go `DIRECT` and the proxy host comes from a sanitized `Host` header. The desktop Go proxy serves the same PAC endpoint.
- **Busy port suggestion (2.4):** if the port is already taken, an underlined **Use N** action appears under the error; one tap switches to the next free port and starts the proxy.
- **Share configuration (2.4):** **SHARE** sends the same configuration block through the Android share sheet (falling back to copying it if no share target exists).
- Shows the exact block to paste on the machine that will use the proxy (`HTTP_PROXY`, `HTTPS_PROXY`, `NO_PROXY`) with a working **Copy** action.
- **5 languages**, switchable from the flag button: English (default), Español, Français, Deutsch, Português. On first run Android picks the phone's system language when it is one of the five (including app-specific language settings) and falls back to English; the flag choice is remembered and never overwritten.
- Dark Signal interface: one orange accent, a large status readout, a straight link strip and no card stacks. On a 360x800 dp phone with 3-button navigation, the main screen still fits without scrolling after the 2.4 additions.
- Power behaviour tuned for Android: traffic-driven wake lock, idle tunnel cleanup, no polling, no high-performance Wi-Fi lock.
- A pure Python version is included as a lightweight fallback for PCs.

## Download

Grab files from [Releases](https://github.com/ElGsusete/tetherproxy/releases/latest), or use the APK in [`dist/TetherProxy.apk`](dist/TetherProxy.apk).

| Platform | File in Releases | Notes |
| --- | --- | --- |
| Android 8.0+ | `TetherProxy.apk` | Version 2.5.0 (versionCode 12). Signed with the same local key as 2.4.2, 2.4, 2.3, 2.2, 2.1, 2.0 and 1.3. |
| Windows x64 | `TetherProxy-desktop-windows-amd64.exe` | Portable single executable; no console window (relaunch to reopen the panel). |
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

Installing 2.5.0 over 2.4.2, 2.4, 2.3, 2.2, 2.1, 2.0 or 1.3 works as a normal update: same package, same signing key and a higher version code. Settings such as language and port are kept, updating from 2.3 or later does not replay the welcome, and 2.5.0 keeps every 2.4.2 Android feature (new icon, cleaner PORT row, Help, guide, PAC and share). On Android 2.5.0 only the version label changes; the desktop app adds the embedded read-only console and the console-free Windows build. After updating from 2.1 or earlier, the welcome card and 4-step guide appear once; choose **Skip** if you already know the app.

### Welcome card and interactive guide

The first time the app opens after installing (or after updating from 2.1 or earlier), a welcome card appears over the main screen with two choices:

- **Start tutorial** opens a 4-step interactive guide on the real screen. It dims everything, cuts out only the control for the current step with an orange outline, and blocks the rest of the interface:
  1. **Port:** the PORT row is highlighted. The tip explains that 8080 is the default and that you can change it in that field to any number from 1024 to 65535 before starting. Tap **Next** to continue.
  2. **Start proxy:** only the real Start proxy button (and the close X) responds. Tapping it actually starts the proxy; the guide advances when the service is running. If Android asks for notification permission, allow it. If the port cannot be opened, the tip shows the error and lets you retry on the same button.
  3. **Copy:** only the real Copy action responds. Tapping it actually copies the configuration block and advances.
  4. **Ready:** the patch link is highlighted and the final tip says to paste the block on the laptop on the same Wi-Fi, that the proxy keeps running when the app is closed, that **?** opens Help with the session summary and battery check, and that **GUIDE** shows the steps for Windows, macOS and Linux. Tap **Got it** to finish.
- **Skip**, the close X during the guide, the system Back button or tapping outside the welcome card closes onboarding without the guide.

When a step is accepted, the orange outline glides from the previous control to the next one (300 ms) with a single pulse ring, the tooltip fades out, and the new tooltip fades and slides in (about 200 ms). The first step opens the spotlight from the centre of the target and finishing fades the overlay out. These transitions run once per step, never loop, and are skipped instantly when Android has Remove animations enabled or animator scale 0.

The choice is stored, so neither the welcome nor the guide appears again; clear the app data or reinstall to see them again, or open Help and tap **Show the guide again** to replay the 4-step tutorial. At 200% font size the welcome card fits on screen and the guide tooltip caps its height, scrolls its text internally and keeps its action button visible.

### Help, session summary and diagnostics (2.4)

Tap the **?** button in the top bar (it has the same bordered square shape as the flag button) to open Help. It is a scrollable sheet capped at screen height minus 96 dp with these sections:

- **Current session:** the orange label `CURRENT SESSION` and one monospaced line `CONNECTIONS n · DATA x MB · TIME x min`, with muted labels, cream bold values and orange separators. When the proxy is stopped it shows a sentence instead. Counters include only proxied client connections and relayed bytes, start at zero on every proxy start and update once per second only while Help is open and the app is in the foreground.
- **Check:** **Test connection** sends a single request to `https://example.com/` through `127.0.0.1:<port>` with 7 s timeouts on a background thread and reports whether the proxy answers and has internet access, or that it is stopped. The checklist below shows proxy state, local IP, notification permission and battery optimization; when something needs attention it shows an underlined action: **Settings** for notifications or **Remove** for battery limits. Returning from system settings refreshes the rows.
- **Troubleshooting:** a short paragraph for when the laptop cannot connect, and **Show the guide again** to replay the welcome tutorial.

The Help sheet follows the same dark Signal design as the rest of the app: mono orange section labels, hairlines, IBM Plex only, and 44 dp or taller actions.

### Guided laptop setup and PAC (2.4)

Tap **GUIDE** under the configuration block to open **Set up your laptop**:

- **Easiest: automatic (PAC):** shows `http://PHONE_IP:PORT/proxy.pac` with **COPY URL**. Paste that address into the system's automatic proxy configuration (setup script). While stopped, the URL previews the current port and first local IP; if there is no local network it shows the no-network message and copy is disabled.
- **Or set it up manually:** short steps for Windows, macOS, Linux and apps/terminal. The guide is static content in five languages and scrolls inside the sheet at large font sizes.

The PAC file is served by the existing proxy on the same port, `GET` or `HEAD /proxy.pac`, only while the proxy is running. No extra port, service or periodic work is added. The script returns `PROXY <host>:<port>; DIRECT` for normal destinations and `DIRECT` for plain hostnames, `localhost`, `127.*`, `10.*`, `192.168.*`, `172.16.*` to `172.31.*`, `169.254.*`, `*.local` and the proxy address itself. The proxy address comes from the request's `Host` header after sanitization (hostname characters only), so malformed headers fall back to `127.0.0.1`.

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
   On macOS or Linux use `export` instead of `set`. Alternatively, tap **GUIDE** in the app and use the PAC URL for automatic setup, or the per-system steps listed there.
5. To stop, tap **Stop proxy** in the app or **Stop** in the notification.

If the port is busy when you tap Start, the error line offers **Use N** with the next free port; tap it to switch and start in one step. Tap **SHARE** under the configuration block to send the same block to another app through the Android share sheet.

### Language selector

Tap the flag button in the top-right corner to open the language sheet. On first run the app takes its initial language from the phone's system language when it is English, Spanish, French, German or Portuguese (app-specific language settings included) and falls back to English otherwise. The selected language is saved, updates the running notification and is never overwritten by later system changes.

### Layout and scrolling

The main column was tightened in 2.1 and again in 2.4 so the new Help button and the GUÍA / COMPARTIR row fit inside the configuration block rather than adding rows to the settings stack. In 2.4.2 the short underline under the port value was removed; the only rule under PORT is the full-width hairline that separates it from the Battery row. On a 360x800 dp phone with 3-button navigation, all content from the top bar to the footer still fits on screen and the ScrollView has nothing to scroll. It remains scrollable only when needed, for example at 200% font size, on shorter screens or when the busy-port suggestion is shown, and the overscroll glow is disabled. The Help and guide sheets cap their height and scroll inside at large font sizes.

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
2. Run it (double-click the `.exe` on Windows). No terminal window opens on Windows: your default browser loads the local panel directly. On Linux and macOS a terminal opens and shows the panel URL.
3. Pick the port (default `8080`) and click **Start proxy**. Allow the port through the system firewall if prompted.
4. Use the block under **ON THIS PC** on the same PC, or replace the address with this PC's LAN IP to share it with other devices on the network.
5. Click **Quit app** in the panel to stop the proxy and exit (on Linux and macOS you can also close the terminal). Closing the browser tab does not stop the proxy; on Windows, run the executable again to reopen the existing panel.

Details:

- The panel is served only on `127.0.0.1` on a random port with a random per-launch token. API calls require that token, so other devices on the LAN cannot control the desktop app.
- Settings (`port` and `lang`) are stored in `tetherproxy.config.json` next to the executable. Delete the file to reset to defaults.
- Flags: `-no-browser` prints the panel URL (`UI_URL=...`) instead of opening a browser, `-config <path>` selects another config file, `-host <address>` sets the proxy bind address (default `0.0.0.0`), and `-version` prints the version. In the Windows GUI build these flags still print when stdout is redirected or the executable is launched from a terminal; double-clicking opens no console.
- From 2.2, windows 960 px and wider use a two-column desktop layout: status, Start/Stop and patch link on the left; configuration block, port and Quit on the right. Narrower windows keep the single-column layout. The proxy behaviour is unchanged.
- The 2.5.0 desktop binaries carry the 2.5.0 version label. The Go proxy and PAC endpoint are unchanged from 2.4; the icon and favicon from 2.4.2 remain, and Windows adds the no-console GUI build, the single-instance relaunch behaviour and the embedded read-only console. Linux and macOS keep the terminal build and the same panel with the embedded console.
- The console is visual only: there is no prompt, input or command execution. It shows proxied URLs and hosts in the local panel's memory (last 120 lines), never writes them to disk, refreshes once per second only while the tab is visible, and its CLEAR action empties the buffer.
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

Output: `dist/TetherProxy.apk` (version 2.5.0, versionCode 12).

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
go build -trimpath -ldflags "-s -w -H=windowsgui -X main.version=2.5.0" -o ..\dist\TetherProxy-desktop.exe .
```

`-H=windowsgui` is required on Windows to build the no-console executable; Go rejects that linker flag on other targets.

Cross-compile from any system with `CGO_ENABLED=0` and `GOOS` / `GOARCH`, for example:

```powershell
$env:CGO_ENABLED = "0"; $env:GOOS = "linux"; $env:GOARCH = "amd64"
go build -trimpath -ldflags "-s -w -X main.version=2.5.0" -o ..\dist\TetherProxy-desktop-linux-amd64 .
```

The test suite covers plain HTTP proxying, `CONNECT` tunnels, self-loop rejection, the 64-connection cap with `503`, the idle timeout, malformed requests, config persistence, token-protected API routes, loopback-only UI, start/stop/quit, wildcard port conflicts, the PAC file on the proxy port, PAC `Host` header sanitization, PAC requests not counting as tunnels, proxy HTTP and CONNECT event callbacks with status, bytes and duration, and the console log with its token-protected clear endpoint.

### Continuous integration

`.github/workflows/ci.yml` builds and tests:

- Android APK on Windows, runs the JVM proxy core against HTTPS, and uploads the APK artifact.
- Desktop module on Ubuntu, Windows and macOS 15 Intel (`macos-15-intel`): `go vet`, `go test` and `go build`; the Windows leg adds `-H=windowsgui`. The Intel label is used because GitHub's `macos-15` label targets arm64 runners, whose capacity queue can cancel queued jobs after 15 minutes.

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
│   ├── platform_windows.go          # GUI console attach, single instance, panel URL file
│   ├── platform_other.go            # no-op platform hooks
│   ├── rsrc_windows_amd64.syso      # Windows .exe icon (generated with rsrc)
│   ├── internal/proxy/              # proxy core + Go tests
│   └── web/                         # embedded HTML, CSS, JS, i18n, flags, fonts, favicon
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
- **PAC endpoint:** served only while the proxy is active, on the same port as the proxy; it returns the proxy address and port from the request's sanitized `Host` header and holds no credentials.
- **Desktop console:** read-only and local. It lists visited URLs and hosts from the last 120 lines in the panel's memory, never writes them to disk, and CLEAR empties it. Treat the panel URL with its token as private.
- **TCP only:** HTTP and HTTPS (`CONNECT`). No UDP, SOCKS or VPN.
- **No HTTPS inspection:** `CONNECT` is a blind TCP relay; TetherProxy never decrypts your traffic.
- **Hotspot:** the phone needs active mobile data and the laptop must be connected to the phone's hotspot or to the same network.
- **Battery:** some vendors may still kill the Android service unless notifications are allowed and battery optimization is removed for the app.
- **Port:** if `8080` is busy, change it in the app and in the client's proxy settings.
- **Signing:** release binaries are not code-signed or notarized; the Android APK uses a local development key.
- Not published on Google Play; install it as a sideloaded APK.

## Tested

- **Android 2.5.0, emulator API 35 (Android 15, x86_64), final build (`be028d95`, versionCode 12):** installed over 2.4.2 keeping settings and the completed onboarding. The footer reads 2.5.0; start/stop work; HTTP and HTTPS through the proxy return 200; 0 service records after stopping; 0 crashes. The 2.5.0 APK differs from 2.4.2 only in the version label, and docs screenshots were recaptured from 2.5.0.
- **Android 2.4.2, emulator API 35 (Android 15, x86_64), build (`2d9c137f`, versionCode 11):** installed over 2.4 keeping settings (language, port, completed onboarding). The app drawer shows the new adaptive icon (cream corner brackets and orange link on `#12110F`); with the proxy active the notification displays the matching monochrome silhouette; in stopped and active states the short underline under the port value is gone and only the full-width hairline between PORT and BATTERY remains; the port field still edits, start/stop work, HTTP and HTTPS through the proxy return 200, the footer reads 2.4.2 and 0 crashes. The old blue PNG mipmaps are removed (minSdk 26 always resolves the adaptive icon), and docs screenshots were recaptured from 2.4.2.
- **Android 2.4, emulator API 35 (Android 15, x86_64), build `d350de0e` (versionCode 9):** installed over 2.3 keeping settings (language, port, completed onboarding). Fresh data with app locale `fr-FR` stores `lang=fr` and shows the French first-run card; with no app locale it falls back to English; with `es-ES` it starts in Spanish. Welcome + 4-step tutorial completed in Spanish: the final step mentions `?` (Help, session summary, battery check) and GUIDE; Got it stores onboarding done and keeps the proxy active.
- **Help and setup guide (2.4 build):** with the proxy stopped, Help shows the no-session sentence and Test connection says the proxy must be started first. With the proxy active, the session line updates live from 0; four PAC fetches leave it at `CONNECTIONS 0 · DATA 0 B`, and two proxied requests plus the Test connection end at `CONNECTIONS 3 · DATA 13 KB`; stopping and starting the proxy resets the counters to 0. Test connection reports success through `127.0.0.1:8080`; the checklist shows proxy state, local IP, notification permission and battery state. With notifications revoked the row shows Not allowed and Settings opens the app notification settings; Remove opens the battery unrestricted system screen and the row refreshes on return. Show the guide again closes Help and starts the tutorial at step 1. GUIDE shows `http://10.0.2.16:8080/proxy.pac`, COPY URL copies it, and all five languages render their own Help sentence, guide copy label and PAC URL (104 string keys per locale, no missing keys). Share opens the Android chooser with the configuration preview. With port 18099 occupied, Start shows the error and `Use 18100`; one tap fills 18100 and starts the proxy.
- **PAC endpoint (Android 2.4 build):** `GET` and `HEAD /proxy.pac` with `Host: 10.0.2.16:8080` return 200, `application/x-ns-proxy-autoconfig; charset=utf-8` and `PROXY 10.0.2.16:8080; DIRECT` with local-name, loopback, private-range and own-address `DIRECT` exclusions. A raw request with `Host: evil"); alert(1);//` returns the script with `PROXY 127.0.0.1:8080; DIRECT`, no injected text and no duplicated host check. PAC requests are not counted in the session summary.
- **Layout and accessibility (2.4 build):** at 360x800 dp with 3-button navigation the main screen has no scrollable node with the `?` button and GUÍA / COMPARTIR row present; the Help sheet and the guide sheet both fit at normal font without internal scrolling. At 200% font both sheets cap at screen height minus 96 dp, scroll inside and keep their actions reachable. The welcome card, tutorial transitions and animator-scale-0 flow were verified in 2.3 with the same TutorialOverlay code; the 4-step flow and updated step 4 copy were re-run in 2.4.
- **Android runtime and power (2.4 build):** HTTP and HTTPS through the proxy return 200; HTTPS with the screen off returns 200; the 65th simultaneous connection receives `HTTP/1.1 503 Service Unavailable`; the `TetherProxy:traffic` wake lock is released after traffic stops and no new acquire happens while idle; after stopping there are 0 service records and 0 active wake locks; 0 crashes. Limits preserved: 64 connections with 503, 12 s traffic wake-lock grace, 10 minute idle tunnels, no polling, no high-performance Wi-Fi lock.
- **Desktop Go tests:** `go vet ./...` and `go test ./...` pass for both packages, including HTTP forwarding, CONNECT echo, connection limit with slot reuse, idle timeout, self-loop rejection, malformed requests, config round-trip, token auth, error states, wildcard port conflicts, quit signalling, the 2.4 PAC tests (served on the proxy port, Host header sanitization, not counted as a tunnel), the `/favicon.ico` asset check, proxy HTTP/CONNECT event callbacks (method, status, bytes, duration) and the console startup log, busy-port error log and token-protected clear endpoint.
- **Desktop 2.5.0 portable build on Windows x64 with Chrome:** single executable, no installer, version label 2.5.0. The PE subsystem is GUI (2), so no console window is created; launched with redirected output, `-no-browser` still prints `UI_URL=...` and `-version` still prints `TetherProxy Desktop 2.5.0`. A second launch prints the same panel URL, exits immediately and leaves exactly one process running. The executable keeps the embedded icon from 2.4.2 (extracted from the built `.exe` to verify it) and the panel serves `/favicon.ico` with `image/x-icon`. The embedded console shows the startup line, proxy listening, two HTTP GET 200 lines with duration and bytes, CONNECT open and close lines with totals, and the busy-port error; labels, status words and the empty state switch between English and Spanish, CLEAR empties the log and disables itself until new activity, and new lines auto-scroll while the view is at the bottom. At 1280x800 the two-column panel plus console fits in 800 px with no page scroll or horizontal overflow; 390x844 and 320x568 have no horizontal overflow and the message column wraps. Start/stop, the exact config block copied, live language switch, language dialog, PAC `GET`/`HEAD` and Quit app work. Docs screenshots were recaptured from 2.5.0 at 1280x800.
- **CI:** workflow builds Android, tests the JVM proxy core over HTTPS and runs Go vet/test/build on Ubuntu, Windows (with `-H=windowsgui`) and macOS 15 Intel; see the Actions tab for the latest run.
- **Not tested:** physical Android phone, real Doze or vendors that restrict background services; Linux and macOS desktop binaries are cross-compiled and built in CI, not run on those systems here; a manual Explorer double-click was not recorded (the GUI subsystem was verified from the PE header and by launching the executable normally), the Test connection failure branch (proxy active without internet access) was not forced on the emulator, and the Share clipboard fallback was not triggered because a chooser was present.

## License

MIT © 2026 Jesús Sanz ([ElGsusete](https://github.com/ElGsusete))

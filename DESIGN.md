# TetherProxy design direction

**Design Read:** local-network proxy for developers and technical users, laid out as a dark patch-panel instrument with one orange signal accent.

**Dials:** ENERGY 3 / RHYTHM 2 / MOTION 2.

- **ENERGY 3:** one oversized status readout fills the width and answers "is it on?" before anything else; the rest of the screen stays quiet.
- **RHYTHM 2:** four bands with different jobs (status and action, patch link, configuration label, settings rows) divided by spacing and hairlines, never by a repeated card stack.
- **MOTION 2:** no loops, timers or decorative movement. Main-state changes stay instant; the first-run guide uses short one-shot transitions (spotlight glide, tooltip cross-fade, single pulse ring) to show where the next control lives. Nothing animates once the guide closes, so the GPU stays idle in normal use and on Android with the screen locked.

## Identity

The product is a tether between two machines. The motif is a straight patch link: two square nodes joined by a straight line. It is filled orange when the proxy is active and hairline outlined when stopped. The same motif, segmented status bar and typographic voice appear on Android and on the desktop panel. From 2.4.2 the app icon is that link inside an open cream frame.

## App icon (2.4.2)

Until 2.4 the launcher icon was the old blue rounded square with two white swap arrows, the last piece left from before the Signal Dark direction. An explicit approval in 2.4.2 replaced it with the "open frame" design chosen from a round of mockups: four cream corner brackets (`#F4EDDD`, 3 dp stroke, 9 dp arms) framing the orange link (`#F2A33A`: a 6 dp line with two 12 dp square nodes) on the warm black background (`#12110F`). In the 108 dp adaptive layer the brackets span 52 x 28 dp and the link 42 x 12 dp, all inside the 66 dp safe circle. The drawable palette is exactly the UI palette: no gradients, no shadows and no blue.

- **Why an open frame and not a closed one:** the closed frame of the first C direction read like a picture or a banknote. Keeping only the four corners preserves the "enclosing patch strip" reference from the panel while letting the link breathe; the link stays the dominant shape at 28 px and the brackets read as a frame around it.
- **Why cream brackets and an orange link:** the accent stays reserved for the signal, as on the main screen, while cream is the structural ink. An all-orange link plus frame lost that two-level hierarchy and felt like a generic link glyph.
- **Themed icons:** a `<monochrome>` layer repeats the same silhouette in one color so Android 13+ can tint it with the user's wallpaper palette. Link, nodes and brackets all survive because none depends on color to be told apart.
- **Notification icon:** `ic_stat_proxy` is the same silhouette adapted to 24 dp (1.8 dp bracket stroke, 4.4 dp nodes, 2 dp line), so the status bar and the notification match the launcher.
- **Desktop:** the Windows `.exe` embeds the same icon as a rounded-square badge from 16 to 256 px (`desktop/rsrc_windows_amd64.syso`, small sizes get a slightly bolder bracket stroke), and the local panel serves the same artwork as `favicon.ico` (the previous 204 placeholder is gone). Linux and macOS builds stay portable and ignore the Windows resource.
- **Cleanup:** the five old blue PNG mipmaps were removed because minSdk 26 always resolves the adaptive icon (`mipmap-anydpi-v26/ic_launcher.xml` with background, foreground and monochrome layers). `docs/icon.svg` and `docs/icon.png` are the reference artwork.

## Palette

A single fixed dark theme: warm black canvas, warm cream ink, one orange signal accent. It is fixed rather than switchable because TetherProxy is used next to code editors and terminals, often with the phone propped beside a laptop at night. A warm dark canvas cuts glare, and the orange reads as a live signal lamp. The accent is deliberately scarce: when active it marks the status word, the segmented bar and the link; when stopped it moves to the primary Start button while the status word becomes cream.

| Token | Value | Use |
| --- | --- | --- |
| `bg` | `#12110F` | Window canvas and idle node fill |
| `surface` | `#171512` | Language dialog |
| `ink` | `#F4EDDD` | Primary text, stopped status word, disabled-state ink |
| `ink_soft` | `#B7B0A3` | Supporting sentences |
| `ink_muted` | `#A39D91` | Mono labels and eyebrows |
| `ink_faint` | `#8E887C` | Footer metadata |
| `hairline` | `#4A463F` | Dividers, idle segments, idle link |
| `sheet_border` | `#3A342C` | Dialog outline |
| `accent_fill` | `#F2A33A` | Start button, active status word, active link and bar |
| `on_accent` | `#17130D` | Text on the orange Start button |
| `on_ink` | `#17130D` | Text on the cream Stop button |
| `selected_bg` | `#2A1E10` | Selected language row |
| `selected_stroke` | `#7A5526` | Selected language row outline |

Contrast measured with the WCAG relative-luminance formula:

| Pair | Ratio | Result |
| --- | --- | --- |
| `ink` on `bg` | 16.18 | AA, AAA |
| `ink_soft` on `bg` | 8.76 | AA, AAA |
| `ink_muted` on `bg` | 7.00 | AA, AAA |
| `ink_faint` on `bg` | 5.36 | AA |
| `accent_fill` on `bg` | 9.05 | AA, AAA |
| `on_accent` on `accent_fill` | 8.87 | AA, AAA |
| `on_ink` on `ink` | 15.86 | AA, AAA |
| `ink` on `surface` | 15.62 | AA, AAA |
| `ink_soft` on `surface` | 8.46 | AA, AAA |
| `accent_fill` on `surface` | 8.74 | AA, AAA |
| `ink` on `selected_bg` | 13.94 | AA, AAA |
| `accent_fill` on `selected_bg` | 7.80 | AA, AAA |
| Disabled port value (`ink` at 50% over `bg`, composite `#837F76`) | 4.73 | AA |

All text pairs pass 4.5:1. Hairlines and empty segments are decorative and are never the only state signal: the status word, button label and link fill change together.

## Typography

- **IBM Plex Sans** 400, 500 and 600 for the wordmark, status word, sentences and dialog titles. Reason: an engineered humanist voice that fits a network instrument without looking like a generic SaaS template.
- **IBM Plex Mono** 400 and 500 for real technical data: addresses, port number, device labels, footers and actions. Reason: monospaced digits and capitals make values scannable and align the config block.
- Uppercase mono labels (10 px, 0.08em tracking) are short panel legends (PROXY STATUS, PHONE, PORT), not decorative eyebrows above marketing headlines. They are paired with live values or controls and switch with the five languages.
- The giant status word uses Plex Sans 600 with tight tracking: auto-sized 42 to 84 sp on Android and `clamp(44px, 19vw, 84px)` on desktop. It is the focal point on every screen.
- Fonts are static files under `android/res/font/` and `desktop/web/fonts/` (SIL OFL, see `licenses/OFL-IBMPlex.txt`). They add no runtime network requests or background work.

## Layout and components

One column, always:

1. **Top bar:** wordmark at left; two square bordered buttons at right: the `?` Help button and the flag/language button (`ES ▾`), both 44 dp minimum touch targets and 8 dp apart.
2. **Status block:** mono eyebrow and a 12-segment bar at the same baseline, then the huge status word, one sentence and the full-width CTA. Start is orange with dark text; Stop is cream with dark text. Exactly one of the status word or the CTA carries orange in each state.
3. **Patch link strip:** straight bordered strip with two labels and square nodes on a straight line. No curved cable. Active: orange line and filled nodes. Stopped: hairline outline and hollow nodes.
4. **Configuration block:** top and bottom hairlines, orange mono label, underlined COPY action, monospaced block of `HTTP_PROXY`, `HTTPS_PROXY` and `NO_PROXY`. It shows a live preview before starting and the active port while running. It is real data with a working clipboard action, not a fake terminal. In 2.4 a 44 dp action row sits inside the block, under the block text: **GUÍA** at left and **COMPARTIR** at right, both underlined mono actions. They belong to the configuration band because both act on what is shown there, so the settings stack below does not grow by two more rows.
5. **Settings rows:** `PORT` with a large mono editable value, then `BATTERY` (Android) or `APP` (desktop) with an underlined action. On Android the port value has no underline since 2.4.2: the only rule under PORT is the full-width hairline that separates the row from BATTERY, and the value still edits in place when tapped. On desktop the port input grows an orange underline on focus.
6. **Footer:** protocol list and version in faint mono.

The column was tightened in 2.1 and again in 2.4 so the full screen still fits a 360x800 dp phone with 3-button navigation without scrolling, even with the new Help button and the GUÍA / COMPARTIR row: 16 dp top and 12 dp bottom padding, 24 dp before the status meta, 18 dp before the 54 dp CTA, 16 dp before the patch link, 16 dp before the config hairline, 6/2 dp inner padding in the config block, and 8 dp before the PORT row. The ScrollView stays for 200% font size, shorter screens and the busy-port suggestion, with overscroll glow disabled so it never nudges when the content already fits.

No cards, no shadows, no gradients, no glass, no rounded pills and no repeated panels. UI corners are square so the layout reads as a patch panel; only the system notification and Android's native ripple keep platform shapes.

Why these choices:

- Dark warm canvas plus one orange signal lamp: makes proxy state readable at arm's length and cuts glare beside terminals.
- Straight link strip: product-specific identity motif showing the phone-to-laptop tether; a curved cable was rejected as decorative.
- Segmented bar plus giant word: redundant state coding (color, shape and text) for accessibility.
- Editorially separated config block instead of a card: gives the exact copy target a distinct band without stacking containers.
- Underlined mono actions instead of filled secondary buttons: keeps the orange Start button as the only filled action when stopped.
- Hairline rows instead of stacked cards: port and battery/app are secondary utilities and should read after status and config.
- No underline under the Android port value (2.4.2): the field used to draw its own short hairline, and an orange line on focus, just above the full-width row divider. On screen it read as an extra unexplained bar under the number, so it was removed. The large mono value and the PUERTO label still mark where to tap, and one divider per row is enough. Desktop keeps its focus underline because its port input is a standard desktop text field.

## First-run interactive guide (Android)

The first time the app opens after installing, or after updating from 2.1 or earlier, a welcome card asks whether to take the guide. The onboarding state is stored as an integer (`0` welcome, `1` guide in progress, `2` done), so rotation or a restart resumes the guide instead of repeating the welcome, and an existing 2.1 install sees the welcome once after updating. Updating from 2.3 keeps the stored `2`, so existing users are not interrupted; they can replay the tour from Help.

- **Welcome card:** square surface sheet (`bg_sheet`), mono accent eyebrow `PRIMERA VEZ`, 22 sp Plex Sans bold title, one short paragraph that names the four steps and mentions the port, a 52 dp orange **Hacer tutorial** button and an underlined **Omitir** action. Back, outside tap or **Omitir** marks onboarding done without starting the guide. Choosing **Hacer tutorial** marks the guide in progress and starts it. This is the only modal step, and it exists because the user asked for an explicit choice before being walked through the interface.
- **Scrim and spotlight:** once the guide starts it is drawn on the real screen instead of paging through modals. The rest of the screen is dimmed with warm black at 80% (`#0D0C0A` at 80% alpha) and only the control that matters is cut out and outlined in 2 dp of orange (`accent_fill`). Only the highlighted control (or the step's explicit action) and the close X respond; dimmed controls are locked.
- **Step 1 of 4, port:** highlights the real **PORT** row. The tooltip explains that 8080 is the default, that it can be changed in that field to any value from 1024 to 65535 before starting, and offers **Siguiente** as the only primary action. The port is explained before it is locked by the running proxy.
- **Step 2 of 4, start:** highlights the real **Start proxy** button. Tapping it triggers the real click, so the proxy actually starts and the notification permission flow runs if needed. The guide advances when the service reports that it is running. If the port fails, the tooltip shows the error and re-enables retry on the same button.
- **Step 3 of 4, copy:** highlights the real **Copy** action once the proxy is active. Tapping it performs the real copy and advances immediately.
- **Step 4 of 4, ready:** highlights the patch link as the result. The tooltip says to paste the block on the laptop on the same Wi-Fi, that the app can be closed while the proxy stays active, that `?` opens Help with the session summary and battery check, and that **GUÍA** shows the steps for Windows, macOS and Linux. **Entendido** closes the guide and marks onboarding done. The close X or system Back skips at any time and also marks it done. The 2.4 wording keeps the four-step tutorial true to the controls that now exist on the main screen instead of leaving stale instructions.

Motion in the guide is one-shot and restrained: when a step is accepted (Next, the real Start proxy click, the real Copy click), the lit cutout glides from the previous control to the new one along a 300 ms decelerating path while a single 1.5 dp outline pulses outward for 460 ms. The tooltip fades and lifts 6 dp in 90 ms, its content is swapped while hidden, then it fades in and slides up 10 dp over 210 ms. The first step opens its cutout from 34% of the target size while the scrim fades in, and closing the guide fades the overlay out in 150 ms. Nothing loops, and when Android reports animators disabled (Remove animations or animator scale 0) every change snaps instantly. Purpose: the moving outline shows spatial continuity, so the next step reads as moving to another control instead of opening an unrelated modal.

Why this shape: the product is two taps and one paste; a person learns it by doing those taps on the real controls, not by reading a manual. The port step is included because the port is editable before start and the user asked for it explicitly. The scrim and the orange cutout are the same signal-lamp idea as the main screen. No file names or local helper scripts appear in the copy; the guide only names labels visible in the public app.

The tooltip uses the surface sheet (`bg_sheet`), Plex Mono 10 sp for the step counter, Plex Sans 19 sp bold for the title, Plex Sans 14 sp for the body, and a 48 dp orange action only on the port and final steps. Its position flips below or above the cutout depending on free space; when even the larger side is too small (for example at 200% font), the tooltip caps its height and only the title and body scroll, keeping the close X and action visible. It is placed with a 14 dp gap so it never covers the highlighted control.

## Help, session summary and diagnostics (Android, 2.4)

The top-bar `?` button opens a Help sheet built like the existing language dialog: square `bg_sheet` surface, hairline dividers, Plex Mono 10 sp orange section labels, Plex Sans 13 sp supporting text, and a 44 dp close X. The sheet is measured once and capped at `screenHeight - 96dp`, so at 200% font it scrolls inside while the close X and title stay at the top; its 44 dp actions are never squeezed below the touch minimum.

- **Session summary, first section:** eyebrow `SESIÓN ACTUAL` (mono 10 sp accent bold), then one mono 11 sp line `CONEXIONES n · DATOS x MB · TIEMPO x min`. The labels are `ink_muted`, the values are `ink` bold, and the two separators are the orange accent, exactly the status/meta voice already used on the main screen. When the proxy is stopped the line is replaced by one sentence explaining there is no active session. Connections and bytes count proxied client connections and relayed bytes only (PAC fetches and rejected over-limit sockets are not traffic); the timer starts at each proxy start and resets every time the service starts again. The line refreshes once per second only while the Help sheet is open and the activity is resumed, and every callback is removed in `onPause` and `onDismiss`; it never polls in the background. Reason: the user asked for the summary to feel part of the app, not a pasted debug panel, so it uses the same three-token hierarchy, no cards, and no new colors.
- **Connection check, second section:** orange 46 dp primary button **Probar conexión** that opens one `https://example.com/` request through `127.0.0.1:<port>` with 7 s connect and read timeouts on a background thread. While running the button is disabled at 50% and both button and caption read `Comprobando...`. Results are plain sentences: OK (healthy, `ink`), failure (orange accent, tells the user to check Wi-Fi or mobile data), or inactive (when the proxy is stopped). It is a user-initiated single request, not a monitor.
- **Checklist:** four hairline rows `PROXY`, `RED LOCAL`, `NOTIFICACIONES`, `BATERÍA`. Values are `ink_soft` when healthy and `ink` with an underlined mono action when something needs attention: **Ajustes** opens the system notification settings for the app (falling back to app details), **Quitar** runs the same battery-optimization request as the main Battery row. The checklist refreshes when the sheet opens and in `onResume`, so returning from Settings updates the row without a timer.
- **Troubleshooting and guide replay:** a short `SI EL PORTÁTIL NO CONECTA` paragraph (same Wi-Fi, client isolation, IP/port, firewall) and an underlined **Volver a ver la guía** action that closes Help, marks the onboarding state as tour and starts the same interactive 4-step tutorial (which can be skipped at any time).
- Copy stays public-facing: only labels visible in the app and system settings paths; no `.cmd`, no helper scripts.

## Laptop setup guide and PAC endpoint (Android + desktop, 2.4)

`GUÍA` in the config action row opens a static, scrollable, single-sheet guide: eyebrow `MÁS FÁCIL: AUTOMÁTICO (PAC)`, one sentence, the PAC URL on its own line (`http://<first local IPv4>:<port>/proxy.pac`) with an underlined **COPIAR URL** action, then a hairline and `O CONFIGURA A MANO` with short Windows, macOS, Linux and apps/terminal steps. The URL is live data: while running it uses the active address and port; while stopped it previews the current port and first local IPv4. If there is no local address the URL is replaced by the existing no-network sentence and copy is disabled at 50%. Action labels are underlined mono; section titles are Plex Sans bold and body copy Plex Sans 13 sp. The sheet uses the same measured cap and scroll-inside rule as Help.

The PAC file is served by the existing proxy listener on the same port, `GET` or `HEAD /proxy.pac`, with `Content-Type: application/x-ns-proxy-autoconfig; charset=utf-8`, `Cache-Control: no-store` and `Content-Length`. No new port, service, thread pool or polling is added. The script returns `PROXY <host>:<port>; DIRECT` except for plain hostnames, `localhost`, `127.*`, `10.*`, `192.168.*`, `169.254.*`, `*.local`, `172.16.*` through `172.31.*` and the proxy host itself, which go `DIRECT` so local and loopback traffic never loops back into the phone. The proxy host in the script comes from the request's `Host` header, reduced to hostname characters (`a-z`, `A-Z`, `0-9`, `.`, `-`, max 64 chars, IPv6 brackets rejected); anything else falls back to `127.0.0.1`, so a hostile header cannot inject JavaScript into the PAC file. Tests cover both the generated body and header sanitization. The desktop Go proxy implements the same endpoint and sanitization for parity, so laptop users of the desktop app get the same PAC URL on the proxy port.

## Busy port suggestion (Android, 2.4)

When starting the proxy fails because the port is busy, the service records the failed port and the main screen shows an underlined orange **Usar N** action between the error sentence and the CTA. A short-lived daemon thread scans from `failed + 1` for the first port that can bind `0.0.0.0` (at most 200 attempts, wrapping into the 1024+ range), then the main thread shows the suggestion only if the proxy is still stopped with that same error. Tapping it clears the error, writes the suggested port into the field and starts the proxy again. The action is removed on success, stop or a different error. Reason: a busy port is the common failure for a fixed default; offering the next free port as one tap removes the edit-retry loop without adding a persistent scan.

## Share configuration (Android, 2.4)

`COMPARTIR` sends the same `configText` block shown on screen through the system share sheet (`Intent.ACTION_SEND`, `text/plain`, chooser title `Compartir configuración`), so it can go to a chat, notes or email; if no share target resolves, the block is copied to the clipboard with the existing confirmation. No network request is involved.

## First language (Android, 2.4)

On first run, when no language has been chosen yet, the app reads the first system locale (`fr-FR`, `de-AT`, `pt-BR`...), maps its language to one of the five supported locales and stores it. App-specific Android 13+ language settings are respected because they are what `getLocales()` returns; anything outside the five falls back to English. From then on, the flag picker's choice is persisted and is never overwritten by the system. Reason: a user whose phone is in French should not have to find the flag button before they can understand the first-run card.

## States

- **Loading:** status word shows an ellipsis, labels render, the CTA and config block are disabled, and the desktop panel waits for `/api/state`. Android populates synchronously and uses the stopped state on cold start.
- **Stopped:** cream status word, hairline segments and link outline, orange Start button, editable port, config preview.
- **Active:** orange status word, orange segments and filled link, cream Stop button, port disabled at 50% (still 4.73:1), config uses the active port.
- **Error:** Android shows the error reason under the status word in orange; for a busy port an underlined **Usar N** suggestion sits under the sentence and starts the proxy on the next free port in one tap. Desktop shows an ERROR status and an outlined alert with a working Retry button. A busy port keeps the typed value in the field so it can be corrected.
- **Closed (desktop):** after Quit app, the panel shows STOPPED, a closed sentence and disables all controls.
- **No local network (Android):** config block explains how to reconnect instead of showing an address. Desktop falls back to `127.0.0.1` so the same-machine proxy remains usable.

## Language and accessibility

- Five locales: English (default), Español, Français, Deutsch, Português. Android keeps the flag picker in a dialog sheet; desktop uses an accessible modal with the same flags, native names and check mark. Both persist the choice. Android picks the initial locale from the system on first run (2.4) and only falls back to English for unsupported languages.
- Android: 44 to 54 dp touch targets, content descriptions on icon-only controls (the `?` button exposes `Ayuda` / `Aide` / `Hilfe` / `Ajuda`), language dialog closes with Back, system font scale tested at 200%, scroll view contains all content. The interactive guide exposes the highlighted target and step text through the overlay's accessibility click, keeps the close X as a 44 dp labelled control, announces each step, and Back skips it. Help and guide sheets cap their height at `screenHeight - 96dp`, scroll inside and keep their close control at the top; their actions are 44 to 46 dp tall and expose text labels rather than icons.
- Desktop: native buttons, visible focus outlines, 44 px minimum targets, modal focus trap, Escape and backdrop close, focus returns to the language button, `role="status"` for the status sentence, `role="alert"` for errors, `role="log"` with `aria-live="off"` for the visual console, a 44 px CLEAR action, `lang` updates with the locale, and `prefers-reduced-motion` disables any transitions.
- Motion: the desktop panel defines no animations; focus, hover and active states are immediate color or underline changes, and the console live marker is a static square. Android only animates onboarding transitions, and those transitions are skipped when system animators are disabled. The Help session line updates once per second only while Help is open and the activity is resumed; no animation runs in Help or in the setup guide. The desktop console updates text once per second only while the panel tab is visible.

## Desktop panel

The desktop app in `desktop/` reuses the tokens, fonts and components in one embedded local page served only on `127.0.0.1` with a random port and per-launch token. It adds a desktop-specific patch link (`THIS PC` to `LAN`), a `PORT` field, an `APP` row with `QUIT APP`, and shows the config block for the same PC. It is a separate Go binary with no runtime dependencies and no installer, so it does not change the Android APK or its power behaviour.

From 2.2 the panel uses the width of a desktop window: at 960 px and wider the content becomes two columns separated by a hairline. The left pane holds status, the Start/Stop call to action and the patch link; the right pane holds the configuration block, port and quit row. Below 960 px it collapses to the same single column used by narrow windows. Reason: a single narrow column reads as a phone screenshot on a desktop monitor; two panes use the horizontal space and make the app look and work like a desktop console without changing the narrow layout. The desktop screenshots in the README are captured at 1280x800 to show this layout.

In 2.4 the desktop panel layout, copy and controls are unchanged; the desktop binaries carry the 2.4 version label and the Go proxy adds the `/proxy.pac` endpoint with the same `Host` sanitization as Android, so both apps can advertise the same automatic PAC setup. The Android-only Help, guide sheet, session summary, share action and busy-port suggestion were intentionally not duplicated on desktop: the desktop panel already shows the config block and has no Android notification or battery rows to diagnose.

### Embedded console (2.5)

From 2.5 the desktop panel includes a read-only console band between the main columns and the footer, and the Windows executable is built as a GUI-subsystem app so no extra terminal window opens. Reason: the portable `.exe` is launched by double-click, and a black console window with a single `UI_URL` line was the only unpolished part of the desktop experience. Keeping that information inside the panel keeps the product to one visible window.

- **Layout:** full-width band inside the shell, hairlines top and bottom, no card or rounded corners. Header: orange mono `›_ CONSOLA`, a 6 px orange square with `EN VIVO`, and an underlined `LIMPIAR` action (44 px touch target). Each line is a three-column mono grid: time in faint ink, 10 px uppercase tag (`INICIO` and `PROXY` in orange; `GET`, `POST` and `CONNECT` in muted ink; `ERROR` in orange), and a message where destinations are cream bold, success codes and open states cream, failures orange, and durations and sizes faint. Lines use 11 px Plex Mono with 1.72 line-height to match the config block.
- **Content:** app start (version and panel host:port without token), proxy start and stop, busy-port errors, one line per plain HTTP request (method, URL, status code, duration and response bytes) and CONNECT tunnels (open line plus close line with total bytes and duration, or failure). Logs live in a 120-entry in-memory ring buffer, are never written to disk, and are cleared by LIMPIAR through the token-protected local API. The Android app is unchanged and keeps its own session summary.
- **Scrolling and fit:** the log viewport is capped at 132 px (about six lines) and scrolls internally; it auto-scrolls to the newest line only when the user is already near the bottom. The full panel still fits 1280x800 without page scroll. Below 960 px the three columns tighten and the message column wraps, so 320 px and 390 px widths keep no horizontal overflow.
- **Visual only:** there is no prompt, input or command execution. The earlier mockup had a decorative prompt; it was removed after the explicit product decision to keep the console visual and non-interactive. LIMPIAR is the only console action.
- **Update model:** the panel polls `/api/state` once per second only while the tab is visible and no action is in flight, so the console stays live without a websocket or background work when hidden. The desktop app remains local-only on `127.0.0.1` with the per-launch token.
- **Windows lifecycle:** the GUI build (`-H=windowsgui`) opens no console window. A per-session mutex makes TetherProxy single-instance; the running instance stores its panel URL in `%LOCALAPPDATA%\TetherProxy\panel.url`, and launching the `.exe` again opens the existing panel (or prints its URL with `-no-browser`) instead of starting a second hidden process. `-version` and `-no-browser` still print when stdout is redirected or launched from a terminal. Linux and macOS builds keep the console-subsystem binary and are otherwise identical.

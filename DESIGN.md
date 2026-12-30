# TetherProxy design direction

**Design Read:** local-network proxy for developers and technical users, laid out as a dark patch-panel instrument with one orange signal accent.

**Dials:** ENERGY 3 / RHYTHM 2 / MOTION 2.

- **ENERGY 3:** one oversized status readout fills the width and answers "is it on?" before anything else; the rest of the screen stays quiet.
- **RHYTHM 2:** four bands with different jobs (status and action, patch link, configuration label, settings rows) divided by spacing and hairlines, never by a repeated card stack.
- **MOTION 2:** no loops, timers or decorative movement. Main-state changes stay instant; the first-run guide uses short one-shot transitions (spotlight glide, tooltip cross-fade, single pulse ring) to show where the next control lives. Nothing animates once the guide closes, so the GPU stays idle in normal use and on Android with the screen locked.

## Identity

The product is a tether between two machines. The motif is a straight patch link: two square nodes joined by a straight line. It is filled orange when the proxy is active and hairline outlined when stopped. The same motif, segmented status bar and typographic voice appear on Android and on the desktop panel.

The launcher icon is unchanged from earlier releases. No new logo asset was created.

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

1. **Top bar:** wordmark at left; bordered flag and language code at right. 44 dp minimum touch target.
2. **Status block:** mono eyebrow and a 12-segment bar at the same baseline, then the huge status word, one sentence and the full-width CTA. Start is orange with dark text; Stop is cream with dark text. Exactly one of the status word or the CTA carries orange in each state.
3. **Patch link strip:** straight bordered strip with two labels and square nodes on a straight line. No curved cable. Active: orange line and filled nodes. Stopped: hairline outline and hollow nodes.
4. **Configuration block:** top and bottom hairlines, orange mono label, underlined COPY action, monospaced block of `HTTP_PROXY`, `HTTPS_PROXY` and `NO_PROXY`. It shows a live preview before starting and the active port while running. It is real data with a working clipboard action, not a fake terminal.
5. **Settings rows:** `PORT` with a large mono editable value, then `BATTERY` (Android) or `APP` (desktop) with an underlined action. On desktop the port input grows an orange underline on focus.
6. **Footer:** protocol list and version in faint mono.

The column was tightened in 2.1 so the full screen fits a 360x800 dp phone with 3-button navigation without scrolling: 16 dp top and 12 dp bottom padding, 24 dp before the status meta, a 54 dp CTA, 18 dp before the patch link, and 12 dp before the footer. The ScrollView stays for 200% font size and shorter screens, with overscroll glow disabled so it never nudges when the content already fits.

No cards, no shadows, no gradients, no glass, no rounded pills and no repeated panels. UI corners are square so the layout reads as a patch panel; only the system notification and Android's native ripple keep platform shapes.

Why these choices:

- Dark warm canvas plus one orange signal lamp: makes proxy state readable at arm's length and cuts glare beside terminals.
- Straight link strip: product-specific identity motif showing the phone-to-laptop tether; a curved cable was rejected as decorative.
- Segmented bar plus giant word: redundant state coding (color, shape and text) for accessibility.
- Editorially separated config block instead of a card: gives the exact copy target a distinct band without stacking containers.
- Underlined mono actions instead of filled secondary buttons: keeps the orange Start button as the only filled action when stopped.
- Hairline rows instead of stacked cards: port and battery/app are secondary utilities and should read after status and config.

## First-run interactive guide (Android)

The first time the app opens after installing or updating to 2.2, a welcome card asks whether to take the guide. The onboarding state is stored as an integer (`0` welcome, `1` guide in progress, `2` done), so rotation or a restart resumes the guide instead of repeating the welcome, and an existing 2.1 install sees the welcome once after updating.

- **Welcome card:** square surface sheet (`bg_sheet`), mono accent eyebrow `PRIMERA VEZ`, 22 sp Plex Sans bold title, one short paragraph that names the four steps and mentions the port, a 52 dp orange **Hacer tutorial** button and an underlined **Omitir** action. Back, outside tap or **Omitir** marks onboarding done without starting the guide. Choosing **Hacer tutorial** marks the guide in progress and starts it. This is the only modal step, and it exists because the user asked for an explicit choice before being walked through the interface.
- **Scrim and spotlight:** once the guide starts it is drawn on the real screen instead of paging through modals. The rest of the screen is dimmed with warm black at 80% (`#0D0C0A` at 80% alpha) and only the control that matters is cut out and outlined in 2 dp of orange (`accent_fill`). Only the highlighted control (or the step's explicit action) and the close X respond; dimmed controls are locked.
- **Step 1 of 4, port:** highlights the real **PORT** row. The tooltip explains that 8080 is the default, that it can be changed in that field to any value from 1024 to 65535 before starting, and offers **Siguiente** as the only primary action. The port is explained before it is locked by the running proxy.
- **Step 2 of 4, start:** highlights the real **Start proxy** button. Tapping it triggers the real click, so the proxy actually starts and the notification permission flow runs if needed. The guide advances when the service reports that it is running. If the port fails, the tooltip shows the error and re-enables retry on the same button.
- **Step 3 of 4, copy:** highlights the real **Copy** action once the proxy is active. Tapping it performs the real copy and advances immediately.
- **Step 4 of 4, ready:** highlights the patch link as the result. The tooltip says where to paste the copied block (laptop terminal or app proxy settings), that the app can be closed while the proxy keeps running, and where battery limits are removed. **Entendido** closes the guide and marks onboarding done. The close X or system Back skips at any time and also marks it done.

Motion in the guide is one-shot and restrained: when a step is accepted (Next, the real Start proxy click, the real Copy click), the lit cutout glides from the previous control to the new one along a 300 ms decelerating path while a single 1.5 dp outline pulses outward for 460 ms. The tooltip fades and lifts 6 dp in 90 ms, its content is swapped while hidden, then it fades in and slides up 10 dp over 210 ms. The first step opens its cutout from 34% of the target size while the scrim fades in, and closing the guide fades the overlay out in 150 ms. Nothing loops, and when Android reports animators disabled (Remove animations or animator scale 0) every change snaps instantly. Purpose: the moving outline shows spatial continuity, so the next step reads as moving to another control instead of opening an unrelated modal.

Why this shape: the product is two taps and one paste; a person learns it by doing those taps on the real controls, not by reading a manual. The port step is included because the port is editable before start and the user asked for it explicitly. The scrim and the orange cutout are the same signal-lamp idea as the main screen. No file names or local helper scripts appear in the copy; the guide only names labels visible in the public app.

The tooltip uses the surface sheet (`bg_sheet`), Plex Mono 10 sp for the step counter, Plex Sans 19 sp bold for the title, Plex Sans 14 sp for the body, and a 48 dp orange action only on the port and final steps. Its position flips below or above the cutout depending on free space; when even the larger side is too small (for example at 200% font), the tooltip caps its height and only the title and body scroll, keeping the close X and action visible. It is placed with a 14 dp gap so it never covers the highlighted control.

## States

- **Loading:** status word shows an ellipsis, labels render, the CTA and config block are disabled, and the desktop panel waits for `/api/state`. Android populates synchronously and uses the stopped state on cold start.
- **Stopped:** cream status word, hairline segments and link outline, orange Start button, editable port, config preview.
- **Active:** orange status word, orange segments and filled link, cream Stop button, port disabled at 50% (still 4.73:1), config uses the active port.
- **Error:** Android shows the error reason under the status word in orange; desktop shows an ERROR status and an outlined alert with a working Retry button. A busy port keeps the typed value in the field so it can be corrected.
- **Closed (desktop):** after Quit app, the panel shows STOPPED, a closed sentence and disables all controls.
- **No local network (Android):** config block explains how to reconnect instead of showing an address. Desktop falls back to `127.0.0.1` so the same-machine proxy remains usable.

## Language and accessibility

- Five locales: English (default), Español, Français, Deutsch, Português. Android keeps the flag picker in a dialog sheet; desktop uses an accessible modal with the same flags, native names and check mark. Both persist the choice.
- Android: 44 to 54 dp touch targets, content descriptions on icon-only controls, language dialog closes with Back, system font scale tested at 200%, scroll view contains all content. The interactive guide exposes the highlighted target and step text through the overlay's accessibility click, keeps the close X as a 44 dp labelled control, announces each step, and Back skips it.
- Desktop: native buttons, visible focus outlines, 44 px minimum targets, modal focus trap, Escape and backdrop close, focus returns to the language button, `role="status"` for the status sentence, `role="alert"` for errors, `lang` updates with the locale, and `prefers-reduced-motion` disables any transitions.
- Motion: the desktop panel defines no animations; focus, hover and active states are immediate color or underline changes. Android only animates onboarding transitions, and those transitions are skipped when system animators are disabled.

## Desktop panel

The desktop app in `desktop/` reuses the tokens, fonts and components in one embedded local page served only on `127.0.0.1` with a random port and per-launch token. It adds a desktop-specific patch link (`THIS PC` to `LAN`), a `PORT` field, an `APP` row with `QUIT APP`, and shows the config block for the same PC. It is a separate Go binary with no runtime dependencies and no installer, so it does not change the Android APK or its power behaviour.

From 2.2 the panel uses the width of a desktop window: at 960 px and wider the content becomes two columns separated by a hairline. The left pane holds status, the Start/Stop call to action and the patch link; the right pane holds the configuration block, port and quit row. Below 960 px it collapses to the same single column used by narrow windows. Reason: a single narrow column reads as a phone screenshot on a desktop monitor; two panes use the horizontal space and make the app look and work like a desktop console without changing the narrow layout. The desktop screenshots in the README are captured at 1280x800 to show this layout.

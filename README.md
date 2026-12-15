# Luma Glass Launcher

A liquid-glass **Home screen app for Android**, built with Kotlin + Jetpack Compose and tuned to run smooth on mid-range phones like the **Infinix with MediaTek Helio G100** (Mali-G57 GPU, 90/120 Hz screen).

All artwork is original and drawn in code. No Apple assets.

## Download

Get the latest APK from **[Releases](../../releases/latest)**. Every push to `main` also builds an APK under the *Actions* tab (artifact `LumaGlass-apk`).

> Built and tested by GitHub Actions (unit tests + R8 release build). **Not yet tested on a real device.** Please open an Issue with anything that feels slow or broken.

## Install on Infinix (XOS, Android 14/15)

1. Download `LumaGlass-v0.4.0.apk` on your phone and tap it.
2. If asked, allow **Install unknown apps** for your browser or Files app (Settings → Apps → Special app access → Install unknown apps).
3. Open **Luma Glass**. Tap **Set** on the banner (or Settings → *Tap to set as default Home*) and pick **Luma Glass** as your Home app.
   Manual way: Settings → Apps → Default apps → Home app → Luma Glass.
4. To go back to XOS Launcher, choose it again in *Default apps → Home app*.

## What's new in 0.4.0

- **Pages:** Today view (swipe right on the first page), Home pages on a fixed columns × 6 grid, App Library (swipe left past the last page) with smart folders: Social, Productivity, Games, Entertainment, Utilities, plus Recent apps and search.
- **Spotlight:** swipe down anywhere on Home. Searches apps, recent apps, contacts (only after you allow it) and hands web searches to your browser. Luma doesn't fetch web suggestions itself.
- **Control Center:** swipe down from the top-right. Connectivity block, Now Playing (needs Notification access), flashlight, auto-rotate (direct, with "Modify system settings"), location, camera, tall brightness and volume sliders.
- **Jiggle mode:** long-press empty space. Icons wobble (not in Reduce Motion / Battery Saver), drag to reorder, hold at the screen edge to change page, drop on an app to make a folder, drop on the dock to pin, minus badge for remove / hide / uninstall, "+" for widgets and look.
- **Folders:** rename, take apps out; a folder with one app left turns back into the app. Uninstalled apps are cleaned out automatically.
- **Icons:** adaptive icons drawn full-bleed and clipped to Squircle, Rounded or Circle; Default, Dark and Tinted styles.
- **Adaptive contrast:** dark labels and status-bar icons on very bright wallpapers.
- **Today widgets:** phone + Bluetooth earbud batteries (rings), upcoming calendar events, Now Playing with controls, Screen Time. Each asks for its permission only when you tap Allow.

## What's new in 0.3.0 (Liquid Glass polish)

- One design system: spacing, type, motion and glass tokens (`ui/Glass.kt`), one dialog shell, one empty/error state.
- Wallpaper-aware glass: panels get denser and scrims stronger on bright wallpapers so white text stays readable; optional **Match wallpaper** accent sampled from the wallpaper (`core/WallpaperColors.kt`, unit tested).
- Home **Edit mode** (long-press empty space): remove badges, Add / Widgets / Style / Done bar, empty-Home state.
- Calendar widget redesigned as a readable week strip (no tiny month grid). Pill page indicator.
- App Library: title, scrollable category chips, A–Z section headers, loading / no-results / empty states.
- Assistant renamed **Launcher Assistant (on-device)**; suggestions come from installed apps; every reply shows action cards; multi-setting changes get inline Apply / Cancel.
- Control Panel grouped into Connectivity, Display & sound, Media, Utilities; every tile says On / Off / Opens settings / Not available in text and to TalkBack; brightness explains the permission before asking.
- Wallpaper before/after preview with Apply / Cancel (presets and photos). Theme import shows before/after, author and license.
- Lock Screen Style: clock color option and wallpaper shortcut.
- First-run onboarding: gestures explained, every gesture has a button, Make Luma my Home app.
- Reset look now asks first.

## Features

| Area | What you get |
|---|---|
| Home | Calendar + battery widgets, **Photo widget**, glass search bar, pages of apps, glass dock (up to 5) |
| Gestures | Swipe up = app drawer, swipe down = control panel, long-press empty space = Customize, long-press app = menu |
| App drawer | Search (Enter opens the top result), tabs All / Games / Social / Tools / Media / Hidden, A–Z rail |
| App menu | Move earlier/later, add/remove Home, add/remove Dock, hide, App info, Uninstall |
| Control panel | Wi-Fi, Bluetooth, Airplane, Mobile data, Location tiles, real **flashlight**, media keys, brightness, volume |
| Settings | iPhone-style grouped list with search; pages for Wallpaper & Style, Home Screen, Widgets, Lock Screen Style, Themes, Performance, Accessibility, About |
| Customize | Wallpaper (4 built-in + your photo), icon size, 3–6 columns, labels, 7 accent colors, glass on/off, opacity, roundness, Dark/Light/System |
| Lock Screen Style | Preview studio: clock styles, 3D depth, widgets, sample notification, flashlight + camera buttons, set wallpaper on Android's lock screen |
| Themes | Import/export data-only ZIP themes, preview before applying, one-tap revert, 4 built-in themes |
| Launcher Assistant | On-device typed commands (rule-based parser, not a cloud AI model), e.g. "Open YouTube", "Change wallpaper to black glass", "Enable dark mode", "Show my apps", "make the glass blue and darker" (asks to confirm). English + some Taglish ("buksan mo ang YouTube") |
| Performance | Auto / Smooth / Battery Saver |

## Implemented, partial, unsupported (honest list)

**Implemented**
- HOME launcher with app discovery, live install/uninstall updates, default-Home request (RoleManager on Android 10+)
- DataStore settings, home and dock layout, hidden apps
- Glass design system, wallpapers decoded off the main thread at screen size
- Calendar, battery and photo widgets (first-party)
- Flashlight via CameraManager torch, media key controls, music volume
- Brightness slider (after you grant *Modify system settings*)
- Theme ZIP validation and import/export/revert
- Local AI command parser with confirmation for multi-step changes
- Set Luma wallpaper as the Android lock/home wallpaper (WallpaperManager)
- Smooth mode asks Android for the highest refresh rate while Luma is open

**Partial**
- Wi-Fi, Bluetooth, mobile data, airplane, location: tiles show status and open Android's own panel. Android 10+ does not let launchers switch these directly.
- Media card controls playback but does not show the song title (that needs notification access, not requested in v0.1).
- App reordering uses Move earlier/later in the long-press menu; drag-and-drop is planned.

**Not supported (by design or not yet)**
- Replacing the system lock screen. Lock Screen Style is a preview only; Android's secure lock screen, PIN and fingerprint stay in charge.
- Third-party Android widgets (AppWidgetHost) and folders: planned.
- Icon packs: planned.
- Cloud AI: the assistant is offline only, no API keys in the APK.

## Built for Helio G100

- **No live blur per frame.** Glass panels sit on a tiny pre-blurred copy of the wallpaper (1/14 size, box blur) that the GPU stretches with bilinear filtering. A real RenderEffect blur is used in only one small spot (lock preview clock depth) on Android 12+.
- **No idle animations.** Only short spring animations on press; Battery Saver and Reduce motion turn those off too.
- Lazy grids use stable keys; icons are rendered once to bitmaps off the main thread and cached.
- Wallpapers decode off-main at screen size (ImageDecoder on Android 9+).
- R8 minify + resource shrinking on release; ProfileInstaller installs the Compose baseline profiles.
- Smooth mode picks the panel's highest refresh rate at the current resolution; Auto leaves it to XOS.

## Build it yourself

Open the folder in Android Studio (Koala or newer), let it sync, then **Run**. Or with Gradle 8.9 + JDK 17:

```bash
gradle testDebugUnitTest assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

Unit tests cover theme manifest validation, theme ZIP safety and AI command parsing (`app/src/test`).

The release is signed with `keystore/luma-ci.jks` (password `lumaglass`). It is public on purpose so every CI build installs over the last one. It protects nothing; use your own key for a store release.

## Theme format

See [docs/THEME_FORMAT.md](docs/THEME_FORMAT.md). A sample theme is in `sample-theme/` and attached to each Release.

## Privacy

No internet permission, no accounts, no analytics. Settings, wallpaper and the photo widget picture stay in the app's private storage. The assistant's chat lives in memory and is cleared when Luma restarts.

## License

MIT for the code. Built-in wallpapers and sample theme art are original and CC0.

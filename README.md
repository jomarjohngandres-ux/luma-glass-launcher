# Luma Glass Launcher

Dark-first Liquid Glass Android launcher (Kotlin + Jetpack Compose). Built from `docs/MASTER_PROMPT.md`.

See **INSTRUCTIONS.md** for full setup and `docs/design/` for the target design.

## Get the APK (no Android Studio needed)
1. Push this repo to GitHub (`main`).
2. **Actions → Build APK** runs tests and builds. Download `LumaGlass-debug-apk` from the run.
3. For a public download: `git tag v0.1.0 && git push --tags` → APK appears under **Releases**.
4. On the phone: install the APK, press Home, choose **Luma Glass → Always**
   (or in the app: Settings → *Set as default Home app*).

## Implemented (v0.1)
- HOME activity, default-launcher settings shortcut
- App discovery (off main thread), search, launch with error handling
- Glass design system, home with clock, dock, drawer, settings
- DataStore-persisted settings: opacity, corner radius, icon size, labels, perf mode, accent, reset
- Local assistant with typed allowlist + preview/confirm
- Theme ZIP **validator** (path traversal, size/entry caps, allowed file types, manifest schema) + unit tests

## Not yet implemented
Multi-page grid and drag-and-drop, folders, AppWidgetHost, photo widget, wallpaper picker, theme import/apply UI,
Lock Screen Studio, flashlight/camera shortcuts, notification dots, cloud AI, icon packs, backup/restore.
Real-time blur is not used yet; "glass" is gradient + edge highlight. 120 Hz is **not measured** yet.

## Notes
- Never compiled in the authoring sandbox: the first CI run may need small fixes.
- Debug-signed APK. For releases add a keystore via GitHub Secrets.
- No Gradle wrapper is committed; run `gradle wrapper` locally if you want `./gradlew`.

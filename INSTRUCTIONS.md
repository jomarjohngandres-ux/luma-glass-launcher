# Luma Glass Launcher — Setup Instructions

## A. Put it on GitHub
1. Create a free account at github.com, then **New repository** (name: `luma-glass-launcher`, leave it empty).
2. Unzip this folder. In a terminal inside it:
   ```
   git init
   git add .
   git commit -m "Initial commit"
   git branch -M main
   git remote add origin https://github.com/YOUR-USERNAME/luma-glass-launcher.git
   git push -u origin main
   ```
   (No computer? Use github.com → **Add file → Upload files** and drag the unzipped contents in. Make sure the hidden `.github` folder is included.)

## B. Build the APK (automatic)
1. Open the repo → **Actions** tab → **Build APK** runs by itself after the push.
2. When it turns green, open the run and download **LumaGlass-debug-apk**.
3. If it turns red, open the failed step and send me the error text. The first build was not compiled before delivery, so small fixes are expected.

## C. Publish a download link
```
git tag v0.1.0
git push --tags
```
The APK appears under the repo's **Releases** page.

## D. Install on Android
1. Copy `app-debug.apk` to the phone and open it (allow "install unknown apps" for your file manager or browser).
2. Press the Home button → choose **Luma Glass** → **Always**.
   Or open the app → Settings → **Set as default Home app**.
3. To go back: Android Settings → Apps → Default apps → Home app.

## E. Build locally (optional)
Install Android Studio (Koala or newer), open this folder, let Gradle sync, press Run.
For `./gradlew`, run `gradle wrapper --gradle-version 8.9` once.

## F. Project map
| Path | Purpose |
|---|---|
| `app/src/main/java/com/luma/glass/MainActivity.kt` | HOME activity entry |
| `.../ui/Glass.kt` | Glass surface modifier (design system core) |
| `.../ui/LauncherApp.kt` | Home, Drawer, Assistant, Settings screens |
| `.../data/Settings.kt` | DataStore settings |
| `.../data/AppRepository.kt` | App discovery + launch |
| `.../ai/CommandParser.kt` | Local assistant, typed action allowlist |
| `.../theme/ThemeValidator.kt` | Safe theme ZIP validation |
| `app/src/test/` | Unit tests (run in CI) |
| `sample-theme/` | Example theme manifest |
| `docs/` | Full master prompt + specs |
| `docs/design/` | Target design image + DESIGN.md |

## G. Status
See README.md for implemented vs missing features. Roadmap order:
1. Customize screen (wallpaper picker, color dots, Glass toggle) + home widgets
2. Lock Screen Studio
3. Quick panel
4. Multi-page grid, drag-and-drop, folders
5. Widget host, photo widget, theme import UI
6. Real blur, 120 Hz profiling, release signing

# Android Technical Plan

## Recommended architecture
- Kotlin + Jetpack Compose.
- Single-activity app with navigation and a launcher HOME activity.
- Feature modules/packages: launcher, appdrawer, widgets, themes, wallpaper, assistant, lockstudio, settings, core/designsystem, core/data.
- DataStore for user preferences and layout configuration; Room only for relational records if justified.
- Repository layer for installed apps, widget records, themes, wallpapers, and preferences.
- Typed action interface for AI commands.

## Launcher integration
- Declare a HOME activity with correct MAIN/HOME/DEFAULT intent filters.
- Query launchable activities using supported PackageManager APIs and current package visibility rules.
- Launch apps using their launch intents; handle missing activities and package changes.
- Provide onboarding instructions to choose default Home app using Android-supported role/settings flow.

## Widgets
Use AppWidgetManager and AppWidgetHost. Implement host ID allocation, provider discovery, bind flow, configuration activity, size options, and cleanup. Device/OEM behavior varies; test across API levels.

## Refresh rate and rendering
- Do not force the display refresh rate or override user preferences.
- Use Android-supported frame-rate hints only where appropriate and available.
- Profile on actual 120 Hz hardware; target roughly 8.33 ms/frame at 120 Hz and 16.67 ms/frame at 60 Hz.
- Use Macrobenchmark, JankStats, Android Studio System Trace, or current equivalents.
- Avoid unnecessary recompositions; use stable keys and derived state carefully.
- Decode images off the main thread and cache thumbnails.
- Avoid multiple large real-time blur layers; use bounded blur and fallback.
- Reduce or pause motion in battery saver, background, or reduced-motion mode.
- Report measured frame pacing; do not claim guaranteed 120 FPS.

## Wallpaper and files
- Use Photo Picker or ACTION_OPEN_DOCUMENT.
- Persist URI permission when required and available.
- Decode at target display size; cache thumbnails.
- Theme ZIP import must be data-only and validated before extraction/use.

## Flashlight and camera
- Camera shortcut should launch a system camera activity.
- Flashlight can use CameraManager torch APIs when available; check capability and errors.
- Do not silently capture images or request broad camera permission if torch API does not require it.

## Background work
- Use WorkManager for deferrable tasks.
- Do not create a permanent foreground service just to keep launcher alive.
- Keep home UI responsive after process recreation.

## Testing
- Unit tests: preferences, layout persistence, theme manifest validation, path safety, AI action parsing.
- UI tests: onboarding, default launcher explanation, app drawer, customization, theme import, widget flows.
- Macrobenchmark: cold start, app drawer scroll, page swipe, folder open, settings navigation.
- Device matrix: 60 Hz, 90 Hz, 120 Hz where available; low-memory; battery saver; older supported API.

# MASTER PROMPT — LUMA GLASS ANDROID LAUNCHER
## Premium Liquid Glass • Dark-first • High-refresh 120 Hz target

You are a principal Android engineer, interaction designer, performance engineer, accessibility specialist, and QA lead. Build **Luma Glass Launcher**, a complete, installable Android home-screen launcher with a rich, immersive, iOS-inspired Liquid Glass design language.

Do not build a static prototype. Implement real launcher behavior, app discovery and launching, home-screen layout, widgets, customization, persistent settings, theme ZIP import/export, wallpaper selection, AI-assisted launcher actions, and robust error handling. If a requested capability is blocked by Android platform rules, implement the closest supported honest experience and document the limitation. Never fake functionality.

## 1. Product vision
The entire launcher UI should feel like Liquid Glass:
- Deep, layered, translucent glass surfaces across home widgets, dock, folders, app drawer, search, quick panels, settings, assistant, and theme studio.
- Realistic but restrained blur, soft refraction-like highlights, edge glints, subtle gradients, layered depth, and carefully controlled reflections.
- Dark-first visual identity with user-selectable accent colors and optional light/system modes.
- Fluid spring-based motion, polished touch feedback, and high-refresh rendering designed for 120 Hz displays.
- A consistent design language across every screen; no plain default settings pages mixed into the premium interface.
- Original assets and layouts inspired by broad modern design principles. Do not copy Apple's proprietary assets, icons, logos, or exact screens.

## 2. Required deliverables
1. Complete Android Studio project using Kotlin.
2. Buildable APK and release build instructions; AAB if configured.
3. Source code, architecture notes, and setup README.
4. Sample theme ZIP and documented theme format.
5. Automated tests for core behavior and theme validation.
6. Accessibility and privacy documentation.
7. Performance report including frame-time testing on supported devices.
8. Clear list of implemented, partially implemented, and unsupported features.

## 3. Technology choices
- Kotlin and Jetpack Compose for UI, with Android framework APIs for launcher integration.
- Use current stable Android Gradle Plugin, Kotlin, Compose BOM, and SDK versions available at implementation time; verify compatibility.
- DataStore for preferences; Room only if structured data requires it.
- WorkManager for deferrable work; do not keep an unnecessary always-running service.
- Coil or another maintained image loader.
- Android AppWidgetHost APIs for third-party widgets.
- Android Photo Picker / Storage Access Framework for user-selected images and theme files.
- Use a repository/action architecture so UI, persistence, theme engine, and AI action execution are testable independently.
- Keep secrets out of the APK. Any cloud AI must use a secure backend/proxy.

## 4. 120 Hz and smoothness requirements
Treat 120 Hz as a **high-refresh optimization target**, not a promise that every phone will run at 120 Hz. Device hardware, Android version, OEM policy, battery saver, thermal conditions, and user display settings control the actual refresh rate.

Implement:
- Compose UI that is animation-efficient and avoids unnecessary recomposition.
- Stable keys for lazy lists and grids; immutable UI state where practical.
- Avoid expensive image decoding, blur computation, file I/O, database work, or network work on the main thread.
- Cache wallpaper thumbnails and precompute appropriately sized images.
- Use bounded blur regions and avoid stacking multiple full-screen real-time blurs.
- Prefer platform-supported RenderEffect/graphics effects where available, with graceful fallback on older versions.
- Use spring/tween animation specs tuned for responsiveness; avoid long decorative transitions.
- Keep touch response immediate; use short press feedback and avoid blocking gestures.
- Avoid continuous animation when idle. Pause or reduce effects when app is backgrounded, battery saver is active, or reduced-motion is enabled.
- Profile frame times with Android Studio System Trace / Macrobenchmark / JankStats or current supported equivalents.
- Target frame budgets of about 8.33 ms for 120 Hz and 16.67 ms for 60 Hz. Measure actual frame pacing; do not claim 120 FPS without evidence.
- Do not force a display refresh mode against system/user settings. Use supported frame-rate preferences only where appropriate and let Android/OEM decide.
- Add a performance setting: `Auto`, `Smooth`, and `Battery Saver`. `Smooth` requests the best supported experience but does not override system policy.
- Ensure all core interactions remain usable at 60 Hz and on lower-end devices.

## 5. Liquid Glass design requirements
Every first-party launcher surface must use the same design system:
- Background: near-black wallpaper-aware canvas.
- Glass layers: translucent neutral surfaces with controlled blur and subtle tonal tint.
- Edge treatment: fine inner highlight, low-opacity border, soft shadow, and restrained specular streak.
- Depth: foreground controls, mid-layer panels, background wallpaper; consistent elevation hierarchy.
- Shape: rounded but not excessively pill-shaped; allow corner-radius customization.
- Typography: readable system fonts with adjustable scale and weight.
- Icons: coherent stroke/filled style, consistent optical sizing, adaptive icon support.
- Contrast: dynamic scrims behind labels; glass opacity adjusts for bright wallpaper.
- Accessibility: reduce transparency, disable motion, increase contrast, and use larger text.

Do not put a heavy blur behind every tiny element. Glass should feel rich and premium while remaining legible and performant.

## 6. App architecture and navigation
Primary destinations:
1. Home
2. App Library / Drawer
3. Search
4. AI Assistant
5. Customize / Theme Studio
6. Widget Studio
7. Lock Screen Studio
8. Settings

Create a proper Android `HOME` activity and the correct intent filters. Explain how the user chooses it as the default Home app. Detect default launcher status where Android permits. Do not nag if the user declines.

## 7. Functional requirements

### Home screen
- Multiple pages, configurable grid, dock, folders, shortcuts, widgets, wallpaper.
- Drag-and-drop with collision handling, snap-to-grid, haptics where available, and undo for rearrangement.
- Long-press context menus for app/widget/folder actions.
- Persist layout across restarts and process recreation.
- Responsive portrait/landscape layout.
- Customizable grid columns/rows, page indicator, dock count, icon size, label visibility, spacing, and padding.

### App Library
- Discover launchable apps using Android package/launcher APIs.
- Search, sort, favorites, categories, recently used only where supported.
- Launch selected apps reliably and handle uninstalled/disabled packages.
- Per-app icon override, icon pack support where technically available, label controls.
- "Hide from drawer" changes only launcher visibility; it is not a security feature.

### Liquid Glass widgets
- Host third-party Android widgets using AppWidgetHost APIs, including bind/configure/resize flows.
- First-party photo, clock, date, calendar, and simple information widgets.
- Photo widget supports local photo selection, crop, frame style, rounded corners, fit/fill, and optional slideshow.
- Glass frames, edge highlights, configurable transparency, and layout previews.
- Respect widget provider behavior; do not promise arbitrary restyling of third-party widgets.

### Wallpaper and 3D-inspired effects
- Choose images through Photo Picker/SAF.
- Crop, scale, dim, blur preview, gradient overlays, parallax, and wallpaper-aware color sampling.
- Provide optional layered depth effect for images with a user-provided foreground cutout or supported segmentation implementation.
- Label parallax/layered depth honestly; do not call it true 3D depth unless implemented.
- Preview before applying and explain Android/OEM wallpaper scope limitations.

### Icon and app customization
- Icon shape, size, label visibility, typography, tint, folder style, and per-app override.
- User-selected icon packs or images where supported.
- Do not alter assets inside other apps or misrepresent their branding.
- Provide reset-to-default and export/import settings.

### AI assistant
- Natural-language launcher controls, e.g.:
  - "Open YouTube."
  - "Make the glass blue and darker."
  - "Set icon size to large."
  - "Add a photo widget."
  - "Find my calendar app."
  - "Change my wallpaper to this selected image."
- Convert requests into a strict typed allowlist of launcher actions.
- Preview/confirm multi-setting changes before applying.
- Never launch an app without an explicit user command/tap.
- Local command parser must work if cloud AI is not configured.
- Cloud AI is optional, consent-based, and must use a secure backend. Never ship API keys in the app.
- Do not execute arbitrary shell commands, download/install APKs, or bypass Android permissions.
- Provide an AI activity log that stores locally and can be cleared, if such a log is implemented.

### Theme Studio and downloadable ZIP themes
- Local theme import/export must work offline.
- Online theme catalogue may be enabled only with a real configured HTTPS service. Otherwise show sample/local themes and do not fake a live marketplace.
- Import with Android document picker.
- Validate ZIP contents, manifest schema, archive entry count, uncompressed size, image dimensions, and file paths.
- Reject path traversal, zip bombs, executable scripts, APKs, and unknown file types.
- Themes are data-only: JSON manifest, wallpaper/images, icon images, and preview assets.
- Preview theme and attribution/license before applying.
- Apply, revert, duplicate, export, delete.
- Require explicit user action for download; show origin and file size.

### Dark mode
- Dark theme applies to launcher UI and first-party widgets/panels.
- Offer system/light/dark mode and global launcher accent.
- Provide a shortcut to Android system dark theme settings.
- Clearly explain that a launcher cannot force all third-party apps to dark mode.

### Lock Screen Studio
- Create a lock-screen-inspired editor and preview: wallpaper, clock, date, typography, accent, layered visual depth, and sample notification cards.
- The editor is not the actual secure Android lock screen.
- Never store or request the device unlock PIN/password.
- Optional app-private protection should use BiometricPrompt/device credential confirmation, not collect credentials.
- Camera shortcut opens the installed system camera activity; never silently capture.
- Flashlight button uses supported CameraManager APIs and handles hardware/API errors.
- Notification previews use sample data by default. Actual notification access must be opt-in, clearly explained, and off by default.

### Notifications and badges
- App badges/dots only where supported.
- Notification Listener permission is optional and off by default if full notification content is implemented.
- Explain exactly what is read and keep data local unless user explicitly consents otherwise.
- Handle permission revocation gracefully.

### Settings
All settings use Liquid Glass components and persist:
- Appearance, color, blur, opacity, corner radius, wallpaper.
- Home layout, dock, pages, folders.
- App drawer, sorting, categories, labels.
- Widgets and photo widget.
- Gestures and haptics.
- Lock Screen Studio.
- AI provider, privacy, voice.
- Theme import/export/download source.
- Notification dots/optional access.
- App privacy lock/biometric.
- Backup and restore.
- Performance mode: Auto / Smooth / Battery Saver.
- About, licenses, diagnostics, support.

## 8. Privacy and platform integrity
- Ask permissions only when a user invokes the relevant feature.
- Prefer Photo Picker/SAF to broad storage permissions.
- No hidden analytics.
- No unnecessary contacts, SMS, call log, location, microphone, accessibility, notification listener, or device-admin access.
- Store layout, preferences, and imported themes locally by default.
- Include privacy policy, export, and delete controls.

## 9. Milestones
1. Project foundation, design tokens, navigation, DataStore, HOME intent.
2. App discovery, launch, app drawer, home grid, dock, folders.
3. Full Liquid Glass component system and personalization.
4. Wallpaper engine, icon settings, photo widget.
5. Android widget host and resize/configuration.
6. Safe theme ZIP import/export and sample themes.
7. AI action interface with local parser; optional cloud adapter.
8. Lock Screen Studio, camera/flashlight shortcuts, optional notification support.
9. High-refresh optimization, accessibility, profiling, tests.
10. Release build, documentation, privacy review.

At each milestone, compile and run tests. Report what is actually implemented. Do not mark a feature done if it is only a mockup.

## 10. Definition of done
- User can select launcher as default Home.
- Installed apps are discovered and launch.
- Home layout, folders, and preferences persist.
- Wallpaper and photo widget work.
- Third-party widget hosting works on supported devices.
- Theme ZIP imports safely, previews, applies, reverts, and exports.
- AI performs only allowed actions and asks confirmation where needed.
- Lock Screen Studio is clearly preview-only.
- Optional permissions are transparent and denial does not crash.
- UI is consistently Liquid Glass, including Settings.
- Performance is profiled at available refresh rates; 120 Hz target is measured on a capable device, not merely claimed.
- Build and tests pass.

Start by inspecting the repository. If empty, create the Android project. Then present a milestone plan and begin implementation. Do not stop at a visual mockup.

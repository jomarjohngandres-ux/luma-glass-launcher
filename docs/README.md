# Luma Glass Launcher — Complete Master Prompt ZIP

A complete build specification for a premium Android launcher with an iOS-inspired Liquid Glass aesthetic, dark-first customization, widgets, themes, wallpaper tools, AI controls, and a lock-screen-inspired editor.

## Files
- `MASTER_PROMPT.md` — copy-ready instructions for an AI coding agent.
- `PRODUCT_SPECIFICATION.md` — product scope, navigation, and user journeys.
- `LIQUID_GLASS_DESIGN_SYSTEM.md` — visual system, components, motion, and accessibility.
- `ANDROID_TECHNICAL_PLAN.md` — Android architecture, APIs, refresh-rate handling, and performance.
- `THEMES_WIDGETS_AI.md` — theme ZIP schema, widgets, wallpapers, and AI action design.
- `LOCK_SCREEN_PRIVACY_SECURITY.md` — realistic lock-screen boundaries and privacy requirements.
- `ACCEPTANCE_TESTS.md` — test plan and definition of done.
- `sample-theme/` — example theme manifest and sample palette.

## Important platform limits
This is an Android Home launcher. It can become the default Home app and customize its own home screen, app drawer, widgets, icons, wallpaper presentation, and settings. A normal third-party launcher cannot replace Android's secure lock screen, unlock the device, or force every third-party app to use dark mode. The lock-screen feature must be an in-app preview/customization studio, not a deceptive system replacement.

120 Hz is a performance target, not a guarantee: actual refresh rate depends on the phone display, Android version, OEM policy, battery saver, thermal state, and user display settings. The app should support high-refresh rendering and avoid frame drops, while gracefully running at 60 Hz or other rates.

## Use
Give `MASTER_PROMPT.md` and the other specification files to your coding agent. Ask it to inspect the repository, implement milestone by milestone, compile, test on a real device/emulator, and report actual results. This ZIP contains prompts/specifications and sample theme data, not a prebuilt APK.

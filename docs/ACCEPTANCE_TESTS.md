# Acceptance Tests and Definition of Done

## Launcher basics
- [ ] App appears as a Home app in Android's launcher chooser.
- [ ] User can set it as default Home.
- [ ] Launchable installed apps are listed.
- [ ] Tapping an app opens the correct app.
- [ ] Uninstalled/disabled app entries fail gracefully.
- [ ] Home pages, dock, folders, and positions persist after restart.

## Liquid Glass design
- [ ] Every first-party screen uses the shared glass design system.
- [ ] Dark theme is the default.
- [ ] Accent, opacity, blur, radius, and icon settings persist.
- [ ] Bright wallpapers do not make text unreadable.
- [ ] Reduce Transparency and Reduce Motion work.

## Widgets and wallpaper
- [ ] User can add and remove a supported third-party widget.
- [ ] Widget binding/configuration works.
- [ ] Photo widget selects an image through Photo Picker.
- [ ] Crop and fit/fill behavior work.
- [ ] Wallpaper preview and apply flow work within platform limits.

## Themes
- [ ] Valid sample ZIP imports.
- [ ] Invalid manifest is rejected with a useful message.
- [ ] Path traversal and oversized archives are rejected.
- [ ] APK/script payloads are rejected.
- [ ] Preview, apply, revert, and export work.

## AI
- [ ] Supported local command changes a setting.
- [ ] App opens only after explicit user command.
- [ ] Invalid or unsupported action is rejected safely.
- [ ] Multi-setting action requests confirmation.
- [ ] No API secret is embedded in APK.

## Lock Screen Studio and security
- [ ] Studio clearly says it is a preview/editor.
- [ ] Device PIN/password is never requested or stored.
- [ ] BiometricPrompt is used for app-private protection if included.
- [ ] Camera shortcut opens camera app.
- [ ] Flashlight handles unavailable hardware.
- [ ] Notification access is off by default and optional.

## 120 Hz / performance
- [ ] Test on a device whose display supports 120 Hz.
- [ ] Verify actual active refresh rate and system policy.
- [ ] Measure frame pacing during home swipe, app drawer scroll, folder open, and settings transitions.
- [ ] Target 8.33 ms frame budget at 120 Hz where the device allows it.
- [ ] Also test 60 Hz and battery saver.
- [ ] No continuous idle animation that drains battery.
- [ ] Report measured results; never claim guaranteed 120 FPS.

## Release
- [ ] Build succeeds.
- [ ] Unit and UI tests pass.
- [ ] Privacy and permission disclosures are present.
- [ ] README includes build, install, default launcher setup, and known limitations.

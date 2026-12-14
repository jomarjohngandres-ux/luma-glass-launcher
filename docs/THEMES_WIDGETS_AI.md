# Themes, Widgets, Wallpapers, and AI

## Theme ZIP format
A theme archive is data-only. Never execute content from it.

Example:
```
luma-theme.zip
  manifest.json
  preview.png
  wallpaper/
    home.jpg
  icons/
    browser.png
    camera.png
```

Example `manifest.json`:
```json
{
  "schemaVersion": 1,
  "id": "midnight-blue",
  "name": "Midnight Blue Glass",
  "author": "Sample Theme",
  "license": "CC0-1.0",
  "description": "A cool blue dark glass palette.",
  "palette": {
    "background": "#080A10",
    "surface": "#171B25",
    "accent": "#79A9FF",
    "text": "#F5F7FC",
    "secondaryText": "#A8B0C0"
  },
  "glass": {
    "opacity": 0.68,
    "blurRadiusDp": 22,
    "cornerRadiusDp": 26
  },
  "assets": {
    "preview": "preview.png",
    "wallpaper": "wallpaper/home.jpg"
  }
}
```

## ZIP validation
- Allow only expected file extensions and manifest keys.
- Reject absolute paths, `..` path traversal, symlinks, executable files, APKs, scripts, and unknown payloads.
- Limit archive entry count, compressed size, total uncompressed size, and image dimensions.
- Parse JSON with strict schema and safe defaults.
- Do not trust filenames, metadata, URLs, or author strings.
- Preview before apply; maintain rollback snapshot.
- Download only over HTTPS after explicit user action.

## Widgets
- Android app widgets: use platform host APIs and respect provider-defined UI.
- First-party photo widget: local Photo Picker, crop, fit/fill, radius, glass frame, optional slideshow.
- First-party clock/date widgets: selectable typography, color, size, and layout.
- Widget resize and placement should be undoable and persist.

## Wallpapers
Support local image selection, crop, dimming, blur preview, color sampling, gradients, parallax, and layered foreground effect only when a compatible cutout/mask exists. Be honest about whether the launcher wallpaper changes only the launcher surface or system wallpaper.

## AI action schema
AI output must map to a strict allowlist, for example:
- `OpenApp(packageName)`
- `SetAccentColor(color)`
- `SetGlassOpacity(value)`
- `SetBlurIntensity(value)`
- `SetIconSize(value)`
- `SetGrid(columns, rows)`
- `AddPhotoWidget(page, position, size)`
- `SetWallpaper(selectedUri)`
- `OpenSettings(section)`

Validate every argument. Never accept arbitrary code, shell commands, URLs to execute, APK installation requests, or privileged system actions. Require confirmation for multi-setting changes. If cloud AI is not configured, use a local command parser and clearly state its supported commands.

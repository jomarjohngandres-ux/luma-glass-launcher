# Lock Screen, Privacy, and Security

## Lock Screen Studio
Build a visually rich lock-screen-inspired preview editor inside the launcher app:
- wallpaper preview and crop;
- large customizable clock;
- date and optional calendar preview;
- typography, color, spacing, and alignment;
- layered depth/parallax effect;
- sample notification cards;
- camera and flashlight shortcut previews.

Clearly label this as a **customization preview**, not the device's actual secure lock screen. A normal third-party launcher cannot replace Android's protected keyguard on standard consumer devices.

## Authentication
- Never ask for or store the device PIN, password, or pattern.
- For app-private settings, use Android BiometricPrompt/device credential APIs.
- Explain that app lock is separate from device unlock.
- Never imply that a launcher passcode can secure or replace Android's system lock screen.

## Notifications
- Notification content access is sensitive. Keep it off by default.
- If implemented, explain the exact data accessed and why.
- Keep processing local by default.
- Provide a direct way to disable access and clear stored content.
- Sample notification cards should use fake/demo content.

## Camera and flashlight
- Camera shortcut opens the system camera app; no silent capture.
- Flashlight uses supported torch APIs and handles devices without a torch.
- Ask only for permissions that are genuinely required by the implementation.

## Permissions
- Photos: use Photo Picker/SAF.
- Notification listener: optional, separate opt-in.
- Microphone: only if voice assistant is implemented, request at point of use.
- Accessibility/device admin: do not request as a workaround. If a genuine feature requires one, explain it and offer an alternative.
- Internet: needed only for optional theme catalogue/cloud AI. Core launcher should work offline.

## Privacy defaults
- No hidden analytics.
- No upload of app list, wallpaper, notification content, or layout without explicit consent.
- Local storage by default.
- Export/delete controls for local user data.
- HTTPS for network access and secure backend for AI secrets.

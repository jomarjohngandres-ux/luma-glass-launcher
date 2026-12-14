# Target Design — Luma Glass (from target-design.png)

Dark-first liquid glass. Near-black canvas, translucent glass cards with a fine white edge highlight,
blue accent, black-glass wallpaper with 3D glass flower/ribbon art.

## Tokens
- Background `#080A10` → `#000000`; surface glass: white 6–16% over dark, 1 dp border white 40%→4% gradient
- Accent default `#79A9FF`; presets: black, blue, purple, pink, gold, green
- Corner radius: cards 26 dp, icons ~16 dp, pills fully round
- Text: white primary, white 60% secondary; clock is light-weight, very large (88 sp+)
- Status bar 9:41 style, rounded pill nav bar indicator

## The 8 screens
1. **Lock screen** — date, huge translucent clock, weather (26°C Partly Cloudy), notification glass card, flashlight + camera buttons, "Swipe up to unlock". *(Studio preview only; cannot replace the real Android lock screen.)*
2. **Home** — calendar widget (Mon 15 December mini month), battery ring widget (87%), search pill, app row (YouTube, TikTok, Instagram, Play Store, Settings, Gallery, Chrome, Files), page dots, glass dock (Phone, Messages, Discord, Camera).
3. **App drawer** — search bar, category tabs (All, Games, Social, Tools, Media), 4-column grid, A–Z side index.
4. **Quick panel** — Wi-Fi and Bluetooth large tiles, Airplane, Flashlight, Mobile Data, Location, media player card, brightness and volume sliders, bottom buttons. *(Android restricts toggling radios from third-party apps; tiles must open system panels.)*
5. **Settings** — profile card, search, grouped glass lists (Wi-Fi, Bluetooth, Mobile Network, Hotspot, More; Wallpaper & Style, Home & Lock Screen, Sounds, Notifications, Security).
6. **Customize** — tabs (Wallpaper, Icons, Color, Style), wallpaper carousel, Add Wallpaper button, color theme dots, Glass Effect toggle.
7. **Lock Screen Style** — preview with 3D flower, 3D Effect toggle, Clock Style, Widgets, Notifications rows.
8. **AI Assistant** — glowing orb, "How can I help you today?", suggestion chips (Open YouTube, Change wallpaper to black glass, Enable Dark Mode, Show my apps), glowing "Ask anything…" input.

## Build status per screen
Home ◐ basic · Drawer ◐ search only · Settings ◐ basic · Assistant ◐ basic · Customize ✗ · Lock Studio ✗ · Quick panel ✗

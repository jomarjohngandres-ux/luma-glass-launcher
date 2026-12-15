# Luma theme format (schemaVersion 1)

A theme is a **data-only ZIP**. It can change colors, glass and wallpaper. It can never run code.

```
my-theme.zip
├── manifest.json        (required, at the root)
├── preview.png          (optional)
├── wallpaper/home.jpg   (optional)
└── LICENSE.txt          (optional)
```

## manifest.json

```json
{
  "schemaVersion": 1,
  "id": "midnight-blue-glass",
  "name": "Midnight Blue Glass",
  "author": "Luma Glass Sample",
  "license": "CC0-1.0",
  "description": "A sample cool-blue dark glass palette.",
  "palette": {
    "background": "#080A10",
    "surface": "#171B25",
    "accent": "#79A9FF",
    "text": "#F5F7FC",
    "secondaryText": "#A8B0C0"
  },
  "glass": { "opacity": 0.68, "blurRadiusDp": 22, "cornerRadiusDp": 26 },
  "assets": { "preview": "preview.png", "wallpaper": "wallpaper/home.jpg" }
}
```

| Field | Rule |
|---|---|
| `schemaVersion` | must be `1` |
| `id` | lowercase letters, digits, `-`; max 64 |
| `name` | required, max 60 characters |
| `author`, `license` | optional text, max 60 / 40 |
| `description` | optional, max 280 |
| `palette.accent` | **required**, `#RRGGBB` or `#AARRGGBB` |
| other palette colors | optional, same format, safe defaults |
| `glass.opacity` | 0.2 to 1.0 (default 0.68) |
| `glass.blurRadiusDp` | 0 to 40 (default 22; Luma uses a pre-blurred wallpaper, so this is a hint) |
| `glass.cornerRadiusDp` | 0 to 48 (default 26) |
| `assets.preview`, `assets.wallpaper` | optional relative paths to PNG/JPG/WEBP files inside the ZIP |

Unknown keys are rejected, so typos don't silently do nothing.

## Safety checks on import

Luma reads the ZIP in memory and refuses it if any of these is true:

- a file type other than `.json` (only `manifest.json`), `.png`, `.jpg`, `.jpeg`, `.webp`, `.txt`, `.md` (so APKs, DEX, JARs, `.so`, scripts are rejected)
- an unsafe path: `..`, absolute paths, backslashes, drive letters, empty segments
- duplicate entries, more than 64 files, a file over 8 MB, or more than 24 MB unpacked (counted while inflating, so zip bombs stop early)
- an image whose bytes are not really PNG/JPEG/WEBP, or larger than 4096 px a side
- a missing or invalid manifest, or an asset the manifest points to that isn't in the ZIP

Only the manifest and the images it references are saved. Nothing is extracted by path, so symlink entries can't escape. You see a preview (name, author, license, size, colors) and must tap **Apply**. **Revert** restores your previous look.

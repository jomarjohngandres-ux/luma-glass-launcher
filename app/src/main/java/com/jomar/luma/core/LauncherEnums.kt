package com.jomar.luma.core

enum class Accent(val argb: Long, val label: String) {
    MONO(0xFFE8ECF4, "Silver"),
    BLUE(0xFF79A9FF, "Blue"),
    VIOLET(0xFFB39BFF, "Violet"),
    PINK(0xFFF0A4D4, "Pink"),
    GOLD(0xFFE8C46A, "Gold"),
    GREEN(0xFF7EE08A, "Green"),
    CYAN(0xFF79E4E8, "Cyan"),
}

enum class IconSize(val dp: Int, val label: String) { SMALL(48, "Small"), MEDIUM(56, "Medium"), LARGE(64, "Large") }

enum class PerformanceMode(val label: String) { AUTO("Auto"), SMOOTH("Smooth"), BATTERY_SAVER("Battery Saver") }

enum class ThemeMode(val label: String) { SYSTEM("System"), DARK("Dark"), LIGHT("Light") }

enum class ClockStyle(val label: String) { MODERN("Modern"), CLASSIC("Classic"), BOLD("Bold") }

enum class WallpaperPreset(val label: String) { AURORA("Aurora"), BLACK_GLASS("Black Glass"), OCEAN("Ocean"), ROSE("Rose") }

enum class Destination { HOME, DRAWER, CONTROL, SETTINGS, CUSTOMIZE, LOCK_STUDIO, ASSISTANT, THEMES, WALLPAPER_PICKER }

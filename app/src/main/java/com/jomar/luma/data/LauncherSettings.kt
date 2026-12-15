package com.jomar.luma.data

import com.jomar.luma.core.Accent
import com.jomar.luma.core.ClockStyle
import com.jomar.luma.core.IconSize
import com.jomar.luma.core.PerformanceMode
import com.jomar.luma.core.ThemeMode
import com.jomar.luma.core.WallpaperPreset

enum class LockClockColor(val label: String) { WHITE("White"), ACCENT("Accent"), SOFT("Soft") }

enum class IconShape(val label: String) { SQUIRCLE("Squircle"), ROUNDED("Rounded"), ROUND("Circle") }

enum class IconStyle(val label: String) { DEFAULT("Default"), DARK("Dark"), TINTED("Tinted") }

enum class HomeWidget(val label: String) { CALENDAR("Calendar"), BATTERY("Battery"), PHOTO("Photo") }

data class LauncherSettings(
    val accentArgb: Long = Accent.BLUE.argb,
    val glassEnabled: Boolean = true,
    val glassOpacity: Float = 0.62f,
    val cornerRadius: Int = 26,
    val iconSize: IconSize = IconSize.MEDIUM,
    val showLabels: Boolean = true,
    val columns: Int = 4,
    val performance: PerformanceMode = PerformanceMode.AUTO,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.BLACK_GLASS,
    val customWallpaper: Boolean = false,
    val wallpaperVersion: Int = 0,
    val wallpaperDim: Float = 0.12f,
    val homeApps: List<String> = emptyList(),
    val dockApps: List<String> = emptyList(),
    val layoutInitialized: Boolean = false,
    val hiddenApps: Set<String> = emptySet(),
    val widgets: List<HomeWidget> = listOf(HomeWidget.CALENDAR, HomeWidget.BATTERY),
    val photoVersion: Int = 0,
    val hasPhoto: Boolean = false,
    val showSearchBar: Boolean = true,
    val lock3d: Boolean = true,
    val lockClock: ClockStyle = ClockStyle.MODERN,
    val lockNotifications: Boolean = true,
    val lockWidgets: Boolean = true,
    val reduceMotion: Boolean = false,
    val reduceTransparency: Boolean = false,
    val activeThemeId: String? = null,
    val revertSnapshot: String? = null,
    val onboardingDismissed: Boolean = false,
    val onboardingDone: Boolean = false,
    val matchWallpaperAccent: Boolean = false,
    val lockClockColor: LockClockColor = LockClockColor.WHITE,
    val folders: List<com.jomar.luma.core.Folder> = emptyList(),
    val recentApps: List<String> = emptyList(),
    val iconShape: IconShape = IconShape.SQUIRCLE,
    val iconStyle: IconStyle = IconStyle.DEFAULT,
    val gestureHintsSeen: Boolean = false,
)

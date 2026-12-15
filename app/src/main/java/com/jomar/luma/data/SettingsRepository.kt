package com.jomar.luma.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jomar.luma.core.ClockStyle
import com.jomar.luma.core.IconSize
import com.jomar.luma.core.PerformanceMode
import com.jomar.luma.core.ThemeMode
import com.jomar.luma.core.WallpaperPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.lumaStore: DataStore<Preferences> by preferencesDataStore(name = "luma_settings")

class SettingsRepository(context: Context) {
    private val store = context.applicationContext.lumaStore

    private object K {
        val accent = longPreferencesKey("accent")
        val glass = booleanPreferencesKey("glass")
        val opacity = floatPreferencesKey("opacity")
        val radius = intPreferencesKey("radius")
        val iconSize = stringPreferencesKey("icon_size")
        val labels = booleanPreferencesKey("labels")
        val columns = intPreferencesKey("columns")
        val perf = stringPreferencesKey("perf")
        val themeMode = stringPreferencesKey("theme_mode")
        val preset = stringPreferencesKey("preset")
        val customWp = booleanPreferencesKey("custom_wp")
        val wpVersion = intPreferencesKey("wp_version")
        val wpDim = floatPreferencesKey("wp_dim")
        val home = stringPreferencesKey("home_apps")
        val dock = stringPreferencesKey("dock_apps")
        val layoutInit = booleanPreferencesKey("layout_init")
        val hidden = stringPreferencesKey("hidden_apps")
        val widgets = stringPreferencesKey("widgets")
        val photoVersion = intPreferencesKey("photo_version")
        val hasPhoto = booleanPreferencesKey("has_photo")
        val searchBar = booleanPreferencesKey("search_bar")
        val lock3d = booleanPreferencesKey("lock_3d")
        val lockClock = stringPreferencesKey("lock_clock")
        val lockNotif = booleanPreferencesKey("lock_notif")
        val lockWidgets = booleanPreferencesKey("lock_widgets")
        val reduceMotion = booleanPreferencesKey("reduce_motion")
        val reduceTransparency = booleanPreferencesKey("reduce_transparency")
        val themeId = stringPreferencesKey("theme_id")
        val snapshot = stringPreferencesKey("snapshot")
        val onboarding = booleanPreferencesKey("onboarding_dismissed")
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val matchAccent = booleanPreferencesKey("match_wallpaper_accent")
        val lockColor = stringPreferencesKey("lock_clock_color")
        val folders = stringPreferencesKey("folders")
        val recent = stringPreferencesKey("recent_apps")
        val iconShape = stringPreferencesKey("icon_shape")
        val iconStyle = stringPreferencesKey("icon_style")
        val hints = booleanPreferencesKey("gesture_hints")
    }

    val settings: Flow<LauncherSettings> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { read(it) }

    suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {
        store.edit { p -> write(p, transform(read(p))) }
    }

    private inline fun <reified T : Enum<T>> enumOf(v: String?, def: T): T =
        v?.let { s -> enumValues<T>().firstOrNull { it.name == s } } ?: def

    private fun list(v: String?): List<String> = v?.split('|')?.filter { it.isNotBlank() } ?: emptyList()

    private fun read(p: Preferences): LauncherSettings {
        val d = LauncherSettings()
        return LauncherSettings(
            accentArgb = p[K.accent] ?: d.accentArgb,
            glassEnabled = p[K.glass] ?: d.glassEnabled,
            glassOpacity = p[K.opacity] ?: d.glassOpacity,
            cornerRadius = p[K.radius] ?: d.cornerRadius,
            iconSize = enumOf(p[K.iconSize], d.iconSize),
            showLabels = p[K.labels] ?: d.showLabels,
            columns = p[K.columns] ?: d.columns,
            performance = enumOf(p[K.perf], d.performance),
            themeMode = enumOf(p[K.themeMode], d.themeMode),
            wallpaperPreset = enumOf(p[K.preset], d.wallpaperPreset),
            customWallpaper = p[K.customWp] ?: d.customWallpaper,
            wallpaperVersion = p[K.wpVersion] ?: d.wallpaperVersion,
            wallpaperDim = p[K.wpDim] ?: d.wallpaperDim,
            homeApps = list(p[K.home]),
            dockApps = list(p[K.dock]),
            layoutInitialized = p[K.layoutInit] ?: d.layoutInitialized,
            hiddenApps = list(p[K.hidden]).toSet(),
            widgets = p[K.widgets]?.let { s -> list(s).mapNotNull { n -> HomeWidget.entries.firstOrNull { it.name == n } } } ?: d.widgets,
            photoVersion = p[K.photoVersion] ?: d.photoVersion,
            hasPhoto = p[K.hasPhoto] ?: d.hasPhoto,
            showSearchBar = p[K.searchBar] ?: d.showSearchBar,
            lock3d = p[K.lock3d] ?: d.lock3d,
            lockClock = enumOf(p[K.lockClock], ClockStyle.MODERN),
            lockNotifications = p[K.lockNotif] ?: d.lockNotifications,
            lockWidgets = p[K.lockWidgets] ?: d.lockWidgets,
            reduceMotion = p[K.reduceMotion] ?: d.reduceMotion,
            reduceTransparency = p[K.reduceTransparency] ?: d.reduceTransparency,
            activeThemeId = p[K.themeId]?.ifBlank { null },
            revertSnapshot = p[K.snapshot]?.ifBlank { null },
            onboardingDismissed = p[K.onboarding] ?: d.onboardingDismissed,
            onboardingDone = p[K.onboardingDone] ?: d.onboardingDone,
            matchWallpaperAccent = p[K.matchAccent] ?: d.matchWallpaperAccent,
            lockClockColor = enumOf(p[K.lockColor], d.lockClockColor),
            folders = com.jomar.luma.core.HomeLayout.decode(p[K.folders]),
            recentApps = list(p[K.recent]),
            iconShape = enumOf(p[K.iconShape], d.iconShape),
            iconStyle = enumOf(p[K.iconStyle], d.iconStyle),
            gestureHintsSeen = p[K.hints] ?: d.gestureHintsSeen,
        )
    }

    private fun write(p: MutablePreferences, s: LauncherSettings) {
        p[K.accent] = s.accentArgb
        p[K.glass] = s.glassEnabled
        p[K.opacity] = s.glassOpacity.coerceIn(0.2f, 1f)
        p[K.radius] = s.cornerRadius.coerceIn(0, 48)
        p[K.iconSize] = s.iconSize.name
        p[K.labels] = s.showLabels
        p[K.columns] = s.columns.coerceIn(3, 6)
        p[K.perf] = s.performance.name
        p[K.themeMode] = s.themeMode.name
        p[K.preset] = s.wallpaperPreset.name
        p[K.customWp] = s.customWallpaper
        p[K.wpVersion] = s.wallpaperVersion
        p[K.wpDim] = s.wallpaperDim.coerceIn(0f, 0.7f)
        p[K.home] = s.homeApps.joinToString("|")
        p[K.dock] = s.dockApps.joinToString("|")
        p[K.layoutInit] = s.layoutInitialized
        p[K.hidden] = s.hiddenApps.joinToString("|")
        p[K.widgets] = s.widgets.joinToString("|") { it.name }
        p[K.photoVersion] = s.photoVersion
        p[K.hasPhoto] = s.hasPhoto
        p[K.searchBar] = s.showSearchBar
        p[K.lock3d] = s.lock3d
        p[K.lockClock] = s.lockClock.name
        p[K.lockNotif] = s.lockNotifications
        p[K.lockWidgets] = s.lockWidgets
        p[K.reduceMotion] = s.reduceMotion
        p[K.reduceTransparency] = s.reduceTransparency
        p[K.themeId] = s.activeThemeId ?: ""
        p[K.snapshot] = s.revertSnapshot ?: ""
        p[K.onboarding] = s.onboardingDismissed
        p[K.onboardingDone] = s.onboardingDone
        p[K.matchAccent] = s.matchWallpaperAccent
        p[K.lockColor] = s.lockClockColor.name
        p[K.folders] = com.jomar.luma.core.HomeLayout.encode(s.folders)
        p[K.recent] = s.recentApps.joinToString("|")
        p[K.iconShape] = s.iconShape.name
        p[K.iconStyle] = s.iconStyle.name
        p[K.hints] = s.gestureHintsSeen
    }

}

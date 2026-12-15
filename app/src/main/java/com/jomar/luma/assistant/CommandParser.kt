package com.jomar.luma.assistant

import com.jomar.luma.core.Accent
import com.jomar.luma.core.Destination
import com.jomar.luma.core.IconSize
import com.jomar.luma.core.PerformanceMode
import com.jomar.luma.core.ThemeMode
import com.jomar.luma.core.WallpaperPreset

sealed interface LauncherAction {
    data class OpenApp(val packageName: String, val label: String) : LauncherAction
    data class SetAccent(val accent: Accent) : LauncherAction
    data class SetGlassOpacity(val value: Float) : LauncherAction
    data class AdjustGlassOpacity(val delta: Float) : LauncherAction
    data class SetGlassEnabled(val enabled: Boolean) : LauncherAction
    data class SetIconSize(val size: IconSize) : LauncherAction
    data class SetGridColumns(val columns: Int) : LauncherAction
    data class SetThemeMode(val mode: ThemeMode) : LauncherAction
    data class SetWallpaperPreset(val preset: WallpaperPreset) : LauncherAction
    data class SetPerformanceMode(val mode: PerformanceMode) : LauncherAction
    data class Navigate(val destination: Destination) : LauncherAction
    data class SetFlashlight(val on: Boolean) : LauncherAction
    data class SearchApps(val query: String) : LauncherAction
}

val LauncherAction.isSettingChange: Boolean
    get() = when (this) {
        is LauncherAction.OpenApp, is LauncherAction.Navigate, is LauncherAction.SearchApps, is LauncherAction.SetFlashlight -> false
        else -> true
    }

data class AppRef(val label: String, val packageName: String)

sealed interface ParseResult {
    data class Actions(val actions: List<LauncherAction>, val needsConfirmation: Boolean, val summary: String) : ParseResult
    data class Rejected(val reason: String) : ParseResult
    data class NotUnderstood(val message: String) : ParseResult
}

/**
 * On-device, rule-based command parser. No network, no API keys.
 * Only launcher actions are produced; apps open only after an explicit verb ("open", "buksan").
 * More than one setting change in one command needs confirmation.
 */
class CommandParser {

    private val blocked = Regex("\\b(install|apk|shell|sudo|root|download|uninstall|delete|wipe|factory reset|password|exec|adb|script)\\b|https?://|www\\.")
    private val openVerb = Regex("^(?:please\\s+|pa)?(?:open|launch|start|run|buksan(?: mo)?|pakibukas|bukas)\\s+(?:the\\s+|ang\\s+|my\\s+|yung\\s+)?(.+?)(?:\\s+app)?$")
    private val findVerb = Regex("^(?:find|search(?: for)?|where is|hanapin(?: mo)?)\\s+(?:the\\s+|my\\s+|ang\\s+|yung\\s+)?(.+?)(?:\\s+app)?$")
    private val splitter = Regex("\\s*(?:,|;|\\band then\\b|\\bthen\\b|\\band\\b|\\btapos\\b)\\s*")

    fun parse(input: String, apps: List<AppRef>): ParseResult {
        val text = input.lowercase().trim().replace(Regex("\\s+"), " ").trimEnd('.', '!', '?')
        if (text.isEmpty()) return ParseResult.NotUnderstood("Type a command, like \"Open YouTube\".")
        if (blocked.containsMatchIn(text)) {
            return ParseResult.Rejected("I can only change launcher settings and open apps. Installing, deleting, downloading or running commands isn't allowed.")
        }

        // Navigation phrases that start with "open" go first ("open lock screen studio").
        openVerb.matchEntire(text)?.let { m ->
            val target = m.groupValues[1].trim()
            navigationFor(target)?.let { return done(listOf(it)) }
            val app = matchApp(target, apps)
                ?: return ParseResult.NotUnderstood("I couldn't find an app called \"$target\".")
            return done(listOf(LauncherAction.OpenApp(app.packageName, app.label)))
        }
        findVerb.matchEntire(text)?.let { m ->
            return done(listOf(LauncherAction.SearchApps(m.groupValues[1].trim())))
        }

        val segments = text.split(splitter).map { it.trim() }.filter { it.isNotEmpty() }
        val actions = mutableListOf<LauncherAction>()
        for (seg in segments) {
            val a = parseSegment(seg)
            when {
                a is SegmentResult.Ok -> actions += a.action
                a is SegmentResult.Error -> return ParseResult.NotUnderstood(a.message)
                else -> return ParseResult.NotUnderstood(
                    if (segments.size == 1) "Sorry, I didn't get that. Try \"Open YouTube\", \"Enable dark mode\" or \"Show my apps\"."
                    else "I didn't get this part: \"$seg\"."
                )
            }
        }
        return done(actions)
    }

    private sealed interface SegmentResult {
        data class Ok(val action: LauncherAction) : SegmentResult
        data class Error(val message: String) : SegmentResult
        data object None : SegmentResult
    }

    private fun has(seg: String, vararg words: String) = words.any { Regex("\\b${Regex.escape(it)}\\b").containsMatchIn(seg) }

    private fun parseSegment(seg: String): SegmentResult {
        fun ok(a: LauncherAction) = SegmentResult.Ok(a)

        // 1. Launcher theme mode
        if (has(seg, "dark mode", "dark theme", "night mode")) return ok(LauncherAction.SetThemeMode(ThemeMode.DARK))
        if (has(seg, "light mode", "light theme")) return ok(LauncherAction.SetThemeMode(ThemeMode.LIGHT))
        if (has(seg, "system theme", "follow system")) return ok(LauncherAction.SetThemeMode(ThemeMode.SYSTEM))

        // 2. Wallpaper
        if (has(seg, "wallpaper", "background")) {
            val preset = when {
                has(seg, "black glass", "black", "dark glass", "chrome") -> WallpaperPreset.BLACK_GLASS
                has(seg, "aurora") -> WallpaperPreset.AURORA
                has(seg, "ocean", "sea") -> WallpaperPreset.OCEAN
                has(seg, "rose", "pink") -> WallpaperPreset.ROSE
                else -> null
            }
            return ok(if (preset != null) LauncherAction.SetWallpaperPreset(preset) else LauncherAction.Navigate(Destination.WALLPAPER_PICKER))
        }

        // 3. Flashlight
        if (has(seg, "flashlight", "torch", "flash")) {
            return ok(LauncherAction.SetFlashlight(!has(seg, "off", "patay", "patayin", "disable")))
        }

        // 4. Icon size
        if (has(seg, "icon", "icons")) {
            val size = when {
                has(seg, "large", "big", "bigger", "malaki") -> IconSize.LARGE
                has(seg, "small", "smaller", "maliit") -> IconSize.SMALL
                has(seg, "medium", "normal", "default") -> IconSize.MEDIUM
                else -> null
            }
            if (size != null) return ok(LauncherAction.SetIconSize(size))
        }

        // 5. Grid columns
        Regex("(\\d+)\\s*(?:columns?|cols?)|grid (?:of |to )?(\\d+)").find(seg)?.let { m ->
            val n = (m.groupValues[1].ifEmpty { m.groupValues[2] }).toIntOrNull() ?: 0
            return if (n in 3..6) ok(LauncherAction.SetGridColumns(n)) else SegmentResult.Error("Columns must be from 3 to 6.")
        }

        // 6. Glass
        if (has(seg, "glass off", "disable glass", "turn off glass", "no glass", "remove glass")) return ok(LauncherAction.SetGlassEnabled(false))
        if (has(seg, "glass on", "enable glass", "turn on glass")) return ok(LauncherAction.SetGlassEnabled(true))
        Regex("(?:opacity|transparency)\\s*(?:to\\s*)?(\\d{1,3})\\s*%?").find(seg)?.let { m ->
            val pct = m.groupValues[1].toInt().coerceIn(20, 100)
            return ok(LauncherAction.SetGlassOpacity(pct / 100f))
        }
        if (has(seg, "darker", "more opaque", "less transparent", "mas madilim")) return ok(LauncherAction.AdjustGlassOpacity(0.1f))
        if (has(seg, "lighter", "clearer", "more transparent", "less opaque", "mas malinaw")) return ok(LauncherAction.AdjustGlassOpacity(-0.1f))

        // 7. Accent color
        val accent = when {
            has(seg, "blue", "asul") -> Accent.BLUE
            has(seg, "violet", "purple", "lila") -> Accent.VIOLET
            has(seg, "pink", "rosas") -> Accent.PINK
            has(seg, "cyan", "teal", "aqua") -> Accent.CYAN
            has(seg, "gold", "yellow", "dilaw") -> Accent.GOLD
            has(seg, "green", "berde") -> Accent.GREEN
            has(seg, "silver", "white", "mono", "gray", "grey") -> Accent.MONO
            else -> null
        }
        if (accent != null) return ok(LauncherAction.SetAccent(accent))

        // 8. Performance
        if (has(seg, "battery saver", "save battery", "tipid")) return ok(LauncherAction.SetPerformanceMode(PerformanceMode.BATTERY_SAVER))
        if (has(seg, "smooth mode", "smooth", "120hz", "90hz")) return ok(LauncherAction.SetPerformanceMode(PerformanceMode.SMOOTH))
        if (has(seg, "auto performance", "auto mode")) return ok(LauncherAction.SetPerformanceMode(PerformanceMode.AUTO))

        // 9. Navigation
        navigationFor(seg)?.let { return ok(it) }

        return SegmentResult.None
    }

    private fun navigationFor(s: String): LauncherAction.Navigate? {
        val d = when {
            has(s, "control panel", "quick settings", "control center") -> Destination.CONTROL
            has(s, "lock screen", "lockscreen") -> Destination.LOCK_STUDIO
            has(s, "theme studio", "themes", "theme") -> Destination.THEMES
            has(s, "customize", "customise", "customization") -> Destination.CUSTOMIZE
            has(s, "launcher settings", "luma settings") -> Destination.SETTINGS
            has(s, "my apps", "all apps", "apps", "app drawer", "app library", "drawer") -> Destination.DRAWER
            s == "settings" || s.startsWith("show settings") -> Destination.SETTINGS
            s == "home" || has(s, "go home", "home screen") -> Destination.HOME
            else -> null
        } ?: return null
        return LauncherAction.Navigate(d)
    }

    private fun matchApp(name: String, apps: List<AppRef>): AppRef? {
        val n = name.trim().lowercase()
        if (n.isEmpty()) return null
        val compact = n.replace(" ", "")
        return apps.firstOrNull { it.label.lowercase() == n }
            ?: apps.firstOrNull { it.label.lowercase().replace(" ", "") == compact }
            ?: apps.firstOrNull { it.label.lowercase().startsWith(n) }
            ?: apps.firstOrNull { it.label.lowercase().contains(n) }
            ?: apps.firstOrNull { compact.length >= 4 && it.packageName.lowercase().contains(compact) }
    }

    private fun done(actions: List<LauncherAction>): ParseResult.Actions {
        val confirm = actions.count { it.isSettingChange } > 1
        return ParseResult.Actions(actions, confirm, actions.joinToString("\n") { describe(it) })
    }

    companion object {
        fun describe(a: LauncherAction): String = when (a) {
            is LauncherAction.OpenApp -> "Open ${a.label}"
            is LauncherAction.SetAccent -> "Set accent color to ${a.accent.label}"
            is LauncherAction.SetGlassOpacity -> "Set glass opacity to ${(a.value * 100).toInt()}%"
            is LauncherAction.AdjustGlassOpacity -> if (a.delta > 0) "Make glass darker" else "Make glass clearer"
            is LauncherAction.SetGlassEnabled -> if (a.enabled) "Turn glass effect on" else "Turn glass effect off"
            is LauncherAction.SetIconSize -> "Set icon size to ${a.size.label}"
            is LauncherAction.SetGridColumns -> "Use ${a.columns} columns on Home"
            is LauncherAction.SetThemeMode -> "Set launcher theme to ${a.mode.label}"
            is LauncherAction.SetWallpaperPreset -> "Change wallpaper to ${a.preset.label}"
            is LauncherAction.SetPerformanceMode -> "Set performance to ${a.mode.label}"
            is LauncherAction.Navigate -> "Open ${a.destination.name.lowercase().replace('_', ' ')}"
            is LauncherAction.SetFlashlight -> if (a.on) "Turn flashlight on" else "Turn flashlight off"
            is LauncherAction.SearchApps -> "Search apps for \"${a.query}\""
        }
    }
}

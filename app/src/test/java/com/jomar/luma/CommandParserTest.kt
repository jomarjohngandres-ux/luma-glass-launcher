package com.jomar.luma

import com.jomar.luma.assistant.AppRef
import com.jomar.luma.assistant.CommandParser
import com.jomar.luma.assistant.LauncherAction
import com.jomar.luma.assistant.ParseResult
import com.jomar.luma.core.Accent
import com.jomar.luma.core.Destination
import com.jomar.luma.core.IconSize
import com.jomar.luma.core.PerformanceMode
import com.jomar.luma.core.ThemeMode
import com.jomar.luma.core.WallpaperPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandParserTest {
    private val parser = CommandParser()
    private val apps = listOf(
        AppRef("YouTube", "com.google.android.youtube"),
        AppRef("YouTube Music", "com.google.android.apps.youtube.music"),
        AppRef("Mobile Legends: Bang Bang", "com.mobile.legends"),
        AppRef("Calendar", "com.google.android.calendar"),
        AppRef("Play Store", "com.android.vending"),
    )

    private fun actions(cmd: String): ParseResult.Actions {
        val r = parser.parse(cmd, apps)
        assertTrue("'$cmd' -> $r", r is ParseResult.Actions)
        return r as ParseResult.Actions
    }

    private fun single(cmd: String): LauncherAction = actions(cmd).actions.single()

    @Test fun opensAppByExactName() = assertEquals(LauncherAction.OpenApp("com.google.android.youtube", "YouTube"), single("Open YouTube"))
    @Test fun opensAppInTaglish() = assertEquals("com.mobile.legends", (single("buksan mo ang mobile legends") as LauncherAction.OpenApp).packageName)
    @Test fun opensAppWithoutSpaces() = assertEquals("com.android.vending", (single("launch playstore") as LauncherAction.OpenApp).packageName)

    @Test fun unknownAppIsNotUnderstood() {
        assertTrue(parser.parse("open spotify", apps) is ParseResult.NotUnderstood)
    }

    @Test fun neverOpensAppWithoutExplicitVerb() {
        assertTrue(parser.parse("YouTube", apps) is ParseResult.NotUnderstood)
    }

    @Test fun darkMode() = assertEquals(LauncherAction.SetThemeMode(ThemeMode.DARK), single("Enable dark mode"))
    @Test fun lightMode() = assertEquals(LauncherAction.SetThemeMode(ThemeMode.LIGHT), single("switch to light mode"))
    @Test fun showApps() = assertEquals(LauncherAction.Navigate(Destination.DRAWER), single("Show my apps"))
    @Test fun wallpaperPreset() = assertEquals(LauncherAction.SetWallpaperPreset(WallpaperPreset.BLACK_GLASS), single("Change wallpaper to black glass"))
    @Test fun wallpaperPicker() = assertEquals(LauncherAction.Navigate(Destination.WALLPAPER_PICKER), single("change wallpaper"))
    @Test fun iconSize() = assertEquals(LauncherAction.SetIconSize(IconSize.LARGE), single("set icon size to large"))
    @Test fun gridColumns() = assertEquals(LauncherAction.SetGridColumns(5), single("use 5 columns"))
    @Test fun flashlightOn() = assertEquals(LauncherAction.SetFlashlight(true), single("turn on flashlight"))
    @Test fun flashlightOff() = assertEquals(LauncherAction.SetFlashlight(false), single("flashlight off"))
    @Test fun opacityPercent() = assertEquals(LauncherAction.SetGlassOpacity(0.5f), single("glass opacity 50%"))
    @Test fun glassOff() = assertEquals(LauncherAction.SetGlassEnabled(false), single("turn off glass"))
    @Test fun batterySaver() = assertEquals(LauncherAction.SetPerformanceMode(PerformanceMode.BATTERY_SAVER), single("battery saver"))
    @Test fun lockScreenStudio() = assertEquals(LauncherAction.Navigate(Destination.LOCK_STUDIO), single("open lock screen"))
    @Test fun findApp() = assertEquals(LauncherAction.SearchApps("calendar"), single("find my calendar app"))

    @Test fun multiStepNeedsConfirmation() {
        val r = actions("make the glass blue and darker")
        assertEquals(listOf(LauncherAction.SetAccent(Accent.BLUE), LauncherAction.AdjustGlassOpacity(0.1f)), r.actions)
        assertTrue(r.needsConfirmation)
    }

    @Test fun singleSettingNoConfirmation() = assertFalse(actions("enable dark mode").needsConfirmation)

    @Test fun columnsOutOfRange() = assertTrue(parser.parse("9 columns", apps) is ParseResult.NotUnderstood)

    @Test fun rejectsInstall() = assertTrue(parser.parse("install this apk", apps) is ParseResult.Rejected)
    @Test fun rejectsUrls() = assertTrue(parser.parse("open https://evil.example", apps) is ParseResult.Rejected)
    @Test fun rejectsShell() = assertTrue(parser.parse("run shell command", apps) is ParseResult.Rejected)

    @Test fun gibberish() = assertTrue(parser.parse("blah blah", apps) is ParseResult.NotUnderstood)
    @Test fun empty() = assertTrue(parser.parse("   ", apps) is ParseResult.NotUnderstood)

    @Test fun partlyUnderstoodIsNotRun() {
        val r = parser.parse("make it blue and dance", apps)
        assertTrue(r is ParseResult.NotUnderstood)
    }
}

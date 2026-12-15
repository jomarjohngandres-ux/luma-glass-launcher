package com.jomar.luma

import com.jomar.luma.core.SettingsSnapshot
import com.jomar.luma.core.WallpaperPreset
import com.jomar.luma.theme.ManifestResult
import com.jomar.luma.theme.PathSafety
import com.jomar.luma.theme.ThemeManifestParser
import com.jomar.luma.theme.ThemeManifestWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeManifestTest {
    private val sample = """
        {
          "schemaVersion": 1,
          "id": "midnight-blue-glass",
          "name": "Midnight Blue Glass",
          "author": "Luma Glass Sample",
          "license": "CC0-1.0",
          "description": "A sample cool-blue dark glass palette.",
          "palette": { "background": "#080A10", "surface": "#171B25", "accent": "#79A9FF", "text": "#F5F7FC", "secondaryText": "#A8B0C0" },
          "glass": { "opacity": 0.68, "blurRadiusDp": 22, "cornerRadiusDp": 26 },
          "assets": { "preview": null, "wallpaper": null }
        }
    """.trimIndent()

    private fun invalid(json: String): List<String> {
        val r = ThemeManifestParser.parse(json)
        assertTrue("expected invalid, got $r", r is ManifestResult.Invalid)
        return (r as ManifestResult.Invalid).errors
    }

    @Test fun sampleThemeIsValid() {
        val r = ThemeManifestParser.parse(sample)
        assertTrue(r is ManifestResult.Valid)
        val m = (r as ManifestResult.Valid).manifest
        assertEquals("midnight-blue-glass", m.id)
        assertEquals(0xFF79A9FFL, m.palette.accent)
        assertEquals(0.68f, m.glass.opacity, 0.001f)
        assertEquals(26, m.glass.cornerRadiusDp)
        assertNull(m.wallpaperPath)
    }

    @Test fun minimalManifestUsesSafeDefaults() {
        val r = ThemeManifestParser.parse("""{"schemaVersion":1,"id":"a","name":"A","palette":{"accent":"#FF0000"}}""")
        val m = (r as ManifestResult.Valid).manifest
        assertEquals(ThemeManifestParser.DEFAULT_GLASS, m.glass)
        assertEquals(0xFFFF0000L, m.palette.accent)
    }

    @Test fun rejectsBadJson() { assertTrue(invalid("{not json").first().contains("not valid JSON")) }
    @Test fun rejectsNonObject() { invalid("[1,2,3]") }
    @Test fun rejectsWrongSchema() { assertTrue(invalid(sample.replace("\"schemaVersion\": 1", "\"schemaVersion\": 2")).any { it.contains("schemaVersion") }) }
    @Test fun rejectsUnknownKeys() { assertTrue(invalid(sample.replace("\"license\"", "\"script\": \"x\", \"license\"")).any { it.contains("Unknown key 'script'") }) }
    @Test fun rejectsBadId() { invalid(sample.replace("midnight-blue-glass", "../Evil ID")) }
    @Test fun rejectsBadColor() { assertTrue(invalid(sample.replace("#79A9FF", "blue")).any { it.contains("palette.accent") }) }
    @Test fun rejectsMissingAccent() { invalid("""{"schemaVersion":1,"id":"a","name":"A","palette":{}}""") }
    @Test fun rejectsOpacityOutOfRange() { invalid(sample.replace("0.68", "5")) }
    @Test fun rejectsCornerOutOfRange() { invalid(sample.replace("\"cornerRadiusDp\": 26", "\"cornerRadiusDp\": 999")) }
    @Test fun rejectsDuplicateKeys() { invalid("""{"schemaVersion":1,"id":"a","id":"b","name":"A","palette":{"accent":"#FF0000"}}""") }
    @Test fun rejectsTooLongName() { invalid(sample.replace("Midnight Blue Glass", "x".repeat(80))) }

    @Test fun rejectsTraversalAssetPath() {
        assertTrue(invalid(sample.replace("\"wallpaper\": null", "\"wallpaper\": \"../../secret.png\"")).any { it.contains("assets.wallpaper") })
    }

    @Test fun rejectsNonImageAsset() {
        invalid(sample.replace("\"wallpaper\": null", "\"wallpaper\": \"wallpaper/run.sh\""))
    }

    @Test fun acceptsImageAsset() {
        val r = ThemeManifestParser.parse(sample.replace("\"wallpaper\": null", "\"wallpaper\": \"wallpaper/home.jpg\""))
        assertEquals("wallpaper/home.jpg", (r as ManifestResult.Valid).manifest.wallpaperPath)
    }

    @Test fun writerRoundTrips() {
        val m = (ThemeManifestParser.parse(sample) as ManifestResult.Valid).manifest
        val again = ThemeManifestParser.parse(ThemeManifestWriter.toJson(m))
        assertEquals(m, (again as ManifestResult.Valid).manifest)
    }

    @Test fun pathSafety() {
        assertTrue(PathSafety.isSafeRelativePath("manifest.json"))
        assertTrue(PathSafety.isSafeRelativePath("wallpaper/home.jpg"))
        assertTrue(PathSafety.isSafeRelativePath("wallpaper/"))
        assertFalse(PathSafety.isSafeRelativePath("../x.png"))
        assertFalse(PathSafety.isSafeRelativePath("a/../../x.png"))
        assertFalse(PathSafety.isSafeRelativePath("/etc/passwd"))
        assertFalse(PathSafety.isSafeRelativePath("C:/x.png"))
        assertFalse(PathSafety.isSafeRelativePath("a\\b.png"))
        assertFalse(PathSafety.isSafeRelativePath("a//b.png"))
        assertFalse(PathSafety.isSafeRelativePath(""))
    }

    @Test fun snapshotRoundTrip() {
        val s = SettingsSnapshot(0xFF79A9FF, 0.62f, 26, true, WallpaperPreset.OCEAN, "rose-quartz")
        assertEquals(s, SettingsSnapshot.decode(s.encode()))
        assertNull(SettingsSnapshot.decode("garbage"))
        assertNull(SettingsSnapshot.decode(null))
    }
}

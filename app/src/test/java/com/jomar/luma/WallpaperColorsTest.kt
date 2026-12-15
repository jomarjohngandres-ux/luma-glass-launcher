package com.jomar.luma

import com.jomar.luma.core.WallpaperColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperColorsTest {
    private fun argb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    @Test fun grayscaleHasNoAccent() {
        val px = IntArray(400) { i -> val v = (i % 256); argb(v, v, v) }
        assertNull(WallpaperColors.accentFrom(px))
    }

    @Test fun blueWallpaperGivesBlueAccent() {
        val px = IntArray(400) { if (it % 4 == 0) argb(10, 10, 12) else argb(30, 70, 200) }
        val a = WallpaperColors.accentFrom(px)
        assertNotNull(a)
        val r = ((a!! shr 16) and 0xFF).toInt(); val g = ((a shr 8) and 0xFF).toInt(); val b = (a and 0xFF).toInt()
        assertTrue("blue should dominate: $r $g $b", b > r && b > g)
        // Light enough to read on dark glass.
        val l = WallpaperColors.toHsl(r / 255.0, g / 255.0, b / 255.0)[2]
        assertEquals(0.74, l, 0.03)
    }

    @Test fun dominantHueWins() {
        val px = IntArray(1000) { if (it < 700) argb(220, 60, 140) else argb(40, 200, 90) }
        val a = WallpaperColors.accentFrom(px)!!
        val hsl = WallpaperColors.toHsl(((a shr 16) and 0xFF) / 255.0, ((a shr 8) and 0xFF) / 255.0, (a and 0xFF) / 255.0)
        assertTrue("pink hue expected, got ${hsl[0]}", hsl[0] > 300 || hsl[0] < 20)
    }

    @Test fun brightWallpapersGetDenserGlass() {
        val dark = WallpaperColors.legibility(0.1f)
        val bright = WallpaperColors.legibility(0.9f)
        assertTrue(bright.minGlassOpacity > dark.minGlassOpacity)
        assertTrue(bright.overlayScrim > dark.overlayScrim)
        assertEquals(0f, dark.homeScrim, 0.0001f)
        assertTrue(bright.homeScrim > 0f)
    }

    @Test fun hslRoundTrip() {
        val c = WallpaperColors.fromHsl(210.0, 0.6, 0.5)
        val hsl = WallpaperColors.toHsl(((c shr 16) and 0xFF) / 255.0, ((c shr 8) and 0xFF) / 255.0, (c and 0xFF) / 255.0)
        assertEquals(210.0, hsl[0], 1.5)
        assertEquals(0.6, hsl[1], 0.02)
        assertEquals(0.5, hsl[2], 0.02)
    }
}

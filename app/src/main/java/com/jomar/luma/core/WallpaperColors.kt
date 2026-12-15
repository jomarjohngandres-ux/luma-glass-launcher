package com.jomar.luma.core

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Pure-Kotlin helpers for wallpaper-aware glass. No Android types, so they are unit tested. */
object WallpaperColors {

    /**
     * Picks an accent from wallpaper pixels: groups colorful pixels into 12 hue buckets,
     * takes the bucket with the most saturation-weighted pixels, and returns a light,
     * readable tint of it (lightness 0.74, saturation capped) for use on dark glass.
     * Returns null when the wallpaper is essentially grayscale.
     */
    fun accentFrom(pixels: IntArray): Long? {
        val weight = DoubleArray(12)
        val hueSum = DoubleArray(12)
        val satSum = DoubleArray(12)
        var colorful = 0
        for (p in pixels) {
            val r = ((p shr 16) and 0xFF) / 255.0
            val g = ((p shr 8) and 0xFF) / 255.0
            val b = (p and 0xFF) / 255.0
            val hsl = toHsl(r, g, b)
            val s = hsl[1]
            val l = hsl[2]
            if (s < 0.22 || l < 0.08 || l > 0.92) continue
            colorful++
            val bucket = ((hsl[0] / 30.0).toInt()).coerceIn(0, 11)
            val w = s * (1.0 - abs(l - 0.5))
            weight[bucket] += w
            hueSum[bucket] += hsl[0] * w
            satSum[bucket] += s * w
        }
        if (colorful < max(4, pixels.size / 50)) return null
        val best = weight.indices.maxByOrNull { weight[it] } ?: return null
        if (weight[best] <= 0.0) return null
        val hue = hueSum[best] / weight[best]
        val sat = min(0.85, max(0.45, satSum[best] / weight[best]))
        return fromHsl(hue, sat, 0.74)
    }

    /**
     * How strong the glass and scrim need to be for legible white text on this wallpaper.
     * luma is the average perceived brightness 0..1 of the (blurred) wallpaper.
     */
    data class Legibility(val minGlassOpacity: Float, val overlayScrim: Float, val homeScrim: Float)

    fun legibility(luma: Float): Legibility {
        val l = luma.coerceIn(0f, 1f)
        return Legibility(
            minGlassOpacity = 0.35f + 0.40f * l,   // bright wallpapers get denser glass
            overlayScrim = 0.40f + 0.38f * l,      // full-screen panels
            homeScrim = (l - 0.45f).coerceAtLeast(0f) * 0.55f, // only very bright home wallpapers get dimmed
        )
    }

    fun toHsl(r: Double, g: Double, b: Double): DoubleArray {
        val mx = max(r, max(g, b))
        val mn = min(r, min(g, b))
        val l = (mx + mn) / 2
        if (mx == mn) return doubleArrayOf(0.0, 0.0, l)
        val d = mx - mn
        val s = if (l > 0.5) d / (2 - mx - mn) else d / (mx + mn)
        val h = when (mx) {
            r -> ((g - b) / d + (if (g < b) 6 else 0))
            g -> ((b - r) / d + 2)
            else -> ((r - g) / d + 4)
        } * 60.0
        return doubleArrayOf(h, s, l)
    }

    fun fromHsl(h: Double, s: Double, l: Double): Long {
        val c = (1 - abs(2 * l - 1)) * s
        val hp = (h % 360.0) / 60.0
        val x = c * (1 - abs(hp % 2 - 1))
        val (r1, g1, b1) = when {
            hp < 1 -> Triple(c, x, 0.0)
            hp < 2 -> Triple(x, c, 0.0)
            hp < 3 -> Triple(0.0, c, x)
            hp < 4 -> Triple(0.0, x, c)
            hp < 5 -> Triple(x, 0.0, c)
            else -> Triple(c, 0.0, x)
        }
        val m = l - c / 2
        fun ch(v: Double) = ((v + m) * 255).toInt().coerceIn(0, 255).toLong()
        return (0xFFL shl 24) or (ch(r1) shl 16) or (ch(g1) shl 8) or ch(b1)
    }
}

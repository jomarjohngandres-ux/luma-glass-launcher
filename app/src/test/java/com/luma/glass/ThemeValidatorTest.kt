package com.luma.glass

import com.luma.glass.theme.*
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ThemeValidatorTest {
    private val good = """{"schemaVersion":1,"id":"midnight-blue-glass","name":"Midnight","license":"CC0-1.0",
      "palette":{"background":"#080A10","surface":"#171B25","accent":"#79A9FF","text":"#F5F7FC","secondaryText":"#A8B0C0"},
      "glass":{"opacity":0.68,"blurRadiusDp":22,"cornerRadiusDp":26}}"""

    private fun zip(vararg files: Pair<String, String>): ByteArrayInputStream {
        val b = ByteArrayOutputStream()
        ZipOutputStream(b).use { z -> files.forEach { (n, c) -> z.putNextEntry(ZipEntry(n)); z.write(c.toByteArray()); z.closeEntry() } }
        return ByteArrayInputStream(b.toByteArray())
    }

    @Test fun accepts_valid() = assertTrue(ThemeValidator.validateZip(zip("manifest.json" to good)) is ThemeResult.Ok)
    @Test fun rejects_traversal() = assertTrue(ThemeValidator.validateZip(zip("manifest.json" to good, "../evil.json" to "{}")) is ThemeResult.Rejected)
    @Test fun rejects_apk() = assertTrue(ThemeValidator.validateZip(zip("manifest.json" to good, "app.apk" to "x")) is ThemeResult.Rejected)
    @Test fun rejects_script() = assertTrue(ThemeValidator.validateZip(zip("manifest.json" to good, "run.sh" to "x")) is ThemeResult.Rejected)
    @Test fun rejects_missing_manifest() = assertTrue(ThemeValidator.validateZip(zip("a.png" to "x")) is ThemeResult.Rejected)
    @Test fun rejects_bad_color() = assertTrue(ThemeValidator.validateManifest(good.replace("#79A9FF", "blue")) is ThemeResult.Rejected)
}

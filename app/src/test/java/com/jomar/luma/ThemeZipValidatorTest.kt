package com.jomar.luma

import com.jomar.luma.theme.ThemeImportResult
import com.jomar.luma.theme.ThemeZipValidator
import com.jomar.luma.theme.ZipLimits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ThemeZipValidatorTest {
    private val manifest = """{"schemaVersion":1,"id":"t","name":"T","palette":{"accent":"#79A9FF"},"assets":{"wallpaper":"wallpaper/home.png"}}"""
    private val png = byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0)

    private fun zip(vararg entries: Pair<String, ByteArray>): ByteArrayInputStream {
        val bos = ByteArrayOutputStream()
        ZipOutputStream(bos).use { z ->
            for ((name, data) in entries) { z.putNextEntry(ZipEntry(name)); z.write(data); z.closeEntry() }
        }
        return ByteArrayInputStream(bos.toByteArray())
    }

    private fun rejected(r: ThemeImportResult): List<String> {
        assertTrue("expected rejection, got $r", r is ThemeImportResult.Rejected)
        return (r as ThemeImportResult.Rejected).reasons
    }

    @Test fun acceptsValidTheme() {
        val r = ThemeZipValidator.validate(zip("manifest.json" to manifest.toByteArray(), "wallpaper/home.png" to png, "LICENSE.txt" to "CC0".toByteArray()))
        assertTrue(r is ThemeImportResult.Ok)
        assertEquals("t", (r as ThemeImportResult.Ok).pkg.manifest.id)
    }

    @Test fun rejectsApk() {
        rejected(ThemeZipValidator.validate(zip("manifest.json" to manifest.toByteArray(), "wallpaper/home.png" to png, "evil.apk" to byteArrayOf(1, 2))))
    }

    @Test fun rejectsScriptsAndDex() {
        rejected(ThemeZipValidator.validate(zip("manifest.json" to manifest.toByteArray(), "run.sh" to "rm -rf /".toByteArray())))
        rejected(ThemeZipValidator.validate(zip("manifest.json" to manifest.toByteArray(), "classes.dex" to byteArrayOf(1))))
        rejected(ThemeZipValidator.validate(zip("manifest.json" to manifest.toByteArray(), "x.js" to byteArrayOf(1))))
    }

    @Test fun rejectsPathTraversal() {
        rejected(ThemeZipValidator.validate(zip("../../evil.png" to png, "manifest.json" to manifest.toByteArray())))
        rejected(ThemeZipValidator.validate(zip("/abs/evil.png" to png, "manifest.json" to manifest.toByteArray())))
    }

    @Test fun rejectsMissingManifest() {
        assertTrue(rejected(ThemeZipValidator.validate(zip("wallpaper/home.png" to png))).first().contains("manifest.json"))
    }

    @Test fun rejectsMissingReferencedAsset() {
        assertTrue(rejected(ThemeZipValidator.validate(zip("manifest.json" to manifest.toByteArray()))).first().contains("missing"))
    }

    @Test fun rejectsFakeImage() {
        rejected(ThemeZipValidator.validate(zip("manifest.json" to manifest.toByteArray(), "wallpaper/home.png" to "#!/bin/sh".toByteArray())))
    }

    @Test fun rejectsExtraJson() {
        rejected(ThemeZipValidator.validate(zip("manifest.json" to manifest.toByteArray(), "wallpaper/home.png" to png, "other.json" to "{}".toByteArray())))
    }

    @Test fun rejectsZipBomb() {
        val big = ByteArray(2 * 1024 * 1024) // compresses to almost nothing
        val r = ThemeZipValidator.validate(
            zip("manifest.json" to manifest.toByteArray(), "wallpaper/home.png" to png, "a.txt" to big, "b.txt" to big),
            ZipLimits(maxEntries = 64, maxEntryBytes = 8L * 1024 * 1024, maxTotalBytes = 3L * 1024 * 1024),
        )
        assertTrue(rejected(r).first().contains("too large"))
    }

    @Test fun rejectsTooManyEntries() {
        val entries = (1..10).map { "f$it.txt" to "x".toByteArray() }.toTypedArray()
        rejected(ThemeZipValidator.validate(zip(*entries), ZipLimits(maxEntries = 5)))
    }

    @Test fun rejectsNonZip() {
        rejected(ThemeZipValidator.validate(ByteArrayInputStream("hello, not a zip".toByteArray())))
    }

    @Test fun rejectsBadManifestInsideZip() {
        rejected(ThemeZipValidator.validate(zip("manifest.json" to "{\"schemaVersion\":9}".toByteArray())))
    }
}

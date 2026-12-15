package com.jomar.luma.theme

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipException
import java.util.zip.ZipInputStream

data class ZipLimits(
    val maxEntries: Int = 64,
    val maxEntryBytes: Long = 8L * 1024 * 1024,
    val maxTotalBytes: Long = 24L * 1024 * 1024,
)

class ThemePackage(val manifest: ThemeManifest, val files: Map<String, ByteArray>) {
    val totalBytes: Long get() = files.values.sumOf { it.size.toLong() }
}

sealed class ThemeImportResult {
    data class Ok(val pkg: ThemePackage) : ThemeImportResult()
    data class Rejected(val reasons: List<String>) : ThemeImportResult()
}

/**
 * Reads a theme ZIP fully in memory and checks it is data-only.
 * Rejects code/APKs/scripts, unsafe paths (path traversal, absolute, drive letters),
 * duplicate entries, fake images, and archives that unpack too large (zip bombs: bytes are
 * counted as they are actually inflated, never trusted from the header).
 * Nothing is ever written to disk here, so symlink entries cannot escape; they are just bytes.
 */
object ThemeZipValidator {
    val ALLOWED_EXT = setOf("json", "png", "jpg", "jpeg", "webp", "txt", "md")

    private fun reject(msg: String) = ThemeImportResult.Rejected(listOf(msg))

    fun validate(input: InputStream, limits: ZipLimits = ZipLimits()): ThemeImportResult {
        val files = LinkedHashMap<String, ByteArray>()
        var total = 0L
        var count = 0
        try {
            ZipInputStream(input).use { zip ->
                val chunk = ByteArray(16 * 1024)
                while (true) {
                    val e = zip.nextEntry ?: break
                    count++
                    if (count > limits.maxEntries) return reject("Too many files in the archive (max ${limits.maxEntries})")
                    val name = e.name
                    if (!PathSafety.isSafeRelativePath(name)) return reject("Unsafe path in archive: '${name.take(80)}'")
                    if (e.isDirectory) continue
                    val ext = PathSafety.extension(name)
                    if (ext !in ALLOWED_EXT) return reject("File type not allowed: '${name.take(80)}'. Themes are data-only (images + manifest).")
                    if (ext == "json" && name != "manifest.json") return reject("Only manifest.json may be JSON")
                    if (files.containsKey(name)) return reject("Duplicate entry '$name'")
                    val buf = ByteArrayOutputStream()
                    var entryBytes = 0L
                    while (true) {
                        val n = zip.read(chunk)
                        if (n < 0) break
                        entryBytes += n
                        total += n
                        if (entryBytes > limits.maxEntryBytes) return reject("'$name' is too large")
                        if (total > limits.maxTotalBytes) return reject("Archive is too large when unpacked (max ${limits.maxTotalBytes / (1024 * 1024)} MB)")
                        buf.write(chunk, 0, n)
                    }
                    val bytes = buf.toByteArray()
                    if (ext in ThemeManifestParser.IMAGE_EXT && !looksLikeImage(ext, bytes)) return reject("'$name' is not a real $ext image")
                    files[name] = bytes
                }
            }
        } catch (e: ZipException) {
            return reject("Not a valid or safe ZIP file")
        } catch (e: IllegalArgumentException) {
            return reject("Archive has invalid file names")
        } catch (e: IOException) {
            return reject("Could not read the archive")
        }
        if (count == 0) return reject("Archive is empty or not a ZIP file")
        val manifestBytes = files["manifest.json"] ?: return reject("manifest.json is missing at the archive root")
        return when (val r = ThemeManifestParser.parse(String(manifestBytes, Charsets.UTF_8))) {
            is ManifestResult.Invalid -> ThemeImportResult.Rejected(r.errors)
            is ManifestResult.Valid -> {
                val m = r.manifest
                val missing = listOfNotNull(m.previewPath, m.wallpaperPath).filter { it !in files }
                if (missing.isNotEmpty()) ThemeImportResult.Rejected(missing.map { "Referenced asset missing: $it" })
                else ThemeImportResult.Ok(ThemePackage(m, files))
            }
        }
    }

    fun looksLikeImage(ext: String, b: ByteArray): Boolean = when (ext) {
        "png" -> b.size > 8 && b[0] == 0x89.toByte() && b[1] == 'P'.code.toByte() && b[2] == 'N'.code.toByte() && b[3] == 'G'.code.toByte()
        "jpg", "jpeg" -> b.size > 3 && b[0] == 0xFF.toByte() && b[1] == 0xD8.toByte() && b[2] == 0xFF.toByte()
        "webp" -> b.size > 12 && String(b, 0, 4, Charsets.US_ASCII) == "RIFF" && String(b, 8, 4, Charsets.US_ASCII) == "WEBP"
        else -> false
    }
}

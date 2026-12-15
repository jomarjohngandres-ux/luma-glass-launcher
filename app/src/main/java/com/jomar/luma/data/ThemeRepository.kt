package com.jomar.luma.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import com.jomar.luma.theme.ManifestResult
import com.jomar.luma.theme.ThemeGlass
import com.jomar.luma.theme.ThemeImportResult
import com.jomar.luma.theme.ThemeManifest
import com.jomar.luma.theme.ThemeManifestParser
import com.jomar.luma.theme.ThemeManifestWriter
import com.jomar.luma.theme.ThemePackage
import com.jomar.luma.theme.ThemePalette
import com.jomar.luma.theme.ThemeZipValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class InstalledTheme(val manifest: ThemeManifest, val builtIn: Boolean, val dir: File?)

class ThemeRepository(private val context: Context) {
    private val root = File(context.filesDir, "themes").apply { mkdirs() }

    suspend fun list(): List<InstalledTheme> = withContext(Dispatchers.IO) {
        val builtIn = (context.assets.list("themes") ?: emptyArray()).filter { it.endsWith(".json") }.mapNotNull { f ->
            val json = context.assets.open("themes/$f").bufferedReader().use { it.readText() }
            (ThemeManifestParser.parse(json) as? ManifestResult.Valid)?.let { InstalledTheme(it.manifest, true, null) }
        }
        val imported = (root.listFiles() ?: emptyArray()).filter { it.isDirectory }.mapNotNull { dir ->
            val mf = File(dir, "manifest.json")
            if (!mf.exists()) return@mapNotNull null
            (ThemeManifestParser.parse(mf.readText()) as? ManifestResult.Valid)?.let { InstalledTheme(it.manifest, false, dir) }
        }
        builtIn + imported.sortedBy { it.manifest.name.lowercase() }
    }

    /** Validates a picked ZIP. Image sizes are checked too (max 4096 px a side). */
    suspend fun validate(uri: Uri): ThemeImportResult = withContext(Dispatchers.IO) {
        val result = try {
            context.contentResolver.openInputStream(uri)?.use { ThemeZipValidator.validate(it) }
                ?: ThemeImportResult.Rejected(listOf("Could not open the file"))
        } catch (e: Exception) {
            ThemeImportResult.Rejected(listOf("Could not open the file"))
        }
        if (result is ThemeImportResult.Ok) {
            for ((name, bytes) in result.pkg.files) {
                if (ThemeManifestParser.IMAGE_EXT.none { name.lowercase().endsWith(".$it") }) continue
                val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
                if (o.outWidth <= 0 || o.outHeight <= 0) return@withContext ThemeImportResult.Rejected(listOf("'$name' could not be read as an image"))
                if (o.outWidth > 4096 || o.outHeight > 4096) return@withContext ThemeImportResult.Rejected(listOf("'$name' is larger than 4096 px"))
            }
        }
        result
    }

    /** Saves only the manifest and the images it references. */
    suspend fun install(pkg: ThemePackage): InstalledTheme = withContext(Dispatchers.IO) {
        val m = pkg.manifest
        val dir = File(root, m.id)
        dir.deleteRecursively()
        dir.mkdirs()
        val base = dir.canonicalPath + File.separator
        File(dir, "manifest.json").writeText(ThemeManifestWriter.toJson(m))
        for (path in listOfNotNull(m.previewPath, m.wallpaperPath)) {
            val out = File(dir, path)
            require(out.canonicalPath.startsWith(base)) { "unsafe path" }
            out.parentFile?.mkdirs()
            out.writeBytes(pkg.files.getValue(path))
        }
        InstalledTheme(m, false, dir)
    }

    fun wallpaperBytes(t: InstalledTheme): ByteArray? {
        val p = t.manifest.wallpaperPath ?: return null
        val dir = t.dir ?: return null
        val f = File(dir, p)
        return if (f.exists()) f.readBytes() else null
    }

    fun delete(t: InstalledTheme) {
        if (!t.builtIn) t.dir?.deleteRecursively()
    }

    suspend fun export(uri: Uri, s: LauncherSettings, wallpaper: File?): Boolean = withContext(Dispatchers.IO) {
        try {
            val hasWp = wallpaper != null && wallpaper.exists()
            val m = ThemeManifest(
                schemaVersion = 1, id = "my-luma-theme", name = "My Luma Theme", author = "Luma Glass user",
                license = "CC0-1.0", description = "Exported from Luma Glass Launcher",
                palette = ThemePalette(0xFF080A10, 0xFF171B25, s.accentArgb, 0xFFF5F7FC, 0xFFA8B0C0),
                glass = ThemeGlass(s.glassOpacity, 22, s.cornerRadius),
                previewPath = null, wallpaperPath = if (hasWp) "wallpaper/home.jpg" else null,
            )
            context.contentResolver.openOutputStream(uri)?.use { os ->
                ZipOutputStream(os).use { zip ->
                    zip.putNextEntry(ZipEntry("manifest.json"))
                    zip.write(ThemeManifestWriter.toJson(m).toByteArray())
                    zip.closeEntry()
                    if (hasWp) {
                        zip.putNextEntry(ZipEntry("wallpaper/home.jpg"))
                        zip.write(wallpaper!!.readBytes())
                        zip.closeEntry()
                    }
                }
            } ?: return@withContext false
            true
        } catch (e: Exception) {
            false
        }
    }
}

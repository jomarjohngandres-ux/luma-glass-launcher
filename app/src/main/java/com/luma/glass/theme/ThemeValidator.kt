package com.luma.glass.theme

import org.json.JSONObject
import java.io.InputStream
import java.util.zip.ZipInputStream

data class ThemeManifest(
    val id: String, val name: String, val author: String, val license: String,
    val accent: String, val opacity: Double, val blurDp: Int, val cornerDp: Int,
)

sealed interface ThemeResult {
    data class Ok(val manifest: ThemeManifest) : ThemeResult
    data class Rejected(val reason: String) : ThemeResult
}

/** Themes are data-only: manifest.json + png/jpg/webp. Everything else is rejected. */
object ThemeValidator {
    const val MAX_ENTRIES = 50
    const val MAX_TOTAL_BYTES = 20L * 1024 * 1024
    const val MAX_MANIFEST_BYTES = 64 * 1024
    private val allowedExt = setOf("json", "png", "jpg", "jpeg", "webp", "txt")
    private val hex = Regex("^#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?$")
    private val idRe = Regex("^[a-z0-9][a-z0-9-]{1,63}$")

    fun isSafeName(name: String): Boolean {
        if (name.isEmpty() || name.startsWith("/") || name.startsWith("\\")) return false
        if (name.contains("..") || name.contains("\\") || name.contains(":")) return false
        if (name.contains('\u0000')) return false
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in allowedExt || name.endsWith("/")
    }

    fun validateManifest(json: String): ThemeResult {
        val o = try { JSONObject(json) } catch (e: Exception) { return ThemeResult.Rejected("manifest.json is not valid JSON") }
        if (o.optInt("schemaVersion", -1) != 1) return ThemeResult.Rejected("Unsupported schemaVersion")
        val id = o.optString("id"); if (!idRe.matches(id)) return ThemeResult.Rejected("Invalid id")
        val name = o.optString("name"); if (name.isBlank() || name.length > 60) return ThemeResult.Rejected("Invalid name")
        val license = o.optString("license"); if (license.isBlank()) return ThemeResult.Rejected("License is required")
        val pal = o.optJSONObject("palette") ?: return ThemeResult.Rejected("Missing palette")
        for (k in listOf("background", "surface", "accent", "text", "secondaryText")) {
            if (!hex.matches(pal.optString(k))) return ThemeResult.Rejected("Bad palette color: $k")
        }
        val g = o.optJSONObject("glass") ?: return ThemeResult.Rejected("Missing glass block")
        val op = g.optDouble("opacity", -1.0); if (op !in 0.2..1.0) return ThemeResult.Rejected("opacity out of range")
        val blur = g.optInt("blurRadiusDp", -1); if (blur !in 0..40) return ThemeResult.Rejected("blur out of range")
        val corner = g.optInt("cornerRadiusDp", -1); if (corner !in 8..40) return ThemeResult.Rejected("corner out of range")
        return ThemeResult.Ok(ThemeManifest(id, name, o.optString("author", "Unknown"), license, pal.getString("accent"), op, blur, corner))
    }

    fun validateZip(input: InputStream): ThemeResult {
        var entries = 0; var total = 0L; var manifest: String? = null
        ZipInputStream(input).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                if (++entries > MAX_ENTRIES) return ThemeResult.Rejected("Too many files")
                if (!isSafeName(e.name)) return ThemeResult.Rejected("Unsafe or disallowed file: ${e.name}")
                if (e.isDirectory) continue
                val buf = ByteArray(8192); val sink = java.io.ByteArrayOutputStream()
                while (true) {
                    val n = zip.read(buf); if (n < 0) break
                    total += n
                    if (total > MAX_TOTAL_BYTES) return ThemeResult.Rejected("Archive too large when unpacked")
                    if (e.name == "manifest.json") {
                        if (sink.size() + n > MAX_MANIFEST_BYTES) return ThemeResult.Rejected("manifest.json too large")
                        sink.write(buf, 0, n)
                    }
                }
                if (e.name == "manifest.json") manifest = sink.toString(Charsets.UTF_8.name())
            }
        }
        return manifest?.let { validateManifest(it) } ?: ThemeResult.Rejected("manifest.json not found")
    }
}

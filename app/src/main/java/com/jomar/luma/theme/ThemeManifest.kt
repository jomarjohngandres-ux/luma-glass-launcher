package com.jomar.luma.theme

import com.jomar.luma.core.ColorHex
import com.jomar.luma.core.JsonLite
import com.jomar.luma.core.JsonParseException

data class ThemePalette(
    val background: Long,
    val surface: Long,
    val accent: Long,
    val text: Long,
    val secondaryText: Long,
)

data class ThemeGlass(val opacity: Float, val blurRadiusDp: Int, val cornerRadiusDp: Int)

data class ThemeManifest(
    val schemaVersion: Int,
    val id: String,
    val name: String,
    val author: String,
    val license: String,
    val description: String,
    val palette: ThemePalette,
    val glass: ThemeGlass,
    val previewPath: String?,
    val wallpaperPath: String?,
)

sealed class ManifestResult {
    data class Valid(val manifest: ThemeManifest) : ManifestResult()
    data class Invalid(val errors: List<String>) : ManifestResult()
}

/** Strict, data-only theme manifest parser (schemaVersion 1). Unknown keys are rejected. */
object ThemeManifestParser {
    const val SCHEMA_VERSION = 1
    const val MAX_MANIFEST_CHARS = 64 * 1024

    private val TOP_KEYS = setOf("schemaVersion", "id", "name", "author", "license", "description", "palette", "glass", "assets")
    private val PALETTE_KEYS = setOf("background", "surface", "accent", "text", "secondaryText")
    private val GLASS_KEYS = setOf("opacity", "blurRadiusDp", "cornerRadiusDp")
    private val ASSET_KEYS = setOf("preview", "wallpaper")
    private val ID_RE = Regex("^[a-z0-9][a-z0-9-]{0,63}$")
    val IMAGE_EXT = setOf("png", "jpg", "jpeg", "webp")

    val DEFAULT_PALETTE = ThemePalette(0xFF080A10, 0xFF171B25, 0xFF79A9FF, 0xFFF5F7FC, 0xFFA8B0C0)
    val DEFAULT_GLASS = ThemeGlass(0.68f, 22, 26)

    fun parse(json: String): ManifestResult {
        if (json.length > MAX_MANIFEST_CHARS) return ManifestResult.Invalid(listOf("manifest.json is too large"))
        val root = try {
            JsonLite.parse(json)
        } catch (e: JsonParseException) {
            return ManifestResult.Invalid(listOf("manifest.json is not valid JSON: ${e.message}"))
        }
        if (root !is Map<*, *>) return ManifestResult.Invalid(listOf("manifest.json must be a JSON object"))
        val errors = mutableListOf<String>()

        root.keys.filter { it !in TOP_KEYS }.forEach { errors += "Unknown key '$it'" }

        val schema = (root["schemaVersion"] as? Double)
        if (schema == null || schema != SCHEMA_VERSION.toDouble()) errors += "schemaVersion must be $SCHEMA_VERSION"

        val id = root["id"] as? String
        if (id == null || !ID_RE.matches(id)) errors += "id must use lowercase letters, digits or '-' (max 64)"

        val name = (root["name"] as? String)?.trim()
        if (name.isNullOrEmpty() || name.length > 60 || name.any { it < ' ' }) errors += "name is required (max 60 characters)"

        val author = optText(root, "author", 60, errors)
        val license = optText(root, "license", 40, errors)
        val description = optText(root, "description", 280, errors)

        val palette = parsePalette(root["palette"], errors)
        val glass = parseGlass(root["glass"], errors)

        var preview: String? = null
        var wallpaper: String? = null
        val assets = root["assets"]
        if (assets != null) {
            if (assets !is Map<*, *>) {
                errors += "assets must be an object"
            } else {
                assets.keys.filter { it !in ASSET_KEYS }.forEach { errors += "Unknown asset key '$it'" }
                preview = assetPath(assets["preview"], "preview", errors)
                wallpaper = assetPath(assets["wallpaper"], "wallpaper", errors)
            }
        }

        if (errors.isNotEmpty() || palette == null || glass == null) return ManifestResult.Invalid(errors)
        return ManifestResult.Valid(
            ThemeManifest(SCHEMA_VERSION, id!!, name!!, author, license, description, palette, glass, preview, wallpaper)
        )
    }

    private fun optText(root: Map<*, *>, key: String, max: Int, errors: MutableList<String>): String {
        val v = root[key] ?: return ""
        if (v !is String || v.length > max || v.any { it < ' ' && it != '\n' }) {
            errors += "$key must be text (max $max characters)"
            return ""
        }
        return v.trim()
    }

    private fun parsePalette(v: Any?, errors: MutableList<String>): ThemePalette? {
        if (v !is Map<*, *>) {
            errors += "palette is required"
            return null
        }
        v.keys.filter { it !in PALETTE_KEYS }.forEach { errors += "Unknown palette key '$it'" }
        fun color(key: String, def: Long, required: Boolean = false): Long {
            val raw = v[key]
            if (raw == null) {
                if (required) errors += "palette.$key is required"
                return def
            }
            val c = ColorHex.parse(raw as? String)
            if (c == null) errors += "palette.$key must be a color like #79A9FF"
            return c ?: def
        }
        val d = DEFAULT_PALETTE
        return ThemePalette(
            background = color("background", d.background),
            surface = color("surface", d.surface),
            accent = color("accent", d.accent, required = true),
            text = color("text", d.text),
            secondaryText = color("secondaryText", d.secondaryText),
        )
    }

    private fun parseGlass(v: Any?, errors: MutableList<String>): ThemeGlass? {
        if (v == null) return DEFAULT_GLASS
        if (v !is Map<*, *>) {
            errors += "glass must be an object"
            return null
        }
        v.keys.filter { it !in GLASS_KEYS }.forEach { errors += "Unknown glass key '$it'" }
        fun num(key: String, def: Double, min: Double, max: Double): Double {
            val raw = v[key] ?: return def
            val d = raw as? Double
            if (d == null || d < min || d > max) {
                errors += "glass.$key must be a number from $min to $max"
                return def
            }
            return d
        }
        val d = DEFAULT_GLASS
        return ThemeGlass(
            opacity = num("opacity", d.opacity.toDouble(), 0.2, 1.0).toFloat(),
            blurRadiusDp = num("blurRadiusDp", d.blurRadiusDp.toDouble(), 0.0, 40.0).toInt(),
            cornerRadiusDp = num("cornerRadiusDp", d.cornerRadiusDp.toDouble(), 0.0, 48.0).toInt(),
        )
    }

    private fun assetPath(v: Any?, key: String, errors: MutableList<String>): String? {
        if (v == null) return null
        if (v !is String || !PathSafety.isSafeRelativePath(v) || v.endsWith("/")) {
            errors += "assets.$key must be a safe relative path"
            return null
        }
        if (PathSafety.extension(v) !in IMAGE_EXT) {
            errors += "assets.$key must be a PNG, JPG or WEBP image"
            return null
        }
        return v
    }
}

object ThemeManifestWriter {
    fun toJson(m: ThemeManifest): String {
        val q = JsonLite::quote
        fun c(v: Long) = q(com.jomar.luma.core.ColorHex.format(v))
        val assets = buildList {
            m.previewPath?.let { add("\"preview\": ${q(it)}") }
            m.wallpaperPath?.let { add("\"wallpaper\": ${q(it)}") }
        }
        return buildString {
            append("{\n")
            append("  \"schemaVersion\": ${m.schemaVersion},\n")
            append("  \"id\": ${q(m.id)},\n")
            append("  \"name\": ${q(m.name)},\n")
            append("  \"author\": ${q(m.author)},\n")
            append("  \"license\": ${q(m.license)},\n")
            append("  \"description\": ${q(m.description)},\n")
            append("  \"palette\": {\n")
            append("    \"background\": ${c(m.palette.background)},\n")
            append("    \"surface\": ${c(m.palette.surface)},\n")
            append("    \"accent\": ${c(m.palette.accent)},\n")
            append("    \"text\": ${c(m.palette.text)},\n")
            append("    \"secondaryText\": ${c(m.palette.secondaryText)}\n")
            append("  },\n")
            append("  \"glass\": {\n")
            append("    \"opacity\": ${"%.2f".format(java.util.Locale.US, m.glass.opacity)},\n")
            append("    \"blurRadiusDp\": ${m.glass.blurRadiusDp},\n")
            append("    \"cornerRadiusDp\": ${m.glass.cornerRadiusDp}\n")
            append("  }")
            if (assets.isNotEmpty()) append(",\n  \"assets\": { ${assets.joinToString(", ")} }")
            append("\n}\n")
        }
    }
}

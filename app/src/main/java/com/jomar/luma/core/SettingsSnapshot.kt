package com.jomar.luma.core

/** The look settings a theme changes, saved so "Revert" can restore them. */
data class SettingsSnapshot(
    val accentArgb: Long,
    val glassOpacity: Float,
    val cornerRadius: Int,
    val customWallpaper: Boolean,
    val preset: WallpaperPreset,
    val themeId: String?,
) {
    fun encode(): String = listOf(
        accentArgb.toString(), glassOpacity.toString(), cornerRadius.toString(),
        customWallpaper.toString(), preset.name, themeId ?: "",
    ).joinToString(";")

    companion object {
        fun decode(s: String?): SettingsSnapshot? {
            if (s.isNullOrBlank()) return null
            val p = s.split(';')
            if (p.size != 6) return null
            return try {
                SettingsSnapshot(
                    accentArgb = p[0].toLong(),
                    glassOpacity = p[1].toFloat(),
                    cornerRadius = p[2].toInt(),
                    customWallpaper = p[3].toBooleanStrict(),
                    preset = WallpaperPreset.valueOf(p[4]),
                    themeId = p[5].ifBlank { null },
                )
            } catch (e: Exception) {
                null
            }
        }
    }
}

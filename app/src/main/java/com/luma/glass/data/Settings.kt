package com.luma.glass.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.store by preferencesDataStore("luma_settings")

data class LumaSettings(
    val accent: Int = 0xFF79A9FF.toInt(),
    val opacity: Float = 0.68f,
    val cornerDp: Int = 26,
    val iconDp: Int = 56,
    val showLabels: Boolean = true,
    val perfMode: String = "Auto", // Auto | Smooth | Battery Saver
)

class SettingsRepo(private val ctx: Context) {
    private object K {
        val accent = intPreferencesKey("accent")
        val opacity = floatPreferencesKey("opacity")
        val corner = intPreferencesKey("corner")
        val icon = intPreferencesKey("icon")
        val labels = booleanPreferencesKey("labels")
        val perf = stringPreferencesKey("perf")
    }

    val flow: Flow<LumaSettings> = ctx.store.data.map { p ->
        val d = LumaSettings()
        LumaSettings(
            accent = p[K.accent] ?: d.accent,
            opacity = p[K.opacity] ?: d.opacity,
            cornerDp = p[K.corner] ?: d.cornerDp,
            iconDp = p[K.icon] ?: d.iconDp,
            showLabels = p[K.labels] ?: d.showLabels,
            perfMode = p[K.perf] ?: d.perfMode,
        )
    }

    suspend fun update(change: (LumaSettings) -> LumaSettings) {
        ctx.store.edit { p ->
            val n = change(
                LumaSettings(
                    p[K.accent] ?: LumaSettings().accent, p[K.opacity] ?: LumaSettings().opacity,
                    p[K.corner] ?: LumaSettings().cornerDp, p[K.icon] ?: LumaSettings().iconDp,
                    p[K.labels] ?: true, p[K.perf] ?: "Auto",
                )
            )
            p[K.accent] = n.accent; p[K.opacity] = n.opacity.coerceIn(0.2f, 1f)
            p[K.corner] = n.cornerDp.coerceIn(8, 40); p[K.icon] = n.iconDp.coerceIn(40, 80)
            p[K.labels] = n.showLabels; p[K.perf] = n.perfMode
        }
    }

    suspend fun reset() { ctx.store.edit { it.clear() } }
}

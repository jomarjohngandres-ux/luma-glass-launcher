package com.jomar.luma.data

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.provider.MediaStore
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

enum class AppCategory(val title: String) { SOCIAL("Social"), PRODUCTIVITY("Productivity"), GAMES("Games"), ENTERTAINMENT("Entertainment"), UTILITIES("Utilities") }

@Immutable
data class AppEntry(
    val key: String,
    val label: String,
    val packageName: String,
    val className: String,
    val category: AppCategory,
    val icon: ImageBitmap,
    /** true when [icon] is a full-bleed adaptive icon that the UI clips to the chosen shape. */
    val fullBleed: Boolean = false,
)

class AppRepository(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val iconPx = (context.resources.displayMetrics.density * 64).toInt().coerceIn(96, 192)
    private val iconCache = ConcurrentHashMap<String, Pair<ImageBitmap, Boolean>>()

    /**
     * Adaptive icons are drawn unmasked (background + foreground, visible 72/108 area) so Luma can apply
     * one consistent shape. Legacy icons are kept as they are and sit on a glass tile.
     */
    private fun renderIcon(d: android.graphics.drawable.Drawable): Pair<ImageBitmap, Boolean> {
        if (Build.VERSION.SDK_INT >= 26 && d is android.graphics.drawable.AdaptiveIconDrawable) {
            val bmp = android.graphics.Bitmap.createBitmap(iconPx, iconPx, android.graphics.Bitmap.Config.ARGB_8888)
            val c = android.graphics.Canvas(bmp)
            val inset = iconPx / 4
            listOfNotNull(d.background, d.foreground).forEach { layer ->
                layer.setBounds(-inset, -inset, iconPx + inset, iconPx + inset)
                layer.draw(c)
            }
            return bmp.asImageBitmap() to true
        }
        return d.toBitmap(iconPx, iconPx).asImageBitmap() to false
    }

    @Suppress("DEPRECATION")
    private fun query(intent: Intent): List<ResolveInfo> =
        if (Build.VERSION.SDK_INT >= 33) pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        else pm.queryIntentActivities(intent, 0)

    suspend fun loadApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val infos = query(intent).filter { it.activityInfo.packageName != context.packageName }
        coroutineScope {
            infos.chunked(8).map { chunk ->
                async(Dispatchers.Default) {
                    chunk.mapNotNull { ri ->
                        try {
                            val ai = ri.activityInfo
                            val key = "${ai.packageName}/${ai.name}"
                            val icon = iconCache.getOrPut(key) { renderIcon(ri.loadIcon(pm)) }
                            AppEntry(key, ri.loadLabel(pm).toString().trim(), ai.packageName, ai.name, categorize(ai.applicationInfo), icon.first, icon.second)
                        } catch (e: Exception) {
                            null
                        }
                    }
                }
            }.awaitAll().flatten()
        }.distinctBy { it.key }.sortedBy { it.label.lowercase() }
    }

    fun invalidate(packageName: String?) {
        if (packageName == null) iconCache.clear() else iconCache.keys.removeAll { it.startsWith("$packageName/") }
    }

    fun launch(app: AppEntry): Boolean {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(app.packageName, app.className))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return try {
            context.startActivity(i); true
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: SecurityException) {
            false
        }
    }

    private fun categorize(ai: ApplicationInfo): AppCategory {
        when (ai.category) {
            ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
            ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
            ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_IMAGE, ApplicationInfo.CATEGORY_NEWS -> return AppCategory.ENTERTAINMENT
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
            ApplicationInfo.CATEGORY_MAPS -> return AppCategory.UTILITIES
        }
        return categorizeByPackage(ai.packageName)
    }

    // ---------- Default layout ----------

    private fun resolvePackage(intent: Intent): String? = try {
        pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName?.takeIf { it != "android" }
    } catch (e: Exception) {
        null
    }

    fun defaultDock(apps: List<AppEntry>): List<String> {
        val wanted = listOfNotNull(
            resolvePackage(Intent(Intent.ACTION_DIAL)),
            resolvePackage(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING)),
            resolvePackage(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)),
            resolvePackage(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)),
        )
        val picked = wanted.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg }?.key }.distinct().toMutableList()
        for (a in apps) {
            if (picked.size >= 4) break
            if (a.key !in picked) picked += a.key
        }
        return picked.take(4)
    }

    fun defaultHome(apps: List<AppEntry>, dock: List<String>): List<String> {
        val preferred = listOf(
            "com.google.android.youtube", "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.instagram.android",
            "com.android.vending", "com.android.settings", "com.google.android.apps.photos", "com.android.chrome",
            "com.google.android.apps.nbu.files", "com.google.android.gm", "com.facebook.katana", "com.facebook.orca",
            "com.mobile.legends", "com.spotify.music", "com.discord",
        )
        val picked = preferred.mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg && it.key !in dock }?.key }.toMutableList()
        for (a in apps) {
            if (picked.size >= 16) break
            if (a.key !in picked && a.key !in dock) picked += a.key
        }
        return picked
    }
}

/** Fallback when an app declares no category. Public and pure so it is unit tested. */
fun categorizeByPackage(packageName: String): AppCategory {
    val p = packageName.lowercase()
    return when {
        listOf("facebook.katana", "facebook.lite", "messenger", "facebook.orca", "instagram", "musically", "tiktok", "trill", "twitter", "discord", "telegram", "whatsapp", "viber", "snapchat", "reddit", "threads", "linkedin", "pinterest", "zhiliaoapp").any { it in p } -> AppCategory.SOCIAL
        listOf("game", "mobile.legends", "moonton", "roblox", "supercell", "mihoyo", "garena", "tencent.ig", "pubg", "activision", "riotgames").any { it in p } -> AppCategory.GAMES
        listOf("youtube", "netflix", "spotify", "music", "video", "crunchyroll", "viu", "iwant", "bandlab", "suno", "twitch", "player", "podcast", "anime").any { it in p } -> AppCategory.ENTERTAINMENT
        listOf("docs", "sheets", "slides", "office", "word", "excel", "powerpoint", "gm", "mail", "outlook", "calendar", "drive", "notes", "keep", "classroom", "meet", "zoom", "teams", "notion", "canva", "chatgpt", "gemini", "translate", "dictionary").any { it in p } -> AppCategory.PRODUCTIVITY
        else -> AppCategory.UTILITIES
    }
}

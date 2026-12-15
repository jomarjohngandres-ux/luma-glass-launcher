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

enum class AppCategory(val title: String) { GAMES("Games"), SOCIAL("Social"), TOOLS("Tools"), MEDIA("Media") }

@Immutable
data class AppEntry(
    val key: String,
    val label: String,
    val packageName: String,
    val className: String,
    val category: AppCategory,
    val icon: ImageBitmap,
)

class AppRepository(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val iconPx = (context.resources.displayMetrics.density * 64).toInt().coerceIn(96, 192)
    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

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
                            val icon = iconCache.getOrPut(key) { ri.loadIcon(pm).toBitmap(iconPx, iconPx).asImageBitmap() }
                            AppEntry(key, ri.loadLabel(pm).toString().trim(), ai.packageName, ai.name, categorize(ai.applicationInfo), icon)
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
            ApplicationInfo.CATEGORY_SOCIAL, ApplicationInfo.CATEGORY_NEWS -> return AppCategory.SOCIAL
            ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.MEDIA
            ApplicationInfo.CATEGORY_PRODUCTIVITY, ApplicationInfo.CATEGORY_MAPS -> return AppCategory.TOOLS
        }
        val p = ai.packageName.lowercase()
        return when {
            listOf("facebook", "messenger", "instagram", "musically", "tiktok", "trill", "twitter", "discord", "telegram", "whatsapp", "viber", "snapchat", "reddit", "threads", "orca").any { it in p } -> AppCategory.SOCIAL
            listOf("youtube", "netflix", "spotify", "music", "video", "photo", "gallery", "camera", "player", "crunchyroll", "viu", "bandlab").any { it in p } -> AppCategory.MEDIA
            listOf("game", "mobile.legends", "moonton", "roblox", "supercell", "miHoYo".lowercase(), "garena").any { it in p } -> AppCategory.GAMES
            else -> AppCategory.TOOLS
        }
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

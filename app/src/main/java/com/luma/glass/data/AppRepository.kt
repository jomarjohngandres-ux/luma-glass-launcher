package com.luma.glass.data

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppInfo(val label: String, val pkg: String, val icon: ImageBitmap)

class AppRepository(private val ctx: Context) {
    /** Loaded off the main thread. Icons are rasterised once at a fixed size. */
    suspend fun load(): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != ctx.packageName }
            .map {
                val d: Drawable = it.loadIcon(pm)
                AppInfo(it.loadLabel(pm).toString(), it.activityInfo.packageName, d.toBitmap(144, 144).asImageBitmap())
            }
            .distinctBy { it.pkg }
            .sortedBy { it.label.lowercase() }
    }

    /** Returns false if the app is gone/disabled instead of crashing. */
    fun launch(pkg: String): Boolean = try {
        val i = ctx.packageManager.getLaunchIntentForPackage(pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (i == null) false else { ctx.startActivity(i); true }
    } catch (e: Exception) { false }
}

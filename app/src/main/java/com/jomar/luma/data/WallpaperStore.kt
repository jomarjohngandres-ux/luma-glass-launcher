package com.jomar.luma.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.jomar.luma.core.WallpaperColors
import com.jomar.luma.core.WallpaperPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

@Immutable
class WallpaperImages(val sharp: ImageBitmap, val frosted: ImageBitmap, val luma: Float, val source: Bitmap, val accent: Long?)

/**
 * Wallpapers are decoded off the main thread at screen size. The "glass" look uses a tiny, pre-blurred
 * copy of the wallpaper that the GPU stretches with bilinear filtering: no live blur per frame,
 * so it stays smooth on Mali-G57 and works on every Android version.
 */
class WallpaperStore(private val context: Context) {
    val wallpaperFile = File(context.filesDir, "wallpaper.jpg")
    private val backupFile = File(context.filesDir, "wallpaper_prev.jpg")
    val photoFile = File(context.filesDir, "photo_widget.jpg")
    val pendingFile = File(context.filesDir, "wallpaper_pending.jpg")

    /** Full-size preview of a preset or of the picked photo, for the before/after view. */
    suspend fun previewPreset(preset: WallpaperPreset): ImageBitmap = withContext(Dispatchers.Default) {
        val (w, h) = screenSize()
        WallpaperPainter.render(preset, (w / 2).coerceAtLeast(270), (h / 2).coerceAtLeast(585)).asImageBitmap()
    }

    suspend fun previewPending(): ImageBitmap? = withContext(Dispatchers.IO) {
        if (!pendingFile.exists()) null else BitmapFactory.decodeFile(pendingFile.path, BitmapFactory.Options().apply { inSampleSize = 2 })?.asImageBitmap()
    }

    fun commitPending(): Boolean {
        if (!pendingFile.exists()) return false
        pendingFile.copyTo(wallpaperFile, overwrite = true)
        pendingFile.delete()
        return true
    }

    fun discardPending() { pendingFile.delete() }

    fun screenSize(): Pair<Int, Int> {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        return if (Build.VERSION.SDK_INT >= 30) {
            val b = wm.maximumWindowMetrics.bounds
            b.width() to b.height()
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(dm)
            dm.widthPixels to dm.heightPixels
        }
    }

    suspend fun importFromUri(uri: Uri, target: File = wallpaperFile, maxW: Int? = null, maxH: Int? = null): Boolean = withContext(Dispatchers.IO) {
        try {
            val (sw, sh) = screenSize()
            val tw = maxW ?: sw
            val th = maxH ?: sh
            val bmp = decodeUri(uri, tw, th) ?: return@withContext false
            save(bmp, target)
            bmp.recycle()
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun importFromBytes(bytes: ByteArray): Boolean = withContext(Dispatchers.IO) {
        try {
            val (sw, sh) = screenSize()
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            val sample = sampleSize(opts.outWidth, opts.outHeight, sw, sh)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
                ?: return@withContext false
            save(bmp, wallpaperFile)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun backupCurrent() {
        if (wallpaperFile.exists()) wallpaperFile.copyTo(backupFile, overwrite = true) else backupFile.delete()
    }

    fun restoreBackup(): Boolean {
        if (!backupFile.exists()) return false
        backupFile.copyTo(wallpaperFile, overwrite = true)
        return true
    }

    private fun sampleSize(w: Int, h: Int, tw: Int, th: Int): Int {
        var s = 1
        while (w / (s * 2) >= tw && h / (s * 2) >= th) s *= 2
        return s
    }

    private fun decodeUri(uri: Uri, tw: Int, th: Int): Bitmap? {
        return if (Build.VERSION.SDK_INT >= 28) {
            val src = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                val w = info.size.width
                val h = info.size.height
                val scale = max(tw.toFloat() / w, th.toFloat() / h).coerceAtMost(1f)
                decoder.setTargetSize(max(1, (w * scale).roundToInt()), max(1, (h * scale).roundToInt()))
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            val sample = sampleSize(opts.outWidth, opts.outHeight, tw, th)
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        }
    }

    private fun save(bmp: Bitmap, file: File) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        FileOutputStream(tmp).use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        tmp.renameTo(file)
    }

    suspend fun render(preset: WallpaperPreset, custom: Boolean): WallpaperImages = withContext(Dispatchers.Default) {
        val (w, h) = screenSize()
        val sharp = (if (custom && wallpaperFile.exists()) BitmapFactory.decodeFile(wallpaperFile.path) else null)
            ?: WallpaperPainter.render(preset, w, h)
        val frosted = Frost.make(sharp)
        val px = IntArray(frosted.width * frosted.height)
        frosted.getPixels(px, 0, frosted.width, 0, 0, frosted.width, frosted.height)
        WallpaperImages(sharp.asImageBitmap(), frosted.asImageBitmap(), Frost.averageLuma(frosted), sharp, WallpaperColors.accentFrom(px))
    }

    suspend fun loadPhoto(): ImageBitmap? = withContext(Dispatchers.IO) {
        if (!photoFile.exists()) null else BitmapFactory.decodeFile(photoFile.path)?.asImageBitmap()
    }

    suspend fun thumbnails(): Map<WallpaperPreset, ImageBitmap> = withContext(Dispatchers.Default) {
        WallpaperPreset.entries.associateWith { WallpaperPainter.render(it, 216, 468).asImageBitmap() }
    }

    /** Real, allowed system feature: set the same picture as the Android wallpaper (home and/or lock). */
    suspend fun applyToSystem(bitmap: Bitmap, lock: Boolean, home: Boolean): Boolean = withContext(Dispatchers.IO) {
        try {
            var flags = 0
            if (lock) flags = flags or WallpaperManager.FLAG_LOCK
            if (home) flags = flags or WallpaperManager.FLAG_SYSTEM
            WallpaperManager.getInstance(context).setBitmap(bitmap, null, true, flags)
            true
        } catch (e: Exception) {
            false
        }
    }
}

/** Original abstract "liquid chrome" wallpapers drawn in code. No external art. */
object WallpaperPainter {
    private class Pal(val bg: Int, val c1: Int, val c2: Int, val c3: Int, val ribbon: Int)

    private fun pal(p: WallpaperPreset) = when (p) {
        WallpaperPreset.AURORA -> Pal(0xFF05060B.toInt(), 0xFF2B4BFF.toInt(), 0xFF7B4DFF.toInt(), 0xFF1E90FF.toInt(), 0xFF9DBBFF.toInt())
        WallpaperPreset.BLACK_GLASS -> Pal(0xFF020203.toInt(), 0xFF1D2A55.toInt(), 0xFF20242E.toInt(), 0xFF2F4FA8.toInt(), 0xFFDCE4F5.toInt())
        WallpaperPreset.OCEAN -> Pal(0xFF02080D.toInt(), 0xFF0F7C9C.toInt(), 0xFF1440A0.toInt(), 0xFF20C0C8.toInt(), 0xFF8FECF4.toInt())
        WallpaperPreset.ROSE -> Pal(0xFF0A0509.toInt(), 0xFFB0407A.toInt(), 0xFF5A2A9A.toInt(), 0xFFE07AA0.toInt(), 0xFFF6C0DE.toInt())
    }

    private fun alpha(c: Int, a: Int) = (c and 0x00FFFFFF) or (a shl 24)

    fun render(preset: WallpaperPreset, w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = pal(preset)
        c.drawColor(p.bg)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        fun glow(cx: Float, cy: Float, r: Float, color: Int, a: Int) {
            paint.shader = RadialGradient(cx, cy, r, intArrayOf(alpha(color, a), alpha(color, 0)), null, Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, r, paint)
        }
        glow(w * 0.9f, h * 0.52f, w * 0.95f, p.c1, 0x99)
        glow(w * 0.05f, h * 0.18f, w * 0.75f, p.c2, 0x77)
        glow(w * 0.45f, h * 1.0f, w * 0.9f, p.c3, 0x66)

        // Glass ribbons: wide soft strokes with a bright thin rim.
        val blur = max(2f, w * 0.03f)
        for (i in 0 until 4) {
            val y0 = h * (0.12f + i * 0.21f)
            val path = Path().apply {
                moveTo(-w * 0.3f, y0 + h * 0.10f)
                cubicTo(w * 0.15f, y0 - h * 0.18f, w * 0.75f, y0 + h * 0.28f, w * 1.3f, y0 - h * 0.04f)
            }
            val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = w * (0.22f - i * 0.035f)
                strokeCap = Paint.Cap.ROUND
                shader = LinearGradient(0f, y0 - h * 0.2f, w.toFloat(), y0 + h * 0.2f,
                    intArrayOf(alpha(p.ribbon, 0x10), alpha(p.ribbon, 0x48), alpha(p.c1, 0x30), alpha(p.ribbon, 0x08)),
                    null, Shader.TileMode.CLAMP)
                maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
            }
            c.drawPath(path, body)
            val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = max(1.5f, w * 0.004f)
                shader = LinearGradient(0f, 0f, w.toFloat(), 0f,
                    intArrayOf(alpha(0xFFFFFF, 0x00), alpha(0xFFFFFF, 0x70), alpha(p.ribbon, 0x30), alpha(0xFFFFFF, 0x00)),
                    null, Shader.TileMode.CLAMP)
            }
            c.save()
            c.translate(0f, -w * (0.10f - i * 0.016f))
            c.drawPath(path, rim)
            c.restore()
        }
        // Soft vignette for legibility of the status bar and dock.
        paint.shader = LinearGradient(0f, 0f, 0f, h.toFloat(),
            intArrayOf(alpha(0, 0x66), alpha(0, 0x00), alpha(0, 0x00), alpha(0, 0x88)),
            floatArrayOf(0f, 0.18f, 0.75f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        return bmp
    }
}

object Frost {
    fun make(src: Bitmap): Bitmap {
        val w = max(8, src.width / 14)
        val h = max(8, src.height / 14)
        val small = Bitmap.createScaledBitmap(src, w, h, true).copy(Bitmap.Config.ARGB_8888, true)
        val px = IntArray(w * h)
        small.getPixels(px, 0, w, 0, 0, w, h)
        repeat(3) { boxBlur(px, w, h, 2) }
        small.setPixels(px, 0, w, 0, 0, w, h)
        return small
    }

    private fun boxBlur(px: IntArray, w: Int, h: Int, r: Int) {
        val tmp = IntArray(px.size)
        for (y in 0 until h) for (x in 0 until w) tmp[y * w + x] = avg(px, w, h, x, y, r, true)
        for (y in 0 until h) for (x in 0 until w) px[y * w + x] = avg(tmp, w, h, x, y, r, false)
    }

    private fun avg(px: IntArray, w: Int, h: Int, x: Int, y: Int, r: Int, horizontal: Boolean): Int {
        var a = 0; var rr = 0; var g = 0; var b = 0; var n = 0
        for (k in -r..r) {
            val xx = if (horizontal) (x + k).coerceIn(0, w - 1) else x
            val yy = if (horizontal) y else (y + k).coerceIn(0, h - 1)
            val c = px[yy * w + xx]
            a += c ushr 24; rr += (c shr 16) and 0xFF; g += (c shr 8) and 0xFF; b += c and 0xFF; n++
        }
        return ((a / n) shl 24) or ((rr / n) shl 16) or ((g / n) shl 8) or (b / n)
    }

    fun averageLuma(bmp: Bitmap): Float {
        var sum = 0.0
        var n = 0
        val stepX = max(1, bmp.width / 12)
        val stepY = max(1, bmp.height / 24)
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                val c = bmp.getPixel(x, y)
                sum += (0.2126 * ((c shr 16) and 0xFF) + 0.7152 * ((c shr 8) and 0xFF) + 0.0722 * (c and 0xFF)) / 255.0
                n++
                x += stepX
            }
            y += stepY
        }
        return if (n == 0) 0f else (sum / n).toFloat()
    }
}

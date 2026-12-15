package com.jomar.luma.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Only exists so Android can grant "Notification access", which is what lets a launcher read
 * the active media session (title, artist, art) and send play/pause/skip. Luma reads no notification content.
 */
class MediaListener : NotificationListenerService()

data class NowPlaying(val title: String, val artist: String, val app: String, val playing: Boolean, val art: ImageBitmap?)

class MediaSessions(context: Context) {
    private val app = context.applicationContext
    private val component = ComponentName(app, MediaListener::class.java)

    fun hasAccess(): Boolean = try {
        Settings.Secure.getString(app.contentResolver, "enabled_notification_listeners")?.contains(app.packageName) == true
    } catch (e: Exception) { false }

    fun accessIntent() = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)

    private fun controller(): MediaController? = try {
        if (!hasAccess()) null else {
            val msm = app.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val list = msm.getActiveSessions(component)
            list.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: list.firstOrNull()
        }
    } catch (e: SecurityException) { null } catch (e: Exception) { null }

    fun read(): NowPlaying? {
        val c = controller() ?: return null
        val md = c.metadata ?: return null
        val title = md.getString(MediaMetadata.METADATA_KEY_TITLE) ?: return null
        val artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) ?: ""
        val art: Bitmap? = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val small = art?.let { if (it.width > 256) Bitmap.createScaledBitmap(it, 256, 256 * it.height / it.width.coerceAtLeast(1), true) else it }
        val label = try { app.packageManager.getApplicationLabel(app.packageManager.getApplicationInfo(c.packageName, 0)).toString() } catch (e: Exception) { c.packageName }
        return NowPlaying(title, artist, label, c.playbackState?.state == PlaybackState.STATE_PLAYING, small?.asImageBitmap())
    }

    /** Returns false when there's no session to control, so the caller can fall back to media keys. */
    fun playPause(): Boolean { val c = controller() ?: return false; if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause() else c.transportControls.play(); return true }
    fun next(): Boolean { val c = controller() ?: return false; c.transportControls.skipToNext(); return true }
    fun previous(): Boolean { val c = controller() ?: return false; c.transportControls.skipToPrevious(); return true }
}

package com.jomar.luma.system

import android.app.role.RoleManager
import android.bluetooth.BluetoothManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class SystemStatus(
    val wifi: Boolean = false,
    val bluetooth: Boolean = false,
    val airplane: Boolean = false,
    val location: Boolean = false,
    val batteryPercent: Int = 0,
    val charging: Boolean = false,
    val powerSave: Boolean = false,
    val volume: Float = 0.5f,
    val brightness: Float = 0.5f,
    val canWriteSettings: Boolean = false,
    val isDefaultHome: Boolean = false,
)

/**
 * Honest system controls. Android does not let normal apps flip Wi-Fi, Bluetooth, mobile data,
 * airplane mode or location directly (Android 10+), so those open the official system panels.
 * Flashlight (CameraManager torch), media keys and music volume are allowed and work directly.
 */
class SystemControls(private val context: Context) {
    private val app = context.applicationContext

    fun readStatus(): SystemStatus {
        val battery = app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else 0
        val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return SystemStatus(
            wifi = safe { (app.getSystemService(Context.WIFI_SERVICE) as WifiManager).isWifiEnabled },
            bluetooth = safe { (app.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter?.isEnabled == true },
            airplane = safe { Settings.Global.getInt(app.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0 },
            location = safe {
                val lm = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                if (Build.VERSION.SDK_INT >= 28) lm.isLocationEnabled else lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
            },
            batteryPercent = pct,
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
            powerSave = (app.getSystemService(Context.POWER_SERVICE) as PowerManager).isPowerSaveMode,
            volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max,
            brightness = safeF { Settings.System.getInt(app.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f }.coerceIn(0f, 1f),
            canWriteSettings = Settings.System.canWrite(app),
            isDefaultHome = isDefaultHome(),
        )
    }

    private inline fun safe(block: () -> Boolean): Boolean = try { block() } catch (e: Exception) { false }
    private inline fun safeF(block: () -> Float): Float = try { block() } catch (e: Exception) { 0.5f }

    fun isDefaultHome(): Boolean = try {
        if (Build.VERSION.SDK_INT >= 29) {
            (app.getSystemService(Context.ROLE_SERVICE) as RoleManager).isRoleHeld(RoleManager.ROLE_HOME)
        } else {
            val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            app.packageManager.resolveActivity(i, 0)?.activityInfo?.packageName == app.packageName
        }
    } catch (e: Exception) {
        false
    }

    fun defaultHomeIntent(): Intent {
        if (Build.VERSION.SDK_INT >= 29) {
            val rm = app.getSystemService(Context.ROLE_SERVICE) as RoleManager
            if (rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                return rm.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    fun open(intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    } catch (e: ActivityNotFoundException) {
        try { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true } catch (e2: Exception) { false }
    } catch (e: SecurityException) {
        false
    }

    fun openWifi() = open(if (Build.VERSION.SDK_INT >= 29) Intent(Settings.Panel.ACTION_WIFI) else Intent(Settings.ACTION_WIFI_SETTINGS))
    fun openBluetooth() = open(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    fun openAirplane() = open(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
    fun openMobileData() = open(if (Build.VERSION.SDK_INT >= 29) Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY) else Intent(Settings.ACTION_DATA_ROAMING_SETTINGS))
    fun openLocation() = open(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    fun openHotspot() = open(Intent(Settings.ACTION_WIRELESS_SETTINGS))
    fun openDisplay() = open(Intent(Settings.ACTION_DISPLAY_SETTINGS))
    fun openSound() = open(Intent(Settings.ACTION_SOUND_SETTINGS))
    fun openNotifications() = open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, app.packageName))
    fun openSecurity() = open(Intent(Settings.ACTION_SECURITY_SETTINGS))
    fun openBatterySaver() = open(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
    fun openSystemSettings() = open(Intent(Settings.ACTION_SETTINGS))
    fun openCamera() = open(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
    fun openCalendar() = open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR))
    fun openAppInfo(pkg: String) = open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
    fun uninstall(pkg: String) = open(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")))
    fun requestWriteSettings() = open(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${app.packageName}")))
    fun openRotation() = open(Intent(Settings.ACTION_DISPLAY_SETTINGS))

    /** Auto-rotate is a normal system setting: with "Modify system settings" allowed, Luma can switch it directly. */
    fun autoRotate(): Boolean = try { Settings.System.getInt(app.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1 } catch (e: Exception) { false }
    fun setAutoRotate(on: Boolean): Boolean {
        if (!Settings.System.canWrite(app)) return false
        return try { Settings.System.putInt(app.contentResolver, Settings.System.ACCELEROMETER_ROTATION, if (on) 1 else 0) } catch (e: Exception) { false }
    }
    fun webSearch(q: String): Boolean {
        val i = Intent(Intent.ACTION_WEB_SEARCH).putExtra(android.app.SearchManager.QUERY, q)
        return try { context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true } catch (e: Exception) {
            open(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q))))
        }
    }

    fun setVolume(v: Float) {
        try {
            val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, (v.coerceIn(0f, 1f) * max).toInt(), 0)
        } catch (e: Exception) { }
    }

    fun setBrightness(v: Float): Boolean {
        if (!Settings.System.canWrite(app)) return false
        return try {
            Settings.System.putInt(app.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
            Settings.System.putInt(app.contentResolver, Settings.System.SCREEN_BRIGHTNESS, (v.coerceIn(0.02f, 1f) * 255).toInt())
            true
        } catch (e: Exception) {
            false
        }
    }

    fun mediaKey(code: Int) {
        try {
            val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val t = SystemClock.uptimeMillis()
            audio.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0))
            audio.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0))
        } catch (e: Exception) { }
    }

    fun isMusicActive(): Boolean = try {
        (app.getSystemService(Context.AUDIO_SERVICE) as AudioManager).isMusicActive
    } catch (e: Exception) {
        false
    }
}

/** Flashlight through CameraManager torch mode: no camera permission needed. */
class TorchController(context: Context) {
    private val cm = context.applicationContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val cameraId: String? = try {
        cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    } catch (e: Exception) {
        null
    }
    private val _on = MutableStateFlow(false)
    val on: StateFlow<Boolean> = _on
    val available: Boolean get() = cameraId != null

    private val callback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, enabled: Boolean) {
            if (id == cameraId) _on.value = enabled
        }
    }

    init {
        try { cm.registerTorchCallback(callback, Handler(Looper.getMainLooper())) } catch (e: Exception) { }
    }

    fun set(enabled: Boolean): Boolean {
        val id = cameraId ?: return false
        return try { cm.setTorchMode(id, enabled); true } catch (e: Exception) { false }
    }

    fun toggle(): Boolean = set(!_on.value)

    fun release() {
        try { cm.unregisterTorchCallback(callback) } catch (e: Exception) { }
    }
}

package com.jomar.luma.system

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.ZoneId
import kotlin.coroutines.resume

data class CalendarEvent(val title: String, val begin: Long, val end: Long, val allDay: Boolean, val color: Int?)
data class UsageSummary(val totalMinutes: Int, val top: List<Pair<String, Int>>)
data class BtDevice(val name: String, val battery: Int?)
data class ContactHit(val id: Long, val lookup: String, val name: String)

/**
 * Data for the Today view and Spotlight. Every reader checks its permission first and
 * returns null when it isn't granted, so the UI can show an "Allow" card instead.
 */
class DeviceData(context: Context) {
    private val app = context.applicationContext

    fun has(permission: String) = ContextCompat.checkSelfPermission(app, permission) == PackageManager.PERMISSION_GRANTED

    // ---- Calendar ----
    suspend fun upcomingEvents(max: Int = 4): List<CalendarEvent>? = withContext(Dispatchers.IO) {
        if (!has(Manifest.permission.READ_CALENDAR)) return@withContext null
        val zone = ZoneId.systemDefault()
        val start = System.currentTimeMillis()
        val end = LocalDate.now().plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, start - 6 * 3600_000L); ContentUris.appendId(it, end)
        }.build()
        val out = mutableListOf<CalendarEvent>()
        try {
            app.contentResolver.query(
                uri,
                arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.END,
                    CalendarContract.Instances.ALL_DAY, CalendarContract.Instances.DISPLAY_COLOR),
                null, null, CalendarContract.Instances.BEGIN + " ASC",
            )?.use { c ->
                while (c.moveToNext() && out.size < max) {
                    val e = c.getLong(2)
                    if (e < start) continue
                    out += CalendarEvent(c.getString(0) ?: "(No title)", c.getLong(1), e, c.getInt(3) == 1, if (c.isNull(4)) null else c.getInt(4))
                }
            }
        } catch (e: Exception) { }
        out
    }

    // ---- Screen time ----
    fun hasUsageAccess(): Boolean = try {
        val ops = app.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= 29) ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName)
        else @Suppress("DEPRECATION") ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), app.packageName)
        mode == AppOpsManager.MODE_ALLOWED
    } catch (e: Exception) { false }

    fun usageAccessIntent() = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)

    suspend fun screenTimeToday(labelOf: (String) -> String?): UsageSummary? = withContext(Dispatchers.IO) {
        if (!hasUsageAccess()) return@withContext null
        try {
            val usm = app.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val start = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val stats = usm.queryAndAggregateUsageStats(start, System.currentTimeMillis())
            val per = stats.values.filter { it.packageName != app.packageName && it.totalTimeInForeground > 60_000 }
                .mapNotNull { st -> labelOf(st.packageName)?.let { it to (st.totalTimeInForeground / 60_000).toInt() } }
                .sortedByDescending { it.second }
            UsageSummary(per.sumOf { it.second }, per.take(3))
        } catch (e: Exception) { null }
    }

    // ---- Bluetooth devices ----
    fun needsBtPermission() = Build.VERSION.SDK_INT >= 31 && !has(Manifest.permission.BLUETOOTH_CONNECT)

    /**
     * Connected audio devices (earbuds, headsets). Android exposes their battery level only through
     * a hidden method, so it's read when the phone allows it and shown as unknown otherwise.
     */
    suspend fun connectedDevices(): List<BtDevice>? {
        if (needsBtPermission()) return null
        val adapter = (app.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter ?: return emptyList()
        if (!adapter.isEnabled) return emptyList()
        val found = LinkedHashMap<String, BtDevice>()
        for (profile in listOf(BluetoothProfile.HEADSET, BluetoothProfile.A2DP)) {
            val devices = withTimeoutOrNull(1500) { proxyDevices(adapter, profile) } ?: emptyList()
            for (d in devices) {
                @Suppress("MissingPermission")
                val name = try { d.name } catch (e: SecurityException) { null } ?: "Bluetooth device"
                found[d.address] = BtDevice(name, batteryOf(d))
            }
        }
        return found.values.toList()
    }

    @Suppress("MissingPermission")
    private suspend fun proxyDevices(adapter: BluetoothAdapter, profile: Int): List<BluetoothDevice> = suspendCancellableCoroutine { cont ->
        val ok = try {
            adapter.getProfileProxy(app, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(p: Int, proxy: BluetoothProfile) {
                    val list = try { proxy.connectedDevices } catch (e: Exception) { emptyList() }
                    try { adapter.closeProfileProxy(p, proxy) } catch (e: Exception) { }
                    if (cont.isActive) cont.resume(list)
                }
                override fun onServiceDisconnected(p: Int) { if (cont.isActive) cont.resume(emptyList()) }
            }, profile)
        } catch (e: Exception) { false }
        if (!ok && cont.isActive) cont.resume(emptyList())
    }

    private fun batteryOf(d: BluetoothDevice): Int? = try {
        val v = d.javaClass.getMethod("getBatteryLevel").invoke(d) as? Int
        v?.takeIf { it in 0..100 }
    } catch (e: Throwable) { null }

    // ---- Contacts (Spotlight) ----
    suspend fun searchContacts(q: String, max: Int = 5): List<ContactHit>? = withContext(Dispatchers.IO) {
        if (!has(Manifest.permission.READ_CONTACTS)) return@withContext null
        if (q.isBlank()) return@withContext emptyList()
        val out = mutableListOf<ContactHit>()
        try {
            val uri = Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_FILTER_URI, Uri.encode(q))
            app.contentResolver.query(uri, arrayOf(ContactsContract.Contacts._ID, ContactsContract.Contacts.LOOKUP_KEY, ContactsContract.Contacts.DISPLAY_NAME_PRIMARY), null, null, null)?.use { c ->
                while (c.moveToNext() && out.size < max) out += ContactHit(c.getLong(0), c.getString(1) ?: "", c.getString(2) ?: "")
            }
        } catch (e: Exception) { }
        out
    }

    fun contactIntent(h: ContactHit) = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.getLookupUri(h.id, h.lookup))
}

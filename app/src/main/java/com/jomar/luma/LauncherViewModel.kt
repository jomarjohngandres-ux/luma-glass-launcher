package com.jomar.luma

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.PowerManager
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jomar.luma.assistant.AppRef
import com.jomar.luma.assistant.CommandParser
import com.jomar.luma.assistant.LauncherAction
import com.jomar.luma.assistant.ParseResult
import com.jomar.luma.core.Destination
import com.jomar.luma.core.SettingsSnapshot
import com.jomar.luma.core.WallpaperPreset
import com.jomar.luma.data.AppEntry
import com.jomar.luma.data.AppRepository
import com.jomar.luma.data.InstalledTheme
import com.jomar.luma.data.LauncherSettings
import com.jomar.luma.data.SettingsRepository
import com.jomar.luma.data.ThemeRepository
import com.jomar.luma.data.WallpaperImages
import com.jomar.luma.data.WallpaperStore
import com.jomar.luma.system.SystemControls
import com.jomar.luma.system.SystemStatus
import com.jomar.luma.system.TorchController
import com.jomar.luma.theme.ThemeImportResult
import com.jomar.luma.theme.ThemePackage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime

sealed interface Screen {
    data object Home : Screen
    data class Drawer(val focusSearch: Boolean = false, val query: String = "", val category: com.jomar.luma.data.AppCategory? = null, val hidden: Boolean = false) : Screen
    data object Spotlight : Screen
    data object Control : Screen
    data object Settings : Screen
    data class Customize(val tab: Int = 0) : Screen
    data object HomeSettings : Screen
    data object WidgetSettings : Screen
    data object LockStudio : Screen
    data object Assistant : Screen
    data object Themes : Screen
    data object Performance : Screen
    data object Accessibility : Screen
    data object About : Screen
}

fun Screen.parent(): Screen = when (this) {
    Screen.Home -> Screen.Home
    is Screen.Drawer, Screen.Control, Screen.Settings, Screen.Assistant, Screen.Spotlight -> Screen.Home
    else -> Screen.Settings
}

data class ChatLine(val fromUser: Boolean, val text: String, val actions: List<LauncherAction> = emptyList(), val pending: Boolean = false)

/** A wallpaper the user is previewing before Apply. */
data class WallpaperPreview(val image: ImageBitmap, val preset: WallpaperPreset?)

class LauncherViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx: Context get() = getApplication()
    private val settingsRepo = SettingsRepository(app)
    private val appRepo = AppRepository(app)
    val wallpaperStore = WallpaperStore(app)
    private val themeRepo = ThemeRepository(app)
    val system = SystemControls(app)
    val torch = TorchController(app)
    val device = com.jomar.luma.system.DeviceData(app)
    val media = com.jomar.luma.system.MediaSessions(app)

    // Today view + Control Center data. null = permission not granted yet.
    var events by mutableStateOf<List<com.jomar.luma.system.CalendarEvent>?>(null)
        private set
    var screenTime by mutableStateOf<com.jomar.luma.system.UsageSummary?>(null)
        private set
    var btDevices by mutableStateOf<List<com.jomar.luma.system.BtDevice>?>(null)
        private set
    var nowPlaying by mutableStateOf<com.jomar.luma.system.NowPlaying?>(null)
        private set
    var openFolderId by mutableStateOf<String?>(null)
    private val parser = CommandParser()

    var ready by mutableStateOf(false)
        private set
    val settings: StateFlow<LauncherSettings> = settingsRepo.settings
        .onEach { ready = true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps

    private val _wallpaper = MutableStateFlow<WallpaperImages?>(null)
    val wallpaper: StateFlow<WallpaperImages?> = _wallpaper

    private val _photo = MutableStateFlow<ImageBitmap?>(null)
    val photo: StateFlow<ImageBitmap?> = _photo

    private val _status = MutableStateFlow(SystemStatus())
    val status: StateFlow<SystemStatus> = _status

    private val _now = MutableStateFlow(LocalDateTime.now())
    val now: StateFlow<LocalDateTime> = _now

    private val _themes = MutableStateFlow<List<InstalledTheme>>(emptyList())
    val themes: StateFlow<List<InstalledTheme>> = _themes

    var screen by mutableStateOf<Screen>(Screen.Home)
    var pendingTheme by mutableStateOf<ThemePackage?>(null)
        private set
    var themeError by mutableStateOf<List<String>?>(null)
        private set
    var pendingCommand by mutableStateOf<ParseResult.Actions?>(null)
        private set
    val chat = mutableStateListOf<ChatLine>()
    var homeResetTick by mutableStateOf(0)
        private set
    var editingHome by mutableStateOf(false)
    var wallpaperPreview by mutableStateOf<WallpaperPreview?>(null)
        private set
    var brightnessExplain by mutableStateOf(false)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_TIME_TICK, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_DATE_CHANGED ->
                    _now.value = LocalDateTime.now()
                Intent.ACTION_BATTERY_CHANGED, Intent.ACTION_POWER_CONNECTED, Intent.ACTION_POWER_DISCONNECTED,
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> refreshStatus()
            }
        }
    }
    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            appRepo.invalidate(i.data?.schemeSpecificPart)
            refreshApps()
        }
    }

    init {
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK); addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED); addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED); addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED); addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        }
        ContextCompat.registerReceiver(app, receiver, f, ContextCompat.RECEIVER_EXPORTED)
        val pf = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED); addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(app, packageReceiver, pf, ContextCompat.RECEIVER_EXPORTED)

        refreshApps()
        refreshStatus()
        viewModelScope.launch {
            settingsRepo.settings.map { it.wallpaperPreset to (it.customWallpaper to it.wallpaperVersion) }
                .distinctUntilChanged()
                .collectLatest { (preset, rest) -> _wallpaper.value = wallpaperStore.render(preset, rest.first) }
        }
        viewModelScope.launch {
            settingsRepo.settings.map { it.hasPhoto to it.photoVersion }.distinctUntilChanged()
                .collectLatest { (has, _) -> _photo.value = if (has) wallpaperStore.loadPhoto() else null }
        }
        viewModelScope.launch {
            // First run: build a home layout from what is installed.
            val s = settingsRepo.settings.first()
            if (!s.layoutInitialized) {
                val list = apps.first { it.isNotEmpty() }
                val dock = appRepo.defaultDock(list)
                val home = appRepo.defaultHome(list, dock)
                settingsRepo.update { it.copy(dockApps = dock, homeApps = home, layoutInitialized = true) }
            }
        }
        viewModelScope.launch { _themes.value = themeRepo.list() }
    }

    override fun onCleared() {
        try { ctx.unregisterReceiver(receiver) } catch (e: Exception) { }
        try { ctx.unregisterReceiver(packageReceiver) } catch (e: Exception) { }
        torch.release()
    }

    private var appsJob: Job? = null
    fun refreshApps() {
        appsJob?.cancel()
        appsJob = viewModelScope.launch {
            delay(50)
            val list = appRepo.loadApps()
            _apps.value = list
            // Keep the saved layout in step with what's installed (uninstalled apps, emptied folders).
            val cur = settingsRepo.settings.first()
            if (cur.layoutInitialized && list.isNotEmpty()) {
                val keys = list.map { it.key }.toSet()
                val r = com.jomar.luma.core.HomeLayout.prune(cur.homeApps, cur.folders, keys)
                if (r.home != cur.homeApps || r.folders != cur.folders) {
                    settingsRepo.update { it.copy(homeApps = r.home, folders = r.folders, dockApps = it.dockApps.filter { k -> k in keys }) }
                }
            }
        }
    }

    fun refreshStatus() {
        _status.value = system.readStatus()
    }

    fun onResume() {
        _now.value = LocalDateTime.now()
        refreshStatus()
        refreshToday()
        refreshNowPlaying()
    }

    fun refreshToday() = viewModelScope.launch {
        events = device.upcomingEvents()
        val labels = _apps.value.associate { it.packageName to it.label }
        screenTime = device.screenTimeToday { labels[it] }
        btDevices = device.connectedDevices()
    }

    fun refreshNowPlaying() { nowPlaying = media.read() }

    fun playPause() { if (!media.playPause()) system.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); refreshSoon() }
    fun nextTrack() { if (!media.next()) system.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_NEXT); refreshSoon() }
    fun previousTrack() { if (!media.previous()) system.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS); refreshSoon() }
    private fun refreshSoon() = viewModelScope.launch { delay(350); refreshNowPlaying() }

    fun toggleRotation() {
        if (!system.setAutoRotate(!system.autoRotate())) brightnessExplain = true
        refreshStatus()
    }

    // ----- folders & drag reorder -----
    fun moveHomeItem(key: String, toIndex: Int) = update {
        val from = it.homeApps.indexOf(key)
        it.copy(homeApps = com.jomar.luma.core.HomeLayout.move(it.homeApps, from, toIndex))
    }

    fun dropOnto(dragged: String, target: String) = update {
        val byKey = _apps.value.associateBy { a -> a.key }
        val cat = byKey[target]?.category?.title ?: "Folder"
        val r = com.jomar.luma.core.HomeLayout.dropOnto(it.homeApps, it.folders, dragged, target, System.currentTimeMillis().toString(36), cat)
        it.copy(homeApps = r.home, folders = r.folders)
    }

    fun removeFromFolder(folderId: String, app: String) = update {
        val r = com.jomar.luma.core.HomeLayout.removeFromFolder(it.homeApps, it.folders, folderId, app)
        it.copy(homeApps = r.home, folders = r.folders)
    }

    fun renameFolder(folderId: String, name: String) = update {
        it.copy(folders = it.folders.map { f -> if (f.id == folderId) f.copy(name = com.jomar.luma.core.HomeLayout.cleanName(name)) else f })
    }

    fun onHomePressed() {
        editingHome = false
        if (screen != Screen.Home) screen = Screen.Home else homeResetTick++
    }

    // ----- wallpaper preview (before / after, then Apply or Cancel) -----
    fun previewPreset(p: WallpaperPreset) = viewModelScope.launch {
        wallpaperStore.discardPending()
        wallpaperPreview = WallpaperPreview(wallpaperStore.previewPreset(p), p)
    }

    fun previewPhoto(uri: Uri) = viewModelScope.launch {
        if (wallpaperStore.importFromUri(uri, wallpaperStore.pendingFile)) {
            wallpaperStore.previewPending()?.let { wallpaperPreview = WallpaperPreview(it, null) } ?: toast("Couldn't open that picture")
        } else toast("Couldn't open that picture")
    }

    fun applyPreview() = viewModelScope.launch {
        val pv = wallpaperPreview ?: return@launch
        wallpaperPreview = null
        if (pv.preset != null) choosePreset(pv.preset)
        else if (wallpaperStore.commitPending()) update { it.copy(customWallpaper = true, wallpaperVersion = it.wallpaperVersion + 1, activeThemeId = null) }
    }

    fun cancelPreview() {
        wallpaperPreview = null
        wallpaperStore.discardPending()
    }

    fun update(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch { settingsRepo.update(transform) }
    }

    fun toast(msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()

    fun launch(app: AppEntry) {
        if (!appRepo.launch(app)) toast("${app.label} can't be opened")
        else update { it.copy(recentApps = com.jomar.luma.core.HomeLayout.pushRecent(it.recentApps, app.key)) }
    }

    fun toggleTorch() {
        if (!torch.available) toast("No flashlight on this phone") else if (!torch.toggle()) toast("Flashlight is busy (camera in use?)")
    }

    // ----- layout edits -----
    fun addToHome(key: String) = update { if (key in it.homeApps) it else it.copy(homeApps = it.homeApps + key) }
    fun removeFromHome(key: String) = update {
        if (com.jomar.luma.core.HomeLayout.isFolder(key)) {
            // Removing a folder puts its apps back on Home instead of losing them.
            val id = com.jomar.luma.core.HomeLayout.folderId(key)
            val apps = it.folders.firstOrNull { f -> f.id == id }?.apps ?: emptyList()
            val i = it.homeApps.indexOf(key)
            val l = it.homeApps.toMutableList().apply { removeAt(i); addAll(i, apps) }
            it.copy(homeApps = l.distinct(), folders = it.folders.filter { f -> f.id != id })
        } else it.copy(homeApps = it.homeApps - key)
    }
    fun moveOnHome(key: String, delta: Int) = update {
        val l = it.homeApps.toMutableList()
        val i = l.indexOf(key)
        val j = (i + delta).coerceIn(0, l.lastIndex)
        if (i < 0 || i == j) it else { l.removeAt(i); l.add(j, key); it.copy(homeApps = l) }
    }
    fun toggleDock(key: String) {
        val cur = settings.value.dockApps
        if (key !in cur && cur.size >= 5) { toast("Dock is full (5 apps)"); return }
        update { if (key in it.dockApps) it.copy(dockApps = it.dockApps - key) else it.copy(dockApps = it.dockApps + key) }
    }
    fun toggleHidden(key: String) = update {
        if (key in it.hiddenApps) it.copy(hiddenApps = it.hiddenApps - key) else it.copy(hiddenApps = it.hiddenApps + key)
    }

    // ----- wallpaper & photo -----
    fun importWallpaper(uri: Uri) = viewModelScope.launch {
        if (wallpaperStore.importFromUri(uri)) update { it.copy(customWallpaper = true, wallpaperVersion = it.wallpaperVersion + 1, activeThemeId = null) }
        else toast("Couldn't open that picture")
    }

    fun choosePreset(p: WallpaperPreset) = update { it.copy(wallpaperPreset = p, customWallpaper = false) }

    fun importPhoto(uri: Uri) = viewModelScope.launch {
        if (wallpaperStore.importFromUri(uri, wallpaperStore.photoFile, 900, 900)) {
            update {
                val w = if (com.jomar.luma.data.HomeWidget.PHOTO in it.widgets) it.widgets else it.widgets + com.jomar.luma.data.HomeWidget.PHOTO
                it.copy(hasPhoto = true, photoVersion = it.photoVersion + 1, widgets = w)
            }
        } else toast("Couldn't open that picture")
    }

    fun applyWallpaperToSystem(lock: Boolean, home: Boolean) = viewModelScope.launch {
        val wp = _wallpaper.value ?: return@launch
        val ok = wallpaperStore.applyToSystem(wp.source, lock, home)
        toast(if (ok) "Wallpaper applied" else "Android didn't allow changing the wallpaper")
    }

    // ----- themes -----
    fun importTheme(uri: Uri) = viewModelScope.launch {
        when (val r = themeRepo.validate(uri)) {
            is ThemeImportResult.Ok -> pendingTheme = r.pkg
            is ThemeImportResult.Rejected -> themeError = r.reasons
        }
    }

    fun dismissThemeDialogs() { pendingTheme = null; themeError = null }

    fun confirmPendingTheme() = viewModelScope.launch {
        val pkg = pendingTheme ?: return@launch
        pendingTheme = null
        val installed = themeRepo.install(pkg)
        _themes.value = themeRepo.list()
        applyTheme(installed)
    }

    fun applyTheme(t: InstalledTheme) = viewModelScope.launch {
        val cur = settings.value
        val snap = SettingsSnapshot(cur.accentArgb, cur.glassOpacity, cur.cornerRadius, cur.customWallpaper, cur.wallpaperPreset, cur.activeThemeId).encode()
        val wp = themeRepo.wallpaperBytes(t)
        var wpOk = false
        if (wp != null) {
            wallpaperStore.backupCurrent()
            wpOk = wallpaperStore.importFromBytes(wp)
        }
        val m = t.manifest
        settingsRepo.update {
            it.copy(
                accentArgb = m.palette.accent, glassOpacity = m.glass.opacity, cornerRadius = m.glass.cornerRadiusDp,
                activeThemeId = m.id, revertSnapshot = snap,
                customWallpaper = if (wpOk) true else it.customWallpaper,
                wallpaperVersion = if (wpOk) it.wallpaperVersion + 1 else it.wallpaperVersion,
            )
        }
        toast("${m.name} applied")
    }

    fun revertTheme() = viewModelScope.launch {
        val snap = SettingsSnapshot.decode(settings.value.revertSnapshot) ?: run { toast("Nothing to revert"); return@launch }
        val restored = wallpaperStore.restoreBackup()
        settingsRepo.update {
            it.copy(
                accentArgb = snap.accentArgb, glassOpacity = snap.glassOpacity, cornerRadius = snap.cornerRadius,
                customWallpaper = snap.customWallpaper, wallpaperPreset = snap.preset, activeThemeId = snap.themeId,
                revertSnapshot = null, wallpaperVersion = it.wallpaperVersion + if (restored || !snap.customWallpaper) 1 else 0,
            )
        }
        toast("Previous look restored")
    }

    fun deleteTheme(t: InstalledTheme) = viewModelScope.launch {
        themeRepo.delete(t)
        _themes.value = themeRepo.list()
    }

    fun exportTheme(uri: Uri) = viewModelScope.launch {
        val s = settings.value
        val ok = themeRepo.export(uri, s, if (s.customWallpaper) wallpaperStore.wallpaperFile else null)
        toast(if (ok) "Theme exported" else "Export failed")
    }

    fun resetLook() = update {
        val d = LauncherSettings()
        it.copy(
            accentArgb = d.accentArgb, glassEnabled = d.glassEnabled, glassOpacity = d.glassOpacity, cornerRadius = d.cornerRadius,
            iconSize = d.iconSize, showLabels = d.showLabels, columns = d.columns, themeMode = d.themeMode,
            wallpaperPreset = d.wallpaperPreset, customWallpaper = false, activeThemeId = null, matchWallpaperAccent = false,
        )
    }

    // ----- assistant -----
    fun submitCommand(text: String) {
        val t = text.trim()
        if (t.isEmpty()) return
        chat += ChatLine(true, t)
        val refs = apps.value.map { AppRef(it.label, it.packageName) }
        when (val r = parser.parse(t, refs)) {
            is ParseResult.Rejected -> chat += ChatLine(false, r.reason)
            is ParseResult.NotUnderstood -> chat += ChatLine(false, r.message)
            is ParseResult.Actions -> {
                if (r.needsConfirmation) {
                    pendingCommand = r
                    chat += ChatLine(false, "This changes ${r.actions.size} settings. Confirm to apply:", r.actions, pending = true)
                } else {
                    execute(r.actions)
                    chat += ChatLine(false, "Done.", r.actions)
                }
            }
        }
    }

    fun confirmCommand(yes: Boolean) {
        val r = pendingCommand ?: return
        pendingCommand = null
        val i = chat.indexOfLast { it.pending }
        if (i >= 0) chat[i] = chat[i].copy(pending = false)
        if (yes) {
            execute(r.actions); chat += ChatLine(false, "Applied ${r.actions.size} changes.")
        } else chat += ChatLine(false, "Okay, nothing changed.")
    }

    fun clearChat() = chat.clear()

    fun execute(actions: List<LauncherAction>) {
        for (a in actions) when (a) {
            is LauncherAction.OpenApp -> apps.value.firstOrNull { it.packageName == a.packageName }?.let { launch(it) }
            is LauncherAction.SetAccent -> update { it.copy(accentArgb = a.accent.argb, activeThemeId = null) }
            is LauncherAction.SetGlassOpacity -> update { it.copy(glassOpacity = a.value) }
            is LauncherAction.AdjustGlassOpacity -> update { it.copy(glassOpacity = (it.glassOpacity + a.delta).coerceIn(0.2f, 1f)) }
            is LauncherAction.SetGlassEnabled -> update { it.copy(glassEnabled = a.enabled) }
            is LauncherAction.SetIconSize -> update { it.copy(iconSize = a.size) }
            is LauncherAction.SetGridColumns -> update { it.copy(columns = a.columns) }
            is LauncherAction.SetThemeMode -> update { it.copy(themeMode = a.mode) }
            is LauncherAction.SetWallpaperPreset -> choosePreset(a.preset)
            is LauncherAction.SetPerformanceMode -> update { it.copy(performance = a.mode) }
            is LauncherAction.SetFlashlight -> if (!torch.set(a.on)) toast("Flashlight unavailable")
            is LauncherAction.SearchApps -> screen = Screen.Drawer(focusSearch = false, query = a.query)
            is LauncherAction.Navigate -> screen = when (a.destination) {
                Destination.HOME -> Screen.Home
                Destination.DRAWER -> Screen.Drawer()
                Destination.CONTROL -> Screen.Control
                Destination.SETTINGS -> Screen.Settings
                Destination.CUSTOMIZE -> Screen.Customize()
                Destination.LOCK_STUDIO -> Screen.LockStudio
                Destination.ASSISTANT -> Screen.Assistant
                Destination.THEMES -> Screen.Themes
                Destination.WALLPAPER_PICKER -> Screen.Customize(0)
            }
        }
    }
}

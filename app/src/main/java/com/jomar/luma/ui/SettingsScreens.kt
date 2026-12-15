package com.jomar.luma.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jomar.luma.BuildConfig
import com.jomar.luma.LauncherViewModel
import com.jomar.luma.Screen
import com.jomar.luma.core.Accent
import com.jomar.luma.core.IconSize
import com.jomar.luma.core.PerformanceMode
import com.jomar.luma.core.ThemeMode
import com.jomar.luma.core.WallpaperPreset
import com.jomar.luma.data.HomeWidget
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

private val Blue = Color(0xFF2F7BFF)
private val Green = Color(0xFF30C85E)
private val Orange = Color(0xFFFF9F0A)
private val Purple = Color(0xFF8E5CFF)
private val Pink = Color(0xFFFF4F8B)
private val Red = Color(0xFFFF453A)
private val Gray = Color(0xFF8A8F9C)
private val Teal = Color(0xFF2EC4C9)
private val Indigo = Color(0xFF5E5CE6)

@Composable
private fun ScrollPage(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp), content = content)
}

// ---------------- Main Settings (iOS-style grouped list) ----------------

@Composable
fun SettingsScreen(vm: LauncherViewModel, onRequestDefault: () -> Unit) {
    val t = LocalGlass.current
    val st by vm.status.collectAsStateWithLifecycle()
    val s by vm.settings.collectAsStateWithLifecycle()
    var q by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { vm.refreshStatus() }

    data class Entry(val group: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector, val color: Color, val title: String, val value: String?, val onClick: () -> Unit)
    val sys = vm.system
    val entries = listOf(
        Entry(0, Icons.Filled.Wifi, Blue, "Wi-Fi", if (st.wifi) "On" else "Off") { sys.openWifi() },
        Entry(0, Icons.Filled.Bluetooth, Blue, "Bluetooth", if (st.bluetooth) "On" else "Off") { sys.openBluetooth() },
        Entry(0, Icons.Filled.SignalCellularAlt, Green, "Mobile Network", null) { sys.openMobileData() },
        Entry(0, Icons.Filled.WifiTethering, Green, "Personal Hotspot", null) { sys.openHotspot() },
        Entry(0, Icons.Filled.SettingsEthernet, Gray, "More Connections", null) { sys.openSystemSettings() },
        Entry(1, Icons.Filled.Palette, Teal, "Wallpaper & Style", s.wallpaperPreset.label.takeIf { !s.customWallpaper } ?: "Photo") { vm.screen = Screen.Customize(0) },
        Entry(1, Icons.Filled.GridView, Indigo, "Home Screen", "${s.columns} columns") { vm.screen = Screen.HomeSettings },
        Entry(1, Icons.Filled.Widgets, Purple, "Widgets", "${s.widgets.size} on Home") { vm.screen = Screen.WidgetSettings },
        Entry(1, Icons.Filled.Lock, Blue, "Lock Screen Style", s.lockClock.label) { vm.screen = Screen.LockStudio },
        Entry(1, Icons.Filled.AutoAwesome, Pink, "Themes", null) { vm.screen = Screen.Themes },
        Entry(1, Icons.Filled.SmartToy, Indigo, "Launcher Assistant", "On-device") { vm.screen = Screen.Assistant },
        Entry(2, Icons.Filled.Speed, Orange, "Performance", s.performance.label) { vm.screen = Screen.Performance },
        Entry(2, Icons.Filled.AccessibilityNew, Blue, "Accessibility", null) { vm.screen = Screen.Accessibility },
        Entry(2, Icons.Filled.LightMode, Blue, "Display & Brightness", null) { sys.openDisplay() },
        Entry(2, Icons.Filled.VolumeUp, Pink, "Sounds & Vibration", null) { sys.openSound() },
        Entry(2, Icons.Filled.Notifications, Red, "Notifications", null) { sys.openNotifications() },
        Entry(2, Icons.Filled.Security, Blue, "Security & Privacy", null) { sys.openSecurity() },
        Entry(3, Icons.Filled.Info, Gray, "About Luma Glass", "v${BuildConfig.VERSION_NAME}") { vm.screen = Screen.About },
    )

    ScrollPage {
        Text("Settings", color = t.text, fontSize = 32.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 12.dp))
        GlassSearchField(q, { q = it }, "Search settings…", Modifier.padding(horizontal = 16.dp))
        Spacer(Modifier.height(16.dp))
        if (q.isBlank()) {
            // Header card like a profile row.
            GlassGroup {
                Row(Modifier.fillMaxWidth().clickable { if (!st.isDefaultHome) onRequestDefault() }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(Brush.linearGradient(listOf(t.accent, Color(0xFFB39BFF), Color(0xFF79E4E8)))), contentAlignment = Alignment.Center) {
                        Text("L", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Luma Glass", color = t.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (st.isDefaultHome) "Default Home app" else "Tap to set as default Home", color = if (st.isDefaultHome) t.text2 else t.accent, fontSize = 12.sp)
                    }
                    Icon(if (st.isDefaultHome) Icons.Filled.CheckCircle else Icons.Filled.Home, null, tint = t.accent)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        val shown = entries.filter { q.isBlank() || it.title.contains(q, ignoreCase = true) }
        shown.groupBy { it.group }.forEach { (_, list) ->
            GlassGroup {
                list.forEachIndexed { i, e ->
                    SettingRow(e.icon, e.color, e.title, value = e.value, onClick = e.onClick)
                    if (i != list.lastIndex) RowDivider()
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

// ---------------- Customize: Wallpaper / Icons / Color / Style ----------------

@Composable
fun CustomizeScreen(vm: LauncherViewModel, startTab: Int) {
    val t = LocalGlass.current
    val s by vm.settings.collectAsStateWithLifecycle()
    val wp by vm.wallpaper.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(startTab) }
    val thumbs by produceState<Map<WallpaperPreset, ImageBitmap>>(emptyMap()) { value = vm.wallpaperStore.thumbnails() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) vm.previewPhoto(uri) }
    var confirmReset by remember { mutableStateOf(false) }
    if (confirmReset) {
        GlassDialog("Reset look?", onDismiss = { confirmReset = false }, confirmText = "Reset", onConfirm = { confirmReset = false; vm.resetLook() }) {
            Text("Colors, glass, icon size and wallpaper go back to the defaults. Your apps, dock and widgets stay as they are.", color = t.text2, fontSize = 14.sp)
        }
    }

    Column(Modifier.fillMaxSize()) {
        GlassTopBar("Customize", onBack = { vm.screen = Screen.Settings }, onDone = { vm.screen = Screen.Home })
        GlassSegmented(listOf(0, 1, 2, 3), tab, { listOf("Wallpaper", "Icons", "Color", "Style")[it] }, { tab = it }, Modifier.padding(horizontal = 16.dp))
        ScrollPage {
            Spacer(Modifier.height(16.dp))
            when (tab) {
                0 -> {
                    // Current wallpaper preview, centered phone frame.
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(Modifier.width(170.dp).aspectRatio(9f / 19.5f).clip(RoundedCornerShape(28.dp)).border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(28.dp))) {
                            wp?.let { Image(it.sharp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassButton("Choose photo", Icons.Filled.AddPhotoAlternate, Modifier.weight(1f)) {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    }
                    Text("Tap a wallpaper to compare it with your current one before applying.", color = t.text2, fontSize = TypeScale.footnote,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp))
                    SectionTitle("Luma wallpapers")
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(WallpaperPreset.entries, key = { it.name }) { p ->
                            val sel = !s.customWallpaper && s.wallpaperPreset == p
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier.width(84.dp).aspectRatio(9f / 19.5f).clip(RoundedCornerShape(16.dp))
                                        .border(if (sel) 2.dp else 0.6.dp, if (sel) t.accent else Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                                        .clickable(onClickLabel = "Preview ${p.label}") { vm.previewPreset(p) },
                                ) { thumbs[p]?.let { Image(it, p.label, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
                                Text(p.label, color = if (sel) t.text else t.text2, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                    SectionTitle("Dim wallpaper on Home")
                    GlassGroup { GlassSlider(s.wallpaperDim, { v -> vm.update { it.copy(wallpaperDim = v) } }, Modifier.padding(horizontal = 14.dp), 0f..0.6f) }
                    SectionTitle("Use on Android")
                    GlassGroup {
                        SettingRow(Icons.Filled.Lock, Blue, "Set as lock screen wallpaper", chevron = false, onClick = { vm.applyWallpaperToSystem(lock = true, home = false) })
                        RowDivider()
                        SettingRow(Icons.Filled.Wallpaper, Teal, "Set as system wallpaper", subtitle = "Home + lock, for other apps too", chevron = false, onClick = { vm.applyWallpaperToSystem(lock = true, home = true) })
                    }
                }
                1 -> {
                    SectionTitle("Icon size")
                    GlassSegmented(IconSize.entries, s.iconSize, { it.label }, { v -> vm.update { it.copy(iconSize = v) } }, Modifier.padding(horizontal = 16.dp))
                    SectionTitle("Home grid")
                    GlassSegmented(listOf(3, 4, 5, 6), s.columns, { "$it columns" }, { v -> vm.update { it.copy(columns = v) } }, Modifier.padding(horizontal = 16.dp))
                    Spacer(Modifier.height(14.dp))
                    GlassGroup {
                        SwitchRow(Icons.Filled.TextFields, Gray, "Show app names", checked = s.showLabels) { v -> vm.update { it.copy(showLabels = v) } }
                    }
                }
                2 -> {
                    SectionTitle("Accent")
                    GlassGroup {
                        SettingRow(Icons.Filled.Colorize, Teal, "Match wallpaper", subtitle = if (wp?.accent != null) "Uses a color sampled from your wallpaper" else "This wallpaper has no strong color, so your chosen accent is used",
                            chevron = false, onClick = { vm.update { it.copy(matchWallpaperAccent = !it.matchWallpaperAccent) } }) {
                            wp?.accent?.let { a -> Box(Modifier.padding(end = 10.dp).size(22.dp).clip(CircleShape).background(Color(a.toInt()))) }
                            GlassSwitch(s.matchWallpaperAccent) { v -> vm.update { it.copy(matchWallpaperAccent = v) } }
                        }
                    }
                    SectionTitle("Or pick a color")
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Accent.entries.forEach { a ->
                            val c = Color(a.argb.toInt())
                            val sel = !s.matchWallpaperAccent && s.accentArgb == a.argb
                            Box(
                                Modifier.size(40.dp).clip(CircleShape)
                                    .background(Brush.radialGradient(listOf(androidx.compose.ui.graphics.lerp(c, Color.White, 0.35f), c)))
                                    .border(if (sel) 2.5.dp else 0.8.dp, if (sel) Color.White else Color.White.copy(alpha = 0.3f), CircleShape)
                                    .semantics { contentDescription = a.label + if (sel) ", selected" else "" }
                                    .clickable { vm.update { it.copy(accentArgb = a.argb, activeThemeId = null, matchWallpaperAccent = false) } },
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    GlassGroup {
                        SwitchRow(Icons.Filled.BlurOn, Indigo, "Glass Effect", checked = s.glassEnabled) { v -> vm.update { it.copy(glassEnabled = v) } }
                    }
                    SectionTitle("Glass opacity")
                    GlassGroup { GlassSlider(s.glassOpacity, { v -> vm.update { it.copy(glassOpacity = v) } }, Modifier.padding(horizontal = 14.dp), 0.2f..1f) }
                }
                else -> {
                    SectionTitle("Launcher appearance")
                    GlassSegmented(ThemeMode.entries, s.themeMode, { it.label }, { v -> vm.update { it.copy(themeMode = v) } }, Modifier.padding(horizontal = 16.dp))
                    SectionTitle("Corner roundness")
                    GlassGroup { GlassSlider(s.cornerRadius.toFloat(), { v -> vm.update { it.copy(cornerRadius = v.toInt()) } }, Modifier.padding(horizontal = 14.dp), 8f..36f) }
                    Spacer(Modifier.height(14.dp))
                    GlassGroup {
                        SettingRow(Icons.Filled.AutoAwesome, Pink, "Themes", onClick = { vm.screen = Screen.Themes })
                        RowDivider()
                        SettingRow(Icons.Filled.Restore, Gray, "Reset look to default", subtitle = "Colors, glass, icons and wallpaper. Your apps and layout stay.", chevron = false, onClick = { confirmReset = true })
                    }
                }
            }
        }
    }
}

// ---------------- Home Screen settings ----------------

@Composable
fun HomeSettingsScreen(vm: LauncherViewModel) {
    val s by vm.settings.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        GlassTopBar("Home Screen", onBack = { vm.screen = Screen.Settings })
        ScrollPage {
            SectionTitle("Grid (columns × 6 rows)")
            GlassSegmented(listOf(3, 4, 5), s.columns.coerceIn(3, 5), { "$it × 6" }, { v -> vm.update { it.copy(columns = v) } }, Modifier.padding(horizontal = 16.dp))
            SectionTitle("Icon size")
            GlassSegmented(IconSize.entries, s.iconSize, { it.label }, { v -> vm.update { it.copy(iconSize = v) } }, Modifier.padding(horizontal = 16.dp))
            SectionTitle("Icon shape")
            GlassSegmented(com.jomar.luma.data.IconShape.entries, s.iconShape, { it.label }, { v -> vm.update { it.copy(iconShape = v) } }, Modifier.padding(horizontal = 16.dp))
            SectionTitle("Icon style")
            GlassSegmented(com.jomar.luma.data.IconStyle.entries, s.iconStyle, { it.label }, { v -> vm.update { it.copy(iconStyle = v) } }, Modifier.padding(horizontal = 16.dp))
            Text("Tinted uses your accent color. Turn on Match wallpaper in Customize to tint icons from your wallpaper.", color = LocalGlass.current.text2, fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp))
            Spacer(Modifier.height(14.dp))
            GlassGroup {
                SwitchRow(Icons.Filled.TextFields, Gray, "Show app names", checked = s.showLabels) { v -> vm.update { it.copy(showLabels = v) } }
                RowDivider()
                SwitchRow(Icons.Filled.Search, Blue, "Search pill above the dock", checked = s.showSearchBar) { v -> vm.update { it.copy(showSearchBar = v) } }
            }
            SectionTitle("Gestures")
            GlassGroup {
                SettingRow(Icons.Filled.ArrowDownward, Indigo, "Swipe down", value = "Search", chevron = false)
                RowDivider()
                SettingRow(Icons.Filled.SouthWest, Indigo, "Swipe down from top-right", value = "Control Center", chevron = false)
                RowDivider()
                SettingRow(Icons.Filled.ArrowUpward, Indigo, "Swipe up", value = "All apps A–Z", chevron = false)
                RowDivider()
                SettingRow(Icons.Filled.East, Indigo, "Swipe right on first page", value = "Today", chevron = false)
                RowDivider()
                SettingRow(Icons.Filled.West, Indigo, "Swipe left on last page", value = "App Library", chevron = false)
                RowDivider()
                SettingRow(Icons.Filled.TouchApp, Indigo, "Long-press empty space", value = "Edit Home", chevron = false)
            }
            SectionTitle("Hidden apps")
            GlassGroup {
                SettingRow(Icons.Filled.VisibilityOff, Gray, "Hidden apps", value = "${s.hiddenApps.size}", onClick = { vm.screen = Screen.Drawer(hidden = true) })
            }
        }
    }
}

// ---------------- Widgets settings (with Photo widget) ----------------

@Composable
fun WidgetSettingsScreen(vm: LauncherViewModel) {
    val t = LocalGlass.current
    val s by vm.settings.collectAsStateWithLifecycle()
    val photo by vm.photo.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val st by vm.status.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) vm.importPhoto(uri) }
    fun toggle(w: HomeWidget, on: Boolean) = vm.update { if (on) (if (w in it.widgets) it else it.copy(widgets = it.widgets + w)) else it.copy(widgets = it.widgets - w) }
    fun move(w: HomeWidget, d: Int) = vm.update {
        val l = it.widgets.toMutableList(); val i = l.indexOf(w); val j = (i + d).coerceIn(0, l.lastIndex)
        if (i < 0 || i == j) it else { l.removeAt(i); l.add(j, w); it.copy(widgets = l) }
    }

    Column(Modifier.fillMaxSize()) {
        GlassTopBar("Widgets", onBack = { vm.screen = Screen.Settings })
        ScrollPage {
            SectionTitle("Preview")
            Row(Modifier.fillMaxWidth().height(150.dp).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CalendarWidget(now, Modifier.weight(1.4f).fillMaxHeight()) {}
                BatteryWidget(st.batteryPercent, st.charging, Modifier.weight(1f).fillMaxHeight()) {}
            }
            Spacer(Modifier.height(12.dp))
            PhotoWidget(photo, Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(170.dp)) {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            SectionTitle("On Home (first two sit at the top, the third goes on page 2)")
            GlassGroup {
                HomeWidget.entries.forEachIndexed { i, w ->
                    val on = w in s.widgets
                    val icon = when (w) { HomeWidget.CALENDAR -> Icons.Filled.CalendarMonth; HomeWidget.BATTERY -> Icons.Filled.BatteryFull; HomeWidget.PHOTO -> Icons.Filled.Photo }
                    SettingRow(icon, listOf(Red, Green, Orange)[i], w.label, subtitle = if (on) "Position ${s.widgets.indexOf(w) + 1}" else null, chevron = false, onClick = { toggle(w, !on) }) {
                        if (on) {
                            Icon(Icons.Filled.KeyboardArrowUp, "Earlier", tint = t.text2, modifier = Modifier.clip(CircleShape).clickable { move(w, -1) }.padding(6.dp))
                            Icon(Icons.Filled.KeyboardArrowDown, "Later", tint = t.text2, modifier = Modifier.clip(CircleShape).clickable { move(w, 1) }.padding(6.dp))
                        }
                        GlassSwitch(on) { v -> if (w == HomeWidget.PHOTO && v && !s.hasPhoto) picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) else toggle(w, v) }
                    }
                    if (i != HomeWidget.entries.lastIndex) RowDivider()
                }
            }
            SectionTitle("Photo widget")
            GlassGroup {
                SettingRow(Icons.Filled.AddPhotoAlternate, Orange, if (s.hasPhoto) "Change photo" else "Choose photo", onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                })
                if (s.hasPhoto) {
                    RowDivider()
                    SettingRow(Icons.Filled.Delete, Red, "Remove photo", chevron = false, onClick = { vm.update { it.copy(hasPhoto = false, widgets = it.widgets - HomeWidget.PHOTO) } })
                }
            }
            Text("Photos stay on your phone. Luma keeps a small copy for the widget only.", color = t.text2, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp))
        }
    }
}

// ---------------- Performance ----------------

@Composable
fun PerformanceScreen(vm: LauncherViewModel) {
    val t = LocalGlass.current
    val s by vm.settings.collectAsStateWithLifecycle()
    val st by vm.status.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        GlassTopBar("Performance", onBack = { vm.screen = Screen.Settings })
        ScrollPage {
            SectionTitle("Mode")
            GlassSegmented(PerformanceMode.entries, s.performance, { it.label }, { v -> vm.update { it.copy(performance = v) } }, Modifier.padding(horizontal = 16.dp))
            val desc = when (s.performance) {
                PerformanceMode.AUTO -> "Full glass. Switches to lite glass when Android Battery Saver is on" + (if (st.powerSave) " (on now)." else ".")
                PerformanceMode.SMOOTH -> "Full glass and asks Android for your screen's highest refresh rate (90/120 Hz) while Luma is open. Uses a bit more battery."
                PerformanceMode.BATTERY_SAVER -> "Lite glass: no highlights, no press animations. Lightest on the CPU and GPU."
            }
            Text(desc, color = t.text2, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp))
            GlassGroup {
                SettingRow(Icons.Filled.BatterySaver, Green, "Android Battery Saver", value = if (st.powerSave) "On" else "Off", onClick = { vm.system.openBatterySaver() })
            }
            SectionTitle("Built for Helio G100")
            Text("Glass is drawn from a tiny pre-blurred copy of your wallpaper, so there's no live blur every frame. Nothing animates while you're not touching the screen.",
                color = t.text2, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 22.dp))
        }
    }
}

// ---------------- Accessibility ----------------

@Composable
fun AccessibilityScreen(vm: LauncherViewModel) {
    val s by vm.settings.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        GlassTopBar("Accessibility", onBack = { vm.screen = Screen.Settings })
        ScrollPage {
            Spacer(Modifier.height(12.dp))
            GlassGroup {
                SwitchRow(Icons.Filled.Opacity, Blue, "Reduce transparency", subtitle = "Solid panels for easier reading", checked = s.reduceTransparency) { v -> vm.update { it.copy(reduceTransparency = v) } }
                RowDivider()
                SwitchRow(Icons.Filled.Animation, Purple, "Reduce motion", subtitle = "No press or screen animations", checked = s.reduceMotion) { v -> vm.update { it.copy(reduceMotion = v) } }
                RowDivider()
                SettingRow(Icons.Filled.FormatSize, Gray, "Large icons", value = s.iconSize.label, onClick = { vm.update { it.copy(iconSize = IconSize.LARGE) } })
            }
        }
    }
}

// ---------------- About & privacy ----------------

@Composable
fun AboutScreen(vm: LauncherViewModel) {
    val t = LocalGlass.current
    Column(Modifier.fillMaxSize()) {
        GlassTopBar("About", onBack = { vm.screen = Screen.Settings })
        ScrollPage {
            SectionTitle("Luma Glass Launcher ${BuildConfig.VERSION_NAME}")
            GlassGroup {
                Text(
                    "• A Home app with a liquid-glass look, made with original art.\n" +
                        "• Works fully offline. No accounts, no ads, no trackers, no internet permission.\n" +
                        "• The AI assistant runs on your phone and can only change launcher settings and open apps.\n" +
                        "• Lock Screen Style is a preview studio. Android's real lock screen and your PIN stay untouched.\n" +
                        "• Themes are data-only ZIPs (images + manifest). Code, APKs and scripts are rejected.",
                    color = t.text, fontSize = 14.sp, lineHeight = 21.sp, modifier = Modifier.padding(16.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            GlassGroup {
                SettingRow(Icons.Filled.Home, Blue, "Default Home app settings", onClick = { vm.system.open(android.content.Intent(android.provider.Settings.ACTION_HOME_SETTINGS)) })
            }
        }
    }
}

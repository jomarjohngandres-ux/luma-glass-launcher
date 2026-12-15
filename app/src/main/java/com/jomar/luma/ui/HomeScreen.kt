package com.jomar.luma.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jomar.luma.LauncherViewModel
import com.jomar.luma.Screen
import com.jomar.luma.data.AppEntry
import com.jomar.luma.data.HomeWidget
import java.time.LocalDateTime
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import java.time.format.TextStyle as JTextStyle
import java.util.Locale
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.StartOffset
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Dialog
import com.jomar.luma.core.HomeLayout
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** One Home slot: an app or a folder. */
private sealed interface HomeItem {
    val key: String
    data class App(val app: AppEntry) : HomeItem { override val key get() = app.key }
    data class Fold(val id: String, val name: String, val apps: List<AppEntry>) : HomeItem { override val key get() = HomeLayout.folderKey(id) }
}

private const val ROWS = 6

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(vm: LauncherViewModel, onRequestDefault: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val photo by vm.photo.collectAsStateWithLifecycle()
    val t = LocalGlass.current
    val labelColor = if (t.homeTextDark) Color(0xFF14171F) else Color.White
    val byKey = remember(apps) { apps.associateBy { it.key } }
    val items: List<HomeItem> = remember(s.homeApps, s.folders, byKey) {
        s.homeApps.mapNotNull { k ->
            if (HomeLayout.isFolder(k)) s.folders.firstOrNull { it.id == HomeLayout.folderId(k) }?.let { f ->
                HomeItem.Fold(f.id, f.name, f.apps.mapNotNull { byKey[it] }).takeIf { it.apps.isNotEmpty() }
            } else byKey[k]?.let { HomeItem.App(it) }
        }
    }
    val dockApps = remember(s.dockApps, byKey) { s.dockApps.mapNotNull { byKey[it] } }
    val widgets = s.widgets.filter { it != HomeWidget.PHOTO || s.hasPhoto }
    val firstRow = widgets.take(2)
    val secondPageWidget = widgets.getOrNull(2)

    // 4x6 grid: widgets take two rows.
    val cols = s.columns
    val cap0 = cols * (ROWS - if (firstRow.isNotEmpty()) 2 else 0)
    val cap1 = cols * (ROWS - if (secondPageWidget != null) 2 else 0)
    val capN = cols * ROWS
    val rest0 = (items.size - cap0).coerceAtLeast(0)
    val homePages = 1 + if (rest0 == 0 && secondPageWidget == null && !vm.editingHome) 0 else {
        val afterP1 = (rest0 - cap1).coerceAtLeast(0)
        1 + (afterP1 + capN - 1) / capN
    }
    fun pageRange(page: Int): IntRange {
        val start = when (page) { 0 -> 0; 1 -> cap0; else -> cap0 + cap1 + (page - 2) * capN }
        val count = when (page) { 0 -> cap0; 1 -> cap1; else -> capN }
        return start until (start + count).coerceAtMost(items.size)
    }
    // Pager: [Today] + home pages + [App Library]
    val total = homePages + 2
    val pager = rememberPagerState(initialPage = 1) { total }
    LaunchedEffect(vm.homeResetTick) { if (vm.homeResetTick > 0) pager.animateScrollToPage(1) }
    val currentHome = (pager.currentPage - 1).coerceIn(0, homePages - 1)

    var menuFor by remember { mutableStateOf<AppEntry?>(null) }
    var folderMenu by remember { mutableStateOf<HomeItem.Fold?>(null) }
    var addSheet by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val threshold = with(density) { 70.dp.toPx() }

    // ---- drag & drop state (edit mode) ----
    val bounds = remember { HashMap<String, Rect>() }
    var dockBounds by remember { mutableStateOf(Rect.Zero) }
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    var screenW by remember { mutableStateOf(0f) }
    val edge = with(density) { 28.dp.toPx() }

    fun drop() {
        val k = dragKey ?: return
        dragKey = null
        val p = dragPos
        if (dockBounds.contains(p) && !HomeLayout.isFolder(k)) { if (k !in s.dockApps) vm.toggleDock(k); return }
        val target = bounds.entries.firstOrNull { (key, r) -> key != k && r.contains(p) && key in s.homeApps }
        if (target != null) {
            val r = target.value
            val nearCenter = (p - r.center).getDistance() < r.width * 0.28f
            if (nearCenter && !HomeLayout.isFolder(k)) vm.dropOnto(k, target.key)
            else vm.moveHomeItem(k, s.homeApps.indexOf(target.key))
        } else {
            // Empty space: end of the page it was dropped on.
            val range = pageRange(currentHome)
            val idx = if (range.isEmpty()) range.first.coerceAtMost(s.homeApps.size) else range.last
            vm.moveHomeItem(k, idx.coerceAtMost(s.homeApps.lastIndex))
        }
    }

    // Hold an icon at the screen edge to carry it to the next page.
    LaunchedEffect(dragKey) {
        while (dragKey != null) {
            delay(120)
            val x = dragPos.x
            if (x < edge && pager.currentPage > 1) { pager.animateScrollToPage(pager.currentPage - 1); delay(650) }
            else if (screenW > 0 && x > screenW - edge && pager.currentPage < homePages) { pager.animateScrollToPage(pager.currentPage + 1); delay(650) }
        }
    }

    Box(
        Modifier.fillMaxSize()
            .onGloballyPositioned { screenW = it.size.width.toFloat() }
            .pointerInput(Unit) {
                var total0 = 0f
                var start = Offset.Zero
                detectVerticalDragGestures(
                    onDragStart = { total0 = 0f; start = it },
                    onDragEnd = {
                        when {
                            total0 > threshold && start.x > size.width * 0.55f && start.y < size.height * 0.2f -> vm.screen = Screen.Control
                            total0 > threshold -> vm.screen = Screen.Spotlight
                            total0 < -threshold -> vm.screen = Screen.Drawer()
                        }
                    },
                    onVerticalDrag = { change, dy -> total0 += dy; change.consume() },
                )
            }
            .pointerInput(Unit) { detectTapGestures(onLongPress = { vm.editingHome = true }, onTap = { if (vm.editingHome) vm.editingHome = false }) },
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            if (vm.editingHome) {
                EditBar(onAdd = { addSheet = true }, onDone = { vm.editingHome = false })
            } else if (!status.isDefaultHome && !s.onboardingDismissed && s.onboardingDone) {
                DefaultHomeBanner(onSet = onRequestDefault, onDismiss = { vm.update { it.copy(onboardingDismissed = true) } })
            }
            HorizontalPager(
                state = pager, modifier = Modifier.weight(1f),
                beyondViewportPageCount = if (dragKey != null) 1 else 0,
                key = { it },
            ) { page ->
                when (page) {
                    0 -> TodayView(vm)
                    total - 1 -> LibraryPage(vm)
                    else -> {
                        val hp = page - 1
                        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp)) {
                            val widgetHere = if (hp == 0) firstRow else if (hp == 1) listOfNotNull(secondPageWidget) else emptyList()
                            val gridRows = ROWS - if (widgetHere.isNotEmpty()) 2 else 0
                            if (widgetHere.isNotEmpty()) {
                                Row(Modifier.fillMaxWidth().weight(2f).padding(horizontal = 4.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    widgetHere.forEach { w ->
                                        val weight = if (widgetHere.size == 1) 1f else if (w == HomeWidget.CALENDAR) 1.45f else 1f
                                        WidgetSlot(w, Modifier.weight(weight).fillMaxHeight(), vm, now, status.batteryPercent, status.charging, photo)
                                    }
                                }
                            }
                            val pageItems = pageRange(hp).map { items[it] }
                            if (hp == 0 && items.isEmpty() && apps.isNotEmpty() && s.layoutInitialized) {
                                EmptyState(Icons.Filled.Apps, "Your Home is empty", "Swipe left for the App Library, or long-press any app there.",
                                    actionText = "Open App Library", onAction = { vm.screen = Screen.Drawer() })
                            }
                            Column(Modifier.fillMaxWidth().weight(gridRows.toFloat())) {
                                for (r in 0 until gridRows) {
                                    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                        for (c in 0 until cols) {
                                            val item = pageItems.getOrNull(r * cols + c)
                                            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                                                if (item != null) key(item.key) {
                                                    HomeCell(
                                                        item, vm.editingHome, dragKey == item.key, labelColor, t.reduceMotion,
                                                        onBounds = { bounds[item.key] = it },
                                                        onGone = { bounds.remove(item.key) },
                                                        onOpen = {
                                                            when (item) {
                                                                is HomeItem.App -> if (vm.editingHome) menuFor = item.app else vm.launch(item.app)
                                                                is HomeItem.Fold -> vm.openFolderId = item.id
                                                            }
                                                        },
                                                        onMenu = { when (item) { is HomeItem.App -> menuFor = item.app; is HomeItem.Fold -> folderMenu = item } },
                                                        onRemove = { when (item) { is HomeItem.App -> menuFor = item.app; is HomeItem.Fold -> folderMenu = item } },
                                                        onDragStart = { off -> dragKey = item.key; dragPos = (bounds[item.key]?.topLeft ?: Offset.Zero) + off },
                                                        onDrag = { d -> dragPos += d },
                                                        onDragEnd = { drop() },
                                                        onDragCancel = { dragKey = null },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            PageDots(total, pager.currentPage, labelColor)
            if (s.showSearchBar && pager.currentPage in 1..homePages) {
                SearchPill(labelColor) { vm.screen = Screen.Spotlight }
            }
            Spacer(Modifier.height(6.dp))
            Box(Modifier.onGloballyPositioned { dockBounds = it.boundsInRoot() }) {
                Dock(dockApps, onOpen = { vm.launch(it) }, onMenu = { menuFor = it }, highlight = dragKey != null && dockBounds.contains(dragPos))
            }
            Spacer(Modifier.height(10.dp))
        }

        // The icon under your finger while dragging.
        dragKey?.let { k ->
            val sizePx = with(density) { t.iconSize.toPx() }
            Box(Modifier.offset { IntOffset((dragPos.x - sizePx / 2).roundToInt(), (dragPos.y - sizePx / 2).roundToInt()) }
                .graphicsLayer { scaleX = 1.12f; scaleY = 1.12f; alpha = 0.95f }) {
                when (val di = items.firstOrNull { i -> i.key == k }) {
                    is HomeItem.App -> AppIcon(di.app, t.iconSize)
                    is HomeItem.Fold -> Box(Modifier.size(t.iconSize).glass(iconShape(t.iconSize), strong = true))
                    null -> Unit
                }
            }
        }
    }

    menuFor?.let { app ->
        AppMenuDialog(app, appMenuItems(app, app.key in s.homeApps, app.key in s.dockApps, app.key in s.hiddenApps, vm)) { menuFor = null }
    }
    folderMenu?.let { f ->
        GlassDialog("Folder \"${f.name}\"", onDismiss = { folderMenu = null }, confirmText = "Remove folder", onConfirm = {
            folderMenu = null; vm.removeFromHome(f.key)
        }) { Text("Removing the folder puts its ${f.apps.size} apps back on your Home. Nothing is uninstalled.", color = t.text2, fontSize = 14.sp) }
    }
    vm.openFolderId?.let { id ->
        val f = items.firstOrNull { it is HomeItem.Fold && it.id == id } as? HomeItem.Fold
        if (f == null) vm.openFolderId = null else FolderSheet(vm, f.id, f.name, f.apps, onClose = { vm.openFolderId = null })
    }
    if (addSheet) AddSheet(vm, onClose = { addSheet = false })
}

@Composable
private fun HomeCell(
    item: HomeItem,
    editing: Boolean,
    dragging: Boolean,
    labelColor: Color,
    reduceMotion: Boolean,
    onBounds: (Rect) -> Unit,
    onGone: () -> Unit,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
    onRemove: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    DisposableEffect(Unit) { onDispose { onGone() } }
    // Jiggle only while editing; never in Reduce Motion / Battery Saver.
    val wobble = if (editing && !reduceMotion) {
        val tr = rememberInfiniteTransition(label = "jiggle")
        val phase = (item.key.hashCode() and 0xFF) % 140
        tr.animateFloat(-1.6f, 1.6f, infiniteRepeatable(tween(150), RepeatMode.Reverse, StartOffset(phase)), label = "w").value
    } else 0f
    val badge: @Composable BoxScope.() -> Unit = {
        if (editing) RemoveBadge(if (item is HomeItem.App) item.app.label else "folder", onRemove)
    }
    val mod = Modifier
        .onGloballyPositioned { onBounds(it.boundsInRoot()) }
        .graphicsLayer { rotationZ = wobble; alpha = if (dragging) 0.25f else 1f }
        .then(if (editing) Modifier.pointerInput(item.key) {
            detectDragGestures(
                onDragStart = onDragStart,
                onDrag = { change, d -> change.consume(); onDrag(d) },
                onDragEnd = onDragEnd,
                onDragCancel = onDragCancel,
            )
        } else Modifier)
    when (item) {
        is HomeItem.App -> AppIconTile(item.app, onClick = onOpen, onLongClick = onMenu, modifier = mod, labelColor = labelColor, badge = badge)
        is HomeItem.Fold -> FolderTile(item.name, item.apps, onClick = onOpen, onLongClick = onMenu, modifier = mod, labelColor = labelColor, badge = badge)
    }
}

@Composable
private fun BoxScope.RemoveBadge(label: String, onClick: () -> Unit) {
    Box(
        Modifier.align(Alignment.TopStart).offset((-8).dp, (-8).dp).size(24.dp).clip(CircleShape)
            .background(Color(0xFF2A2E38).copy(alpha = 0.92f))
            .clickable(onClickLabel = "Options for $label", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Filled.Remove, "Remove or hide $label", tint = Color.White, modifier = Modifier.size(15.dp)) }
}

@Composable
private fun EditBar(onAdd: () -> Unit, onDone: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        CircleGlassButton(Icons.Filled.Add, "Add widget or change look", 40.dp, onClick = onAdd)
        Spacer(Modifier.weight(1f))
        Text("Drag to move · drop on an app for a folder", color = Color.White.copy(alpha = 0.8f), fontSize = 11.5.sp)
        Spacer(Modifier.weight(1f))
        GlassButton("Done", accent = true, onClick = onDone)
    }
}

/** Folder opened from Home: rename it, launch apps, long-press to take one out. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderSheet(vm: LauncherViewModel, id: String, name: String, apps: List<AppEntry>, onClose: () -> Unit) {
    val t = LocalGlass.current
    var title by remember(id) { mutableStateOf(name) }
    var menu by remember { mutableStateOf<AppEntry?>(null) }
    Dialog(onDismissRequest = { if (title != name) vm.renameFolder(id, title); onClose() }) {
        Column(Modifier.widthIn(max = 340.dp).fillMaxWidth().glass(RoundedCornerShape(32.dp), strong = true).padding(20.dp)) {
            BasicTextField(
                title, { title = it.take(24) }, singleLine = true,
                textStyle = TextStyle(color = t.text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
                cursorBrush = SolidColor(t.accent), modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            )
            apps.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { a ->
                        AppIconTile(a, onClick = { vm.launch(a); onClose() }, onLongClick = { menu = a }, modifier = Modifier.weight(1f), labelColor = t.text)
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Text("Tap the name to rename. Long-press an app to take it out.", color = t.text2, fontSize = 12.sp,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
        }
    }
    menu?.let { a ->
        AppMenuDialog(a, listOf(
            MenuItem(Icons.Filled.Logout, "Move out of folder") { vm.removeFromFolder(id, a.key) },
            MenuItem(Icons.Filled.Info, "App info") { vm.system.openAppInfo(a.packageName) },
            MenuItem(Icons.Filled.Delete, "Uninstall", danger = true) { vm.system.uninstall(a.packageName) },
        )) { menu = null }
    }
}

/** "+" in edit mode: widgets on/off with previews, plus wallpaper and icon style. */
@Composable
private fun AddSheet(vm: LauncherViewModel, onClose: () -> Unit) {
    val t = LocalGlass.current
    val s by vm.settings.collectAsStateWithLifecycle()
    GlassDialog("Add to Home", onDismiss = onClose, dismissText = "Done") {
        HomeWidget.entries.forEach { w ->
            val on = w in s.widgets
            SettingRow(
                when (w) { HomeWidget.CALENDAR -> Icons.Filled.CalendarMonth; HomeWidget.BATTERY -> Icons.Filled.BatteryFull; HomeWidget.PHOTO -> Icons.Filled.Photo },
                title = w.label + " widget", subtitle = if (w == HomeWidget.PHOTO && !s.hasPhoto) "Pick a photo in Widgets settings first" else null,
                chevron = false,
                onClick = { if (w == HomeWidget.PHOTO && !s.hasPhoto) { onClose(); vm.screen = Screen.WidgetSettings } else vm.update { if (on) it.copy(widgets = it.widgets - w) else it.copy(widgets = it.widgets + w) } },
            ) { GlassSwitch(on) { v -> if (w == HomeWidget.PHOTO && !s.hasPhoto) { onClose(); vm.screen = Screen.WidgetSettings } else vm.update { if (v) it.copy(widgets = it.widgets + w) else it.copy(widgets = it.widgets - w) } } }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Wallpaper", Icons.Filled.Wallpaper, Modifier.weight(1f)) { onClose(); vm.editingHome = false; vm.screen = Screen.Customize(0) }
            GlassButton("Icons", Icons.Filled.GridView, Modifier.weight(1f)) { onClose(); vm.editingHome = false; vm.screen = Screen.HomeSettings }
        }
    }
}

@Composable
private fun SearchPill(labelColor: Color, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            Modifier.height(34.dp).pressable(interaction, onClick).glass(RoundedCornerShape(17.dp)).padding(horizontal = 14.dp)
                .semantics { contentDescription = "Search" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Search, null, tint = labelColor, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Search", color = labelColor.copy(alpha = 0.9f), fontSize = 13.sp)
        }
    }
}

@Composable
private fun PageDots(count: Int, current: Int, color: Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics { contentDescription = "Page ${current + 1} of $count" }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val edgeIcon = when (i) { 0 -> Icons.Filled.WbSunny; count - 1 -> Icons.Filled.Apps; else -> null }
            if (edgeIcon != null) Icon(edgeIcon, null, tint = color.copy(alpha = if (i == current) 0.95f else 0.45f), modifier = Modifier.padding(horizontal = 3.dp).size(9.dp))
            else Box(Modifier.padding(horizontal = 3.dp).height(6.dp).width(if (i == current) 16.dp else 6.dp).clip(CircleShape)
                .background(color.copy(alpha = if (i == current) 0.92f else 0.38f)))
        }
    }
}

@Composable
private fun Dock(apps: List<AppEntry>, onOpen: (AppEntry) -> Unit, onMenu: (AppEntry) -> Unit, highlight: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(92.dp)
            .glass(RoundedCornerShape(34.dp), strong = true, tint = if (highlight) LocalGlass.current.accent.copy(alpha = 0.35f) else null)
            .padding(horizontal = 8.dp)
            .semantics { contentDescription = "Dock" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        apps.forEach { app ->
            key(app.key) {
                AppIconTile(app, onClick = { onOpen(app) }, onLongClick = { onMenu(app) }, modifier = Modifier.weight(1f), showLabel = false)
            }
        }
    }
}

@Composable
private fun HomeSearchBar(onClick: () -> Unit) {
    val t = LocalGlass.current
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth().height(50.dp).pressable(interaction, onClick).glass(RoundedCornerShape(25.dp)).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Search, null, tint = Color.White, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text("Search…", color = Color.White.copy(alpha = 0.75f), fontSize = 15.sp)
        Spacer(Modifier.weight(1f))
        Icon(Icons.Filled.AutoAwesome, "AI", tint = t.accent, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun DefaultHomeBanner(onSet: () -> Unit, onDismiss: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).glass(RoundedCornerShape(20.dp)).padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Make Luma your Home app", color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text("Set", color = LocalGlass.current.accent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onSet).padding(horizontal = 12.dp, vertical = 8.dp))
        Icon(Icons.Filled.Close, "Dismiss", tint = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.clip(CircleShape).clickable(onClick = onDismiss).padding(8.dp).size(18.dp))
    }
}

@Composable
private fun WidgetSlot(w: HomeWidget, modifier: Modifier, vm: LauncherViewModel, now: LocalDateTime, battery: Int, charging: Boolean, photo: androidx.compose.ui.graphics.ImageBitmap?) {
    when (w) {
        HomeWidget.CALENDAR -> CalendarWidget(now, modifier) { vm.system.openCalendar() }
        HomeWidget.BATTERY -> BatteryWidget(battery, charging, modifier) { vm.system.openBatterySaver() }
        HomeWidget.PHOTO -> PhotoWidget(photo, modifier) { vm.screen = Screen.WidgetSettings }
    }
}

@Composable
fun CalendarWidget(now: LocalDateTime, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val t = LocalGlass.current
    val today = now.toLocalDate()
    val weekStart = today.minusDays((today.dayOfWeek.value % 7).toLong()) // Sunday first
    val desc = "Calendar, " + now.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault()))
    GlassCard(modifier.semantics(mergeDescendants = true) { contentDescription = desc }, onClick = onClick) {
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(now.dayOfWeek.getDisplayName(JTextStyle.FULL, Locale.getDefault()).uppercase(), color = t.accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp, maxLines = 1)
                Text(now.dayOfMonth.toString(), color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Light, lineHeight = 42.sp)
                Text(now.month.getDisplayName(JTextStyle.FULL, Locale.getDefault()) + " " + now.year, color = Color.White.copy(alpha = 0.8f), fontSize = 12.5.sp, maxLines = 1)
            }
            Row(Modifier.fillMaxWidth()) {
                for (i in 0 until 7) {
                    val d = weekStart.plusDays(i.toLong())
                    val isToday = d == today
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(d.dayOfWeek.getDisplayName(JTextStyle.NARROW, Locale.getDefault()), color = Color.White.copy(alpha = 0.6f), fontSize = 10.5.sp, maxLines = 1)
                        Box(
                            Modifier.padding(top = 2.dp).size(22.dp).clip(CircleShape).background(if (isToday) t.accent else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(d.dayOfMonth.toString(), fontSize = 11.sp, maxLines = 1,
                                color = if (isToday) Color(0xFF0B0E16) else Color.White.copy(alpha = 0.9f),
                                fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BatteryWidget(percent: Int, charging: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val ring = if (percent <= 20 && !charging) Color(0xFFFF5A5F) else Color(0xFF3DDC84)
    val desc = "Battery $percent percent" + if (charging) ", charging" else ""
    GlassCard(modifier.semantics(mergeDescendants = true) { contentDescription = desc }, onClick = onClick) {
        Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.size(66.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val sw = 6.dp.toPx()
                    val inset = sw / 2
                    drawArc(Color.White.copy(alpha = 0.12f), 0f, 360f, false, Offset(inset, inset), Size(size.width - sw, size.height - sw), style = Stroke(sw))
                    drawArc(ring, -90f, 360f * percent / 100f, false, Offset(inset, inset), Size(size.width - sw, size.height - sw), style = Stroke(sw, cap = StrokeCap.Round))
                }
                Icon(if (charging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd, null, tint = ring, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text("$percent%", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
            Text(if (charging) "Charging" else "Battery", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
        }
    }
}

@Composable
fun PhotoWidget(photo: androidx.compose.ui.graphics.ImageBitmap?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    GlassCard(modifier, onClick = onClick) {
        if (photo != null) {
            Image(photo, "Photo widget", Modifier.fillMaxSize().padding(5.dp).clip(RoundedCornerShape((LocalGlass.current.radius - 5.dp).coerceAtLeast(4.dp))), contentScale = ContentScale.Crop)
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Filled.AddPhotoAlternate, null, tint = Color.White, modifier = Modifier.size(30.dp))
                Text("Add photo", color = Color.White, fontSize = 13.sp)
            }
        }
    }
}

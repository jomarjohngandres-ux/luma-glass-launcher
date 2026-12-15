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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(vm: LauncherViewModel, onRequestDefault: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val photo by vm.photo.collectAsStateWithLifecycle()
    val byKey = remember(apps) { apps.associateBy { it.key } }
    val homeApps = remember(s.homeApps, byKey) { s.homeApps.mapNotNull { byKey[it] } }
    val dockApps = remember(s.dockApps, byKey) { s.dockApps.mapNotNull { byKey[it] } }
    val widgets = s.widgets.filter { it != HomeWidget.PHOTO || s.hasPhoto }
    val firstRow = widgets.take(2)
    val secondPageWidget = widgets.getOrNull(2)

    val cols = s.columns
    val cap0 = if (firstRow.isNotEmpty()) cols * 2 else cols * (if (s.showSearchBar) 4 else 5)
    val cap1 = if (secondPageWidget != null) cols * 3 else cols * 5
    val capN = cols * 5
    val rest0 = (homeApps.size - cap0).coerceAtLeast(0)
    val pageCount = 1 + if (rest0 == 0 && secondPageWidget == null) 0 else {
        val afterP1 = (rest0 - cap1).coerceAtLeast(0)
        1 + (afterP1 + capN - 1) / capN
    }
    val pager = rememberPagerState { pageCount }
    LaunchedEffect(vm.homeResetTick) { if (vm.homeResetTick > 0) pager.animateScrollToPage(0) }

    var menuFor by remember { mutableStateOf<AppEntry?>(null) }
    val density = LocalDensity.current
    val threshold = with(density) { 70.dp.toPx() }

    Box(
        Modifier.fillMaxSize()
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        when {
                            total > threshold -> vm.screen = Screen.Control
                            total < -threshold -> vm.screen = Screen.Drawer()
                        }
                    },
                    onVerticalDrag = { change, dy -> total += dy; change.consume() },
                )
            }
            .pointerInput(Unit) { detectTapGestures(onLongPress = { vm.editingHome = true }, onTap = { if (vm.editingHome) vm.editingHome = false }) },
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            if (vm.editingHome) {
                EditBar(
                    onCustomize = { vm.editingHome = false; vm.screen = Screen.Customize(0) },
                    onWidgets = { vm.editingHome = false; vm.screen = Screen.WidgetSettings },
                    onAdd = { vm.screen = Screen.Drawer() },
                    onDone = { vm.editingHome = false },
                )
            } else if (!status.isDefaultHome && !s.onboardingDismissed && s.onboardingDone) {
                DefaultHomeBanner(onSet = onRequestDefault, onDismiss = { vm.update { it.copy(onboardingDismissed = true) } })
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f), beyondViewportPageCount = 0) { page ->
                Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    val pageApps: List<AppEntry>
                    when (page) {
                        0 -> {
                            Spacer(Modifier.height(10.dp))
                            if (firstRow.isNotEmpty()) {
                                Row(Modifier.fillMaxWidth().height(172.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    firstRow.forEachIndexed { i, w ->
                                        val weight = if (firstRow.size == 1) 1f else if (w == HomeWidget.CALENDAR) 1.45f else 1f
                                        WidgetSlot(w, Modifier.weight(weight).fillMaxHeight(), vm, now, status.batteryPercent, status.charging, photo)
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                            }
                            if (s.showSearchBar) {
                                HomeSearchBar { vm.screen = Screen.Drawer(focusSearch = true) }
                                Spacer(Modifier.height(14.dp))
                            }
                            pageApps = homeApps.take(cap0)
                        }
                        else -> {
                            Spacer(Modifier.height(10.dp))
                            if (page == 1 && secondPageWidget != null) {
                                WidgetSlot(secondPageWidget, Modifier.fillMaxWidth().height(172.dp), vm, now, status.batteryPercent, status.charging, photo)
                                Spacer(Modifier.height(16.dp))
                            }
                            val start = cap0 + if (page == 1) 0 else cap1 + (page - 2) * capN
                            val count = if (page == 1) cap1 else capN
                            pageApps = homeApps.drop(start).take(count)
                        }
                    }
                    if (page == 0 && homeApps.isEmpty() && apps.isNotEmpty() && s.layoutInitialized) {
                        EmptyState(Icons.Filled.Apps, "Your Home is empty", "Add apps from the App Library, or long-press any app there.",
                            actionText = "Open App Library", onAction = { vm.screen = Screen.Drawer() })
                    }
                    AppGrid(pageApps, cols, editing = vm.editingHome,
                        onOpen = { if (vm.editingHome) menuFor = it else vm.launch(it) },
                        onMenu = { menuFor = it },
                        onRemove = { vm.removeFromHome(it.key) })
                }
            }
            if (pageCount > 1) PageDots(pageCount, pager.currentPage)
            Spacer(Modifier.height(8.dp))
            Dock(dockApps, onOpen = { vm.launch(it) }, onMenu = { menuFor = it })
            Spacer(Modifier.height(10.dp))
        }
    }

    menuFor?.let { app ->
        AppMenuDialog(app, appMenuItems(app, app.key in s.homeApps, app.key in s.dockApps, app.key in s.hiddenApps, vm)) { menuFor = null }
    }
}

@Composable
private fun AppGrid(apps: List<AppEntry>, cols: Int, editing: Boolean, onOpen: (AppEntry) -> Unit, onMenu: (AppEntry) -> Unit, onRemove: (AppEntry) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        apps.chunked(cols).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                row.forEach { app ->
                    key(app.key) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                            AppIconTile(app, onClick = { onOpen(app) }, onLongClick = { onMenu(app) }, modifier = Modifier.fillMaxWidth())
                            if (editing) RemoveBadge(app.label) { onRemove(app) }
                        }
                    }
                }
                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun RemoveBadge(label: String, onClick: () -> Unit) {
    Box(
        Modifier.padding(end = 46.dp).size(26.dp).clip(CircleShape).glass(CircleShape, strong = true)
            .clickable(onClickLabel = "Remove $label from Home", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Filled.Remove, "Remove $label from Home", tint = Color.White, modifier = Modifier.size(16.dp)) }
}

@Composable
private fun EditBar(onCustomize: () -> Unit, onWidgets: () -> Unit, onAdd: () -> Unit, onDone: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        GlassButton("Add", Icons.Filled.Add, onClick = onAdd)
        GlassButton("Widgets", Icons.Filled.Widgets, onClick = onWidgets)
        GlassButton("Style", Icons.Filled.Palette, onClick = onCustomize)
        Spacer(Modifier.weight(1f))
        GlassButton("Done", accent = true, onClick = onDone)
    }
}

@Composable
private fun PageDots(count: Int, current: Int) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.Center) {
        repeat(count) { i ->
            Box(Modifier.padding(horizontal = 3.dp).height(6.dp).width(if (i == current) 16.dp else 6.dp).clip(CircleShape)
                .background(Color.White.copy(alpha = if (i == current) 0.92f else 0.38f)))
        }
    }
}

@Composable
private fun Dock(apps: List<AppEntry>, onOpen: (AppEntry) -> Unit, onMenu: (AppEntry) -> Unit) {
    if (apps.isEmpty()) return
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(92.dp).glass(RoundedCornerShape(34.dp)).padding(horizontal = 8.dp),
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

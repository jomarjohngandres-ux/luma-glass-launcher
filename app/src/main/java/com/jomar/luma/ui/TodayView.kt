package com.jomar.luma.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jomar.luma.LauncherViewModel
import com.jomar.luma.Screen
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Swipe right from the first Home page: a scrolling stack of glass widgets backed by real data. */
@Composable
fun TodayView(vm: LauncherViewModel) {
    val t = LocalGlass.current
    val s by vm.settings.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val photo by vm.photo.collectAsStateWithLifecycle()
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshToday() }
    var explainUsage by remember { mutableStateOf(false) }
    var explainMedia by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.refreshToday() }
    // Now Playing refreshes only while this page is on screen, and not in Battery Saver.
    LaunchedEffect(t.lite) {
        while (true) { vm.refreshNowPlaying(); if (t.lite) break; delay(2500) }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(Modifier.padding(start = 4.dp, bottom = 4.dp)) {
                Text(now.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text(now.format(DateTimeFormatter.ofPattern("MMMM d", Locale.getDefault())), color = Color.White.copy(alpha = 0.75f), fontSize = 17.sp)
            }
        }

        // Batteries: phone + connected Bluetooth audio devices.
        item {
            TodayCard("Batteries", Icons.Filled.BatteryFull) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                    BatteryRing(status.batteryPercent, if (status.charging) Icons.Filled.BatteryChargingFull else Icons.Filled.PhoneAndroid, "Phone")
                    vm.btDevices?.take(3)?.forEach { d -> BatteryRing(d.battery, Icons.Filled.Headphones, d.name) }
                }
                when {
                    vm.btDevices == null -> PermissionLine("See your earbuds and watch here", "Allow") {
                        if (Build.VERSION.SDK_INT >= 31) askPermission.launch(Manifest.permission.BLUETOOTH_CONNECT)
                    }
                    vm.btDevices!!.isEmpty() -> Text("No Bluetooth audio device connected.", color = t.text2, fontSize = 12.5.sp, modifier = Modifier.padding(top = 8.dp))
                    vm.btDevices!!.any { it.battery == null } -> Text("Some devices don't share their battery level with Android.", color = t.text2, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }

        // Calendar events.
        item {
            TodayCard("Up next", Icons.Filled.Event, onClick = { vm.system.openCalendar() }) {
                val ev = vm.events
                when {
                    ev == null -> PermissionLine("Show today's and tomorrow's events", "Allow") { askPermission.launch(Manifest.permission.READ_CALENDAR) }
                    ev.isEmpty() -> Text("No more events today or tomorrow.", color = t.text2, fontSize = 13.5.sp)
                    else -> ev.forEach { e ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(4.dp).height(34.dp).clip(RoundedCornerShape(2.dp)).background(e.color?.let { Color(it) } ?: t.accent))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(e.title, color = t.text, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(eventTime(e.begin, e.end, e.allDay), color = t.text2, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }
        }

        // Now playing.
        item {
            TodayCard("Now Playing", Icons.Filled.MusicNote) {
                NowPlayingBlock(vm, onNeedAccess = { explainMedia = true })
            }
        }

        // Screen time.
        item {
            TodayCard("Screen Time today", Icons.Filled.HourglassBottom) {
                val st = vm.screenTime
                if (st == null) PermissionLine("See how long you've used your apps today", "Allow") { explainUsage = true }
                else {
                    Text(minutes(st.totalMinutes), color = t.text, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                    val max = st.top.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                    st.top.forEach { (name, m) ->
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(name, color = t.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(110.dp))
                            Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(t.text.copy(alpha = 0.1f))) {
                                Box(Modifier.fillMaxWidth(m.toFloat() / max).fillMaxHeight().clip(CircleShape).background(t.accent))
                            }
                            Text(minutes(m), color = t.text2, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp).width(54.dp))
                        }
                    }
                }
            }
        }

        if (s.hasPhoto) item { PhotoWidget(photo, Modifier.fillMaxWidth().height(200.dp)) { vm.screen = Screen.WidgetSettings } }

        item {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                GlassButton("Edit widgets", Icons.Filled.Tune) { vm.screen = Screen.WidgetSettings }
            }
        }
    }

    if (explainUsage) {
        GlassDialog("Allow Screen Time?", onDismiss = { explainUsage = false }, confirmText = "Open settings", onConfirm = {
            explainUsage = false; vm.system.open(vm.device.usageAccessIntent())
        }, dismissText = "Not now") {
            Text("Android calls this \"Usage access\". Find Luma Glass and switch it on. Luma only adds up today's minutes per app, on your phone.", color = t.text2, fontSize = 14.sp)
        }
    }
    if (explainMedia) MediaAccessDialog(vm) { explainMedia = false }
}

@Composable
fun MediaAccessDialog(vm: LauncherViewModel, onDismiss: () -> Unit) {
    GlassDialog("Show what's playing?", onDismiss = onDismiss, confirmText = "Open settings", onConfirm = {
        onDismiss(); vm.system.open(vm.media.accessIntent())
    }, dismissText = "Not now") {
        Text("Android only shares the song title, artist and controls with apps that have \"Notification access\". Find Luma Glass and switch it on. Luma doesn't read or store your notifications.",
            color = LocalGlass.current.text2, fontSize = 14.sp)
    }
}

@Composable
fun NowPlayingBlock(vm: LauncherViewModel, onNeedAccess: () -> Unit, compact: Boolean = false) {
    val t = LocalGlass.current
    val np = vm.nowPlaying
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(if (compact) 44.dp else 54.dp).clip(RoundedCornerShape(12.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(t.accent, Color(0xFFB39BFF)))),
            contentAlignment = Alignment.Center,
        ) {
            if (np?.art != null) Image(np.art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Icon(Icons.Filled.MusicNote, null, tint = Color.White)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            when {
                np != null -> {
                    Text(np.title, color = t.text, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(listOf(np.artist, np.app).filter { it.isNotBlank() }.joinToString(" · "), color = t.text2, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                !vm.media.hasAccess() -> {
                    Text("Media controls", color = t.text, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                    Text("Tap to show song info", color = t.accent, fontSize = 12.5.sp, modifier = Modifier.clickable(onClick = onNeedAccess))
                }
                else -> {
                    Text("Nothing playing", color = t.text, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                    Text("Start music in any app", color = t.text2, fontSize = 12.sp)
                }
            }
        }
        MediaControl(Icons.Filled.SkipPrevious, "Previous track") { vm.previousTrack() }
        MediaControl(if (np?.playing == true) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (np?.playing == true) "Pause" else "Play") { vm.playPause() }
        MediaControl(Icons.Filled.SkipNext, "Next track") { vm.nextTrack() }
    }
}

@Composable
private fun MediaControl(icon: ImageVector, label: String, onClick: () -> Unit) {
    Icon(icon, label, tint = LocalGlass.current.text, modifier = Modifier.size(44.dp).clip(CircleShape).clickable(onClickLabel = label, onClick = onClick).padding(9.dp))
}

@Composable
private fun TodayCard(title: String, icon: ImageVector, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val t = LocalGlass.current
    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
            Icon(icon, null, tint = t.accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(title.uppercase(), color = t.text2, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
        }
        content()
    }
}

@Composable
private fun PermissionLine(text: String, action: String, onClick: () -> Unit) {
    val t = LocalGlass.current
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = t.text2, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(action, color = t.accent, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp))
    }
}

/** Circular battery ring; percent null = the device doesn't report it. */
@Composable
fun BatteryRing(percent: Int?, icon: ImageVector, label: String, size: Dp = 58.dp) {
    val t = LocalGlass.current
    val p = percent
    val color = when { p == null -> t.text2; p <= 20 -> Color(0xFFFF5A5F); else -> Color(0xFF3DDC84) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(size + 16.dp)
        .semantics(mergeDescendants = true) { contentDescription = "$label battery " + (p?.let { "$it percent" } ?: "unknown") }) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val st = 5.dp.toPx()
                val arc = Size(this.size.width - st, this.size.height - st)
                drawArc(Color.White.copy(alpha = 0.14f), 0f, 360f, false, Offset(st / 2, st / 2), arc, style = Stroke(st))
                if (p != null) drawArc(color, -90f, 360f * p / 100f, false, Offset(st / 2, st / 2), arc, style = Stroke(st, cap = StrokeCap.Round))
            }
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Text(p?.let { "$it%" } ?: "—", color = t.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
        Text(label, color = t.text2, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun minutes(m: Int): String = if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"

private fun eventTime(begin: Long, end: Long, allDay: Boolean): String {
    val zone = ZoneId.systemDefault()
    val b = Instant.ofEpochMilli(begin).atZone(if (allDay) ZoneId.of("UTC") else zone)
    val today = java.time.LocalDate.now(zone)
    val day = when (b.toLocalDate()) { today -> "Today"; today.plusDays(1) -> "Tomorrow"; else -> b.format(DateTimeFormatter.ofPattern("EEE, MMM d")) }
    if (allDay) return "$day · All day"
    val f = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    return "$day · ${b.format(f)} – ${Instant.ofEpochMilli(end).atZone(zone).format(f)}"
}

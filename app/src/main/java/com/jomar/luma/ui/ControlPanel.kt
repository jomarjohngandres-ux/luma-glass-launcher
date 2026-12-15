package com.jomar.luma.ui

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jomar.luma.LauncherViewModel
import com.jomar.luma.Screen
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ControlPanelScreen(vm: LauncherViewModel) {
    val t = LocalGlass.current
    val st by vm.status.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val torchOn by vm.torch.on.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.refreshStatus() }
    var volume by remember(st.volume) { mutableFloatStateOf(st.volume) }
    var bright by remember(st.brightness) { mutableFloatStateOf(st.brightness) }
    val sys = vm.system

    Column(
        Modifier.fillMaxSize()
            .pointerInput(Unit) { var total = 0f; detectVerticalDragGestures(onDragStart = { total = 0f }, onDragEnd = { if (total < -140f) vm.screen = Screen.Home }) { _, dy -> total += dy } }
            .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(now.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())), color = t.text, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text("${st.batteryPercent}%  " + now.format(DateTimeFormatter.ofPattern("h:mm", Locale.getDefault())), color = t.text, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        }
        var explainMedia by remember { mutableStateOf(false) }
        LaunchedEffect(t.lite) { while (true) { vm.refreshNowPlaying(); if (t.lite) break; kotlinx.coroutines.delay(2500) } }
        val rotation = remember(st) { sys.autoRotate() }

        // Row 1: connectivity block + now playing
        Row(Modifier.fillMaxWidth().height(172.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight().glass(RoundedCornerShape(30.dp)).padding(14.dp), verticalArrangement = Arrangement.SpaceEvenly) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    RoundToggle(Icons.Filled.AirplanemodeActive, "Airplane mode", TileState.of(st.airplane, true), Color(0xFFFF9F0A)) { sys.openAirplane() }
                    RoundToggle(Icons.Filled.SignalCellularAlt, "Mobile data", TileState.SETTINGS, Color(0xFF30D158)) { sys.openMobileData() }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    RoundToggle(Icons.Filled.Wifi, "Wi-Fi", TileState.of(st.wifi, true), Color(0xFF2F7BFF)) { sys.openWifi() }
                    RoundToggle(Icons.Filled.Bluetooth, "Bluetooth", TileState.of(st.bluetooth, true), Color(0xFF2F7BFF)) { sys.openBluetooth() }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight().glass(RoundedCornerShape(30.dp)).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                val np = vm.nowPlaying
                Text(np?.title ?: if (vm.media.hasAccess()) "Not Playing" else "Media", color = t.text, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(np?.artist?.ifBlank { np.app } ?: if (vm.media.hasAccess()) "Play something in any app" else "Tap to show song info", color = if (np == null && !vm.media.hasAccess()) t.accent else t.text2,
                    fontSize = 12.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = if (np == null && !vm.media.hasAccess()) Modifier.clickable { explainMedia = true } else Modifier)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    MediaBtn(Icons.Filled.SkipPrevious, "Previous track") { vm.previousTrack() }
                    MediaBtn(if (np?.playing == true) Icons.Filled.Pause else Icons.Filled.PlayArrow, if (np?.playing == true) "Pause" else "Play") { vm.playPause() }
                    MediaBtn(Icons.Filled.SkipNext, "Next track") { vm.nextTrack() }
                }
            }
        }

        // Row 2: utility tiles + vertical sliders
        Row(Modifier.fillMaxWidth().height(172.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val torchState = if (!vm.torch.available) TileState.UNAVAILABLE else TileState.of(torchOn, false)
                    SquareToggle(if (torchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff, "Flashlight", torchState, Color(0xFFF5F7FC), Modifier.weight(1f)) { vm.toggleTorch() }
                    SquareToggle(if (rotation) Icons.Filled.ScreenRotation else Icons.Filled.ScreenLockRotation, "Auto-rotate",
                        if (st.canWriteSettings) TileState.of(rotation, false) else TileState.PERMISSION, Color(0xFFFF453A), Modifier.weight(1f)) { vm.toggleRotation() }
                }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SquareToggle(Icons.Filled.LocationOn, "Location", TileState.of(st.location, true), Color(0xFF2F7BFF), Modifier.weight(1f)) { sys.openLocation() }
                    SquareToggle(Icons.Filled.PhotoCamera, "Camera", TileState.ACTION, Color(0xFF8A8F9C), Modifier.weight(1f)) { sys.openCamera() }
                }
            }
            VerticalSlider(bright, Icons.Filled.LightMode, "Brightness", Modifier.width(76.dp).fillMaxHeight(), enabled = st.canWriteSettings,
                onLocked = { vm.brightnessExplain = true }) { bright = it; sys.setBrightness(it) }
            VerticalSlider(volume, Icons.AutoMirrored.Filled.VolumeUp, "Media volume", Modifier.width(76.dp).fillMaxHeight(), enabled = true) { volume = it; sys.setVolume(it) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            SquareBtn(Icons.Filled.Brightness6, "Display", Modifier.weight(1f)) { sys.openDisplay() }
            SquareBtn(Icons.Filled.BatterySaver, "Battery", Modifier.weight(1f)) { sys.openBatterySaver() }
            SquareBtn(Icons.Filled.Settings, "Luma settings", Modifier.weight(1f)) { vm.screen = Screen.Settings }
        }
        Text("Wi-Fi, Bluetooth, data, airplane and location open Android's own panel: Android doesn't let launchers switch them directly. Flashlight, auto-rotate, brightness and volume change right here.",
            color = t.text2, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp))
        if (explainMedia) MediaAccessDialog(vm) { explainMedia = false }
    }

    if (vm.brightnessExplain) {
        GlassDialog(
            title = "Allow brightness control?",
            onDismiss = { vm.brightnessExplain = false },
            confirmText = "Open settings",
            onConfirm = { vm.brightnessExplain = false; sys.requestWriteSettings() },
            dismissText = "Not now",
        ) {
            Text("To move the brightness slider, Android needs you to turn on \"Modify system settings\" for Luma Glass. Luma only changes screen brightness with it.",
                color = t.text2, fontSize = 14.sp)
        }
    }
}

private enum class TileState(val label: String, val active: Boolean) {
    ON("On, opens settings", true), OFF("Off, opens settings", false),
    ON_DIRECT("On", true), OFF_DIRECT("Off", false),
    SETTINGS("Opens settings", false), ACTION("Open", false), UNAVAILABLE("Not available", false), PERMISSION("Needs permission", false);

    companion object {
        fun of(on: Boolean, opensSettings: Boolean) = when {
            opensSettings && on -> ON
            opensSettings -> OFF
            on -> ON_DIRECT
            else -> OFF_DIRECT
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text.uppercase(), color = LocalGlass.current.text2, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp,
        modifier = Modifier.padding(start = 6.dp, top = 6.dp).semantics { heading() })
}

@Composable
private fun RoundToggle(icon: ImageVector, title: String, state: TileState, color: Color, onClick: () -> Unit) {
    val t = LocalGlass.current
    Box(
        Modifier.size(54.dp).clip(CircleShape)
            .background(if (state.active) color else t.text.copy(alpha = 0.14f))
            .semantics { contentDescription = title; stateDescription = state.label; role = Role.Button }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp)) }
}

@Composable
private fun SquareToggle(icon: ImageVector, title: String, state: TileState, color: Color, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalGlass.current
    val on = state.active
    val bg = if (on) color else Color.Transparent
    Column(
        modifier.fillMaxHeight().glass(RoundedCornerShape(24.dp), tint = if (on) color.copy(alpha = 0.92f) else null)
            .semantics(mergeDescendants = true) { contentDescription = title; stateDescription = state.label; role = Role.Button }
            .then(if (state == TileState.UNAVAILABLE) Modifier else Modifier.clickable(onClick = onClick))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        val fg = if (on && color == Color(0xFFF5F7FC)) Color(0xFF0B0E16) else if (state == TileState.UNAVAILABLE) t.text2 else if (on) Color.White else t.text
        Icon(icon, null, tint = fg, modifier = Modifier.size(24.dp))
        Text(state.label, color = fg.copy(alpha = 0.85f), fontSize = 10.5.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
        if (bg == Color.Transparent) Unit
    }
}

/** Tall Liquid Glass slider: drag up/down, or use TalkBack's adjust actions. */
@Composable
private fun VerticalSlider(value: Float, icon: ImageVector, label: String, modifier: Modifier, enabled: Boolean, onLocked: (() -> Unit)? = null, onChange: (Float) -> Unit) {
    val t = LocalGlass.current
    var v by remember(value) { mutableFloatStateOf(value) }
    var h by remember { mutableFloatStateOf(1f) }
    Box(
        modifier.clip(RoundedCornerShape(28.dp)).glass(RoundedCornerShape(28.dp))
            .onSizeChanged { h = it.height.toFloat().coerceAtLeast(1f) }
            .semantics {
                contentDescription = label
                stateDescription = if (enabled) "${(v * 100).toInt()} percent" else "Needs permission"
                if (enabled) {
                    progressBarRangeInfo = ProgressBarRangeInfo(v, 0f..1f)
                    setProgress { nv -> v = nv.coerceIn(0f, 1f); onChange(v); true }
                }
            }
            .then(
                if (enabled) Modifier.pointerInput(Unit) {
                    detectVerticalDragGestures { change, dy -> change.consume(); v = (v - dy / h).coerceIn(0f, 1f); onChange(v) }
                }.pointerInput(Unit) {
                    detectTapGestures { pos -> v = (1f - pos.y / h).coerceIn(0f, 1f); onChange(v) }
                } else Modifier.clickable { onLocked?.invoke() }
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (enabled) Box(Modifier.fillMaxWidth().fillMaxHeight(v).background(Color.White.copy(alpha = 0.88f)))
        Icon(icon, null, tint = if (enabled && v > 0.12f) Color(0xFF2A2E38) else t.text2, modifier = Modifier.padding(bottom = 16.dp).size(24.dp))
        if (!enabled) Text("Tap to allow", color = t.text2, fontSize = 10.5.sp, modifier = Modifier.align(Alignment.Center))
    }
}

@Composable
private fun MediaBtn(icon: ImageVector, label: String, onClick: () -> Unit) {
    Icon(icon, label, tint = LocalGlass.current.text, modifier = Modifier.size(44.dp).clip(CircleShape).clickable(onClickLabel = label, onClick = onClick).padding(8.dp))
}

@Composable
private fun SquareBtn(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalGlass.current
    GlassCard(modifier.height(64.dp), onClick = onClick) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, label, tint = t.text, modifier = Modifier.size(24.dp))
            Text(label, color = t.text2, fontSize = 11.sp)
        }
    }
}

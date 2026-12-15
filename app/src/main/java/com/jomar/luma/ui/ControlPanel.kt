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
        SectionLabel("Connectivity")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ToggleTile(Icons.Filled.Wifi, "Wi-Fi", TileState.of(st.wifi, opensSettings = true), Color(0xFF2F7BFF), Modifier.weight(1f)) { sys.openWifi() }
            ToggleTile(Icons.Filled.Bluetooth, "Bluetooth", TileState.of(st.bluetooth, opensSettings = true), Color(0xFF2F7BFF), Modifier.weight(1f)) { sys.openBluetooth() }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ToggleTile(Icons.Filled.SignalCellularAlt, "Mobile Data", TileState.SETTINGS, Color(0xFF30D158), Modifier.weight(1f)) { sys.openMobileData() }
            ToggleTile(Icons.Filled.AirplanemodeActive, "Airplane", TileState.of(st.airplane, opensSettings = true), Color(0xFFFF9F0A), Modifier.weight(1f)) { sys.openAirplane() }
        }
        ToggleTile(Icons.Filled.LocationOn, "Location", TileState.of(st.location, opensSettings = true), Color(0xFF2F7BFF), Modifier.fillMaxWidth()) { sys.openLocation() }

        SectionLabel("Display & sound")
        Column(Modifier.fillMaxWidth().glass().padding(vertical = 6.dp)) {
            SliderLine(Icons.Filled.LightMode, "Brightness", bright, enabled = st.canWriteSettings,
                onChange = { bright = it; sys.setBrightness(it) },
                lockedText = "Allow access", onLocked = { vm.brightnessExplain = true })
            SliderLine(Icons.AutoMirrored.Filled.VolumeUp, "Media volume", volume, enabled = true, onChange = { volume = it; sys.setVolume(it) })
        }

        SectionLabel("Media")
        Row(Modifier.fillMaxWidth().glass().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(t.accent, Color(0xFFB39BFF)))), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.MusicNote, null, tint = Color.White)
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text("Media controls", color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text(if (sys.isMusicActive()) "Something is playing" else "Nothing playing", color = t.text2, fontSize = 12.sp)
            }
            MediaBtn(Icons.Filled.SkipPrevious, "Previous track") { sys.mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }
            MediaBtn(Icons.Filled.PlayArrow, "Play or pause") { sys.mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }
            MediaBtn(Icons.Filled.SkipNext, "Next track") { sys.mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) }
        }

        SectionLabel("Utilities")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            val torchState = if (!vm.torch.available) TileState.UNAVAILABLE else TileState.of(torchOn, opensSettings = false)
            ToggleTile(if (torchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff, "Flashlight", torchState, Color(0xFFF5F7FC), Modifier.weight(1f)) { vm.toggleTorch() }
            ToggleTile(Icons.Filled.PhotoCamera, "Camera", TileState.ACTION, Color(0xFF8A8F9C), Modifier.weight(1f)) { sys.openCamera() }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            SquareBtn(Icons.Filled.ScreenRotation, "Display", Modifier.weight(1f)) { sys.openDisplay() }
            SquareBtn(Icons.Filled.BatterySaver, "Battery", Modifier.weight(1f)) { sys.openBatterySaver() }
            SquareBtn(Icons.Filled.Settings, "Luma settings", Modifier.weight(1f)) { vm.screen = Screen.Settings }
        }
        Text("Tiles marked \"Opens settings\" open Android's own panel: Android doesn't let launchers switch Wi-Fi, Bluetooth, data, airplane or location directly.",
            color = t.text2, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp))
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
    SETTINGS("Opens settings", false), ACTION("Open", false), UNAVAILABLE("Not available", false);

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
private fun ToggleTile(icon: ImageVector, title: String, state: TileState, color: Color, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalGlass.current
    val on = state.active
    GlassCard(
        modifier.height(84.dp).semantics(mergeDescendants = true) {
            contentDescription = title
            stateDescription = state.label
            role = Role.Button
        },
        onClick = if (state == TileState.UNAVAILABLE) null else onClick,
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(if (on) color else t.text.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = if (on && color == Color(0xFFF5F7FC)) Color(0xFF0B0E16) else if (state == TileState.UNAVAILABLE) t.text2 else Color.White, modifier = Modifier.size(21.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = if (state == TileState.UNAVAILABLE) t.text2 else t.text, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(state.label, color = t.text2, fontSize = 12.sp, maxLines = 2)
            }
        }
    }
}

@Composable
private fun MediaBtn(icon: ImageVector, label: String, onClick: () -> Unit) {
    Icon(icon, label, tint = LocalGlass.current.text, modifier = Modifier.size(44.dp).clip(CircleShape).clickable(onClickLabel = label, onClick = onClick).padding(8.dp))
}

@Composable
private fun SliderLine(icon: ImageVector, label: String, value: Float, enabled: Boolean, onChange: (Float) -> Unit, lockedText: String? = null, onLocked: (() -> Unit)? = null) {
    val t = LocalGlass.current
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, label, tint = t.text, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        if (enabled || lockedText == null || onLocked == null) {
            GlassSlider(value, onChange, Modifier.weight(1f).semantics { contentDescription = label }, enabled = enabled)
        } else {
            Text("$label needs permission", color = t.text2, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text(lockedText, color = t.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onLocked).padding(10.dp))
        }
    }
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

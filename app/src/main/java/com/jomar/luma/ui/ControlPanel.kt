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
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ToggleTile(Icons.Filled.Wifi, "Wi-Fi", st.wifi, Color(0xFF2F7BFF), Modifier.weight(1f)) { sys.openWifi() }
            ToggleTile(Icons.Filled.Bluetooth, "Bluetooth", st.bluetooth, Color(0xFF2F7BFF), Modifier.weight(1f)) { sys.openBluetooth() }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ToggleTile(Icons.Filled.AirplanemodeActive, "Airplane Mode", st.airplane, Color(0xFFFF9F0A), Modifier.weight(1f)) { sys.openAirplane() }
            ToggleTile(if (torchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff, "Flashlight", torchOn, Color(0xFFF5F7FC), Modifier.weight(1f)) { vm.toggleTorch() }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ToggleTile(Icons.Filled.SignalCellularAlt, "Mobile Data", null, Color(0xFF30D158), Modifier.weight(1f)) { sys.openMobileData() }
            ToggleTile(Icons.Filled.LocationOn, "Location", st.location, Color(0xFF2F7BFF), Modifier.weight(1f)) { sys.openLocation() }
        }
        // Media: real media key events to whatever app is playing.
        Row(Modifier.fillMaxWidth().glass().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(t.accent, Color(0xFFB39BFF)))), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.MusicNote, null, tint = Color.White)
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text("Media", color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text(if (sys.isMusicActive()) "Playing" else "Not playing", color = t.text2, fontSize = 12.sp)
            }
            MediaBtn(Icons.Filled.SkipPrevious) { sys.mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }
            MediaBtn(Icons.Filled.PlayArrow) { sys.mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }
            MediaBtn(Icons.Filled.SkipNext) { sys.mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) }
        }
        SliderBar(Icons.Filled.LightMode, bright, enabled = st.canWriteSettings, onChange = { bright = it; sys.setBrightness(it) },
            disabledHint = "Allow") { sys.requestWriteSettings() }
        SliderBar(Icons.AutoMirrored.Filled.VolumeUp, volume, enabled = true, onChange = { volume = it; sys.setVolume(it) })
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            SquareBtn(Icons.Filled.ScreenRotation, "Display", Modifier.weight(1f)) { sys.openDisplay() }
            SquareBtn(Icons.Filled.PhotoCamera, "Camera", Modifier.weight(1f)) { sys.openCamera() }
            SquareBtn(Icons.Filled.Settings, "Settings", Modifier.weight(1f)) { vm.screen = Screen.Settings }
        }
        Text("Wi-Fi, Bluetooth, data, airplane and location open Android's own panel. Android doesn't let launchers switch them directly.",
            color = t.text2, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp))
    }
}

@Composable
private fun ToggleTile(icon: ImageVector, title: String, on: Boolean?, color: Color, modifier: Modifier, onClick: () -> Unit) {
    val t = LocalGlass.current
    GlassCard(modifier.height(92.dp), onClick = onClick) {
        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(if (on == true) color else t.text.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = if (on == true && color == Color(0xFFF5F7FC)) Color(0xFF0B0E16) else Color.White, modifier = Modifier.size(21.dp)) }
            Column {
                Text(title, color = t.text, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(when (on) { true -> "On"; false -> "Off"; null -> "Open" }, color = t.text2, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun MediaBtn(icon: ImageVector, onClick: () -> Unit) {
    Icon(icon, null, tint = LocalGlass.current.text, modifier = Modifier.clip(CircleShape).clickable(onClick = onClick).padding(8.dp).size(28.dp))
}

@Composable
private fun SliderBar(icon: ImageVector, value: Float, enabled: Boolean, onChange: (Float) -> Unit, disabledHint: String? = null, onDisabledClick: (() -> Unit)? = null) {
    val t = LocalGlass.current
    Row(Modifier.fillMaxWidth().height(58.dp).glass(RoundedCornerShape(29.dp)).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = t.text, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        GlassSlider(value, onChange, Modifier.weight(1f), enabled = enabled)
        if (!enabled && disabledHint != null && onDisabledClick != null) {
            Text(disabledHint, color = t.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onDisabledClick).padding(8.dp))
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

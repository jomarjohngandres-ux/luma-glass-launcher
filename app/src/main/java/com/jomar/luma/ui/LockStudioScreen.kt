package com.jomar.luma.ui

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jomar.luma.LauncherViewModel
import com.jomar.luma.Screen
import com.jomar.luma.core.ClockStyle
import com.jomar.luma.data.LockClockColor
import java.time.format.DateTimeFormatter
import java.util.Locale

/** A preview studio. It never replaces Android's secure lock screen. */
@Composable
fun LockStudioScreen(vm: LauncherViewModel) {
    val t = LocalGlass.current
    val s by vm.settings.collectAsStateWithLifecycle()
    val wp by vm.wallpaper.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val torchOn by vm.torch.on.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        GlassTopBar("Lock Screen Style", onBack = { vm.screen = Screen.Settings }, onDone = { vm.screen = Screen.Settings })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.width(210.dp).aspectRatio(9f / 19.5f).clip(RoundedCornerShape(32.dp))
                    .border(1.2.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(32.dp)).background(Color.Black),
            ) {
                wp?.let { Image(it.sharp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                Column(Modifier.fillMaxSize().padding(top = 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(now.format(DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())), color = Color.White, fontSize = 11.sp)
                    val time = now.format(DateTimeFormatter.ofPattern("h:mm", Locale.getDefault()))
                    val (family, weight, size) = when (s.lockClock) {
                        ClockStyle.MODERN -> Triple(FontFamily.SansSerif, FontWeight.Light, 54.sp)
                        ClockStyle.CLASSIC -> Triple(FontFamily.Serif, FontWeight.Normal, 50.sp)
                        ClockStyle.BOLD -> Triple(FontFamily.SansSerif, FontWeight.Black, 52.sp)
                    }
                    Box(contentAlignment = Alignment.Center) {
                        if (s.lock3d) {
                            // Depth layer. Real blur on Android 12+, a soft offset shadow below that.
                            ClockText(time, family, weight, size, Color.Black.copy(alpha = 0.55f),
                                Modifier.offset(2.dp, 4.dp).then(if (Build.VERSION.SDK_INT >= 31) Modifier.blur(6.dp) else Modifier))
                        }
                        val clockColor = when (s.lockClockColor) {
                            LockClockColor.WHITE -> Color.White.copy(alpha = 0.96f)
                            LockClockColor.ACCENT -> androidx.compose.ui.graphics.lerp(t.accent, Color.White, 0.25f)
                            LockClockColor.SOFT -> Color.White.copy(alpha = 0.7f)
                        }
                        ClockText(time, family, weight, size, clockColor, Modifier)
                    }
                    if (s.lockWidgets) {
                        Row(Modifier.padding(top = 4.dp).glass(RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CalendarMonth, null, tint = Color.White, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(now.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())), color = Color.White, fontSize = 10.sp)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (s.lockNotifications) {
                        Row(Modifier.padding(horizontal = 10.dp).fillMaxWidth().glass(RoundedCornerShape(16.dp)).padding(9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(Color(0xFF30C85E)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Sms, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Messages · now", color = Color.White, fontSize = 9.sp)
                                Text("You have 1 new message (sample)", color = Color.White.copy(alpha = 0.85f), fontSize = 9.sp)
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        CircleGlassButton(if (torchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff, "Flashlight", 36.dp, active = torchOn) { vm.toggleTorch() }
                        CircleGlassButton(Icons.Filled.PhotoCamera, "Camera", 36.dp) { vm.system.openCamera() }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            GlassGroup {
                SwitchRow(null, title = "3D Effect", checked = s.lock3d) { v -> vm.update { it.copy(lock3d = v) } }
                RowDivider0()
                SettingRow(null, title = "Clock Style", value = s.lockClock.label, onClick = {
                    vm.update { it.copy(lockClock = ClockStyle.entries[(it.lockClock.ordinal + 1) % ClockStyle.entries.size]) }
                })
                RowDivider0()
                SettingRow(null, title = "Clock Color", value = s.lockClockColor.label, onClick = {
                    vm.update { it.copy(lockClockColor = LockClockColor.entries[(it.lockClockColor.ordinal + 1) % LockClockColor.entries.size]) }
                })
                RowDivider0()
                SettingRow(null, title = "Wallpaper", value = "Change", onClick = { vm.screen = Screen.Customize(0) })
                RowDivider0()
                SwitchRow(null, title = "Widgets", checked = s.lockWidgets) { v -> vm.update { it.copy(lockWidgets = v) } }
                RowDivider0()
                SwitchRow(null, title = "Notifications", checked = s.lockNotifications) { v -> vm.update { it.copy(lockNotifications = v) } }
            }
            Spacer(Modifier.height(14.dp))
            GlassGroup {
                SettingRow(Icons.Filled.Wallpaper, t.accent, "Use this wallpaper on Android's lock screen", chevron = false, onClick = { vm.applyWallpaperToSystem(lock = true, home = false) })
            }
            Text("Preview only. Android keeps its own secure lock screen, PIN and fingerprint. Luma can set the lock screen wallpaper, not the clock or layout.",
                color = t.text2, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp))
        }
    }
}

@Composable
private fun ClockText(text: String, family: FontFamily, weight: FontWeight, size: TextUnit, color: Color, modifier: Modifier) {
    Text(text, color = color, fontFamily = family, fontWeight = weight, fontSize = size, modifier = modifier)
}

@Composable
private fun RowDivider0() {
    Box(Modifier.padding(start = 14.dp).fillMaxWidth().height(0.6.dp).background(LocalGlass.current.separator))
}

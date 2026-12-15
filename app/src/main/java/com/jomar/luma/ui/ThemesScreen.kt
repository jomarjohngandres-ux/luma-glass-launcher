package com.jomar.luma.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jomar.luma.LauncherViewModel
import com.jomar.luma.Screen
import com.jomar.luma.theme.ThemeManifest

@Composable
fun ThemesScreen(vm: LauncherViewModel) {
    val t = LocalGlass.current
    val s by vm.settings.collectAsStateWithLifecycle()
    val themes by vm.themes.collectAsStateWithLifecycle()
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.importTheme(uri) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri -> if (uri != null) vm.exportTheme(uri) }

    Column(Modifier.fillMaxSize()) {
        GlassTopBar("Themes", onBack = { vm.screen = Screen.Settings })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 28.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassButton("Import ZIP", Icons.Filled.FileOpen, Modifier.weight(1f)) {
                    importer.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
                }
                GlassButton("Export", Icons.Filled.IosShare, Modifier.weight(1f)) { exporter.launch("my-luma-theme.zip") }
            }
            if (s.revertSnapshot != null) {
                GlassButton("Revert to previous look", Icons.Filled.Restore, Modifier.padding(horizontal = 16.dp).fillMaxWidth()) { vm.revertTheme() }
            }
            SectionTitle("Installed")
            themes.forEach { th ->
                val active = s.activeThemeId == th.manifest.id
                GlassGroup(Modifier.padding(bottom = 10.dp)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Swatches(th.manifest)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(th.manifest.name, color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            Text((if (th.builtIn) "Built-in" else "Imported") + if (th.manifest.author.isNotBlank()) " · ${th.manifest.author}" else "", color = t.text2, fontSize = 12.sp)
                        }
                        if (!th.builtIn) {
                            Text("Delete", color = Color(0xFFFF6B6B), fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickableNoRipple { vm.deleteTheme(th) }.padding(8.dp))
                        }
                        Text(if (active) "Active" else "Apply", color = if (active) t.text2 else t.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickableNoRipple { if (!active) vm.applyTheme(th) }.padding(8.dp))
                    }
                }
            }
            Text("Themes are data-only ZIP files: a manifest.json plus PNG, JPG or WEBP images. Anything else (APKs, code, scripts) is refused before it touches your phone.",
                color = t.text2, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp))
        }
    }

    vm.pendingTheme?.let { pkg ->
        val m = pkg.manifest
        GlassDialog("Apply theme?", onDismiss = { vm.dismissThemeDialogs() }, confirmText = "Apply", onConfirm = { vm.confirmPendingTheme() }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ThemeChip("Before", s.accentArgb, s.glassOpacity, s.cornerRadius, Modifier.weight(1f))
                ThemeChip("After", m.palette.accent, m.glass.opacity, m.glass.cornerRadiusDp, Modifier.weight(1f), highlight = true)
            }
            Spacer(Modifier.height(12.dp))
            Text(m.name, color = t.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            val credit = listOf(if (m.author.isNotBlank()) "by ${m.author}" else "", if (m.license.isNotBlank()) "license ${m.license}" else "").filter { it.isNotBlank() }
            if (credit.isNotEmpty()) Text(credit.joinToString(" · "), color = t.text2, fontSize = 12.5.sp)
            if (m.description.isNotBlank()) Text(m.description, color = t.text2, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            Text("Local file · ${pkg.totalBytes / 1024} KB · " + (if (m.wallpaperPath != null) "includes a wallpaper" else "colors and glass only") + ". You can Revert anytime.",
                color = t.text2, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }
    vm.themeError?.let { errs ->
        GlassDialog("Theme not installed", onDismiss = { vm.dismissThemeDialogs() }, dismissText = "OK") {
            Text("Luma checked the file and stopped for safety:", color = t.text2, fontSize = 13.sp)
            errs.take(6).forEach { Text("• $it", color = t.text, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp)) }
        }
    }
}

@Composable
private fun ThemeChip(label: String, accent: Long, opacity: Float, radius: Int, modifier: Modifier, highlight: Boolean = false) {
    val t = LocalGlass.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().height(86.dp).clip(RoundedCornerShape(16.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF1B2A55), Color(0xFF07080D))))
                .border(if (highlight) 2.dp else 0.8.dp, if (highlight) t.accent else Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.fillMaxWidth(0.72f).height(44.dp).clip(RoundedCornerShape(radius.coerceIn(4, 30).dp))
                    .background(Color(0xFF1A1F2C).copy(alpha = opacity))
                    .border(0.7.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(radius.coerceIn(4, 30).dp)),
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(14.dp).clip(CircleShape).background(Color(accent.toInt()))) }
        }
        Text(label, color = if (highlight) t.text else t.text2, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun Swatches(m: ThemeManifest) {
    Box(Modifier.width(62.dp).height(26.dp)) {
        listOf(m.palette.background, m.palette.surface, m.palette.accent).forEachIndexed { i, c ->
            Box(Modifier.offset(x = (18 * i).dp).size(26.dp).clip(CircleShape).background(Color(c.toInt())).border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape))
        }
    }
}

@Composable
fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.then(Modifier.clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClick = onClick))

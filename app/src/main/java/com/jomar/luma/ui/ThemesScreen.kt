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
        Dialog(onDismissRequest = { vm.dismissThemeDialogs() }) {
            Column(Modifier.width(310.dp).glass(RoundedCornerShape(26.dp), strong = true).padding(20.dp)) {
                Text("Apply theme?", color = t.text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Swatches(m); Spacer(Modifier.width(12.dp))
                    Column {
                        Text(m.name, color = t.text, fontSize = 15.sp)
                        Text(listOf(m.author, m.license).filter { it.isNotBlank() }.joinToString(" · "), color = t.text2, fontSize = 12.sp)
                    }
                }
                if (m.description.isNotBlank()) Text(m.description, color = t.text2, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
                Text("From a local file · ${pkg.totalBytes / 1024} KB · " + (if (m.wallpaperPath != null) "includes a wallpaper" else "colors only"),
                    color = t.text2, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton("Cancel", modifier = Modifier.weight(1f)) { vm.dismissThemeDialogs() }
                    GlassButton("Apply", modifier = Modifier.weight(1f), accent = true) { vm.confirmPendingTheme() }
                }
            }
        }
    }
    vm.themeError?.let { errs ->
        Dialog(onDismissRequest = { vm.dismissThemeDialogs() }) {
            Column(Modifier.width(310.dp).glass(RoundedCornerShape(26.dp), strong = true).padding(20.dp)) {
                Text("Theme not installed", color = t.text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                errs.take(6).forEach { Text("• $it", color = t.text2, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp)) }
                Spacer(Modifier.height(14.dp))
                GlassButton("OK", modifier = Modifier.fillMaxWidth()) { vm.dismissThemeDialogs() }
            }
        }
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

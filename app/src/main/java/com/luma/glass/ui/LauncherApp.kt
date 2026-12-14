package com.luma.glass.ui

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luma.glass.ai.CommandParser
import com.luma.glass.ai.LauncherAction
import com.luma.glass.data.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

private enum class Screen { Home, Drawer, Assistant, Settings }

@Composable
fun LauncherApp(repo: SettingsRepo, apps: AppRepository) {
    val s by repo.flow.collectAsState(initial = LumaSettings())
    val scope = rememberCoroutineScope()
    var screen by remember { mutableStateOf(Screen.Home) }
    var list by remember { mutableStateOf(emptyList<AppInfo>()) }
    LaunchedEffect(Unit) { list = apps.load() }
    BackHandler(enabled = screen != Screen.Home) { screen = Screen.Home }
    val accent = Color(s.accent)
    val ctx = LocalContext.current

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF080A10), accent.copy(alpha = 0.18f), Color(0xFF000000))))
            .statusBarsPadding().navigationBarsPadding().padding(16.dp)
    ) {
        when (screen) {
            Screen.Home -> Home(s, accent, list, apps, { screen = it })
            Screen.Drawer -> Drawer(s, accent, list, apps)
            Screen.Assistant -> Assistant(s, accent, list, apps, onApply = { a ->
                scope.launch {
                    when (a) {
                        is LauncherAction.SetAccent -> repo.update { it.copy(accent = a.argb) }
                        is LauncherAction.SetIconSize -> repo.update { it.copy(iconDp = a.dp) }
                        is LauncherAction.AdjustGlass -> repo.update { it.copy(opacity = it.opacity + a.delta) }
                        LauncherAction.OpenSettings -> screen = Screen.Settings
                        LauncherAction.ShowApps -> screen = Screen.Drawer
                        is LauncherAction.OpenApp -> list.firstOrNull { it.label.lowercase().contains(a.name) }?.let { apps.launch(it.pkg) }
                        LauncherAction.Unknown -> {}
                    }
                }
            })
            Screen.Settings -> SettingsScreen(s, accent, repo, onDefault = {
                ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            })
        }
    }
}

@Composable
private fun Home(s: LumaSettings, accent: Color, list: List<AppInfo>, apps: AppRepository, go: (Screen) -> Unit) {
    val now = remember { Date() }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(48.dp))
        Text(SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(now), color = Color.White.copy(.8f), fontSize = 18.sp)
        Text(SimpleDateFormat("h:mm", Locale.getDefault()).format(now), color = Color.White, fontSize = 88.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Light)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().glass(s.opacity, s.cornerDp, accent).clickable { go(Screen.Assistant) }.padding(16.dp)) {
            Text("Ask Luma anything…", color = Color.White.copy(.7f))
        }
        Spacer(Modifier.weight(1f))
        Text("Swipe-free: tap below", color = Color.White.copy(.4f), fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().glass(s.opacity, s.cornerDp, accent).padding(14.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            list.take(3).forEach { AppCell(it, s, apps) }
            DockButton("All apps") { go(Screen.Drawer) }
            DockButton("Settings") { go(Screen.Settings) }
        }
    }
}

@Composable private fun DockButton(label: String, onClick: () -> Unit) =
    Column(Modifier.clickable(onClick = onClick).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(48.dp).glass(0.8f, 16), contentAlignment = Alignment.Center) { Text(label.take(1), color = Color.White, fontSize = 20.sp) }
        Text(label, color = Color.White, fontSize = 11.sp)
    }

@Composable
private fun AppCell(a: AppInfo, s: LumaSettings, apps: AppRepository) {
    val ctx = LocalContext.current
    Column(
        Modifier.clickable { if (!apps.launch(a.pkg)) android.widget.Toast.makeText(ctx, "${a.label} is unavailable", android.widget.Toast.LENGTH_SHORT).show() }.padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(a.icon, a.label, Modifier.size(s.iconDp.dp))
        if (s.showLabels) Text(a.label, color = Color.White, fontSize = 11.sp, maxLines = 1, modifier = Modifier.width((s.iconDp + 12).dp), textAlign = TextAlign.Center)
    }
}

@Composable
private fun Drawer(s: LumaSettings, accent: Color, list: List<AppInfo>, apps: AppRepository) {
    var q by remember { mutableStateOf("") }
    Column {
        BasicTextField(
            q, { q = it }, singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 16.sp), cursorBrush = SolidColor(accent),
            modifier = Modifier.fillMaxWidth().glass(s.opacity, s.cornerDp, accent).padding(16.dp),
            decorationBox = { inner -> if (q.isEmpty()) Text("Search apps…", color = Color.White.copy(.5f)); inner() },
        )
        Spacer(Modifier.height(12.dp))
        val shown = remember(q, list) { list.filter { it.label.contains(q, ignoreCase = true) } }
        LazyVerticalGrid(GridCells.Adaptive((s.iconDp + 28).dp)) {
            items(shown, key = { it.pkg }) { AppCell(it, s, apps) }
        }
    }
}

@Composable
private fun Assistant(s: LumaSettings, accent: Color, list: List<AppInfo>, apps: AppRepository, onApply: (LauncherAction) -> Unit) {
    var text by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf(emptyList<LauncherAction>()) }
    Column(Modifier.fillMaxSize()) {
        Text("Launcher Assistant", color = Color.White, fontSize = 24.sp)
        Text("Runs locally. Try: “open youtube”, “make the glass blue and darker”, “set icon size to large”.", color = Color.White.copy(.6f), fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))
        BasicTextField(
            text, { text = it }, singleLine = true,
            textStyle = TextStyle(color = Color.White, fontSize = 16.sp), cursorBrush = SolidColor(accent),
            modifier = Modifier.fillMaxWidth().glass(s.opacity, s.cornerDp, accent).padding(16.dp),
            decorationBox = { inner -> if (text.isEmpty()) Text("Ask anything…", color = Color.White.copy(.5f)); inner() },
        )
        Spacer(Modifier.height(8.dp))
        Button(onClick = { pending = CommandParser.parse(text) }) { Text("Preview") }
        pending.forEach { Text("• " + CommandParser.describe(it), color = Color.White, modifier = Modifier.padding(vertical = 4.dp)) }
        if (pending.isNotEmpty() && pending.none { it is LauncherAction.Unknown }) {
            Button(onClick = { pending.forEach(onApply); pending = emptyList(); text = "" }) { Text("Confirm") }
        }
    }
}

@Composable
private fun SettingsScreen(s: LumaSettings, accent: Color, repo: SettingsRepo, onDefault: () -> Unit) {
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Settings", color = Color.White, fontSize = 28.sp)
        Button(onClick = onDefault) { Text("Set as default Home app") }
        Labeled("Glass opacity ${"%.2f".format(s.opacity)}") { Slider(s.opacity, { v -> scope.launch { repo.update { it.copy(opacity = v) } } }, valueRange = 0.2f..1f) }
        Labeled("Corner radius ${s.cornerDp} dp") { Slider(s.cornerDp.toFloat(), { v -> scope.launch { repo.update { it.copy(cornerDp = v.toInt()) } } }, valueRange = 8f..40f) }
        Labeled("Icon size ${s.iconDp} dp") { Slider(s.iconDp.toFloat(), { v -> scope.launch { repo.update { it.copy(iconDp = v.toInt()) } } }, valueRange = 40f..80f) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Show labels", color = Color.White, modifier = Modifier.weight(1f))
            Switch(s.showLabels, { v -> scope.launch { repo.update { it.copy(showLabels = v) } } })
        }
        Text("Performance mode", color = Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Auto", "Smooth", "Battery Saver").forEach { m ->
                FilterChip(s.perfMode == m, { scope.launch { repo.update { it.copy(perfMode = m) } } }, label = { Text(m) })
            }
        }
        OutlinedButton(onClick = { scope.launch { repo.reset() } }) { Text("Reset to defaults") }
    }
}

@Composable private fun Labeled(label: String, content: @Composable () -> Unit) =
    Column { Text(label, color = Color.White.copy(.85f), fontSize = 14.sp); content() }

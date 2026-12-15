package com.jomar.luma.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jomar.luma.LauncherViewModel
import com.jomar.luma.Screen
import com.jomar.luma.data.AppCategory
import com.jomar.luma.data.AppEntry

/** Swipe left past the last Home page: apps sorted into smart folders, with search and recents on top. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryPage(vm: LauncherViewModel) {
    val t = LocalGlass.current
    val s by vm.settings.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var menuFor by remember { mutableStateOf<AppEntry?>(null) }
    val visible = remember(apps, s.hiddenApps) { apps.filter { it.key !in s.hiddenApps } }
    val byKey = remember(visible) { visible.associateBy { it.key } }
    val recents = remember(s.recentApps, byKey) { s.recentApps.mapNotNull { byKey[it] }.take(4) }
    val groups = remember(visible) { AppCategory.entries.map { c -> c to visible.filter { it.category == c } }.filter { it.second.isNotEmpty() } }
    val results = remember(query, visible) {
        val q = query.trim()
        if (q.isEmpty()) emptyList() else visible.filter { it.label.contains(q, ignoreCase = true) }
            .sortedWith(compareBy<AppEntry> { !it.label.startsWith(q, ignoreCase = true) }.thenBy { it.label.lowercase() })
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(8.dp))
        GlassSearchField(query, { query = it }, "App Library", Modifier, null, onSearch = { results.firstOrNull()?.let { vm.launch(it) } })
        Spacer(Modifier.height(12.dp))
        when {
            apps.isEmpty() -> EmptyState(Icons.Filled.HourglassTop, "Loading apps", "Reading your installed apps…")
            query.isNotBlank() && results.isEmpty() -> EmptyState(Icons.Filled.SearchOff, "No results", "No app matches \"$query\".",
                actionText = "Search everywhere", onAction = { vm.screen = Screen.Spotlight })
            query.isNotBlank() -> LazyVerticalGrid(GridCells.Fixed(s.columns), Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(results, key = { it.key }) { a -> AppIconTile(a, onClick = { vm.launch(a) }, onLongClick = { menuFor = a }, labelColor = Color.White) }
            }
            else -> LazyVerticalGrid(
                GridCells.Fixed(2), Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (recents.isNotEmpty()) item(key = "recent", span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Text("Recent", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                        Row(Modifier.fillMaxWidth().glass(RoundedCornerShape(26.dp)).padding(vertical = 6.dp)) {
                            recents.forEach { a -> AppIconTile(a, onClick = { vm.launch(a) }, onLongClick = { menuFor = a }, modifier = Modifier.weight(1f), labelColor = t.text) }
                            repeat(4 - recents.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                items(groups, key = { it.first.name }) { (cat, list) ->
                    SmartFolder(cat.title, list, onLaunch = { vm.launch(it) }, onMenu = { menuFor = it }, onOpenAll = { vm.screen = Screen.Drawer(category = cat) })
                }
                if (s.hiddenApps.isNotEmpty()) item(key = "hidden", span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        Modifier.fillMaxWidth().glass(RoundedCornerShape(20.dp)).clickable { vm.screen = Screen.Drawer(hidden = true) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.Icon(Icons.Filled.VisibilityOff, null, tint = t.text2)
                        Spacer(Modifier.width(10.dp))
                        Text("Hidden apps (${s.hiddenApps.size})", color = t.text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        androidx.compose.material3.Icon(Icons.Filled.ChevronRight, null, tint = t.text2)
                    }
                }
            }
        }
    }
    menuFor?.let { app ->
        AppMenuDialog(app, appMenuItems(app, app.key in s.homeApps, app.key in s.dockApps, app.key in s.hiddenApps, vm)) { menuFor = null }
    }
}

/** Three large icons that launch directly plus a cluster of small ones that opens the whole category. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SmartFolder(title: String, apps: List<AppEntry>, onLaunch: (AppEntry) -> Unit, onMenu: (AppEntry) -> Unit, onOpenAll: () -> Unit) {
    val t = LocalGlass.current
    Column {
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f).glass(RoundedCornerShape(28.dp)).padding(12.dp)) {
            val cell = (maxWidth - 10.dp) / 2
            val big = apps.take(if (apps.size <= 4) 4 else 3)
            val rest = if (apps.size <= 4) emptyList() else apps.drop(3)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (r in 0 until 2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (c in 0 until 2) {
                            val i = r * 2 + c
                            Box(Modifier.size(cell), contentAlignment = Alignment.Center) {
                                val a = big.getOrNull(i)
                                if (a != null) {
                                    AppIcon(a, cell * 0.92f, Modifier.semantics { contentDescription = a.label }
                                        .combinedClickable(onClick = { onLaunch(a) }, onLongClick = { onMenu(a) }))
                                } else if (i == 3 && rest.isNotEmpty()) {
                                    Box(Modifier.size(cell * 0.92f).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.08f))
                                        .semantics { contentDescription = "All ${apps.size} $title apps" }
                                        .clickable(onClick = onOpenAll).padding(cell * 0.08f)) {
                                        Column(verticalArrangement = Arrangement.spacedBy(cell * 0.06f)) {
                                            rest.take(4).chunked(2).forEach { row ->
                                                Row(horizontalArrangement = Arrangement.spacedBy(cell * 0.06f)) { row.forEach { m -> AppIcon(m, cell * 0.34f) } }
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
        Text(title, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

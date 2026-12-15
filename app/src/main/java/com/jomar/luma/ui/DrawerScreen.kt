package com.jomar.luma.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jomar.luma.LauncherViewModel
import com.jomar.luma.Screen
import com.jomar.luma.data.AppCategory
import com.jomar.luma.data.AppEntry
import kotlinx.coroutines.launch

@Composable
fun DrawerScreen(vm: LauncherViewModel, start: Screen.Drawer) {
    val t = LocalGlass.current
    val s by vm.settings.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf(start.query) }
    var tab by remember { mutableStateOf(start.category) }
    var showHidden by remember { mutableStateOf(start.hidden) }
    var menuFor by remember { mutableStateOf<AppEntry?>(null) }
    val focus = remember { FocusRequester() }
    val grid = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(start.focusSearch) { if (start.focusSearch) { kotlinx.coroutines.delay(120); try { focus.requestFocus() } catch (e: Exception) { } } }

    val filtered = remember(apps, query, tab, s.hiddenApps, showHidden) {
        val q = query.trim().lowercase()
        apps.filter { a ->
            val hidden = a.key in s.hiddenApps
            when {
                showHidden -> hidden
                hidden -> false
                q.isNotEmpty() -> a.label.lowercase().contains(q)
                tab != null -> a.category == tab
                else -> true
            }
        }
    }
    val sectioned = query.isBlank() && tab == null && !showHidden && filtered.size > 12
    val rows: List<DrawerRow> = remember(filtered, sectioned) {
        if (!sectioned) filtered.map { DrawerRow.App(it) } else buildList {
            var last: Char? = null
            for (a in filtered) {
                val c = a.label.firstOrNull()?.uppercaseChar()?.let { if (it in 'A'..'Z') it else '#' } ?: '#'
                if (c != last) { add(DrawerRow.Header(c)); last = c }
                add(DrawerRow.App(a))
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
        Text("App Library", color = t.text, fontSize = TypeScale.largeTitle, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, bottom = 10.dp))
        GlassSearchField(
            query, { query = it }, "Search apps", Modifier.padding(horizontal = 16.dp), focus,
            onSearch = { filtered.firstOrNull()?.let { vm.launch(it) } },
        )
        androidx.compose.foundation.lazy.LazyRow(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
        ) {
            item { TabText("All", tab == null && !showHidden) { tab = null; showHidden = false } }
            items(AppCategory.entries.size) { i -> val c = AppCategory.entries[i]; TabText(c.title, tab == c && !showHidden) { tab = c; showHidden = false } }
            if (s.hiddenApps.isNotEmpty()) item { TabText("Hidden (${s.hiddenApps.size})", showHidden) { showHidden = true } }
        }
        when {
            apps.isEmpty() -> EmptyState(Icons.Filled.HourglassTop, "Loading apps", "Reading your installed apps…")
            filtered.isEmpty() && query.isNotBlank() -> EmptyState(Icons.Filled.SearchOff, "No results", "No app matches \"$query\".",
                actionText = "Ask the assistant", onAction = { vm.screen = Screen.Assistant })
            filtered.isEmpty() -> EmptyState(Icons.Filled.Apps, "Nothing here", if (showHidden) "You have no hidden apps." else "No apps in this category yet.")
            else -> Row(Modifier.weight(1f).fillMaxWidth()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(s.columns),
                    state = grid,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(start = 10.dp, end = 4.dp, bottom = 24.dp),
                ) {
                    items(rows, key = { it.key }, span = { if (it is DrawerRow.Header) GridItemSpan(maxLineSpan) else GridItemSpan(1) }, contentType = { it::class }) { row ->
                        when (row) {
                            is DrawerRow.Header -> Text(row.letter.toString(), color = t.text2, fontSize = TypeScale.footnote, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 10.dp, top = 12.dp, bottom = 2.dp).semantics { heading() })
                            is DrawerRow.App -> AppIconTile(row.app, onClick = { vm.launch(row.app) }, onLongClick = { menuFor = row.app }, labelColor = t.text)
                        }
                    }
                }
                if (sectioned) {
                    AlphabetRail(Modifier.fillMaxHeight().width(24.dp)) { ch ->
                        val idx = rows.indexOfFirst { it is DrawerRow.Header && it.letter >= ch }.takeIf { it >= 0 }
                            ?: rows.indexOfLast { it is DrawerRow.Header }
                        if (idx >= 0) scope.launch { grid.scrollToItem(idx) }
                    }
                }
            }
        }
    }

    menuFor?.let { app ->
        AppMenuDialog(app, appMenuItems(app, app.key in s.homeApps, app.key in s.dockApps, app.key in s.hiddenApps, vm)) { menuFor = null }
    }
}

@Composable
private fun TabText(label: String, selected: Boolean, onClick: () -> Unit) {
    val t = LocalGlass.current
    Column(Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 9.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = if (selected) t.accent else t.text2, fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.width(18.dp).height(2.dp).clip(RoundedCornerShape(1.dp)).background(if (selected) t.accent else androidx.compose.ui.graphics.Color.Transparent))
    }
}

private sealed interface DrawerRow {
    val key: String
    data class Header(val letter: Char) : DrawerRow { override val key get() = "h:$letter" }
    data class App(val app: AppEntry) : DrawerRow { override val key get() = app.key }
}

private val RAIL = ('A'..'Z').toList()

@Composable
private fun AlphabetRail(modifier: Modifier, onLetter: (Char) -> Unit) {
    val t = LocalGlass.current
    var h by remember { mutableStateOf(1) }
    fun pick(y: Float) {
        val i = ((y / h) * RAIL.size).toInt().coerceIn(0, RAIL.lastIndex)
        onLetter(RAIL[i])
    }
    Column(
        modifier.onSizeChanged { h = it.height.coerceAtLeast(1) }
            .pointerInput(Unit) { detectTapGestures { pick(it.y) } }
            .pointerInput(Unit) { detectVerticalDragGestures { change, _ -> change.consume(); pick(change.position.y) } },
        verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RAIL.forEach { Text(it.toString(), color = t.text2, fontSize = 9.sp, lineHeight = 10.sp) }
    }
}

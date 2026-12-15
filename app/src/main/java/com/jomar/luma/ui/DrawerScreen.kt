package com.jomar.luma.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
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
    var tab by remember { mutableStateOf<AppCategory?>(null) }
    var showHidden by remember { mutableStateOf(false) }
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
    val letters = remember(filtered) { filtered.map { it.label.firstOrNull()?.uppercaseChar()?.let { c -> if (c.isLetter()) c else '#' } ?: '#' } }

    Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
        GlassSearchField(
            query, { query = it }, "Search apps…", Modifier.padding(horizontal = 16.dp), focus,
            onSearch = { filtered.firstOrNull()?.let { vm.launch(it) } },
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
            TabText("All", tab == null && !showHidden) { tab = null; showHidden = false }
            AppCategory.entries.forEach { c -> TabText(c.title, tab == c && !showHidden) { tab = c; showHidden = false } }
            if (s.hiddenApps.isNotEmpty()) TabText("Hidden", showHidden) { showHidden = true }
        }
        Row(Modifier.weight(1f).fillMaxWidth()) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(s.columns),
                state = grid,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentPadding = PaddingValues(start = 10.dp, end = 4.dp, bottom = 24.dp),
            ) {
                items(filtered, key = { it.key }) { app ->
                    AppIconTile(app, onClick = { vm.launch(app) }, onLongClick = { menuFor = app }, labelColor = t.text)
                }
            }
            if (query.isBlank() && filtered.size > 20) {
                AlphabetRail(Modifier.fillMaxHeight().width(22.dp)) { ch ->
                    val idx = letters.indexOfFirst { it >= ch }.takeIf { it >= 0 } ?: letters.lastIndex
                    if (idx >= 0) scope.launch { grid.scrollToItem(idx) }
                }
            }
        }
        if (filtered.isEmpty() && query.isNotBlank()) {
            Text("No apps match \"$query\". Try the AI assistant.", color = t.text2, fontSize = 13.sp,
                modifier = Modifier.padding(16.dp).clickable { vm.screen = Screen.Assistant })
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

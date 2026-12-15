package com.jomar.luma.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jomar.luma.LauncherViewModel
import com.jomar.luma.Screen
import com.jomar.luma.data.AppEntry
import com.jomar.luma.system.ContactHit
import kotlinx.coroutines.delay

/**
 * Swipe down on Home: one search over installed apps, contacts (after you allow it) and a hand-off to
 * your browser for web results. Luma itself doesn't fetch web suggestions.
 */
@Composable
fun SpotlightScreen(vm: LauncherViewModel) {
    val t = LocalGlass.current
    val s by vm.settings.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var contacts by remember { mutableStateOf<List<ContactHit>?>(emptyList()) }
    var contactsGranted by remember { mutableStateOf(vm.device.has(Manifest.permission.READ_CONTACTS)) }
    var menuFor by remember { mutableStateOf<AppEntry?>(null) }
    val focus = remember { FocusRequester() }
    val askContacts = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { contactsGranted = it }

    LaunchedEffect(Unit) { delay(80); try { focus.requestFocus() } catch (e: Exception) { } }
    LaunchedEffect(query, contactsGranted) {
        delay(150) // debounce typing
        contacts = if (contactsGranted) vm.device.searchContacts(query) else null
    }

    val visible = remember(apps, s.hiddenApps) { apps.filter { it.key !in s.hiddenApps } }
    val byKey = remember(visible) { visible.associateBy { it.key } }
    val recents = remember(s.recentApps, byKey) { s.recentApps.mapNotNull { byKey[it] }.take(4) }
    val q = query.trim()
    val appHits = remember(q, visible) {
        if (q.isEmpty()) emptyList() else visible.filter { it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true) }
            .sortedWith(compareBy<AppEntry> { !it.label.startsWith(q, ignoreCase = true) }.thenBy { it.label.lowercase() }).take(8)
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassSearchField(query, { query = it }, "Search apps, contacts, web", Modifier.weight(1f), focus,
                onSearch = { appHits.firstOrNull()?.let { vm.launch(it) } ?: if (q.isNotEmpty()) vm.system.webSearch(q) else Unit })
            Text("Cancel", color = t.accent, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp).clip(RoundedCornerShape(8.dp))
                .clickable { vm.screen = Screen.Home }.padding(6.dp))
        }
        Spacer(Modifier.height(14.dp))
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (q.isEmpty()) {
                if (recents.isNotEmpty()) item {
                    Section("Recent apps") {
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            recents.forEach { a -> AppIconTile(a, onClick = { vm.launch(a) }, onLongClick = { menuFor = a }, modifier = Modifier.weight(1f), labelColor = t.text) }
                            repeat(4 - recents.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                item {
                    Section("Try") {
                        ResultRow(Icons.Filled.AutoAwesome, "Launcher Assistant", "Type commands like \"make icons bigger\"") { vm.screen = Screen.Assistant }
                        RowDivider()
                        ResultRow(Icons.Filled.Settings, "Luma settings", null) { vm.screen = Screen.Settings }
                    }
                }
            } else {
                if (appHits.isNotEmpty()) item {
                    Section("Apps") {
                        appHits.forEachIndexed { i, a ->
                            if (i > 0) RowDivider()
                            Row(Modifier.fillMaxWidth().clickable { vm.launch(a) }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                AppIcon(a, 38.dp)
                                Spacer(Modifier.width(12.dp))
                                Text(a.label, color = t.text, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(a.category.title, color = t.text2, fontSize = 12.sp)
                            }
                        }
                    }
                }
                item {
                    Section("Contacts") {
                        val c = contacts
                        when {
                            !contactsGranted -> ResultRow(Icons.Filled.Contacts, "Search your contacts too", "Allow contacts access") { askContacts.launch(Manifest.permission.READ_CONTACTS) }
                            c.isNullOrEmpty() -> Text("No contacts match.", color = t.text2, fontSize = 13.sp, modifier = Modifier.padding(14.dp))
                            else -> c.forEachIndexed { i, h ->
                                if (i > 0) RowDivider()
                                Row(Modifier.fillMaxWidth().clickable { vm.system.open(vm.device.contactIntent(h)) }.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(38.dp).clip(CircleShape).background(t.accent.copy(alpha = 0.3f)), contentAlignment = Alignment.Center) {
                                        Text(h.name.take(1).uppercase(), color = t.text, fontWeight = FontWeight.SemiBold)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(h.name, color = t.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                item {
                    Section("Web") {
                        ResultRow(Icons.Filled.Public, "Search the web for \"$q\"", "Opens in your browser") { vm.system.webSearch(q) }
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
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    val t = LocalGlass.current
    Column {
        Text(title, color = t.text2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 6.dp, bottom = 6.dp))
        Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp)).padding(vertical = 4.dp), content = content)
    }
}

@Composable
private fun ResultRow(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    SettingRow(icon, LocalGlass.current.accent, title, subtitle = subtitle, chevron = true, onClick = onClick)
}

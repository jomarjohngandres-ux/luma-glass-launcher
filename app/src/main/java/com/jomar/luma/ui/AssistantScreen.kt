package com.jomar.luma.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.jomar.luma.LauncherViewModel
import com.jomar.luma.Screen

@Composable
fun AssistantScreen(vm: LauncherViewModel) {
    val t = LocalGlass.current
    var input by remember { mutableStateOf("") }
    val list = rememberLazyListState()
    LaunchedEffect(vm.chat.size) { if (vm.chat.isNotEmpty()) list.animateScrollToItem(vm.chat.lastIndex) }
    fun send(text: String) { vm.submitCommand(text); input = "" }

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.screen = Screen.Home }) { Icon(Icons.Filled.Close, "Close", tint = t.text) }
            Spacer(Modifier.weight(1f))
            if (vm.chat.isNotEmpty()) IconButton(onClick = { vm.clearChat() }) { Icon(Icons.Filled.DeleteSweep, "Clear", tint = t.text2) }
        }
        if (vm.chat.isEmpty()) {
            Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(24.dp))
                Orb(Modifier.size(104.dp))
                Spacer(Modifier.height(20.dp))
                Text("AI Launcher Assistant", color = t.text, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                Text("How can I help you today?", color = t.text2, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(32.dp))
                Suggestion(Icons.Filled.PlayCircle, "Open YouTube") { send("Open YouTube") }
                Suggestion(Icons.Filled.Wallpaper, "Change wallpaper to black glass") { send("Change wallpaper to black glass") }
                Suggestion(Icons.Filled.DarkMode, "Enable dark mode") { send("Enable dark mode") }
                Suggestion(Icons.Filled.Apps, "Show my apps") { send("Show my apps") }
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(vm.chat) { _, line ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (line.fromUser) Arrangement.End else Arrangement.Start) {
                        Text(
                            line.text, color = if (line.fromUser) Color(0xFF0B0E16) else t.text, fontSize = 14.sp,
                            modifier = Modifier.widthIn(max = 290.dp)
                                .then(if (line.fromUser) Modifier.clip(RoundedCornerShape(18.dp)).background(t.accent) else Modifier.glass(RoundedCornerShape(18.dp)))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(16.dp).height(56.dp).glass(RoundedCornerShape(28.dp)).padding(start = 18.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (input.isEmpty()) Text("Ask anything…", color = t.text2, fontSize = 15.sp)
                BasicTextField(
                    input, { input = it }, singleLine = true, textStyle = TextStyle(color = t.text, fontSize = 15.sp), cursorBrush = SolidColor(t.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send(input) }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            CircleGlassButton(Icons.AutoMirrored.Filled.Send, "Send", 44.dp, active = true) { send(input) }
        }
        Text("Runs on your phone. It can only open apps and change Luma's settings.", color = t.text2, fontSize = 11.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 10.dp))
    }

    vm.pendingCommand?.let { cmd ->
        Dialog(onDismissRequest = { vm.confirmCommand(false) }) {
            Column(Modifier.width(310.dp).glass(RoundedCornerShape(26.dp), strong = true).padding(20.dp)) {
                Text("Make these changes?", color = t.text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                cmd.summary.lines().forEach { Text("• $it", color = t.text2, fontSize = 14.sp, modifier = Modifier.padding(vertical = 2.dp)) }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton("Cancel", modifier = Modifier.weight(1f)) { vm.confirmCommand(false) }
                    GlassButton("Confirm", modifier = Modifier.weight(1f), accent = true) { vm.confirmCommand(true) }
                }
            }
        }
    }
}

@Composable
private fun Suggestion(icon: ImageVector, text: String, onClick: () -> Unit) {
    val t = LocalGlass.current
    GlassCard(Modifier.fillMaxWidth().padding(vertical = 5.dp), onClick = onClick) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = t.text, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(14.dp))
            Text(text, color = t.text, fontSize = 14.sp)
        }
    }
}

/** Static glossy orb drawn once (no idle animation). */
@Composable
fun Orb(modifier: Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2
        val c = center
        drawCircle(Brush.radialGradient(listOf(Color(0x5579A9FF), Color.Transparent), c, r * 1.0f), r, c)
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFBFE3FF), Color(0xFF4F8DFF), Color(0xFF3B2AA8), Color(0xFF0D0F2E)), Offset(c.x - r * 0.25f, c.y - r * 0.3f), r * 1.1f),
            r * 0.78f, c,
        )
        drawCircle(Brush.radialGradient(listOf(Color(0x66B39BFF), Color.Transparent), Offset(c.x + r * 0.3f, c.y + r * 0.35f), r * 0.6f), r * 0.78f, c)
        drawCircle(Brush.radialGradient(listOf(Color(0xCCFFFFFF), Color.Transparent), Offset(c.x - r * 0.28f, c.y - r * 0.38f), r * 0.32f), r * 0.3f, Offset(c.x - r * 0.28f, c.y - r * 0.38f))
    }
}

package com.jomar.luma.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jomar.luma.LauncherViewModel
import com.jomar.luma.WallpaperPreview
import com.jomar.luma.data.WallpaperImages

/** Before / after wallpaper comparison with explicit Apply and Cancel. */
@Composable
fun WallpaperCompareSheet(current: WallpaperImages?, preview: WallpaperPreview, onApply: () -> Unit, onCancel: () -> Unit) {
    val t = LocalGlass.current
    BackHandler(onBack = onCancel)
    OverlayScaffold(current) {
        Column(Modifier.fillMaxSize().padding(Space.screen), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Preview wallpaper", color = t.text, fontSize = TypeScale.title, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = Space.s))
            Text(preview.preset?.label ?: "Your photo", color = t.text2, fontSize = TypeScale.callout)
            Spacer(Modifier.height(Space.l))
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                PhoneFrame("Before", current?.sharp, Modifier.weight(1f))
                PhoneFrame("After", preview.image, Modifier.weight(1f), highlight = true)
            }
            Spacer(Modifier.height(Space.l))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                GlassButton("Cancel", modifier = Modifier.weight(1f), onClick = onCancel)
                GlassButton("Apply", Icons.Filled.Check, modifier = Modifier.weight(1f), accent = true, onClick = onApply)
            }
        }
    }
}

@Composable
private fun PhoneFrame(label: String, image: ImageBitmap?, modifier: Modifier, highlight: Boolean = false) {
    val t = LocalGlass.current
    Column(modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(
            Modifier.weight(1f, fill = false).aspectRatio(9f / 19.5f).clip(RoundedCornerShape(24.dp))
                .border(if (highlight) 2.dp else 1.dp, if (highlight) t.accent else Color.White.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
                .background(Color.Black),
        ) { if (image != null) Image(image, "$label wallpaper", Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        Text(label, color = if (highlight) t.text else t.text2, fontSize = TypeScale.footnote, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = Space.s))
    }
}

/** First-run welcome: what the gestures do, plus a clear button to make Luma the Home app. */
@Composable
fun OnboardingSheet(vm: LauncherViewModel, isDefaultHome: Boolean, images: WallpaperImages?, onSetDefault: () -> Unit, onFinish: () -> Unit) {
    val t = LocalGlass.current
    BackHandler(onBack = onFinish)
    OverlayScaffold(images) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Space.xl, vertical = Space.xl)) {
            Spacer(Modifier.height(Space.xl))
            Orb(Modifier.size(72.dp).align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(Space.l))
            Text("Welcome to Luma Glass", color = t.text, fontSize = TypeScale.largeTitle, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
            Text("A calm, glassy Home screen. Everything stays on your phone.", color = t.text2, fontSize = TypeScale.callout,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = Space.xs))
            Spacer(Modifier.height(Space.xl))
            GlassGroup(Modifier.padding(horizontal = 0.dp)) {
                Tip(Icons.Filled.ArrowDownward, "Swipe down", "Search apps, contacts and the web")
                RowDivider()
                Tip(Icons.Filled.SouthWest, "Swipe down from the top-right", "Control Center")
                RowDivider()
                Tip(Icons.Filled.East, "Swipe right on the first page", "Today: batteries, events, music, screen time")
                RowDivider()
                Tip(Icons.Filled.West, "Swipe left past the last page", "App Library with smart folders")
                RowDivider()
                Tip(Icons.Filled.TouchApp, "Long-press empty space", "Jiggle mode: drag to move, drop on an app to make a folder")
            }
            Text("Every gesture also has a button: the Search pill, Settings and the Edit bar.", color = t.text2, fontSize = TypeScale.footnote,
                modifier = Modifier.padding(horizontal = Space.s, vertical = Space.m))
            Spacer(Modifier.height(Space.s))
            if (!isDefaultHome) {
                GlassButton("Make Luma my Home app", Icons.Filled.Home, Modifier.fillMaxWidth(), accent = true, onClick = onSetDefault)
                Spacer(Modifier.height(Space.s))
            }
            GlassButton(if (isDefaultHome) "Get started" else "Maybe later", modifier = Modifier.fillMaxWidth(), onClick = onFinish)
        }
    }
}

@Composable
private fun Tip(icon: ImageVector, title: String, text: String) {
    SettingRow(icon, LocalGlass.current.accent.copy(alpha = 0.9f), title, subtitle = text, chevron = false)
}

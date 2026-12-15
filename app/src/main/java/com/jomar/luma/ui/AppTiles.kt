package com.jomar.luma.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.jomar.luma.data.AppEntry

private val labelShadow = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.65f), Offset(0f, 1.5f), 5f))

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    app: AppEntry,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = LocalGlass.current.iconSize,
    showLabel: Boolean = LocalGlass.current.showLabels,
    labelColor: Color = Color.White,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduce = LocalGlass.current.reduceMotion
    val scale by animateFloatAsState(if (pressed && !reduce) 0.88f else 1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium), label = "icon")
    Column(
        modifier.combinedClickable(interactionSource = interaction, indication = null, onClick = onClick, onLongClick = onLongClick).padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(size).graphicsLayer { scaleX = scale; scaleY = scale }.glass(RoundedCornerShape(size * 0.3f)),
            contentAlignment = Alignment.Center,
        ) {
            Image(app.icon, contentDescription = app.label, modifier = Modifier.size(size * 0.78f), filterQuality = FilterQuality.Medium)
        }
        if (showLabel) {
            Text(
                app.label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.5.sp, color = labelColor,
                textAlign = TextAlign.Center, style = if (labelColor == Color.White) labelShadow else TextStyle.Default,
                modifier = Modifier.padding(top = 5.dp).width(size + 20.dp),
            )
        }
    }
}

data class MenuItem(val icon: ImageVector, val label: String, val danger: Boolean = false, val action: () -> Unit)

@Composable
fun AppMenuDialog(app: AppEntry, items: List<MenuItem>, onDismiss: () -> Unit) {
    val t = LocalGlass.current
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.width(300.dp).glass(RoundedCornerShape(26.dp), strong = true).padding(vertical = 10.dp)) {
            Row(Modifier.padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(app.icon, null, Modifier.size(40.dp))
                Spacer(Modifier.width(12.dp))
                Text(app.label, color = t.text, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            items.forEach { item ->
                SettingRow(
                    icon = item.icon, iconColor = if (item.danger) Color(0xFFE5484D) else t.accent.copy(alpha = 0.9f),
                    title = item.label, chevron = false, onClick = { onDismiss(); item.action() },
                )
            }
        }
    }
}

fun appMenuItems(
    app: AppEntry,
    onHome: Boolean,
    inDock: Boolean,
    hidden: Boolean,
    vm: com.jomar.luma.LauncherViewModel,
): List<MenuItem> = buildList {
    if (onHome) {
        add(MenuItem(Icons.Filled.ArrowUpward, "Move earlier") { vm.moveOnHome(app.key, -1) })
        add(MenuItem(Icons.Filled.ArrowDownward, "Move later") { vm.moveOnHome(app.key, 1) })
        add(MenuItem(Icons.Filled.RemoveCircleOutline, "Remove from Home") { vm.removeFromHome(app.key) })
    } else add(MenuItem(Icons.Filled.AddToHomeScreen, "Add to Home") { vm.addToHome(app.key) })
    add(MenuItem(Icons.Filled.Dock, if (inDock) "Remove from Dock" else "Add to Dock") { vm.toggleDock(app.key) })
    add(MenuItem(if (hidden) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, if (hidden) "Unhide app" else "Hide from drawer") { vm.toggleHidden(app.key) })
    add(MenuItem(Icons.Filled.Info, "App info") { vm.system.openAppInfo(app.packageName) })
    add(MenuItem(Icons.Filled.Delete, "Uninstall", danger = true) { vm.system.uninstall(app.packageName) })
}

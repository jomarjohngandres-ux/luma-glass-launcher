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
import com.jomar.luma.data.IconShape
import com.jomar.luma.data.IconStyle
import androidx.compose.animation.core.snap
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

private val labelShadow = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.65f), Offset(0f, 1.5f), 5f))

/** Continuous-curve superellipse (|x|^n + |y|^n = 1), the "squircle". */
class SquircleShape(private val n: Double = 4.6) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val a = size.width / 2f
        val b = size.height / 2f
        val steps = 72
        for (i in 0..steps) {
            val th = 2 * Math.PI * i / steps
            val c = cos(th); val s = sin(th)
            val x = a + a * sign(c) * abs(c).pow(2.0 / n)
            val y = b + b * sign(s) * abs(s).pow(2.0 / n)
            if (i == 0) path.moveTo(x.toFloat(), y.toFloat()) else path.lineTo(x.toFloat(), y.toFloat())
        }
        path.close()
        return Outline.Generic(path)
    }
}

private val squircle = SquircleShape()

@Composable
fun iconShape(size: Dp): Shape = when (LocalGlass.current.iconShape) {
    IconShape.SQUIRCLE -> squircle
    IconShape.ROUNDED -> RoundedCornerShape(size * 0.24f)
    IconShape.ROUND -> CircleShape
}

/** Dark: dimmed icon. Tinted: monochrome icon tinted with the (wallpaper) accent. */
@Composable
fun iconFilter(): ColorFilter? {
    val t = LocalGlass.current
    return remember(t.iconStyle, t.accent) {
        when (t.iconStyle) {
            IconStyle.DEFAULT -> null
            IconStyle.DARK -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                0.62f, 0f, 0f, 0f, 0f,
                0f, 0.62f, 0f, 0f, 0f,
                0f, 0f, 0.62f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )))
            IconStyle.TINTED -> {
                val r = t.accent.red; val g = t.accent.green; val b = t.accent.blue
                // luminance -> accent color, brightened so icons stay readable
                fun row(c: Float) = floatArrayOf(0.299f * c * 1.25f, 0.587f * c * 1.25f, 0.114f * c * 1.25f, 0f, 18f)
                ColorFilter.colorMatrix(ColorMatrix(row(r) + row(g) + row(b) + floatArrayOf(0f, 0f, 0f, 1f, 0f)))
            }
        }
    }
}

@Composable
fun AppIcon(app: AppEntry, size: Dp, modifier: Modifier = Modifier) {
    val t = LocalGlass.current
    val shape = iconShape(size)
    val filter = iconFilter()
    val tileTint = when (t.iconStyle) { IconStyle.DARK -> Color(0xFF0E1016); IconStyle.TINTED -> Color(0xFF151922); else -> null }
    if (app.fullBleed && t.iconStyle != IconStyle.TINTED) {
        Image(app.icon, contentDescription = null, colorFilter = filter, filterQuality = FilterQuality.Medium,
            modifier = modifier.size(size).clip(shape).border(0.6.dp, Color.White.copy(alpha = 0.18f), shape))
    } else {
        Box(modifier.size(size).glass(shape, tint = tileTint), contentAlignment = Alignment.Center) {
            Image(app.icon, contentDescription = null, colorFilter = filter, filterQuality = FilterQuality.Medium,
                modifier = Modifier.size(size * (if (app.fullBleed) 0.92f else 0.74f)).clip(if (app.fullBleed) shape else RectangleShape))
        }
    }
}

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
    badge: (@Composable BoxScope.() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduce = LocalGlass.current.reduceMotion
    val scale by animateFloatAsState(if (pressed && !reduce) Motion.iconPressScale else 1f, if (reduce) snap() else Motion.press(), label = "icon")
    Column(
        modifier.semantics { contentDescription = app.label }
            .combinedClickable(interactionSource = interaction, indication = null, onClick = onClick, onLongClick = onLongClick, onLongClickLabel = "Options for ${app.label}")
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
            AppIcon(app, size)
            badge?.invoke(this)
        }
        if (showLabel) TileLabel(app.label, size, labelColor)
    }
}

@Composable
fun TileLabel(text: String, size: Dp, labelColor: Color) {
    Text(
        text, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.5.sp, color = labelColor,
        textAlign = TextAlign.Center, style = if (labelColor == Color.White) labelShadow else TextStyle.Default,
        modifier = Modifier.padding(top = 5.dp).width(size + 20.dp).clearAndSetSemantics { },
    )
}

/** A Home folder: glass tile with a 3x3 preview of its apps. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderTile(
    name: String,
    apps: List<AppEntry>,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = LocalGlass.current.iconSize,
    labelColor: Color = Color.White,
    badge: (@Composable BoxScope.() -> Unit)? = null,
) {
    val shape = iconShape(size)
    Column(
        modifier.semantics { contentDescription = "Folder $name, ${apps.size} apps" }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Box(Modifier.size(size).glass(shape, strong = true).padding(size * 0.14f)) {
                Column(verticalArrangement = Arrangement.spacedBy(size * 0.05f)) {
                    apps.take(9).chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(size * 0.05f)) {
                            row.forEach { a -> AppIcon(a, size * 0.207f) }
                        }
                    }
                }
            }
            badge?.invoke(this)
        }
        if (LocalGlass.current.showLabels) TileLabel(name, size, labelColor)
    }
}

data class MenuItem(val icon: ImageVector, val label: String, val danger: Boolean = false, val action: () -> Unit)

@Composable
fun AppMenuDialog(app: AppEntry, items: List<MenuItem>, onDismiss: () -> Unit) {
    val t = LocalGlass.current
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.width(300.dp).glass(RoundedCornerShape(26.dp), strong = true).padding(vertical = 10.dp)) {
            Row(Modifier.padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                AppIcon(app, 40.dp)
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

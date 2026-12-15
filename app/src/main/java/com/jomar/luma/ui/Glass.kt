package com.jomar.luma.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectTapGestures
import com.jomar.luma.core.PerformanceMode
import com.jomar.luma.core.ThemeMode
import com.jomar.luma.data.LauncherSettings
import com.jomar.luma.data.WallpaperImages

@Immutable
data class GlassTokens(
    val accent: Color = Color(0xFF79A9FF),
    val dark: Boolean = true,
    val glass: Boolean = true,
    val opacity: Float = 0.62f,
    val radius: Dp = 26.dp,
    val lite: Boolean = false,
    val text: Color = Color(0xFFF5F7FC),
    val text2: Color = Color(0xFFA8B0C0),
    val iconSize: Dp = 56.dp,
    val showLabels: Boolean = true,
    val reduceMotion: Boolean = false,
)

val LocalGlass = staticCompositionLocalOf { GlassTokens() }

@Composable
fun LumaTheme(settings: LauncherSettings, powerSave: Boolean, content: @Composable () -> Unit) {
    val dark = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val lite = settings.performance == PerformanceMode.BATTERY_SAVER || (settings.performance == PerformanceMode.AUTO && powerSave)
    val accent = Color(settings.accentArgb.toInt())
    val tokens = GlassTokens(
        accent = accent,
        dark = dark,
        glass = settings.glassEnabled && !settings.reduceTransparency,
        opacity = settings.glassOpacity,
        radius = settings.cornerRadius.dp,
        lite = lite,
        text = if (dark) Color(0xFFF5F7FC) else Color(0xFF10131A),
        text2 = if (dark) Color(0xFFA8B0C0) else Color(0xFF4A5263),
        iconSize = settings.iconSize.dp.dp,
        showLabels = settings.showLabels,
        reduceMotion = settings.reduceMotion || lite,
    )
    val scheme = if (dark) darkColorScheme(primary = accent, background = Color(0xFF080A10), surface = Color(0xFF171B25))
    else lightColorScheme(primary = accent)
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalGlass provides tokens, LocalContentColor provides tokens.text) { content() }
    }
}

/**
 * The liquid glass surface: translucent vertical gradient, a lit edge, and a thin specular streak.
 * No per-frame blur. The frosted look comes from the pre-blurred wallpaper drawn behind overlays.
 */
@Composable
fun Modifier.glass(shape: Shape = RoundedCornerShape(LocalGlass.current.radius), tint: Color? = null, strong: Boolean = false): Modifier {
    val t = LocalGlass.current
    val opaque = !t.glass
    val base = tint ?: if (t.dark) Color(0xFF1A1F2C) else Color(0xFFF2F4FA)
    val a = if (opaque) 1f else (t.opacity * (if (strong) 1.0f else 0.78f)).coerceIn(0.22f, 1f)
    val top = if (opaque) base else lerp(base, Color.White, if (t.dark) 0.10f else 0.4f).copy(alpha = a)
    val bottom = if (opaque) base else base.copy(alpha = a * 0.82f)
    val edgeStrong = if (t.dark) 0.30f else 0.75f
    val border: Brush = if (t.lite || opaque) SolidColor(Color.White.copy(alpha = if (t.dark) 0.08f else 0.5f))
    else Brush.verticalGradient(listOf(Color.White.copy(alpha = edgeStrong), Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.14f)))
    val m = this.clip(shape).background(Brush.verticalGradient(listOf(top, bottom))).border(0.8.dp, border, shape)
    return if (t.lite || opaque) m else m.drawWithCache {
        val streak = Brush.horizontalGradient(
            0f to Color.Transparent, 0.5f to Color.White.copy(alpha = 0.22f), 1f to Color.Transparent,
            startX = size.width * 0.1f, endX = size.width * 0.9f,
        )
        onDrawWithContent {
            drawContent()
            drawRect(streak, topLeft = Offset(size.width * 0.1f, 1.5f), size = Size(size.width * 0.8f, 1.3f))
        }
    }
}

/** Press feedback: a short spring scale. Nothing animates while idle. */
@Composable
fun Modifier.pressable(interaction: MutableInteractionSource, onClick: () -> Unit): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val reduce = LocalGlass.current.reduceMotion
    val scale by animateFloatAsState(if (pressed && !reduce) 0.94f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "press")
    return this.graphicsLayer { scaleX = scale; scaleY = scale }.clickable(interaction, indication = null, onClick = onClick)
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(LocalGlass.current.radius), onClick: (() -> Unit)? = null, content: @Composable BoxScope.() -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .then(if (onClick != null) Modifier.pressable(interaction, onClick) else Modifier)
            .glass(shape),
        content = content,
    )
}

@Composable
fun WallpaperBackdrop(images: WallpaperImages?, frosted: Boolean, dim: Float) {
    Box(Modifier.fillMaxSize().background(Color(0xFF030305))) {
        if (images != null) {
            Image(
                bitmap = if (frosted) images.frosted else images.sharp,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                filterQuality = if (frosted) FilterQuality.Low else FilterQuality.Medium,
            )
        }
        if (dim > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
    }
}

/** Full-screen overlay that sits on the frosted wallpaper and swallows touches. */
@Composable
fun OverlayScaffold(images: WallpaperImages?, content: @Composable BoxScope.() -> Unit) {
    val t = LocalGlass.current
    val scrim = if (t.dark) 0.45f + (images?.luma ?: 0f) * 0.3f else 0.0f
    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }) {
        WallpaperBackdrop(images, frosted = true, dim = scrim.coerceIn(0f, 0.8f))
        if (!t.dark) Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.55f)))
        Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(), content = content)
    }
}

@Composable
fun GlassTopBar(title: String, onBack: () -> Unit, onDone: (() -> Unit)? = null) {
    val t = LocalGlass.current
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = t.text) }
        Text(title, Modifier.weight(1f), color = t.text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (onDone != null) IconButton(onClick = onDone) { Icon(Icons.Filled.Check, "Done", tint = t.text) }
        else Spacer(Modifier.size(48.dp))
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text.uppercase(), color = LocalGlass.current.text2, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp,
        modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 6.dp))
}

/** iOS-style grouped list section. */
@Composable
fun GlassGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().padding(horizontal = 14.dp).glass(RoundedCornerShape(LocalGlass.current.radius.coerceAtMost(22.dp))), content = content)
}

@Composable
fun RowDivider() {
    Box(Modifier.padding(start = 58.dp).fillMaxWidth().height(0.6.dp).background(LocalGlass.current.text.copy(alpha = 0.08f)))
}

@Composable
fun IconBadge(icon: ImageVector, color: Color, size: Dp = 30.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.28f))
            .background(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.18f), color))),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.62f)) }
}

@Composable
fun SettingRow(
    icon: ImageVector?,
    iconColor: Color = LocalGlass.current.accent,
    title: String,
    value: String? = null,
    subtitle: String? = null,
    chevron: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val t = LocalGlass.current
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { IconBadge(icon, iconColor); Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, color = t.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, color = t.text2, fontSize = 12.sp, maxLines = 2)
        }
        if (value != null) Text(value, color = t.text2, fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
        if (trailing != null) trailing()
        else if (chevron && onClick != null) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = t.text2.copy(alpha = 0.7f))
    }
}

@Composable
fun GlassSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val t = LocalGlass.current
    Switch(
        checked = checked, onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White, checkedTrackColor = t.accent.copy(alpha = 0.95f), checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color.White.copy(alpha = 0.9f), uncheckedTrackColor = t.text.copy(alpha = 0.16f), uncheckedBorderColor = Color.Transparent,
        ),
    )
}

@Composable
fun SwitchRow(icon: ImageVector?, iconColor: Color = LocalGlass.current.accent, title: String, subtitle: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    SettingRow(icon, iconColor, title, subtitle = subtitle, chevron = false, onClick = { onChange(!checked) }) { GlassSwitch(checked, onChange) }
}

@Composable
fun GlassSlider(value: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier, range: ClosedFloatingPointRange<Float> = 0f..1f, enabled: Boolean = true, onChangeFinished: (() -> Unit)? = null) {
    val t = LocalGlass.current
    Slider(
        value = value, onValueChange = onChange, modifier = modifier, valueRange = range, enabled = enabled, onValueChangeFinished = onChangeFinished,
        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = t.text.copy(alpha = 0.85f), inactiveTrackColor = t.text.copy(alpha = 0.15f)),
    )
}

@Composable
fun <T> GlassSegmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val t = LocalGlass.current
    Row(modifier.fillMaxWidth().glass(RoundedCornerShape(16.dp)).padding(4.dp)) {
        options.forEach { o ->
            val sel = o == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                    .background(if (sel) t.text.copy(alpha = 0.16f) else Color.Transparent)
                    .border(if (sel) BorderStroke(0.6.dp, Color.White.copy(alpha = 0.25f)) else BorderStroke(0.dp, Color.Transparent), RoundedCornerShape(12.dp))
                    .clickable { onSelect(o) }.padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label(o), color = if (sel) t.text else t.text2, fontSize = 13.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1) }
        }
    }
}

@Composable
fun GlassSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onSearch: (() -> Unit)? = null,
) {
    val t = LocalGlass.current
    Row(modifier.fillMaxWidth().height(46.dp).glass(RoundedCornerShape(23.dp)).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Search, null, tint = t.text2, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, color = t.text2, fontSize = 15.sp)
            BasicTextField(
                value = value, onValueChange = onValueChange, singleLine = true,
                textStyle = TextStyle(color = t.text, fontSize = 15.sp),
                cursorBrush = SolidColor(t.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
                modifier = Modifier.fillMaxWidth().then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
            )
        }
    }
}

@Composable
fun GlassButton(text: String, icon: ImageVector? = null, modifier: Modifier = Modifier, accent: Boolean = false, onClick: () -> Unit) {
    val t = LocalGlass.current
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier.height(46.dp).pressable(interaction, onClick)
            .then(if (accent) Modifier.clip(RoundedCornerShape(23.dp)).background(t.accent) else Modifier.glass(RoundedCornerShape(23.dp)))
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        val c = if (accent) Color(0xFF0B0E16) else t.text
        if (icon != null) { Icon(icon, null, tint = c, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, color = c, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
fun CircleGlassButton(icon: ImageVector, description: String, size: Dp = 52.dp, active: Boolean = false, onClick: () -> Unit) {
    val t = LocalGlass.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier.size(size).pressable(interaction, onClick)
            .then(if (active) Modifier.clip(CircleShape).background(t.accent) else Modifier.glass(CircleShape)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = if (active) Color(0xFF0B0E16) else t.text, modifier = Modifier.size(size * 0.45f)) }
}

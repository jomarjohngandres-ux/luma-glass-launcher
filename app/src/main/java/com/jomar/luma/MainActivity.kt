package com.jomar.luma

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.jomar.luma.core.PerformanceMode
import com.jomar.luma.ui.*
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent { LumaApp(vm) }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.settings.map { it.performance }.distinctUntilChanged().collect { applyRefreshRate(it) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) vm.onHomePressed()
    }

    override fun onResume() {
        super.onResume()
        vm.onResume()
    }

    /** Smooth asks for the panel's highest refresh rate at the current resolution; other modes leave it to Android. */
    private fun applyRefreshRate(mode: PerformanceMode) {
        try {
            @Suppress("DEPRECATION")
            val display = windowManager.defaultDisplay
            val lp = window.attributes
            lp.preferredDisplayModeId = if (mode == PerformanceMode.SMOOTH) {
                val cur = display.mode
                display.supportedModes
                    .filter { it.physicalWidth == cur.physicalWidth && it.physicalHeight == cur.physicalHeight }
                    .maxByOrNull { it.refreshRate }?.modeId ?: 0
            } else 0
            window.attributes = lp
        } catch (e: Exception) { }
    }
}

@Composable
fun LumaApp(vm: LauncherViewModel) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val st by vm.status.collectAsStateWithLifecycle()
    val wp by vm.wallpaper.collectAsStateWithLifecycle()
    val requestDefault = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.refreshStatus() }
    val askDefault: () -> Unit = {
        try { requestDefault.launch(vm.system.defaultHomeIntent()) } catch (e: Exception) { vm.system.open(Intent(android.provider.Settings.ACTION_HOME_SETTINGS)) }
        Unit
    }

    LumaTheme(s, st.powerSave, wp) {
        val reduce = com.jomar.luma.ui.LocalGlass.current.reduceMotion
        BackHandler(enabled = vm.screen != Screen.Home || vm.editingHome) { if (vm.editingHome && vm.screen == Screen.Home) vm.editingHome = false else vm.screen = vm.screen.parent() }
        // Adaptive contrast: dark status-bar icons over a bright Home wallpaper.
        val view = androidx.compose.ui.platform.LocalView.current
        val lightBars = com.jomar.luma.ui.LocalGlass.current.homeTextDark && vm.screen == Screen.Home && vm.wallpaperPreview == null
        androidx.compose.runtime.LaunchedEffect(lightBars) {
            val win = (view.context as? android.app.Activity)?.window ?: return@LaunchedEffect
            androidx.core.view.WindowCompat.getInsetsController(win, view).isAppearanceLightStatusBars = lightBars
        }
        Box(Modifier.fillMaxSize()) {
            WallpaperBackdrop(wp, frosted = false, dim = maxOf(s.wallpaperDim, com.jomar.luma.core.WallpaperColors.legibility(wp?.luma ?: 0f).homeScrim))
            if (vm.ready) HomeScreen(vm, askDefault)
            AnimatedContent(
                targetState = vm.screen,
                transitionSpec = {
                    if (reduce) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    else (fadeIn(tween(180)) + scaleIn(tween(220), initialScale = 0.97f)) togetherWith fadeOut(tween(140))
                },
                contentKey = { it::class },
                label = "screens",
            ) { screen ->
                when (screen) {
                    Screen.Home -> Unit
                    is Screen.Drawer -> OverlayScaffold(wp) { DrawerScreen(vm, screen) }
                    Screen.Control -> OverlayScaffold(wp) { ControlPanelScreen(vm) }
                    Screen.Spotlight -> OverlayScaffold(wp) { SpotlightScreen(vm) }
                    Screen.Settings -> OverlayScaffold(wp) { SettingsScreen(vm, askDefault) }
                    is Screen.Customize -> OverlayScaffold(wp) { CustomizeScreen(vm, screen.tab) }
                    Screen.HomeSettings -> OverlayScaffold(wp) { HomeSettingsScreen(vm) }
                    Screen.WidgetSettings -> OverlayScaffold(wp) { WidgetSettingsScreen(vm) }
                    Screen.LockStudio -> OverlayScaffold(wp) { LockStudioScreen(vm) }
                    Screen.Assistant -> OverlayScaffold(wp) { AssistantScreen(vm) }
                    Screen.Themes -> OverlayScaffold(wp) { ThemesScreen(vm) }
                    Screen.Performance -> OverlayScaffold(wp) { PerformanceScreen(vm) }
                    Screen.Accessibility -> OverlayScaffold(wp) { AccessibilityScreen(vm) }
                    Screen.About -> OverlayScaffold(wp) { AboutScreen(vm) }
                }
            }
            vm.wallpaperPreview?.let { pv -> WallpaperCompareSheet(wp, pv, onApply = { vm.applyPreview() }, onCancel = { vm.cancelPreview() }) }
            if (vm.ready && !s.onboardingDone && s.layoutInitialized) {
                OnboardingSheet(vm, st.isDefaultHome, wp, onSetDefault = askDefault, onFinish = { vm.update { it.copy(onboardingDone = true) } })
            }
        }
    }
}

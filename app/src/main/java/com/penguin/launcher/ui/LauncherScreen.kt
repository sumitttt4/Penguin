package com.penguin.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.penguin.launcher.LauncherActions
import com.penguin.launcher.LauncherViewModel
import com.penguin.launcher.data.AppEntry
import com.penguin.launcher.data.LauncherSettings
import com.penguin.launcher.ui.components.AppMenuActions
import com.penguin.launcher.ui.components.AppTile
import com.penguin.launcher.ui.components.ClockWidget
import com.penguin.launcher.ui.components.NowPlayingPill
import com.penguin.launcher.notifications.MediaInfo
import com.penguin.launcher.notifications.NotificationHub
import com.penguin.launcher.ui.theme.LocalStyleSpec
import com.penguin.launcher.ui.theme.PenguinTheme
import com.penguin.launcher.ui.theme.SearchPosition
import com.penguin.launcher.ui.theme.WallpaperText
import kotlinx.coroutines.launch

/** Drawer position: 0 = closed (home visible), 1 = fully open. Driven directly by finger drags. */
@Stable
class DrawerState {
    var progress by mutableFloatStateOf(0f)
        private set
    var heightPx = 1f

    val isOpen get() = progress > 0f

    fun dragBy(dyPx: Float) {
        progress = (progress - dyPx / heightPx).coerceIn(0f, 1f)
    }

    suspend fun settle(velocityY: Float) {
        val target = when {
            velocityY < -900f -> 1f
            velocityY > 900f -> 0f
            progress > 0.45f -> 1f
            else -> 0f
        }
        animateTo(target, velocityY)
    }

    suspend fun animateTo(target: Float, velocityY: Float = 0f) {
        animate(
            initialValue = progress,
            targetValue = target,
            initialVelocity = -velocityY / heightPx,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f),
        ) { value, _ -> progress = value.coerceIn(0f, 1f) }
    }
}

@Composable
fun LauncherScreen(vm: LauncherViewModel, actions: LauncherActions, homePresses: Int) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val counts by vm.launchCounts.collectAsStateWithLifecycle()
    val media by NotificationHub.media.collectAsStateWithLifecycle()
    val notifications by NotificationHub.notifications.collectAsStateWithLifecycle()
    val badged = remember(notifications, settings.notificationDots) {
        if (settings.notificationDots) notifications.filter { it.clearable }.map { it.packageName }.toSet() else emptySet()
    }

    PenguinTheme(settings) {
        val drawer = remember { DrawerState() }
        val scope = rememberCoroutineScope()
        var showSettings by remember { mutableStateOf(false) }
        var focusSearch by remember { mutableIntStateOf(0) }
        val view = LocalView.current

        // Pressing Home while already home: close everything.
        LaunchedEffect(homePresses) {
            showSettings = false
            if (drawer.isOpen) drawer.animateTo(0f)
        }
        BackHandler(enabled = drawer.isOpen) { scope.launch { drawer.animateTo(0f) } }

        val launch: (AppEntry, Rect?) -> Unit = { app, bounds ->
            vm.recordLaunch(app)
            actions.launch(app, view, bounds)
        }
        val menuFor: (AppEntry) -> AppMenuActions = { app ->
            val list = when (app.key) {
                in settings.dockApps -> settings.dockApps
                in settings.homeApps -> settings.homeApps
                else -> emptyList()
            }
            val idx = list.indexOf(app.key)
            AppMenuActions(
                shortcuts = { actions.shortcuts(app) },
                onShortcut = actions::launchShortcut,
                onToggleHome = { vm.toggleHome(app.key) },
                onToggleDock = { vm.toggleDock(app.key) },
                onMoveBack = if (idx > 0) ({ vm.move(app.key, -1) }) else null,
                onMoveForward = if (idx in 0 until list.size - 1) ({ vm.move(app.key, 1) }) else null,
                onInfo = { actions.appInfo(app) },
                onUninstall = { actions.uninstall(app) },
                onHome = app.key in settings.homeApps,
                inDock = app.key in settings.dockApps,
            )
        }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            drawer.heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val p = drawer.progress

            HomeScreen(
                settings = settings,
                apps = apps,
                media = media.takeIf { settings.nowPlayingOnHome },
                badged = badged,
                onOpenMedia = { pi -> actions.sendPendingIntent(pi) },
                drawer = drawer,
                onLaunch = launch,
                menuFor = menuFor,
                onSearch = {
                    focusSearch++
                    scope.launch { drawer.animateTo(1f) }
                },
                onLongPressEmpty = { showSettings = true },
                onSwipeDown = actions::expandNotifications,
                modifier = Modifier.graphicsLayer {
                    alpha = 1f - p
                    val s = 1f - 0.06f * p
                    scaleX = s; scaleY = s
                },
            )

            if (p > 0f) {
                // Dim the wallpaper behind the drawer.
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f * p)))
                AppDrawer(
                    apps = apps,
                    badged = badged,
                    settings = settings,
                    launchCounts = counts,
                    drawer = drawer,
                    focusSearch = focusSearch,
                    onLaunch = { app, bounds ->
                        launch(app, bounds)
                        scope.launch { drawer.animateTo(0f) }
                    },
                    menuFor = menuFor,
                    onWebSearch = actions::webSearch,
                    modifier = Modifier.graphicsLayer {
                        translationY = (1f - p) * size.height * 0.35f
                        alpha = (p * 1.6f).coerceAtMost(1f)
                    },
                )
            }
        }

        if (showSettings) {
            SettingsSheet(
                settings = settings,
                onChange = vm::update,
                actions = actions,
                onDismiss = { showSettings = false },
            )
        }
    }
}

@Composable
private fun HomeScreen(
    settings: LauncherSettings,
    apps: List<AppEntry>,
    media: MediaInfo?,
    badged: Set<String>,
    onOpenMedia: (android.app.PendingIntent) -> Unit,
    drawer: DrawerState,
    onLaunch: (AppEntry, Rect?) -> Unit,
    menuFor: (AppEntry) -> AppMenuActions,
    onSearch: () -> Unit,
    onLongPressEmpty: () -> Unit,
    onSwipeDown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spec = LocalStyleSpec.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val byKey = remember(apps) { apps.associateBy { it.key } }
    val homeApps = settings.homeApps.mapNotNull { byKey[it] }
    val dockApps = settings.dockApps.mapNotNull { byKey[it] }
    val iconSize = 56.dp * settings.iconScale
    val swipeDownPx = with(LocalDensity.current) { 56.dp.toPx() }

    // Swipe up → drawer follows the finger. Swipe down → notification shade.
    var dragTotal by remember { mutableFloatStateOf(0f) }
    var dragMode by remember { mutableIntStateOf(0) } // 1 = drawer, -1 = shade
    val dragState = rememberDraggableState { dy ->
        dragTotal += dy
        if (dragMode == 0) dragMode = if (dragTotal < 0) 1 else -1
        if (dragMode == 1) drawer.dragBy(dy)
    }

    Column(
        modifier
            .fillMaxSize()
            .pointerInputLongPress(onLongPressEmpty, haptics)
            .draggable(
                state = dragState,
                orientation = Orientation.Vertical,
                onDragStarted = { dragTotal = 0f; dragMode = 0 },
                onDragStopped = { velocity ->
                    when (dragMode) {
                        1 -> scope.launch { drawer.settle(velocity) }
                        -1 -> if (dragTotal > swipeDownPx) onSwipeDown()
                    }
                    dragMode = 0
                },
            )
            .systemBarsPadding()
            .padding(horizontal = spec.homeHorizontalPadding),
    ) {
        if (spec.search == SearchPosition.TOP && settings.showSearchBar) {
            Spacer(Modifier.height(12.dp))
            SearchPill(onSearch, glass = spec.glassDock)
        }
        Spacer(Modifier.height(if (spec.clockAlignment == Alignment.CenterHorizontally) 56.dp else 32.dp))
        ClockWidget(settings)
        media?.let { m ->
            Spacer(Modifier.height(16.dp))
            NowPlayingPill(
                m,
                onOpen = { m.sessionActivity?.let(onOpenMedia) },
                modifier = if (spec.clockAlignment == Alignment.CenterHorizontally) Modifier.align(Alignment.CenterHorizontally) else Modifier,
            )
        }
        Spacer(Modifier.weight(1f))

        val labelStyle = if (spec.labelShadow) WallpaperText else TextStyle(color = Color.White)
        if (homeApps.isEmpty()) {
            Text(
                "Swipe up for all apps · long-press an app to pin it here\nLong-press empty space to customise",
                style = WallpaperText.copy(fontSize = 13.sp, color = Color.White.copy(alpha = 0.8f)),
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        } else {
            homeApps.chunked(settings.columns).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { app ->
                        AppTile(
                            app, iconSize, settings.iconShape, settings.themedIcons, settings.showLabels, labelStyle,
                            onLaunch = { onLaunch(app, it) }, menu = menuFor(app), modifier = Modifier.weight(1f),
                            badged = app.packageName in badged,
                        )
                    }
                    repeat(settings.columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        if (spec.search == SearchPosition.BOTTOM && settings.showSearchBar && spec.glassDock) {
            SearchPill(onSearch, glass = true)
            Spacer(Modifier.height(12.dp))
        }

        // Dock
        val dockModifier = if (spec.glassDock) {
            Modifier
                .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(32.dp))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(32.dp))
                .padding(vertical = 6.dp)
        } else Modifier
        Row(dockModifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            dockApps.forEach { app ->
                AppTile(
                    app, iconSize, settings.iconShape, settings.themedIcons, showLabel = false, labelStyle = labelStyle,
                    onLaunch = { onLaunch(app, it) }, menu = menuFor(app), modifier = Modifier.weight(1f),
                    badged = app.packageName in badged,
                )
            }
            if (dockApps.isEmpty()) Spacer(Modifier.height(iconSize))
        }

        if (spec.search == SearchPosition.BOTTOM && settings.showSearchBar && !spec.glassDock) {
            Spacer(Modifier.height(10.dp))
            SearchPill(onSearch, glass = false)
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** Pixel-style pill search bar. */
@Composable
private fun SearchPill(onClick: () -> Unit, glass: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val bg = if (glass) Color.White.copy(alpha = 0.18f) else scheme.surfaceContainerHigh
    val fg = if (glass) Color.White else scheme.onSurfaceVariant
    Row(
        Modifier
            .fillMaxWidth()
            .height(54.dp)
            .background(bg, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(30.dp).background(scheme.primary, RoundedCornerShape(50)),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Default.Search, null, tint = scheme.onPrimary, modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.width(14.dp))
        Text("Search apps & web", color = fg, fontSize = 16.sp)
    }
}

private fun Modifier.pointerInputLongPress(
    onLongPress: () -> Unit,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
): Modifier = this.then(
    Modifier.pointerInput(Unit) {
        detectTapGestures(onLongPress = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onLongPress()
        })
    },
)


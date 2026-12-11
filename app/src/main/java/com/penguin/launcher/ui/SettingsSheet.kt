package com.penguin.launcher.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penguin.launcher.LauncherActions
import com.penguin.launcher.data.DarkMode
import com.penguin.launcher.data.IconShape
import com.penguin.launcher.data.LauncherSettings
import com.penguin.launcher.data.LauncherStyle
import com.penguin.launcher.ui.theme.toShape
import kotlin.math.roundToInt
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.penguin.launcher.lock.LockScreenLauncher
import com.penguin.launcher.notifications.NotificationHub

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: LauncherSettings,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
    actions: LauncherActions,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = scheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text("Customise", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text("Long-press empty space on home any time to come back here.",
                style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)

            Section("Style")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LauncherStyle.entries.forEach { style ->
                    StyleCard(style, selected = settings.style == style) { onChange { it.withStyle(style) } }
                }
            }
            Text(settings.style.subtitle, style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))

            Section("Icon shape")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconShape.entries.forEach { shape ->
                    ShapeChip(shape, selected = settings.iconShape == shape) { onChange { it.copy(iconShape = shape) } }
                }
            }
            if (Build.VERSION.SDK_INT >= 33) {
                ToggleRow("Themed icons", "Tint icons with your theme colours (apps that support it)", settings.themedIcons) { v ->
                    onChange { it.copy(themedIcons = v) }
                }
            }

            Section("Colours")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ToggleRow("Wallpaper colours", "Material You: pick colours from your wallpaper", settings.wallpaperColors) { v ->
                    onChange { it.copy(wallpaperColors = v) }
                }
            }
            val manualColours = !settings.wallpaperColors || Build.VERSION.SDK_INT < Build.VERSION_CODES.S
            Row(
                Modifier.padding(vertical = 8.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LauncherSettings.ACCENTS.forEach { c ->
                    val selected = manualColours && settings.accent == c
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(c).copy(alpha = if (manualColours) 1f else 0.35f))
                            .clickable { onChange { it.copy(accent = c, wallpaperColors = false) } },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) Icon(Icons.Default.Check, null, tint = Color.White)
                    }
                }
            }
            Label("Theme")
            Segmented(DarkMode.entries.map { it.title }, settings.darkMode.ordinal) { i ->
                onChange { it.copy(darkMode = DarkMode.entries[i]) }
            }

            LockAndNotificationsSection(settings, onChange, actions)

            Section("Layout")
            Label("Columns")
            val cols = listOf(3, 4, 5, 6)
            Segmented(cols.map { it.toString() }, cols.indexOf(settings.columns).coerceAtLeast(0)) { i ->
                onChange { s -> s.copy(columns = cols[i], dockApps = s.dockApps.take(cols[i])) }
            }
            Label("Icon size  ·  ${(settings.iconScale * 100).roundToInt()}%")
            Slider(
                value = settings.iconScale,
                onValueChange = { v -> onChange { it.copy(iconScale = (v * 20).roundToInt() / 20f) } },
                valueRange = 0.75f..1.25f,
                steps = 9,
            )
            ToggleRow("App labels on home", null, settings.showLabels) { v -> onChange { it.copy(showLabels = v) } }
            ToggleRow("Search bar on home", null, settings.showSearchBar) { v -> onChange { it.copy(showSearchBar = v) } }
            ToggleRow("24-hour clock", null, settings.clock24h) { v -> onChange { it.copy(clock24h = v) } }

            Section("Phone")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(onClick = actions::pickWallpaper, modifier = Modifier.weight(1f)) { Text("Wallpaper") }
                FilledTonalButton(onClick = actions::openDefaultHomeSettings, modifier = Modifier.weight(1f)) { Text("Set default") }
            }
            FilledTonalButton(onClick = actions::openSystemSettings, modifier = Modifier.fillMaxWidth()) { Text("System settings") }
        }
    }
}

@Composable
private fun Section(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 24.dp, bottom = 10.dp),
    )
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
}

@Composable
private fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChecked(!checked) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { i, label ->
            SegmentedButton(
                selected = i == selected,
                onClick = { onSelect(i) },
                shape = SegmentedButtonDefaults.itemShape(i, options.size),
            ) { Text(label) }
        }
    }
}

/** A tiny mock phone screen showing what each style looks like. */
@Composable
private fun StyleCard(style: LauncherStyle, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val preview = LauncherSettings().withStyle(style)
    val shape = preview.iconShape.takeIf { it != IconShape.SYSTEM } ?: IconShape.CIRCLE
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .width(96.dp)
                .aspectRatio(0.55f)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(scheme.primary, scheme.tertiary)))
                .border(if (selected) 3.dp else 0.dp, if (selected) scheme.primary else Color.Transparent, RoundedCornerShape(18.dp))
                .clickable(onClick = onClick)
                .padding(8.dp),
        ) {
            val clockAlign = if (style == LauncherStyle.ONE_UI || style == LauncherStyle.STOCK) Alignment.TopCenter else Alignment.TopStart
            val clockText = when (style) {
                LauncherStyle.PIXEL -> "Fri, Dec 11"
                LauncherStyle.ONE_UI -> "9:41"
                LauncherStyle.STOCK -> "9:41"
                LauncherStyle.GLASS -> "9:41"
            }
            val clockWeight = when (style) {
                LauncherStyle.ONE_UI -> FontWeight.Bold
                LauncherStyle.GLASS -> FontWeight.Thin
                else -> FontWeight.Normal
            }
            Text(
                clockText, color = Color.White, fontWeight = clockWeight,
                fontSize = if (style == LauncherStyle.PIXEL) 10.sp else 20.sp,
                modifier = Modifier.align(clockAlign).padding(top = 10.dp),
            )
            Column(Modifier.align(Alignment.BottomCenter), horizontalAlignment = Alignment.CenterHorizontally) {
                val dockMod = if (style == LauncherStyle.GLASS)
                    Modifier.background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp)).padding(4.dp)
                else Modifier.padding(4.dp)
                Row(dockMod, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(4) { Box(Modifier.size(13.dp).clip(shape.toShape()).background(Color.White.copy(alpha = 0.9f))) }
                }
                if (style == LauncherStyle.PIXEL) {
                    Box(Modifier.padding(top = 4.dp).width(68.dp).height(9.dp).background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(50)))
                }
            }
            if (style == LauncherStyle.STOCK) {
                Box(Modifier.align(Alignment.TopCenter).width(68.dp).height(8.dp).background(Color.White.copy(alpha = 0.85f), RoundedCornerShape(50)))
            }
        }
        Text(style.title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp),
            color = if (selected) scheme.primary else scheme.onSurface)
    }
}

@Composable
private fun ShapeChip(shape: IconShape, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick)) {
        Box(
            Modifier
                .size(48.dp)
                .clip(if (shape == IconShape.SYSTEM) RoundedCornerShape(30) else shape.toShape())
                .background(if (selected) scheme.primary else scheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Icon(Icons.Default.Check, null, tint = scheme.onPrimary)
        }
        Text(shape.title, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
    }
}

/** Lock screen + notification features, with one-tap setup of the permissions they need. */
@Composable
private fun LockAndNotificationsSection(
    settings: LauncherSettings,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
    actions: LauncherActions,
) {
    val context = LocalContext.current
    // Re-check permissions whenever the user comes back from a settings screen.
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) resumeTick++ }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    val hasAccess = remember(resumeTick) { NotificationHub.hasAccess(context) }
    val canNotify = remember(resumeTick) { LockScreenLauncher.canPostNotifications(context) }
    val canFullScreen = remember(resumeTick) { LockScreenLauncher.canUseFullScreen(context) }
    val canOverlay = remember(resumeTick) { LockScreenLauncher.canDrawOverlays(context) }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { resumeTick++ }

    Section("Lock screen & notifications")
    ToggleRow(
        "Penguin lock screen",
        "Your style's clock, music player and notifications when you wake the phone. " +
            "Swipe up hands over to your normal PIN / fingerprint.",
        settings.lockScreen,
    ) { v -> onChange { it.copy(lockScreen = v) } }
    ToggleRow("Now playing on home", "Music controls under the clock", settings.nowPlayingOnHome) { v ->
        onChange { it.copy(nowPlayingOnHome = v) }
    }
    ToggleRow("Notification dots", "A dot on apps with new notifications", settings.notificationDots) { v ->
        onChange { it.copy(notificationDots = v) }
    }

    val steps = buildList<Pair<String, () -> Unit>> {
        if (!hasAccess) add("Allow notification access" to { actions.openIntent(LockScreenLauncher.notificationAccessIntent(context)); Unit })
        if (settings.lockScreen) {
            if (!canNotify && Build.VERSION.SDK_INT >= 33) {
                add("Allow notifications" to { notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) })
            }
            if (!canFullScreen) {
                LockScreenLauncher.fullScreenSettingsIntent(context)?.let { add("Allow full-screen alerts" to { actions.openIntent(it); Unit }) }
            }
            if (!canOverlay) add("Allow display over other apps" to { actions.openIntent(LockScreenLauncher.overlaySettingsIntent(context)); Unit })
        }
    }
    if (steps.isNotEmpty()) {
        Text(
            "Finish setup so these work:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
        )
        steps.forEach { (label, go) ->
            FilledTonalButton(onClick = go, modifier = Modifier.fillMaxWidth()) { Text(label) }
        }
    }
    if (settings.lockScreen) {
        FilledTonalButton(onClick = { LockScreenLauncher.show(context) }, modifier = Modifier.fillMaxWidth()) {
            Text("Preview lock screen")
        }
    }
}

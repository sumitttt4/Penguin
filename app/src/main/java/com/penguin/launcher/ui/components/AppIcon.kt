package com.penguin.launcher.ui.components

import android.content.pm.ShortcutInfo
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penguin.launcher.data.AppEntry
import com.penguin.launcher.data.IconCache
import com.penguin.launcher.data.IconShape
import com.penguin.launcher.ui.theme.toShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Draws an app icon in the chosen shape, optionally as a Material You themed icon. */
@Composable
fun AppIcon(app: AppEntry, size: Dp, shape: IconShape, themed: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val system = shape == IconShape.SYSTEM
    val key = "${app.key}|$px|$system"
    val layers by produceState(IconCache.peek(key), key) {
        if (value == null) {
            value = withContext(Dispatchers.Default) { IconCache.load(context, app, px, system, key) }
        }
    }
    val clip = shape.toShape()
    val scheme = MaterialTheme.colorScheme

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        val l = layers ?: run {
            // Placeholder while the icon loads.
            Box(Modifier.size(size).clip(clip).background(Color.White.copy(alpha = 0.15f)))
            return@Box
        }
        when {
            system -> Image(l.foreground, null, Modifier.size(size))

            themed && l.monochrome != null -> Box(
                Modifier.size(size).clip(clip).background(scheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    l.monochrome, null,
                    Modifier.requiredSize(size * 1.5f),
                    colorFilter = ColorFilter.tint(scheme.onPrimaryContainer),
                )
            }

            l.adaptive -> Box(Modifier.size(size).clip(clip), contentAlignment = Alignment.Center) {
                l.background?.let { Image(it, null, Modifier.requiredSize(size * 1.5f)) }
                Image(l.foreground, null, Modifier.requiredSize(size * 1.5f))
            }

            // Legacy (non-adaptive) icon: sit it on a shaped plate so the grid stays uniform.
            else -> Box(
                Modifier.size(size).clip(clip).background(
                    if (themed) scheme.primaryContainer else Color.White,
                ),
                contentAlignment = Alignment.Center,
            ) {
                Image(l.foreground, null, Modifier.size(size * 0.72f))
            }
        }
    }
}

/** Everything the long-press menu can do. Null callbacks are hidden. */
class AppMenuActions(
    val shortcuts: () -> List<ShortcutInfo>,
    val onShortcut: (ShortcutInfo) -> Unit,
    val onToggleHome: () -> Unit,
    val onToggleDock: () -> Unit,
    val onMoveBack: (() -> Unit)?,
    val onMoveForward: (() -> Unit)?,
    val onInfo: () -> Unit,
    val onUninstall: () -> Unit,
    val onHome: Boolean,
    val inDock: Boolean,
)

/** An icon + label tile with press animation and a long-press menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTile(
    app: AppEntry,
    iconSize: Dp,
    shape: IconShape,
    themed: Boolean,
    showLabel: Boolean,
    labelStyle: TextStyle,
    onLaunch: (Rect?) -> Unit,
    menu: AppMenuActions,
    modifier: Modifier = Modifier,
    badged: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    var expanded by remember { mutableStateOf(false) }
    var bounds by remember { mutableStateOf<Rect?>(null) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed || expanded) 0.88f else 1f, spring(stiffness = 600f), label = "press")

    Box(modifier, contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = { onLaunch(bounds) },
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        expanded = true
                    },
                )
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box {
                AppIcon(
                    app, iconSize, shape, themed,
                    Modifier
                        .scale(scale)
                        .onGloballyPositioned { bounds = it.boundsInWindow() },
                )
                if (badged) {
                    // Notification dot, like Pixel / One UI.
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .size(iconSize * 0.24f)
                            .background(Color.White, androidx.compose.foundation.shape.CircleShape)
                            .padding(2.dp)
                            .background(MaterialTheme.colorScheme.primary, androidx.compose.foundation.shape.CircleShape),
                    )
                }
            }
            if (showLabel) {
                Spacer(Modifier.height(6.dp))
                Text(
                    app.label,
                    style = labelStyle.copy(fontSize = 12.sp, textAlign = TextAlign.Center),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(iconSize + 22.dp),
                )
            }
        }
        if (expanded) {
            AppMenu(app, menu, onDismiss = { expanded = false })
        }
    }
}

@Composable
private fun AppMenu(app: AppEntry, actions: AppMenuActions, onDismiss: () -> Unit) {
    val shortcuts = remember(app.key) { actions.shortcuts() }
    DropdownMenu(
        expanded = true,
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            app.label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        shortcuts.forEach { sc ->
            MenuItem(Icons.Default.Star, sc.shortLabel?.toString() ?: "Shortcut") {
                onDismiss(); actions.onShortcut(sc)
            }
        }
        if (shortcuts.isNotEmpty()) HorizontalDivider(Modifier.padding(vertical = 4.dp))
        MenuItem(if (actions.onHome) Icons.Default.Close else Icons.Default.Home,
            if (actions.onHome) "Remove from home" else "Add to home") { onDismiss(); actions.onToggleHome() }
        MenuItem(if (actions.inDock) Icons.Default.Close else Icons.Default.Add,
            if (actions.inDock) "Remove from dock" else "Add to dock") { onDismiss(); actions.onToggleDock() }
        actions.onMoveBack?.let { MenuItem(Icons.Default.KeyboardArrowUp, "Move earlier") { onDismiss(); it() } }
        actions.onMoveForward?.let { MenuItem(Icons.Default.KeyboardArrowDown, "Move later") { onDismiss(); it() } }
        MenuItem(Icons.Default.Info, "App info") { onDismiss(); actions.onInfo() }
        MenuItem(Icons.Default.Delete, "Uninstall") { onDismiss(); actions.onUninstall() }
    }
}

@Composable
private fun MenuItem(icon: ImageVector, text: String, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text) },
        leadingIcon = { Icon(icon, null) },
        onClick = onClick,
    )
}

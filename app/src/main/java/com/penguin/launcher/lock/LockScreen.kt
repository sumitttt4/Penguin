package com.penguin.launcher.lock

import android.app.PendingIntent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.text.format.DateUtils
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.penguin.launcher.data.LauncherSettings
import com.penguin.launcher.data.LockStyle
import com.penguin.launcher.notifications.MediaInfo
import com.penguin.launcher.notifications.NotificationHub
import com.penguin.launcher.notifications.NotificationItem
import com.penguin.launcher.ui.components.CameraIcon
import com.penguin.launcher.ui.components.NextIcon
import com.penguin.launcher.ui.components.PauseIcon
import com.penguin.launcher.ui.components.PlayIcon
import com.penguin.launcher.ui.components.PrevIcon
import com.penguin.launcher.ui.components.TorchIcon
import com.penguin.launcher.ui.components.formatDuration
import com.penguin.launcher.ui.components.rememberAppIcon
import com.penguin.launcher.ui.components.rememberIconBitmap
import com.penguin.launcher.ui.components.rememberPosition
import com.penguin.launcher.ui.theme.WallpaperText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What the lock screen can do; provided by [LockActivity]. */
class LockCallbacks(
    val onUnlock: () -> Unit,
    val onOpen: (PendingIntent) -> Unit,
    val onCamera: () -> Unit,
    val onPhone: () -> Unit,
)

@Composable
fun LockScreen(settings: LauncherSettings, callbacks: LockCallbacks) {
    val media by NotificationHub.media.collectAsStateWithLifecycle()
    val notifications by NotificationHub.notifications.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val unlockDistance = with(LocalDensity.current) { 140.dp.toPx() }
    val drag = rememberDraggableState { dy -> scope.launch { offset.snapTo((offset.value + dy).coerceAtMost(0f)) } }
    val now = rememberNow()

    Box(
        Modifier
            .fillMaxSize()
            .draggable(
                drag, Orientation.Vertical,
                onDragStopped = { velocity ->
                    if (offset.value < -unlockDistance || velocity < -1500f) callbacks.onUnlock()
                    offset.animateTo(0f)
                },
            ),
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.22f)))
        val progress = (-offset.value / unlockDistance).coerceIn(0f, 1f)
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = offset.value * 0.6f
                    alpha = 1f - progress * 0.7f
                    val s = 1f - progress * 0.04f
                    scaleX = s; scaleY = s
                },
        ) {
            when (settings.lockStyle) {
                LockStyle.IOS -> IosLock(now, settings, media, notifications, callbacks)
                LockStyle.SAMSUNG -> SamsungLock(now, settings, media, notifications, callbacks)
                LockStyle.PIXEL -> PixelLock(now, settings, media, notifications, callbacks)
            }
        }
    }
}

// ================================================================================================
// iOS
// ================================================================================================

@Composable
private fun IosLock(
    now: LocalDateTime, settings: LauncherSettings, media: MediaInfo?,
    notifications: List<NotificationItem>, cb: LockCallbacks,
) {
    val locale = Locale.getDefault()
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val torch = rememberTorch()
    Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 12.dp)) {
        Spacer(Modifier.height(10.dp))
        Icon(Icons.Default.Lock, "Locked", tint = Color.White, modifier = Modifier.size(20.dp).align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(6.dp))
        Text(
            now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", locale)),
            style = WallpaperText.copy(fontSize = 21.sp, fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.92f)),
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
        )
        Text(
            now.format(DateTimeFormatter.ofPattern(if (settings.clock24h) "HH:mm" else "h:mm", locale)),
            style = WallpaperText.copy(fontSize = 104.sp, lineHeight = 108.sp, fontWeight = FontWeight.Bold, letterSpacing = (-3).sp),
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
        )

        // iOS stacks notifications at the bottom of the screen.
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.align(Alignment.BottomCenter)) {
                DismissibleList(notifications, Modifier.fillMaxWidth(), spacing = 8.dp, clearAllDark = dark) { item ->
                    IosNotification(item, dark) { item.contentIntent?.let(cb.onOpen) }
                }
                media?.let {
                    Spacer(Modifier.height(8.dp))
                    IosMedia(it, dark, cb)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 30.dp), verticalAlignment = Alignment.CenterVertically) {
            IosRoundButton(TorchIcon, "Flashlight", active = torch?.on == true) { torch?.toggle() }
            Spacer(Modifier.weight(1f))
            IosRoundButton(CameraIcon, "Camera", active = false, onClick = cb.onCamera)
        }
        Spacer(Modifier.height(14.dp))
        // Home indicator bar.
        Box(
            Modifier.align(Alignment.CenterHorizontally).width(134.dp).height(5.dp)
                .clip(RoundedCornerShape(50)).background(Color.White)
                .clickable(onClick = cb.onUnlock),
        )
        Spacer(Modifier.height(8.dp))
    }
}

private fun iosMaterial(dark: Boolean) = if (dark) Color(0xFF1C1C1E).copy(alpha = 0.62f) else Color.White.copy(alpha = 0.72f)

@Composable
private fun IosNotification(item: NotificationItem, dark: Boolean, onClick: () -> Unit) {
    val icon = rememberAppIcon(item.packageName, 96)
    val fg = if (dark) Color.White else Color.Black
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(iosMaterial(dark))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Image(icon, null, Modifier.size(38.dp).clip(RoundedCornerShape(9.dp)))
        else Box(Modifier.size(38.dp).clip(RoundedCornerShape(9.dp)).background(Color.Gray))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(item.title.ifBlank { item.appName }, color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(iosTime(item.postTime), color = fg.copy(alpha = 0.55f), fontSize = 13.sp)
            }
            if (item.text.isNotBlank()) {
                Text(item.text, color = fg, fontSize = 15.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private fun iosTime(t: Long): String {
    val mins = (System.currentTimeMillis() - t) / 60_000
    return when {
        mins < 1 -> "now"
        mins < 60 -> "${mins}m ago"
        mins < 24 * 60 -> "${mins / 60}h ago"
        else -> DateUtils.formatDateTime(null, t, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH)
    }
}

@Composable
private fun IosMedia(media: MediaInfo, dark: Boolean, cb: LockCallbacks) {
    val fg = if (dark) Color.White else Color.Black
    val art = remember(media.art) { media.art?.asImageBitmap() }
    val position = rememberPosition(media)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(iosMaterial(dark))
            .clickable { media.sessionActivity?.let(cb.onOpen) }.padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (art != null) Image(art, null, Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
            else Box(Modifier.size(52.dp).clip(RoundedCornerShape(8.dp)).background(fg.copy(alpha = 0.15f)))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(media.title, color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(media.artist, color = fg.copy(alpha = 0.6f), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (media.durationMs > 0) {
            Spacer(Modifier.height(14.dp))
            Bar(position.toFloat() / media.durationMs, fg, 4.dp)
            Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text(formatDuration(position), color = fg.copy(alpha = 0.55f), fontSize = 11.sp)
                Spacer(Modifier.weight(1f))
                Text("-" + formatDuration(media.durationMs - position), color = fg.copy(alpha = 0.55f), fontSize = 11.sp)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            PlainButton(PrevIcon, fg, 30.dp) { media.controls.skipToPrevious() }
            PlainButton(if (media.playing) PauseIcon else PlayIcon, fg, 38.dp) {
                if (media.playing) media.controls.pause() else media.controls.play()
            }
            PlainButton(NextIcon, fg, 30.dp) { media.controls.skipToNext() }
        }
    }
}

@Composable
private fun IosRoundButton(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(50.dp).clip(CircleShape)
            .background(if (active) Color.White else Color.Black.copy(alpha = 0.32f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = if (active) Color.Black else Color.White, modifier = Modifier.size(22.dp)) }
}

// ================================================================================================
// Samsung (One UI)
// ================================================================================================

@Composable
private fun SamsungLock(
    now: LocalDateTime, settings: LauncherSettings, media: MediaInfo?,
    notifications: List<NotificationItem>, cb: LockCallbacks,
) {
    val locale = Locale.getDefault()
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val compact = notifications.size > 2 || (media != null && notifications.isNotEmpty())
    Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 16.dp)) {
        Column(
            Modifier.fillMaxWidth().animateContentSize().padding(top = if (compact) 28.dp else 84.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                now.format(DateTimeFormatter.ofPattern(if (settings.clock24h) "HH:mm" else "h:mm", locale)),
                style = WallpaperText.copy(fontSize = if (compact) 64.sp else 88.sp, fontWeight = FontWeight.Medium, letterSpacing = (-1).sp),
            )
            Text(
                now.format(DateTimeFormatter.ofPattern("EEE, MMMM d", locale)),
                style = WallpaperText.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium),
            )
        }
        Spacer(Modifier.height(22.dp))
        media?.let {
            SamsungMedia(it, dark, cb)
            Spacer(Modifier.height(10.dp))
        }
        DismissibleList(notifications, Modifier.weight(1f).fillMaxWidth(), spacing = 6.dp, clearAllDark = dark) { item ->
            SamsungNotification(item, dark) { item.contentIntent?.let(cb.onOpen) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = cb.onPhone) { Icon(Icons.Default.Phone, "Phone", tint = Color.White, modifier = Modifier.size(28.dp)) }
            Text("Swipe to unlock", style = WallpaperText.copy(fontSize = 14.sp), textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).clickable(onClick = cb.onUnlock))
            IconButton(onClick = cb.onCamera) { Icon(CameraIcon, "Camera", tint = Color.White, modifier = Modifier.size(28.dp)) }
        }
    }
}

private fun oneUiCard(dark: Boolean) = if (dark) Color(0xFF202124).copy(alpha = 0.80f) else Color(0xFFF7F7F9).copy(alpha = 0.88f)

@Composable
private fun SamsungNotification(item: NotificationItem, dark: Boolean, onClick: () -> Unit) {
    val icon = rememberAppIcon(item.packageName, 96)
    val fg = if (dark) Color.White else Color(0xFF111111)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(oneUiCard(dark))
            .clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (icon != null) Image(icon, null, Modifier.size(36.dp).clip(CircleShape))
        else Box(Modifier.size(36.dp).clip(CircleShape).background(Color.Gray))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.appName + "  •  " + DateUtils.getRelativeTimeSpanString(item.postTime, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS),
                color = fg.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1,
            )
            if (item.title.isNotBlank()) Text(item.title, color = fg, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (item.text.isNotBlank()) Text(item.text, color = fg.copy(alpha = 0.85f), fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SamsungMedia(media: MediaInfo, dark: Boolean, cb: LockCallbacks) {
    val fg = if (dark) Color.White else Color(0xFF111111)
    val art = remember(media.art) { media.art?.asImageBitmap() }
    val position = rememberPosition(media)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(oneUiCard(dark))
            .clickable { media.sessionActivity?.let(cb.onOpen) }.padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(media.appName, color = fg.copy(alpha = 0.6f), fontSize = 12.sp)
                Text(media.title, color = fg, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(media.artist, color = fg.copy(alpha = 0.7f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (art != null) Image(art, null, Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Crop)
        }
        if (media.durationMs > 0) {
            Spacer(Modifier.height(12.dp))
            Bar(position.toFloat() / media.durationMs, Color(0xFF3E91FF), 3.dp, track = fg.copy(alpha = 0.2f))
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            PlainButton(PrevIcon, fg, 26.dp) { media.controls.skipToPrevious() }
            PlainButton(if (media.playing) PauseIcon else PlayIcon, fg, 32.dp) {
                if (media.playing) media.controls.pause() else media.controls.play()
            }
            PlainButton(NextIcon, fg, 26.dp) { media.controls.skipToNext() }
        }
    }
}

// ================================================================================================
// Pixel
// ================================================================================================

@Composable
private fun PixelLock(
    now: LocalDateTime, settings: LauncherSettings, media: MediaInfo?,
    notifications: List<NotificationItem>, cb: LockCallbacks,
) {
    val locale = Locale.getDefault()
    val scheme = MaterialTheme.colorScheme
    val tint = lerp(scheme.primary, Color.White, 0.6f)
    val torch = rememberTorch()
    val compact = notifications.isNotEmpty() || media != null
    val hours = now.format(DateTimeFormatter.ofPattern(if (settings.clock24h) "HH" else "h", locale))
    val minutes = now.format(DateTimeFormatter.ofPattern("mm", locale))

    Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(16.dp))
        Text(now.format(DateTimeFormatter.ofPattern("EEE, MMM d", locale)), style = WallpaperText.copy(fontSize = 17.sp))
        Column(Modifier.fillMaxWidth().animateContentSize()) {
            if (compact) {
                Text("$hours:$minutes", style = WallpaperText.copy(fontSize = 64.sp, color = tint))
            } else {
                Spacer(Modifier.height(48.dp))
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(hours.padStart(2, '0'), style = WallpaperText.copy(fontSize = 168.sp, lineHeight = 150.sp, color = tint))
                    Text(minutes, style = WallpaperText.copy(fontSize = 168.sp, lineHeight = 150.sp, color = tint))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        media?.let {
            PixelMedia(it, cb)
            Spacer(Modifier.height(10.dp))
        }
        DismissibleList(notifications, Modifier.weight(1f).fillMaxWidth(), spacing = 4.dp, clearAllDark = true) { item ->
            PixelNotification(item) { item.contentIntent?.let(cb.onOpen) }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            PixelRoundButton(TorchIcon, "Flashlight", active = torch?.on == true) { torch?.toggle() }
            Column(Modifier.weight(1f).clickable(onClick = cb.onUnlock), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Lock, null, tint = Color.White, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(4.dp))
                Text("Swipe up to open", style = WallpaperText.copy(fontSize = 12.sp))
            }
            PixelRoundButton(CameraIcon, "Camera", active = false, onClick = cb.onCamera)
        }
    }
}

@Composable
private fun PixelNotification(item: NotificationItem, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val small = rememberIconBitmap(item.smallIcon, 64)
    val large = rememberIconBitmap(item.largeIcon, 128)
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(scheme.surfaceContainer.copy(alpha = 0.96f))
            .clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(scheme.primary), contentAlignment = Alignment.Center) {
            small?.let { Image(it, null, Modifier.size(18.dp), colorFilter = ColorFilter.tint(scheme.onPrimary)) }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.appName + " · " + DateUtils.getRelativeTimeSpanString(item.postTime, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS),
                color = scheme.onSurfaceVariant, fontSize = 12.sp, maxLines = 1,
            )
            if (item.title.isNotBlank()) Text(item.title, color = scheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (item.text.isNotBlank()) Text(item.text, color = scheme.onSurfaceVariant, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        large?.let {
            Spacer(Modifier.width(10.dp))
            Image(it, null, Modifier.size(40.dp).clip(CircleShape), contentScale = ContentScale.Crop)
        }
    }
}

/** Pixel's media player: album art fills the card, accent play button. */
@Composable
private fun PixelMedia(media: MediaInfo, cb: LockCallbacks) {
    val scheme = MaterialTheme.colorScheme
    val art = remember(media.art) { media.art?.asImageBitmap() }
    val position = rememberPosition(media)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).clickable { media.sessionActivity?.let(cb.onOpen) }) {
        if (art != null) {
            Image(art, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.85f), Color.Black.copy(alpha = 0.45f)))))
        } else {
            Box(Modifier.matchParentSize().background(scheme.primaryContainer))
        }
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(media.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(media.artist, color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(
                    Modifier.size(width = 64.dp, height = 52.dp).clip(RoundedCornerShape(18.dp)).background(scheme.primary)
                        .clickable { if (media.playing) media.controls.pause() else media.controls.play() },
                    contentAlignment = Alignment.Center,
                ) { Icon(if (media.playing) PauseIcon else PlayIcon, "Play/pause", tint = scheme.onPrimary, modifier = Modifier.size(26.dp)) }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatDuration(position), color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                PlainButton(PrevIcon, Color.White, 22.dp) { media.controls.skipToPrevious() }
                Box(Modifier.weight(1f)) {
                    if (media.durationMs > 0) Bar(position.toFloat() / media.durationMs, Color.White, 4.dp)
                }
                PlainButton(NextIcon, Color.White, 22.dp) { media.controls.skipToNext() }
                Text(formatDuration(media.durationMs), color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun PixelRoundButton(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.size(58.dp).clip(CircleShape)
            .background(if (active) scheme.primaryContainer else scheme.surfaceContainer.copy(alpha = 0.9f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = if (active) scheme.onPrimaryContainer else scheme.onSurface, modifier = Modifier.size(24.dp)) }
}

// ================================================================================================
// Shared bits
// ================================================================================================

@Composable
private fun rememberNow(): LocalDateTime {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000L - System.currentTimeMillis() % 1000L)
        }
    }
    return now
}

/** Notification list with swipe-to-dismiss and a "Clear all" button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DismissibleList(
    items: List<NotificationItem>,
    modifier: Modifier,
    spacing: Dp,
    clearAllDark: Boolean,
    card: @Composable (NotificationItem) -> Unit,
) {
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(spacing), contentPadding = PaddingValues(bottom = 4.dp)) {
        items(items, key = { it.key }) { item ->
            val state = rememberSwipeToDismissBoxState(confirmValueChange = { v ->
                if (v != SwipeToDismissBoxValue.Settled) { NotificationHub.dismiss(item.key); true } else false
            })
            SwipeToDismissBox(
                state = state, backgroundContent = {},
                enableDismissFromStartToEnd = item.clearable, enableDismissFromEndToStart = item.clearable,
                modifier = Modifier.animateItem(),
            ) { card(item) }
        }
        if (items.count { it.clearable } > 1) {
            item(key = "clear") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "Clear all",
                        color = if (clearAllDark) Color.White else Color.Black,
                        fontSize = 14.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 4.dp).clip(RoundedCornerShape(50))
                            .background(if (clearAllDark) Color.Black.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.7f))
                            .clickable { NotificationHub.dismissAll() }
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Bar(progress: Float, color: Color, height: Dp, track: Color = color.copy(alpha = 0.25f)) {
    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().height(height),
        color = color, trackColor = track, strokeCap = StrokeCap.Round, gapSize = 0.dp, drawStopIndicator = {},
    )
}

@Composable
private fun PlainButton(icon: ImageVector, tint: Color, size: Dp, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(size + 20.dp)) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size))
    }
}

class Torch(private val cm: CameraManager, val id: String) {
    var on by mutableStateOf(false)
    fun toggle() { runCatching { cm.setTorchMode(id, !on) } }
}

@Composable
private fun rememberTorch(): Torch? {
    val context = LocalContext.current
    val torch = remember {
        val cm = context.getSystemService(CameraManager::class.java)
        runCatching {
            cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        }.getOrNull()?.let { Torch(cm, it) }
    }
    if (torch != null) {
        DisposableEffect(torch) {
            val cm = context.getSystemService(CameraManager::class.java)
            val cb = object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    if (cameraId == torch.id) torch.on = enabled
                }
            }
            cm.registerTorchCallback(cb, Handler(Looper.getMainLooper()))
            onDispose { cm.unregisterTorchCallback(cb) }
        }
    }
    return torch
}

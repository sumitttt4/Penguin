package com.penguin.launcher.lock

import android.app.PendingIntent
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.penguin.launcher.data.LauncherSettings
import com.penguin.launcher.data.LauncherStyle
import com.penguin.launcher.notifications.NotificationHub
import com.penguin.launcher.notifications.NotificationItem
import com.penguin.launcher.ui.components.CameraIcon
import com.penguin.launcher.ui.components.MediaCard
import com.penguin.launcher.ui.components.NotificationCard
import com.penguin.launcher.ui.components.TorchIcon
import com.penguin.launcher.ui.theme.WallpaperText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun LockScreen(
    settings: LauncherSettings,
    onUnlock: () -> Unit,
    onOpen: (PendingIntent) -> Unit,
) {
    val media by NotificationHub.media.collectAsStateWithLifecycle()
    val notifications by NotificationHub.notifications.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val unlockDistance = with(LocalDensity.current) { 140.dp.toPx() }
    val drag = rememberDraggableState { dy -> scope.launch { offset.snapTo((offset.value + dy).coerceAtMost(0f)) } }
    val accent = MaterialTheme.colorScheme.primary

    Box(
        Modifier
            .fillMaxSize()
            .draggable(
                drag, Orientation.Vertical,
                onDragStopped = { velocity ->
                    if (offset.value < -unlockDistance || velocity < -1500f) onUnlock()
                    offset.animateTo(0f)
                },
            ),
    ) {
        // Background: blurred album art while music plays (like Pixel/One UI), else dimmed wallpaper.
        val art = media?.art
        if (art != null && Build.VERSION.SDK_INT >= 31) {
            val bmp = remember(art) { art.asImageBitmap() }
            Image(bmp, null, Modifier.fillMaxSize().blur(48.dp), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
        } else {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
        }

        val progress = (-offset.value / unlockDistance).coerceIn(0f, 1f)
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .graphicsLayer {
                    translationY = offset.value * 0.6f
                    alpha = 1f - progress * 0.7f
                }
                .padding(horizontal = 20.dp),
        ) {
            val compact = notifications.isNotEmpty() || media != null
            LockClock(settings, compact, Modifier.animateContentSize())
            Spacer(Modifier.height(20.dp))

            media?.let { m ->
                MediaCard(m, accent, onOpen = m.sessionActivity?.let { pi -> { onOpen(pi) } })
                Spacer(Modifier.height(12.dp))
            }

            NotificationList(notifications, onOpen, Modifier.weight(1f))

            BottomBar(onUnlock)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationList(items: List<NotificationItem>, onOpen: (PendingIntent) -> Unit, modifier: Modifier) {
    LazyColumn(
        modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 12.dp),
    ) {
        items(items, key = { it.key }) { item ->
            val state = rememberSwipeToDismissBoxState(confirmValueChange = { value ->
                if (value != SwipeToDismissBoxValue.Settled) {
                    NotificationHub.dismiss(item.key); true
                } else false
            })
            SwipeToDismissBox(
                state = state,
                backgroundContent = {},
                enableDismissFromStartToEnd = item.clearable,
                enableDismissFromEndToStart = item.clearable,
                modifier = Modifier.animateItem(),
            ) {
                NotificationCard(item, onClick = { item.contentIntent?.let(onOpen) })
            }
        }
        if (items.count { it.clearable } > 1) {
            item(key = "clear") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "Clear all",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.35f))
                            .clickable { NotificationHub.dismissAll() }
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LockClock(settings: LauncherSettings, compact: Boolean, modifier: Modifier = Modifier) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000L - System.currentTimeMillis() % 1000L)
        }
    }
    val locale = Locale.getDefault()
    val hours = now.format(DateTimeFormatter.ofPattern(if (settings.clock24h) "HH" else "h", locale))
    val minutes = now.format(DateTimeFormatter.ofPattern("mm", locale))
    val date = now.format(DateTimeFormatter.ofPattern("EEE, MMM d", locale))
    val tint = lerp(MaterialTheme.colorScheme.primary, Color.White, 0.55f)

    when (settings.style) {
        // Pixel: giant stacked two-line clock tinted with your theme colour; shrinks when busy.
        LauncherStyle.PIXEL -> Column(modifier.fillMaxWidth().padding(top = 24.dp)) {
            Text(date, style = WallpaperText.copy(fontSize = 16.sp))
            if (compact) {
                Text("$hours:$minutes", style = WallpaperText.copy(fontSize = 64.sp, color = tint))
            } else {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(40.dp))
                    Text(hours.padStart(2, '0'), style = WallpaperText.copy(fontSize = 150.sp, lineHeight = 140.sp, color = tint))
                    Text(minutes, style = WallpaperText.copy(fontSize = 150.sp, lineHeight = 140.sp, color = tint))
                }
            }
        }

        LauncherStyle.ONE_UI -> Column(modifier.fillMaxWidth().padding(top = if (compact) 24.dp else 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$hours:$minutes", style = WallpaperText.copy(fontSize = if (compact) 64.sp else 96.sp, fontWeight = FontWeight.Bold, letterSpacing = (-2).sp))
            Text(date, style = WallpaperText.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium))
        }

        LauncherStyle.STOCK -> Column(modifier.fillMaxWidth().padding(top = if (compact) 24.dp else 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$hours:$minutes", style = WallpaperText.copy(fontSize = if (compact) 56.sp else 80.sp, fontWeight = FontWeight.Light))
            Text(date.uppercase(locale), style = WallpaperText.copy(fontSize = 13.sp, letterSpacing = 2.sp))
        }

        LauncherStyle.GLASS -> Column(modifier.fillMaxWidth().padding(top = if (compact) 16.dp else 56.dp)) {
            Text("$hours:$minutes", style = WallpaperText.copy(fontSize = if (compact) 72.sp else 120.sp, fontWeight = FontWeight.Thin, letterSpacing = (-4).sp))
            Text(
                date, style = WallpaperText.copy(fontSize = 14.sp),
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun BottomBar(onUnlock: () -> Unit) {
    val context = LocalContext.current
    val torch = rememberTorch()
    val bounce = rememberInfiniteTransition(label = "hint")
    val dy by bounce.animateFloat(0f, -8f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "dy")

    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (torch != null) {
            RoundButton(TorchIcon, "Flashlight", active = torch.on) { torch.toggle() }
        } else Spacer(Modifier.size(56.dp))
        Column(
            Modifier.weight(1f).clickable(onClick = onUnlock),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Default.KeyboardArrowUp, null, tint = Color.White, modifier = Modifier.graphicsLayer { translationY = dy })
            Text("Swipe up to unlock", style = WallpaperText.copy(fontSize = 13.sp))
        }
        RoundButton(CameraIcon, "Camera", active = false) {
            runCatching {
                context.startActivity(
                    Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA_SECURE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }
}

@Composable
private fun RoundButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(if (active) Color.White else Color.Black.copy(alpha = 0.35f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = if (active) Color.Black else Color.White, modifier = Modifier.size(24.dp))
    }
}

private class Torch(private val cm: CameraManager, private val id: String) {
    var on by mutableStateOf(false)
    fun toggle() { runCatching { cm.setTorchMode(id, !on) } }
}

@Composable
private fun rememberTorch(): Torch? {
    val context = LocalContext.current
    val torch = remember {
        val cm = context.getSystemService(CameraManager::class.java)
        val id = runCatching {
            cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        }.getOrNull()
        id?.let { Torch(cm, it) }
    }
    if (torch != null) {
        DisposableEffect(torch) {
            val cm = context.getSystemService(CameraManager::class.java)
            val cb = object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) { torch.on = enabled }
            }
            cm.registerTorchCallback(cb, Handler(Looper.getMainLooper()))
            onDispose { cm.unregisterTorchCallback(cb) }
        }
    }
    return torch
}

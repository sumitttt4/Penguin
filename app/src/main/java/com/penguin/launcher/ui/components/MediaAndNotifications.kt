package com.penguin.launcher.ui.components

import android.graphics.drawable.Icon
import android.os.SystemClock
import android.text.format.DateUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.penguin.launcher.notifications.MediaInfo
import com.penguin.launcher.notifications.NotificationItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// ---- Small media icons (not in material-icons-core) -------------------------------------

private fun icon(name: String, pathData: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        addPath(androidx.compose.ui.graphics.vector.PathParser().parsePathString(pathData).toNodes(), fill = SolidColor(Color.Black))
    }.build()

val PlayIcon = icon("play", "M8,5.14v13.72L19,12z")
val PauseIcon = icon("pause", "M6,5h4v14H6zM14,5h4v14h-4z")
val NextIcon = icon("next", "M6,18l8.5,-6L6,6v12zM16,6v12h2V6h-2z")
val PrevIcon = icon("prev", "M6,6h2v12H6zM9.5,12l8.5,6V6z")
val TorchIcon = icon("torch", "M6,2h12v5l-2,3v12H8V10L6,7V2zM11,13v4h2v-4h-2z")
val CameraIcon = icon("camera", "M9,3L7.17,5H4c-1.1,0 -2,0.9 -2,2v12c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V7c0,-1.1 -0.9,-2 -2,-2h-3.17L15,3H9zM12,8a5,5 0 1,1 0,10a5,5 0 1,1 0,-10z")

// ---- Media --------------------------------------------------------------------------------

@Composable
fun rememberPosition(media: MediaInfo): Long {
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(media.playing, media.positionUpdatedAt) {
        while (media.playing) {
            now = SystemClock.elapsedRealtime()
            delay(500)
        }
    }
    val elapsed = if (media.playing && media.positionUpdatedAt > 0) ((now - media.positionUpdatedAt) * media.speed).toLong() else 0L
    return (media.positionMs + elapsed).coerceIn(0L, if (media.durationMs > 0) media.durationMs else Long.MAX_VALUE)
}

/** Full player card: art, title, progress and controls. [dark] = white text on a dark glass card. */
@Composable
fun MediaCard(media: MediaInfo, accent: Color, onOpen: (() -> Unit)?, modifier: Modifier = Modifier) {
    val art = remember(media.art) { media.art?.asImageBitmap() }
    val position = rememberPosition(media)
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Color.Black.copy(alpha = 0.38f))
            .then(if (onOpen != null) Modifier.clickable { onOpen() } else Modifier)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ArtThumb(art, 64)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(media.appName, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, maxLines = 1)
                Text(media.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (media.artist.isNotBlank()) {
                    Text(media.artist, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (media.durationMs > 0) {
            Spacer(Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { position.toFloat() / media.durationMs },
                modifier = Modifier.fillMaxWidth().height(4.dp),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.25f),
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
            )
            Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text(formatDuration(position), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                Spacer(Modifier.weight(1f))
                Text(formatDuration(media.durationMs), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { media.controls.skipToPrevious() }) { Icon(PrevIcon, "Previous", tint = Color.White) }
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(accent).clickable {
                    if (media.playing) media.controls.pause() else media.controls.play()
                },
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (media.playing) PauseIcon else PlayIcon, if (media.playing) "Pause" else "Play",
                    tint = Color.White, modifier = Modifier.size(28.dp))
            }
            IconButton(onClick = { media.controls.skipToNext() }) { Icon(NextIcon, "Next", tint = Color.White) }
        }
    }
}

/** Compact one-line "Now playing" pill for the home screen. */
@Composable
fun NowPlayingPill(media: MediaInfo, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val art = remember(media.art) { media.art?.asImageBitmap() }
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.32f))
            .clickable(onClick = onOpen)
            .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtThumb(art, 36, circle = true)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f, fill = false)) {
            Text(media.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (media.artist.isNotBlank()) {
                Text(media.artist, color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(4.dp))
        IconButton(onClick = { media.controls.skipToPrevious() }, modifier = Modifier.size(36.dp)) {
            Icon(PrevIcon, "Previous", tint = Color.White, modifier = Modifier.size(20.dp))
        }
        IconButton(onClick = { if (media.playing) media.controls.pause() else media.controls.play() }, modifier = Modifier.size(36.dp)) {
            Icon(if (media.playing) PauseIcon else PlayIcon, "Play/pause", tint = Color.White, modifier = Modifier.size(22.dp))
        }
        IconButton(onClick = { media.controls.skipToNext() }, modifier = Modifier.size(36.dp)) {
            Icon(NextIcon, "Next", tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun ArtThumb(art: ImageBitmap?, sizeDp: Int, circle: Boolean = false) {
    val shape = if (circle) CircleShape else RoundedCornerShape(16.dp)
    if (art != null) {
        Image(art, null, Modifier.size(sizeDp.dp).clip(shape), contentScale = ContentScale.Crop)
    } else {
        Box(Modifier.size(sizeDp.dp).clip(shape).background(Color.White.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
            Icon(PlayIcon, null, tint = Color.White, modifier = Modifier.size((sizeDp / 2).dp))
        }
    }
}

fun formatDuration(ms: Long): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

/** The app's real launcher icon (iOS and One UI show this on notifications). */
@Composable
fun rememberAppIcon(packageName: String, sizePx: Int): ImageBitmap? {
    val context = LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, packageName) {
        value = withContext(Dispatchers.IO) {
            runCatching { context.packageManager.getApplicationIcon(packageName).toBitmap(sizePx, sizePx).asImageBitmap() }.getOrNull()
        }
    }
    return bmp
}

// ---- Notifications ----------------------------------------------------------------------------

@Composable
fun rememberIconBitmap(icon: Icon?, sizePx: Int): ImageBitmap? {
    val context = LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, icon) {
        value = icon?.let {
            withContext(Dispatchers.IO) {
                runCatching { it.loadDrawable(context)?.toBitmap(sizePx, sizePx)?.asImageBitmap() }.getOrNull()
            }
        }
    }
    return bmp
}

/** A notification as a rounded glass card, the way modern lock screens show them. */
@Composable
fun NotificationCard(item: NotificationItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val small = rememberIconBitmap(item.smallIcon, 64)
    val large = rememberIconBitmap(item.largeIcon, 128)
    val tint = if (item.color != 0) Color(item.color) else Color(0xFF5B8DEF)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.Black.copy(alpha = 0.40f))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(tint), contentAlignment = Alignment.Center) {
            small?.let { Image(it, null, Modifier.size(18.dp), colorFilter = ColorFilter.tint(Color.White)) }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(item.appName, color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Text(
                    "  ·  " + DateUtils.getRelativeTimeSpanString(item.postTime, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS),
                    color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, maxLines = 1,
                )
            }
            if (item.title.isNotBlank()) {
                Text(item.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (item.text.isNotBlank()) {
                Text(item.text, color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        large?.let {
            Spacer(Modifier.width(10.dp))
            Image(it, null, Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
        }
    }
}

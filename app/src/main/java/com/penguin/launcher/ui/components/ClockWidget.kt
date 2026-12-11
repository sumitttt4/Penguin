package com.penguin.launcher.ui.components

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.provider.AlarmClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.penguin.launcher.data.LauncherSettings
import com.penguin.launcher.data.LauncherStyle
import com.penguin.launcher.ui.theme.WallpaperText
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
private fun rememberNow(): LocalDateTime {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(60_000L - System.currentTimeMillis() % 60_000L + 50)
        }
    }
    return now
}

@Composable
private fun rememberBattery(tick: Any): Int? {
    val context = LocalContext.current
    return remember(tick) {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let {
            val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            if (level >= 0 && scale > 0) level * 100 / scale else null
        }
    }
}

/** The home-screen clock, drawn differently for each style. Tap opens the clock app. */
@Composable
fun ClockWidget(settings: LauncherSettings, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val now = rememberNow()
    val locale = Locale.getDefault()
    val time = now.format(DateTimeFormatter.ofPattern(if (settings.clock24h) "HH:mm" else "h:mm", locale))
    val battery = rememberBattery(now)
    val openClock = Modifier.clickable(remember { MutableInteractionSource() }, null) {
        runCatching {
            context.startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    when (settings.style) {
        // "At a glance": big friendly date, small details line.
        LauncherStyle.PIXEL -> Column(modifier.fillMaxWidth().then(openClock).padding(horizontal = 8.dp)) {
            Text(
                now.format(DateTimeFormatter.ofPattern("EEEE, MMM d", locale)),
                style = WallpaperText.copy(fontSize = 26.sp, fontWeight = FontWeight.Normal),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                listOfNotNull(time + if (settings.clock24h) "" else now.format(DateTimeFormatter.ofPattern(" a", locale)),
                    battery?.let { "$it% battery" }).joinToString("  ·  "),
                style = WallpaperText.copy(fontSize = 15.sp, color = Color.White.copy(alpha = 0.9f)),
            )
        }

        // Big bold centred digits with the date underneath.
        LauncherStyle.ONE_UI -> Column(
            modifier.fillMaxWidth().then(openClock),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(time, style = WallpaperText.copy(fontSize = 76.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-2).sp))
            Text(
                now.format(DateTimeFormatter.ofPattern("EEE, MMMM d", locale)),
                style = WallpaperText.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium),
            )
        }

        // Plain AOSP-style clock.
        LauncherStyle.STOCK -> Column(
            modifier.fillMaxWidth().then(openClock),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(time, style = WallpaperText.copy(fontSize = 58.sp, fontWeight = FontWeight.Light))
            Text(
                now.format(DateTimeFormatter.ofPattern("EEE, MMM d", locale)).uppercase(locale),
                style = WallpaperText.copy(fontSize = 13.sp, letterSpacing = 2.sp),
            )
        }

        // Ultra-thin oversized clock + frosted info chip.
        LauncherStyle.GLASS -> Column(modifier.fillMaxWidth().then(openClock).padding(horizontal = 4.dp)) {
            Text(time, style = WallpaperText.copy(fontSize = 96.sp, fontWeight = FontWeight.Thin, letterSpacing = (-3).sp))
            Row(
                Modifier
                    .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(now.format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale)), style = WallpaperText.copy(fontSize = 14.sp))
                battery?.let {
                    Spacer(Modifier.width(10.dp))
                    Text("$it%", style = WallpaperText.copy(fontSize = 14.sp, color = Color.White.copy(alpha = 0.8f)))
                }
            }
        }
    }
}

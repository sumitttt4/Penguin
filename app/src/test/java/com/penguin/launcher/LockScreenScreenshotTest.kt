package com.penguin.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.Icon
import android.media.session.MediaSession
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.penguin.launcher.data.DarkMode
import com.penguin.launcher.data.LauncherSettings
import com.penguin.launcher.data.LockStyle
import com.penguin.launcher.lock.LockCallbacks
import com.penguin.launcher.lock.LockScreen
import com.penguin.launcher.notifications.MediaInfo
import com.penguin.launcher.notifications.NotificationHub
import com.penguin.launcher.notifications.NotificationItem
import com.penguin.launcher.ui.theme.PenguinTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders each lock screen style to app/build/outputs/roborazzi */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class LockScreenScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private fun albumArt(): Bitmap {
        val b = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
        val p = Paint().apply {
            shader = LinearGradient(0f, 0f, 300f, 300f, 0xFFFF7A59.toInt(), 0xFF7B2FF7.toInt(), Shader.TileMode.CLAMP)
        }
        Canvas(b).drawRect(0f, 0f, 300f, 300f, p)
        return b
    }

    private fun seed(withMedia: Boolean) {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val icon = Icon.createWithResource(ctx, R.drawable.ic_launcher_monochrome)
        val now = System.currentTimeMillis()
        NotificationHub.publish(
            listOf(
                NotificationItem("1", ctx.packageName, "Messages", "Mom", "Are you coming for dinner tonight? 🍝",
                    now - 2 * 60_000, icon, null, 0xFF1A73E8.toInt(), null, true),
                NotificationItem("2", ctx.packageName, "Calendar", "Team sync in 15 minutes", "Room 4B · Google Meet",
                    now - 25 * 60_000, icon, null, 0xFF0F9D58.toInt(), null, true),
                NotificationItem("3", ctx.packageName, "Gmail", "Your order has shipped", "Arriving Tuesday — track your package",
                    now - 3 * 3_600_000, icon, null, 0xFFD93025.toInt(), null, true),
            ),
        )
        NotificationHub.publishMedia(
            if (!withMedia) null else MediaInfo(
                packageName = ctx.packageName, appName = "Music", title = "Midnight City", artist = "M83",
                art = albumArt(), playing = true, durationMs = 243_000, positionMs = 81_000,
                positionUpdatedAt = SystemClock.elapsedRealtime(), speed = 0f,
                controls = MediaSession(ctx, "test").controller.transportControls, sessionActivity = null,
            ),
        )
    }

    private fun shoot(style: LockStyle, dark: Boolean, withMedia: Boolean, name: String) {
        seed(withMedia)
        val settings = LauncherSettings(lockStyle = style, wallpaperColors = false,
            darkMode = if (dark) DarkMode.DARK else DarkMode.LIGHT)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            PenguinTheme(settings) {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1D2B64), Color(0xFF6A5ACD), Color(0xFFF8CDDA))))) {
                    LockScreen(settings, LockCallbacks({}, {}, {}, {}))
                }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Test fun ios() = shoot(LockStyle.IOS, dark = false, withMedia = true, name = "lock_ios")
    @Test fun iosDark() = shoot(LockStyle.IOS, dark = true, withMedia = false, name = "lock_ios_dark")
    @Test fun samsung() = shoot(LockStyle.SAMSUNG, dark = true, withMedia = true, name = "lock_samsung")
    @Test fun pixel() = shoot(LockStyle.PIXEL, dark = true, withMedia = true, name = "lock_pixel")
    @Test fun pixelEmpty() {
        NotificationHub.publish(emptyList())
        val settings = LauncherSettings(lockStyle = LockStyle.PIXEL, wallpaperColors = false, darkMode = DarkMode.DARK)
        NotificationHub.publishMedia(null)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            PenguinTheme(settings) {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1D2B64), Color(0xFF6A5ACD), Color(0xFFF8CDDA))))) {
                    LockScreen(settings, LockCallbacks({}, {}, {}, {}))
                }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/lock_pixel_empty.png")
    }
}

package com.penguin.launcher.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.penguin.launcher.data.DarkMode
import com.penguin.launcher.data.IconShape
import com.penguin.launcher.data.LauncherSettings
import com.penguin.launcher.data.LauncherStyle
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sign

enum class SearchPosition { NONE, TOP, BOTTOM }

/** Layout decisions that make each style feel like its namesake. */
@Immutable
data class StyleSpec(
    val clockAlignment: Alignment.Horizontal,
    val search: SearchPosition,
    val drawerCorner: Dp,
    val drawerAlpha: Float,
    val glassDock: Boolean,
    val homeHorizontalPadding: Dp,
    val labelShadow: Boolean,
)

fun LauncherStyle.spec(): StyleSpec = when (this) {
    LauncherStyle.PIXEL -> StyleSpec(Alignment.Start, SearchPosition.BOTTOM, 28.dp, 0.97f, false, 16.dp, true)
    LauncherStyle.ONE_UI -> StyleSpec(Alignment.CenterHorizontally, SearchPosition.NONE, 0.dp, 0.86f, false, 20.dp, true)
    LauncherStyle.STOCK -> StyleSpec(Alignment.CenterHorizontally, SearchPosition.TOP, 0.dp, 1f, false, 12.dp, true)
    LauncherStyle.GLASS -> StyleSpec(Alignment.Start, SearchPosition.BOTTOM, 36.dp, 0.80f, true, 20.dp, false)
}

val LocalStyleSpec = staticCompositionLocalOf { LauncherStyle.PIXEL.spec() }

/** White text that stays readable on any wallpaper. */
val WallpaperText = TextStyle(
    color = Color.White,
    shadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 2f), 8f),
)

@Composable
fun PenguinTheme(settings: LauncherSettings, content: @Composable () -> Unit) {
    val dark = when (settings.darkMode) {
        DarkMode.SYSTEM -> isSystemInDarkTheme()
        DarkMode.LIGHT -> false
        DarkMode.DARK -> true
    }
    val context = LocalContext.current
    val scheme = if (settings.wallpaperColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        seededScheme(Color(settings.accent), dark)
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalStyleSpec provides settings.style.spec()) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

/** A light-weight "Material You"-ish palette from a single accent colour, for phones before Android 12. */
fun seededScheme(seed: Color, dark: Boolean): ColorScheme {
    return if (dark) {
        val surface = lerp(Color(0xFF111318), seed, 0.06f)
        darkColorScheme(
            primary = lerp(seed, Color.White, 0.35f),
            onPrimary = lerp(seed, Color.Black, 0.75f),
            primaryContainer = lerp(seed, Color.Black, 0.55f),
            onPrimaryContainer = lerp(seed, Color.White, 0.85f),
            secondaryContainer = lerp(surface, seed, 0.22f),
            onSecondaryContainer = lerp(seed, Color.White, 0.85f),
            surface = surface,
            surfaceContainer = lerp(surface, seed, 0.08f),
            surfaceContainerHigh = lerp(surface, seed, 0.12f),
            surfaceContainerHighest = lerp(surface, seed, 0.16f),
            background = surface,
        )
    } else {
        val surface = lerp(Color(0xFFFBF9FC), seed, 0.04f)
        lightColorScheme(
            primary = lerp(seed, Color.Black, 0.15f),
            onPrimary = Color.White,
            primaryContainer = lerp(seed, Color.White, 0.75f),
            onPrimaryContainer = lerp(seed, Color.Black, 0.7f),
            secondaryContainer = lerp(surface, seed, 0.2f),
            onSecondaryContainer = lerp(seed, Color.Black, 0.7f),
            surface = surface,
            surfaceContainer = lerp(surface, seed, 0.07f),
            surfaceContainerHigh = lerp(surface, seed, 0.11f),
            surfaceContainerHighest = lerp(surface, seed, 0.15f),
            background = surface,
        )
    }
}

/** Superellipse (|x|^n + |y|^n = 1), the "squircle" used by One UI and iOS-style icons. */
class SquircleShape(private val n: Double = 4.5) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val steps = 96
        for (i in 0..steps) {
            val t = 2 * Math.PI * i / steps
            val c = kotlin.math.cos(t)
            val s = kotlin.math.sin(t)
            val x = cx + cx * (abs(c).pow(2.0 / n) * sign(c)).toFloat()
            val y = cy + cy * (abs(s).pow(2.0 / n) * sign(s)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

fun IconShape.toShape(): Shape = when (this) {
    IconShape.CIRCLE -> CircleShape
    IconShape.SQUIRCLE -> SquircleShape()
    IconShape.ROUNDED -> RoundedCornerShape(26)
    IconShape.TEARDROP -> RoundedCornerShape(50, 50, 16, 50)
    IconShape.PEBBLE -> RoundedCornerShape(topStartPercent = 40, topEndPercent = 50, bottomEndPercent = 40, bottomStartPercent = 50)
    IconShape.SYSTEM -> CircleShape // unused: system icons keep their own mask
}

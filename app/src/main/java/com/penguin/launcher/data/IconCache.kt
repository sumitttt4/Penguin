package com.penguin.launcher.data

import android.content.Context
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

/**
 * The pieces of an app icon, kept separate so the launcher can apply its own
 * icon shape (like Pixel/One UI do) and its own colours for themed icons.
 *
 * For adaptive icons the layers are rendered at 1.5x the visible icon size:
 * an adaptive layer is 108dp of which only the middle 72dp is meant to be seen.
 */
class IconLayers(
    val background: ImageBitmap?,
    val foreground: ImageBitmap,
    val monochrome: ImageBitmap?,
    val adaptive: Boolean,
) {
    val bytes: Int = listOfNotNull(background, foreground, monochrome).sumOf { it.width * it.height * 4 }
}

object IconCache {
    private val cache = object : LruCache<String, IconLayers>(40 * 1024 * 1024) {
        override fun sizeOf(key: String, value: IconLayers) = value.bytes
    }

    fun peek(key: String): IconLayers? = cache.get(key)

    fun clear() = cache.evictAll()

    /** [systemShape]: render the icon exactly as the OS would (its own mask). */
    fun load(context: Context, app: AppEntry, sizePx: Int, systemShape: Boolean, key: String): IconLayers {
        cache.get(key)?.let { return it }
        val density = context.resources.displayMetrics.densityDpi
        val drawable: Drawable = runCatching {
            if (app.isWorkProfile) app.info.getBadgedIcon(density) else app.info.getIcon(density)
        }.getOrNull() ?: context.packageManager.defaultActivityIcon

        val layers = if (drawable is AdaptiveIconDrawable && !systemShape) {
            val layerPx = (sizePx * 1.5f).toInt()
            val mono = if (Build.VERSION.SDK_INT >= 33) drawable.monochrome else null
            IconLayers(
                background = drawable.background?.toBitmap(layerPx, layerPx)?.asImageBitmap(),
                foreground = (drawable.foreground ?: drawable).toBitmap(layerPx, layerPx).asImageBitmap(),
                monochrome = mono?.toBitmap(layerPx, layerPx)?.asImageBitmap(),
                adaptive = true,
            )
        } else {
            IconLayers(
                background = null,
                foreground = drawable.toBitmap(sizePx, sizePx).asImageBitmap(),
                monochrome = null,
                adaptive = false,
            )
        }
        cache.put(key, layers)
        return layers
    }
}

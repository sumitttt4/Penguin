package com.penguin.launcher.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The overall look of the launcher. Each one is a preset you can still tweak. */
enum class LauncherStyle(val title: String, val subtitle: String) {
    PIXEL("Pixel", "Material You colours, glance date, search bar at the bottom"),
    ONE_UI("One UI", "Big bold centred clock, squircle icons, roomy grid"),
    STOCK("Stock", "Clean AOSP look, system icon shape, search on top"),
    GLASS("Glass", "Frosted dock, ultra-thin clock, soft rounded icons"),
}

enum class IconShape(val title: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED("Rounded"),
    TEARDROP("Teardrop"),
    PEBBLE("Pebble"),
    SYSTEM("System"),
}

/** Which phone's lock screen to imitate. */
enum class LockStyle(val title: String, val subtitle: String) {
    IOS("iOS", "Bold centred clock, frosted notifications at the bottom, flashlight & camera"),
    SAMSUNG("Samsung", "One UI clock & date, notification cards under the clock, phone & camera"),
    PIXEL("Pixel", "Giant two-line clock in your theme colour, Material You cards"),
}

enum class DarkMode(val title: String) { SYSTEM("Auto"), LIGHT("Light"), DARK("Dark") }

data class LauncherSettings(
    val style: LauncherStyle = LauncherStyle.PIXEL,
    val iconShape: IconShape = IconShape.CIRCLE,
    val themedIcons: Boolean = false,
    val wallpaperColors: Boolean = true,
    val accent: Int = ACCENTS.first(),
    val darkMode: DarkMode = DarkMode.SYSTEM,
    val columns: Int = 4,
    val iconScale: Float = 1f,
    val showLabels: Boolean = true,
    val showSearchBar: Boolean = true,
    val clock24h: Boolean = false,
    val homeApps: List<String> = emptyList(),
    val dockApps: List<String> = emptyList(),
    val initialized: Boolean = false,
    val lockScreen: Boolean = false,
    val lockStyle: LockStyle = LockStyle.PIXEL,
    val nowPlayingOnHome: Boolean = true,
    val notificationDots: Boolean = true,
) {
    /** Switch style and adopt that style's signature defaults. */
    fun withStyle(newStyle: LauncherStyle): LauncherSettings = when (newStyle) {
        LauncherStyle.PIXEL -> copy(style = newStyle, iconShape = IconShape.CIRCLE, columns = 4, showLabels = true, lockStyle = LockStyle.PIXEL)
        LauncherStyle.ONE_UI -> copy(style = newStyle, iconShape = IconShape.SQUIRCLE, columns = 4, showLabels = true, lockStyle = LockStyle.SAMSUNG)
        LauncherStyle.STOCK -> copy(style = newStyle, iconShape = IconShape.SYSTEM, columns = 5, showLabels = true)
        LauncherStyle.GLASS -> copy(style = newStyle, iconShape = IconShape.ROUNDED, columns = 4, showLabels = false)
    }

    companion object {
        val ACCENTS = listOf(
            0xFF4C8DF6.toInt(), // blue
            0xFF7B61FF.toInt(), // violet
            0xFFE8618C.toInt(), // pink
            0xFFEF6C3A.toInt(), // orange
            0xFFE2B33C.toInt(), // amber
            0xFF3DBE7A.toInt(), // green
            0xFF26B3B3.toInt(), // teal
            0xFF8D99AE.toInt(), // slate
        )
    }
}

/** Tiny SharedPreferences-backed store that exposes settings as a StateFlow. One per process. */
class SettingsStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("penguin_launcher", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private val _launchCounts = MutableStateFlow(readCounts())
    val launchCounts: StateFlow<Map<String, Int>> = _launchCounts.asStateFlow()

    fun update(transform: (LauncherSettings) -> LauncherSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        write(next)
    }

    fun recordLaunch(key: String) {
        val next = _launchCounts.value.toMutableMap()
        next[key] = (next[key] ?: 0) + 1
        _launchCounts.value = next
        prefs.edit().putString(
            "launch_counts",
            next.entries.joinToString(SEP) { "${it.key}$KV${it.value}" },
        ).apply()
    }

    private fun readCounts(): Map<String, Int> =
        prefs.getString("launch_counts", null)
            ?.split(SEP)
            ?.mapNotNull { entry ->
                val i = entry.lastIndexOf(KV)
                if (i <= 0) null else entry.substring(0, i) to (entry.substring(i + 1).toIntOrNull() ?: 0)
            }
            ?.toMap()
            ?: emptyMap()

    private fun read(): LauncherSettings {
        val d = LauncherSettings()
        return LauncherSettings(
            style = enumOr(prefs.getString("style", null), d.style),
            iconShape = enumOr(prefs.getString("icon_shape", null), d.iconShape),
            themedIcons = prefs.getBoolean("themed_icons", d.themedIcons),
            wallpaperColors = prefs.getBoolean("wallpaper_colors", d.wallpaperColors),
            accent = prefs.getInt("accent", d.accent),
            darkMode = enumOr(prefs.getString("dark_mode", null), d.darkMode),
            columns = prefs.getInt("columns", d.columns),
            iconScale = prefs.getFloat("icon_scale", d.iconScale),
            showLabels = prefs.getBoolean("show_labels", d.showLabels),
            showSearchBar = prefs.getBoolean("show_search", d.showSearchBar),
            clock24h = prefs.getBoolean("clock_24h", d.clock24h),
            homeApps = prefs.getString("home_apps", "").orEmpty().split(SEP).filter { it.isNotBlank() },
            dockApps = prefs.getString("dock_apps", "").orEmpty().split(SEP).filter { it.isNotBlank() },
            initialized = prefs.getBoolean("initialized", false),
            lockScreen = prefs.getBoolean("lock_screen", d.lockScreen),
            lockStyle = enumOr(prefs.getString("lock_style", null), d.lockStyle),
            nowPlayingOnHome = prefs.getBoolean("now_playing_home", d.nowPlayingOnHome),
            notificationDots = prefs.getBoolean("notification_dots", d.notificationDots),
        )
    }

    private fun write(s: LauncherSettings) {
        prefs.edit()
            .putString("style", s.style.name)
            .putString("icon_shape", s.iconShape.name)
            .putBoolean("themed_icons", s.themedIcons)
            .putBoolean("wallpaper_colors", s.wallpaperColors)
            .putInt("accent", s.accent)
            .putString("dark_mode", s.darkMode.name)
            .putInt("columns", s.columns)
            .putFloat("icon_scale", s.iconScale)
            .putBoolean("show_labels", s.showLabels)
            .putBoolean("show_search", s.showSearchBar)
            .putBoolean("clock_24h", s.clock24h)
            .putString("home_apps", s.homeApps.joinToString(SEP))
            .putString("dock_apps", s.dockApps.joinToString(SEP))
            .putBoolean("initialized", s.initialized)
            .putBoolean("lock_screen", s.lockScreen)
            .putString("lock_style", s.lockStyle.name)
            .putBoolean("now_playing_home", s.nowPlayingOnHome)
            .putBoolean("notification_dots", s.notificationDots)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
        name?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default

    companion object {
        private const val SEP = "\n"
        private const val KV = "="

        @Volatile private var instance: SettingsStore? = null

        fun get(context: Context): SettingsStore = instance ?: synchronized(this) {
            instance ?: SettingsStore(context.applicationContext).also { instance = it }
        }
    }
}

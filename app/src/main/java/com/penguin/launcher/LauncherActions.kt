package com.penguin.launcher

import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.net.Uri
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.compose.ui.geometry.Rect
import com.penguin.launcher.data.AppEntry

/** Everything that leaves the launcher: starting apps, shortcuts, system screens. */
class LauncherActions(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)

    fun launch(app: AppEntry, view: View?, bounds: Rect?) {
        val src = bounds?.let {
            android.graphics.Rect(it.left.toInt(), it.top.toInt(), it.right.toInt(), it.bottom.toInt())
        }
        val opts = if (view != null && src != null) {
            ActivityOptions.makeClipRevealAnimation(view, src.left, src.top, src.width(), src.height()).toBundle()
        } else null
        runCatching { launcherApps.startMainActivity(app.component, app.user, src, opts) }
            .onFailure { toast("Couldn't open ${app.label}") }
    }

    fun shortcuts(app: AppEntry): List<ShortcutInfo> {
        if (!runCatching { launcherApps.hasShortcutHostPermission() }.getOrDefault(false)) return emptyList()
        val query = LauncherApps.ShortcutQuery()
            .setPackage(app.packageName)
            .setActivity(app.component)
            .setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
            )
        return runCatching { launcherApps.getShortcuts(query, app.user).orEmpty() }
            .getOrDefault(emptyList())
            .filter { it.isEnabled }
            .sortedBy { it.rank }
            .take(4)
    }

    fun launchShortcut(shortcut: ShortcutInfo) {
        runCatching { launcherApps.startShortcut(shortcut, null, null) }
            .onFailure { toast("Shortcut unavailable") }
    }

    /** Open what a notification / music player points to. */
    fun sendPendingIntent(pi: android.app.PendingIntent) {
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                val opts = ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                )
                pi.send(context, 0, null, null, null, null, opts.toBundle())
            } else {
                pi.send()
            }
        }
    }

    fun openIntent(intent: Intent) = start(intent)

    fun appInfo(app: AppEntry) {
        runCatching { launcherApps.startAppDetailsActivity(app.component, app.user, null, null) }
    }

    fun uninstall(app: AppEntry) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        start(intent)
    }

    fun webSearch(query: String) {
        val intent = Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, query)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!start(intent, quiet = true)) {
            start(Intent(Intent.ACTION_VIEW, Uri.parse("https://duckduckgo.com/?q=" + Uri.encode(query))))
        }
    }

    fun pickWallpaper() {
        start(Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), "Choose wallpaper"))
    }

    fun openDefaultHomeSettings() {
        if (!start(Intent(Settings.ACTION_HOME_SETTINGS), quiet = true)) {
            start(Intent(Settings.ACTION_SETTINGS))
        }
    }

    fun openSystemSettings() = start(Intent(Settings.ACTION_SETTINGS))

    /** Swipe down on home → pull down the notification shade, like Pixel/One UI. */
    @SuppressLint("WrongConstant")
    fun expandNotifications() {
        runCatching {
            val service = context.getSystemService("statusbar")
            Class.forName("android.app.StatusBarManager")
                .getMethod("expandNotificationsPanel")
                .invoke(service)
        }
    }

    private fun start(intent: Intent, quiet: Boolean = false): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        if (!quiet) toast("Not available on this phone")
        false
    } catch (e: SecurityException) {
        if (!quiet) toast("Not allowed")
        false
    }

    private fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}

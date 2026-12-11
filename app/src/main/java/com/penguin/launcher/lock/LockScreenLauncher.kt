package com.penguin.launcher.lock

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.penguin.launcher.R

/**
 * Brings up the Penguin lock screen when the display turns off, so it's waiting when you wake
 * the phone. Two routes, because Android limits apps starting screens from the background:
 *  1. a direct start (works when "Display over other apps" is allowed), and
 *  2. a silent full-screen notification, which Android shows immediately while the screen is off.
 */
object LockScreenLauncher {
    private const val CHANNEL = "lockscreen"
    const val NOTIFICATION_ID = 7041

    fun show(context: Context) {
        val intent = Intent(context, LockActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
        runCatching { context.startActivity(intent) }

        if (!canPostFullScreen(context)) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Lock screen", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Used to show the Penguin lock screen. It disappears immediately."
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            },
        )
        val pi = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle("Penguin lock screen")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(pi, true)
            .setSilent(true)
            .setAutoCancel(true)
            .setTimeoutAfter(5_000)
            .build()
        runCatching { nm.notify(NOTIFICATION_ID, n) }
    }

    fun dismissTrigger(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }

    fun canPostNotifications(context: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun canUseFullScreen(context: Context) = Build.VERSION.SDK_INT < 34 ||
        context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    fun canPostFullScreen(context: Context) = canPostNotifications(context) && canUseFullScreen(context)

    fun canDrawOverlays(context: Context) = Settings.canDrawOverlays(context)

    fun fullScreenSettingsIntent(context: Context): Intent? = if (Build.VERSION.SDK_INT >= 34) {
        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:" + context.packageName))
    } else null

    fun overlaySettingsIntent(context: Context) =
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + context.packageName))

    fun notificationAccessIntent(context: Context): Intent =
        if (Build.VERSION.SDK_INT >= 30) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                android.content.ComponentName(context, com.penguin.launcher.notifications.NotificationService::class.java)
                    .flattenToString(),
            )
        } else {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }
}

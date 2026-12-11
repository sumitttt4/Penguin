package com.penguin.launcher.notifications

import android.app.Notification
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.penguin.launcher.data.SettingsStore
import com.penguin.launcher.lock.LockScreenLauncher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

class NotificationItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val smallIcon: Icon?,
    val largeIcon: Icon?,
    val color: Int,
    val contentIntent: PendingIntent?,
    val clearable: Boolean,
)

class MediaInfo(
    val packageName: String,
    val appName: String,
    val title: String,
    val artist: String,
    val art: Bitmap?,
    val playing: Boolean,
    val durationMs: Long,
    val positionMs: Long,
    val positionUpdatedAt: Long, // SystemClock.elapsedRealtime() of positionMs
    val speed: Float,
    val controls: MediaController.TransportControls,
    val sessionActivity: PendingIntent?,
)

/** Process-wide live view of notifications and the current media session. */
object NotificationHub {
    private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _media = MutableStateFlow<MediaInfo?>(null)
    val media: StateFlow<MediaInfo?> = _media.asStateFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    internal var service = WeakReference<NotificationService>(null)

    internal fun publish(list: List<NotificationItem>) { _notifications.value = list }
    internal fun publishMedia(info: MediaInfo?) { _media.value = info }
    internal fun setConnected(value: Boolean) { _connected.value = value }

    fun dismiss(key: String) {
        runCatching { service.get()?.cancelNotification(key) }
    }

    fun dismissAll() {
        runCatching { service.get()?.cancelAllNotifications() }
    }

    fun hasAccess(context: Context): Boolean =
        context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
}

/**
 * Bound by the system once the user grants "Notification access". It mirrors notifications and
 * media sessions into [NotificationHub], and shows the Penguin lock screen when the screen turns off.
 */
class NotificationService : NotificationListenerService() {
    private val main = Handler(Looper.getMainLooper())
    private var sessions: MediaSessionManager? = null
    private val controllers = mutableListOf<MediaController>()
    private val labelCache = HashMap<String, String>()

    private val mediaCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = pickMedia()
        override fun onPlaybackStateChanged(state: PlaybackState?) = pickMedia()
        override fun onSessionDestroyed() = pickMedia()
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        bindControllers(list.orEmpty())
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF &&
                SettingsStore.get(context).settings.value.lockScreen
            ) {
                LockScreenLauncher.show(context)
            }
        }
    }

    override fun onListenerConnected() {
        NotificationHub.service = WeakReference(this)
        NotificationHub.setConnected(true)
        refresh()
        val msm = getSystemService(MediaSessionManager::class.java)
        sessions = msm
        val me = ComponentName(this, NotificationService::class.java)
        runCatching {
            msm.addOnActiveSessionsChangedListener(sessionsListener, me, main)
            bindControllers(msm.getActiveSessions(me))
        }
        registerReceiver(screenReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))
    }

    override fun onListenerDisconnected() {
        NotificationHub.setConnected(false)
        runCatching { unregisterReceiver(screenReceiver) }
        runCatching { sessions?.removeOnActiveSessionsChangedListener(sessionsListener) }
        controllers.forEach { it.unregisterCallback(mediaCallback) }
        controllers.clear()
        NotificationHub.publish(emptyList())
        NotificationHub.publishMedia(null)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = refresh()
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = refresh()

    private fun refresh() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val items = active
            .filter { sbn ->
                val n = sbn.notification
                sbn.packageName != packageName &&
                    n.flags and Notification.FLAG_GROUP_SUMMARY == 0 &&
                    !n.extras.containsKey(Notification.EXTRA_MEDIA_SESSION) && // shown as the media card
                    n.visibility != Notification.VISIBILITY_SECRET
            }
            .mapNotNull { toItem(it) }
            .sortedByDescending { it.postTime }
        NotificationHub.publish(items)
    }

    private fun toItem(sbn: StatusBarNotification): NotificationItem? {
        val n = sbn.notification
        val e = n.extras
        val title = (e.getCharSequence(Notification.EXTRA_TITLE_BIG) ?: e.getCharSequence(Notification.EXTRA_TITLE))
            ?.toString().orEmpty()
        val text = (e.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: e.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return null
        return NotificationItem(
            key = sbn.key,
            packageName = sbn.packageName,
            appName = appLabel(sbn.packageName),
            title = title,
            text = text,
            postTime = sbn.postTime,
            smallIcon = n.smallIcon,
            largeIcon = n.getLargeIcon(),
            color = n.color,
            contentIntent = n.contentIntent,
            clearable = sbn.isClearable,
        )
    }

    private fun appLabel(pkg: String): String = labelCache.getOrPut(pkg) {
        runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        }.getOrDefault(pkg)
    }

    private fun bindControllers(list: List<MediaController>) {
        controllers.forEach { it.unregisterCallback(mediaCallback) }
        controllers.clear()
        list.forEach {
            it.registerCallback(mediaCallback, main)
            controllers += it
        }
        pickMedia()
    }

    /** Prefer whatever is playing; otherwise the most recent paused session that has a track. */
    private fun pickMedia() {
        val c = controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers.firstOrNull { it.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) != null }
        val meta = c?.metadata
        if (c == null || meta == null) {
            NotificationHub.publishMedia(null)
            return
        }
        val state = c.playbackState
        val title = meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: meta.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: meta.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
        val art = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        NotificationHub.publishMedia(
            MediaInfo(
                packageName = c.packageName,
                appName = appLabel(c.packageName),
                title = title,
                artist = artist,
                art = art,
                playing = state?.state == PlaybackState.STATE_PLAYING,
                durationMs = meta.getLong(MediaMetadata.METADATA_KEY_DURATION),
                positionMs = state?.position ?: 0L,
                positionUpdatedAt = state?.lastPositionUpdateTime ?: 0L,
                speed = state?.playbackSpeed ?: 1f,
                controls = c.transportControls,
                sessionActivity = c.sessionActivity,
            ),
        )
    }

    companion object {
        fun requestRebindIfNeeded(context: Context) {
            if (Build.VERSION.SDK_INT >= 24 && NotificationHub.hasAccess(context) && !NotificationHub.connected.value) {
                runCatching { requestRebind(ComponentName(context, NotificationService::class.java)) }
            }
        }
    }
}

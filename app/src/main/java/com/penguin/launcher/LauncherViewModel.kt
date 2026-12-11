package com.penguin.launcher

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.MediaStore
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.penguin.launcher.data.AppEntry
import com.penguin.launcher.data.AppRepository
import com.penguin.launcher.data.LauncherSettings
import com.penguin.launcher.data.SettingsStore
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class LauncherViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AppRepository(app)
    private val store = SettingsStore.get(app)

    val apps: StateFlow<List<AppEntry>> = repo.apps
    val settings: StateFlow<LauncherSettings> = store.settings
    val launchCounts: StateFlow<Map<String, Int>> = store.launchCounts

    init {
        viewModelScope.launch {
            repo.refresh()
            seedDefaultsIfNeeded()
        }
        repo.listen { viewModelScope.launch { repo.refresh() } }
    }

    fun refresh() = viewModelScope.launch { repo.refresh() }

    fun update(transform: (LauncherSettings) -> LauncherSettings) = store.update(transform)

    fun recordLaunch(app: AppEntry) = store.recordLaunch(app.key)

    fun toggleHome(key: String) = store.update {
        it.copy(homeApps = if (key in it.homeApps) it.homeApps - key else it.homeApps + key)
    }

    fun toggleDock(key: String) = store.update {
        when {
            key in it.dockApps -> it.copy(dockApps = it.dockApps - key)
            it.dockApps.size >= it.columns -> it // dock is full
            else -> it.copy(dockApps = it.dockApps + key)
        }
    }

    /** Move an app left/right within the home grid or the dock. */
    fun move(key: String, delta: Int) = store.update { s ->
        fun List<String>.shift(): List<String> {
            val i = indexOf(key)
            if (i < 0) return this
            val j = (i + delta).coerceIn(0, size - 1)
            return toMutableList().apply { add(j, removeAt(i)) }
        }
        s.copy(homeApps = s.homeApps.shift(), dockApps = s.dockApps.shift())
    }

    /**
     * First run: put the phone's default dialer, messages, browser and camera in the dock,
     * and a few everyday apps on the home screen, so it looks right immediately.
     */
    private fun seedDefaultsIfNeeded() {
        if (store.settings.value.initialized) return
        val all = repo.apps.value
        if (all.isEmpty()) return
        val pm = getApplication<Application>().packageManager

        fun pick(intent: Intent): String? {
            val pkg = runCatching {
                pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
            }.getOrNull() ?: return null
            return all.firstOrNull { it.packageName == pkg && !it.isWorkProfile }?.key
        }

        fun selector(category: String) = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category)

        val dock = listOfNotNull(
            pick(Intent(Intent.ACTION_DIAL)),
            pick(selector(Intent.CATEGORY_APP_MESSAGING)),
            pick(selector(Intent.CATEGORY_APP_BROWSER)),
            pick(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)),
        ).distinct()

        val home = listOfNotNull(
            pick(selector(Intent.CATEGORY_APP_GALLERY)),
            pick(selector(Intent.CATEGORY_APP_CALENDAR)),
            pick(selector(Intent.CATEGORY_APP_EMAIL)),
            pick(selector(Intent.CATEGORY_APP_MAPS)),
            pick(selector(Intent.CATEGORY_APP_MUSIC)),
            pick(Intent(Settings.ACTION_SETTINGS)),
        ).distinct().filterNot { it in dock }.take(8)

        store.update { it.copy(dockApps = dock, homeApps = home, initialized = true) }
    }

    override fun onCleared() {
        repo.stopListening()
    }
}

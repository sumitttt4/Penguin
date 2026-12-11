package com.penguin.launcher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.mutableIntStateOf
import com.penguin.launcher.data.IconCache
import com.penguin.launcher.ui.LauncherScreen

class MainActivity : ComponentActivity() {
    private val vm: LauncherViewModel by viewModels()
    private val homePresses = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        // Wallpaper shows through, so system bar icons are always light.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val actions = LauncherActions(this)
        setContent {
            LauncherScreen(vm, actions, homePresses.intValue)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN) homePresses.intValue++
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
        com.penguin.launcher.notifications.NotificationService.requestRebindIfNeeded(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_BACKGROUND) IconCache.clear()
    }

    @Deprecated("Deprecated in Java")
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        // Back on the home screen does nothing (handled by Compose when the drawer is open).
        if (onBackPressedDispatcher.hasEnabledCallbacks()) super.onBackPressed()
    }
}

package com.worloncode.papervault

import android.os.Bundle
import android.view.WindowManager
import android.content.Intent
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.worloncode.papervault.core.design.VaultTheme
import com.worloncode.papervault.core.design.Wallpaper
import com.worloncode.papervault.core.model.ThemeMode
import com.worloncode.papervault.core.ui.CurrentActivity
import com.worloncode.papervault.core.ui.services
import com.worloncode.papervault.feature.library.LibraryModule
import com.worloncode.papervault.feature.lock.LockModule

class MainActivity : FragmentActivity() {
    /** The route another app, a shortcut or a notification asked for; used once. */
    private var asked by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        CurrentActivity.activity = this
        if (savedInstanceState == null) asked = LibraryModule.routeFor(this, intent)
        setContent { Root() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        asked = LibraryModule.routeFor(this, intent)
    }

    override fun onStart() {
        super.onStart()
        CurrentActivity.activity = this
        services.lock.resumed()
    }

    override fun onStop() {
        services.lock.paused()
        super.onStop()
    }

    @Composable
    private fun Root() {
        val settings by services.settings.settings.collectAsState()
        val locked by services.lock.locked.collectAsState()
        val dark = when (settings.themeMode) {
            ThemeMode.System -> isSystemInDarkTheme()
            ThemeMode.Light -> false
            ThemeMode.Dark -> true
        }
        LaunchedEffect(settings.secureScreen) {
            if (settings.secureScreen) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        DisposableEffect(dark) {
            androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
            onDispose { }
        }
        VaultTheme(dark, Color(settings.accentColor), settings.fontSizeAdjustment) {
            Wallpaper {
                // Waits behind the lock: the route is only followed once the app is open.
                AppNavigation(services, asked.takeUnless { locked }) { asked = null }
                LockModule.IdentityHost(services.identity)
                if (locked) LockModule.LockOverlay(services.lock)
            }
        }
    }
}

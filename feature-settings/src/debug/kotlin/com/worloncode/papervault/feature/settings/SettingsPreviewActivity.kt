package com.worloncode.papervault.feature.settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import com.worloncode.papervault.core.design.VaultTheme
import com.worloncode.papervault.core.design.Wallpaper
import com.worloncode.papervault.core.ui.services

/**
 * Debug-only preview for settings screens in light and dark mode.
 * Launch: adb shell am start -n com.worloncode.papervault/com.worloncode.papervault.feature.settings.SettingsPreviewActivity --es id J01 --ez dark false
 */
class SettingsPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id = intent.getStringExtra("id") ?: "J01"
        val dark = intent.getBooleanExtra("dark", false)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = !dark
        val store = applicationContext.services.settings
        setContent {
            val scope = rememberCoroutineScope()
            val controller = remember(store) { SettingsController(store, scope) }
            val settings by controller.settings.collectAsState()
            VaultTheme(
                dark = dark,
                accent = Color(settings.accentColor),
                textAdjust = settings.fontSizeAdjustment,
            ) {
                Wallpaper {
                    when (id) {
                        "J01" -> SettingsHomeScreen(
                            settings = settings,
                            onSearch = {},
                            onAppearance = {},
                            onStartScreen = {},
                            onSaveFilesTo = {},
                            onReadingAndFiles = {},
                            onLockAndPrivacy = {},
                            onSavedPasswords = {},
                            onSignatures = {},
                            onBackupAndRestore = {},
                            onDeveloperTools = {},
                            onAbout = {},
                            onHome = {},
                            onLibrary = {},
                            onPasswords = {},
                        )
                        "J03" -> AppearanceScreen(
                            settings = settings,
                            onBack = {},
                            onThemeMode = controller::setThemeMode,
                            onAccentColor = controller::setAccentColor,
                            onMoreColors = {},
                            onFontAdjust = controller::setFontSizeAdjustment,
                            onGlassAndMotion = {},
                            onLanguage = {},
                        )
                        "J04" -> ColorPickerScreen(
                            settings = settings,
                            onBack = {},
                            onApply = controller::setAccentColor,
                        )
                        "J05" -> GlassAndMotionScreen(onBack = {})
                        "J06" -> StartScreenPickerScreen(
                            settings = settings,
                            onBack = {},
                            onSelect = controller::setStartScreen,
                        )
                        "J10" -> AboutScreen(
                            settings = settings,
                            onBack = {},
                            onCheckUpdates = {},
                            onCheckOnStartup = controller::setAutoCheckUpdates,
                            onLicences = {},
                        )
                        "J11" -> LicencesScreen(onBack = {})
                    }
                }
            }
        }
    }
}


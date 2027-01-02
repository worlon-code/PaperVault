package com.worloncode.papervault.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Route

fun NavGraphBuilder.settingsGraph(navigator: Navigator, services: AppServices) {
    composable(Route.Settings) {
        val scope = rememberCoroutineScope()
        val controller = remember(services) { SettingsController(services.settings, scope) }
        val settings by controller.settings.collectAsState()
        SettingsHomeScreen(
            settings = settings,
            onSearch = {},
            onAppearance = { navigator.go(SettingsRoute.Appearance) },
            onStartScreen = { navigator.go(SettingsRoute.Start) },
            onSaveFilesTo = {},
            onReadingAndFiles = {},
            onLockAndPrivacy = {},
            onSavedPasswords = {},
            onSignatures = {},
            onBackupAndRestore = { navigator.go(Route.Backup) },
            onDeveloperTools = {},
            onAbout = { navigator.go(SettingsRoute.About) },
            onHome = { navigator.go(Route.Home) },
            onLibrary = { navigator.go(Route.Library) },
            onPasswords = { navigator.go(Route.Passwords) },
        )
    }
    composable(SettingsRoute.Appearance) {
        val scope = rememberCoroutineScope()
        val controller = remember(services) { SettingsController(services.settings, scope) }
        val settings by controller.settings.collectAsState()
        AppearanceScreen(
            settings = settings,
            onBack = navigator::back,
            onThemeMode = controller::setThemeMode,
            onAccentColor = controller::setAccentColor,
            onMoreColors = { navigator.go(SettingsRoute.Color) },
            onFontAdjust = controller::setFontSizeAdjustment,
            onGlassAndMotion = { navigator.go(SettingsRoute.Glass) },
            onLanguage = {},
        )
    }
    composable(SettingsRoute.Color) {
        val scope = rememberCoroutineScope()
        val controller = remember(services) { SettingsController(services.settings, scope) }
        val settings by controller.settings.collectAsState()
        ColorPickerScreen(
            settings = settings,
            onBack = navigator::back,
            onApply = controller::setAccentColor,
        )
    }
    composable(SettingsRoute.Glass) {
        GlassAndMotionScreen(onBack = navigator::back)
    }
    composable(SettingsRoute.Start) {
        val scope = rememberCoroutineScope()
        val controller = remember(services) { SettingsController(services.settings, scope) }
        val settings by controller.settings.collectAsState()
        StartScreenPickerScreen(
            settings = settings,
            onBack = navigator::back,
            onSelect = controller::setStartScreen,
        )
    }
    composable(SettingsRoute.About) {
        val scope = rememberCoroutineScope()
        val controller = remember(services) { SettingsController(services.settings, scope) }
        val settings by controller.settings.collectAsState()
        AboutScreen(
            settings = settings,
            onBack = navigator::back,
            onCheckUpdates = {},
            onCheckOnStartup = controller::setAutoCheckUpdates,
            onLicences = { navigator.go(SettingsRoute.Licences) },
        )
    }
    composable(SettingsRoute.Licences) {
        LicencesScreen(onBack = navigator::back)
    }
}

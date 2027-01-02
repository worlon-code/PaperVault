package com.worloncode.papervault.feature.settings

import com.worloncode.papervault.core.model.AppSettings
import com.worloncode.papervault.core.model.LockProtection
import com.worloncode.papervault.core.model.SettingsStore
import com.worloncode.papervault.core.model.StartScreen
import com.worloncode.papervault.core.model.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal object SettingsRoute {
    const val Appearance = "settings/appearance"
    const val Color = "settings/appearance/color"
    const val Glass = "settings/appearance/glass"
    const val Start = "settings/start"
    const val About = "settings/about"
    const val Licences = "settings/licences"
}

/** Coordinates reads and writes against [SettingsStore] for the plain settings screens. */
internal class SettingsController(
    private val store: SettingsStore,
    private val scope: CoroutineScope,
) {
    val settings: StateFlow<AppSettings> get() = store.settings

    fun setThemeMode(mode: ThemeMode) {
        scope.launch { store.update { it.copy(themeMode = mode) } }
    }

    fun setAccentColor(argb: Long) {
        scope.launch { store.update { it.copy(accentColor = argb and 0xFFFFFFFFL) } }
    }

    fun setFontSizeAdjustment(adjust: Int) {
        val clamped = adjust.coerceIn(MIN_FONT_ADJUST, MAX_FONT_ADJUST)
        scope.launch { store.update { it.copy(fontSizeAdjustment = clamped) } }
    }

    fun setStartScreen(screen: StartScreen) {
        scope.launch { store.update { it.copy(startScreen = screen) } }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        scope.launch { store.update { it.copy(autoCheckUpdates = enabled) } }
    }

    companion object {
        const val MIN_FONT_ADJUST = -7
        const val MAX_FONT_ADJUST = 0

        val PresetAccents: List<Long> = listOf(
            0xFF0A84FFL, // Sky
            0xFF5E5CE6L, // Grape
            0xFF00BFB3L, // Mint
            0xFF34C759L, // Lime
            0xFFFF9F0AL, // Tangerine
            0xFFFF5B4FL, // Tomato
            0xFFFF4F8BL, // Bubblegum
        )
    }
}

/** J01's banner, or null when nothing guards the app and J28's warning stands instead. */
internal fun lockBanner(protection: LockProtection): String? = when {
    protection.fingerprint && protection.pin -> "Protected by fingerprint and PIN"
    protection.fingerprint -> "Protected by fingerprint"
    protection.pin -> "Protected by PIN"
    else -> null
}

/** Under "Lock and privacy": the way in that is offered first, and when the app locks. */
internal fun lockDetail(protection: LockProtection, minutes: Int): String = when {
    protection.fingerprint -> "Fingerprint, $minutes minutes"
    protection.pin -> "PIN, $minutes minutes"
    else -> "Set one up"
}

internal fun startScreenLabel(screen: StartScreen): String = when (screen) {
    StartScreen.Home -> "Home"
    StartScreen.Library -> "My Library"
    StartScreen.OnPhone -> "On Phone"
}

internal fun parseHexColor(input: String): Long? {
    // Six digits only: an alpha part could make the accent, and every button with it, invisible.
    val cleaned = input.trim().removePrefix("#")
    if (cleaned.length != 6 || cleaned.any { it.digitToIntOrNull(16) == null }) return null
    return 0xFF000000L or cleaned.toLong(16)
}

internal fun formatHexColor(argb: Long): String {
    val rgb = argb and 0xFFFFFFL
    return "#%06X".format(rgb)
}


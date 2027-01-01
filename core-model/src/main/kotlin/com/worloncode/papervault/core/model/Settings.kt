package com.worloncode.papervault.core.model

import kotlinx.coroutines.flow.StateFlow

enum class ThemeMode { System, Light, Dark }

enum class StartScreen { OnPhone, Library, Home }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.Light,
    /** ARGB, unsigned. */
    val accentColor: Long = 0xFF0A84FF,
    val fontSizeAdjustment: Int = -4,
    val maxLogCount: Int = 300,
    val startScreen: StartScreen = StartScreen.Home,
    val autoLockMinutes: Int = 10,
    val autoCheckUpdates: Boolean = true,
    val secureScreen: Boolean = false,
)

interface SettingsStore {
    val settings: StateFlow<AppSettings>
    suspend fun update(change: (AppSettings) -> AppSettings)
    /** For a track's own settings, which are not part of the backup. */
    fun getString(key: String): String?
    fun putString(key: String, value: String?)
}

/** The keys of the documents-and-settings backup, as the old app wrote them. */
fun AppSettings.toBackupMap(): Map<String, Any> = mapOf(
    "theme_mode" to "ThemeMode." + themeMode.name.lowercase(),
    "accent_color" to accentColor,
    "font_size_adjustment" to fontSizeAdjustment,
    "max_log_count" to maxLogCount,
    "default_screen_index" to startScreen.ordinal,
    "auto_lock_timeout" to autoLockMinutes,
    "auto_check_updates" to autoCheckUpdates,
    "secure_screen_enabled" to secureScreen,
)

/** Applies a backup's settings. A missing or wrong-typed value leaves the current one. */
fun AppSettings.applyBackupMap(map: Map<String, Any?>): AppSettings {
    fun whole(key: String) = (map[key] as? Number)?.takeIf { it !is Double && it !is Float }?.toLong()
    return copy(
        themeMode = (map["theme_mode"] as? String)?.let { text ->
            ThemeMode.entries.firstOrNull { "ThemeMode." + it.name.lowercase() == text }
        } ?: themeMode,
        accentColor = whole("accent_color")?.let { it and 0xFFFFFFFFL } ?: accentColor,
        fontSizeAdjustment = whole("font_size_adjustment")?.toInt()?.coerceIn(-7, 0) ?: fontSizeAdjustment,
        maxLogCount = whole("max_log_count")?.toInt()?.coerceIn(50, 5000) ?: maxLogCount,
        startScreen = whole("default_screen_index")?.let { StartScreen.entries.getOrNull(it.toInt()) } ?: startScreen,
        autoLockMinutes = whole("auto_lock_timeout")?.toInt()?.coerceIn(3, 30) ?: autoLockMinutes,
        autoCheckUpdates = map["auto_check_updates"] as? Boolean ?: autoCheckUpdates,
        secureScreen = map["secure_screen_enabled"] as? Boolean ?: secureScreen,
    )
}

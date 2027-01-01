package com.worloncode.papervault.core.data

import android.content.Context
import com.worloncode.papervault.core.model.AppSettings
import com.worloncode.papervault.core.model.SettingsStore
import com.worloncode.papervault.core.model.applyBackupMap
import com.worloncode.papervault.core.model.toBackupMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Settings in SharedPreferences, under the same names the backup uses. */
class PrefsSettings(context: Context) : SettingsStore {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(AppSettings().applyBackupMap(prefs.all))
    override val settings: StateFlow<AppSettings> = state

    private fun save(next: AppSettings) {
        prefs.edit().apply {
            for ((key, value) in next.toBackupMap()) when (value) {
                is String -> putString(key, value)
                is Boolean -> putBoolean(key, value)
                is Long -> putLong(key, value)
                is Int -> putInt(key, value)
            }
        }.apply()
        state.value = next
    }

    override suspend fun update(change: (AppSettings) -> AppSettings) = synchronized(this) { save(change(state.value)) }
    override fun getString(key: String): String? = prefs.getString("own." + key, null)
    override fun putString(key: String, value: String?) = prefs.edit().putString("own." + key, value).apply()
}

package com.worloncode.papervault.feature.lock

import android.annotation.SuppressLint
import android.content.SharedPreferences

/** [Values] in SharedPreferences, written before the call returns. */
internal class PrefsValues(private val prefs: SharedPreferences) : Values {
    override fun get(key: String): String? = prefs.getString(key, null)

    // Not apply(): a wrong try must be on disk before the screen answers.
    @SuppressLint("ApplySharedPref", "UseKtx")
    override fun put(vararg values: Pair<String, String?>) {
        val edit = prefs.edit()
        for ((key, value) in values) if (value == null) edit.remove(key) else edit.putString(key, value)
        edit.commit()
    }
}

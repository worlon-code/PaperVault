package com.worloncode.papervault.feature.lock

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri

/**
 * Holds no data. Android creates a provider before any activity, which is the only way for this
 * module to count the activities from the first one: the lock itself is built later, when asked for.
 */
internal class LockStartup : ContentProvider() {
    override fun onCreate(): Boolean {
        val app = context?.applicationContext as? Application ?: return false
        // Before the lock exists there is no time away to record or to judge.
        Visibility({ LockModule.state?.hidden() }, { LockModule.state?.shown() }).watch(app)
        return true
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0
}

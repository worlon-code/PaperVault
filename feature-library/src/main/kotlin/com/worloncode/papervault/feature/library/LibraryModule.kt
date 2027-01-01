package com.worloncode.papervault.feature.library

import android.content.Context
import com.worloncode.papervault.core.data.AppDatabase
import com.worloncode.papervault.core.model.LibraryStore
import com.worloncode.papervault.core.model.fake.FakeLibrary

object LibraryModule {
    /** Tracks 06 and 07: the route for a shared file, shortcut or notification tap, or null. */
    @Suppress("UNUSED_PARAMETER")
    fun routeFor(context: Context, intent: android.content.Intent): String? = null

    /** Track 06: return the library over [database]. Until then nothing is kept. */
    @Suppress("UNUSED_PARAMETER")
    fun store(context: Context, database: AppDatabase): LibraryStore = FakeLibrary()
}

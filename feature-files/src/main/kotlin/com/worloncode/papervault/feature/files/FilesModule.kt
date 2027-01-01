package com.worloncode.papervault.feature.files

import android.content.Context
import com.worloncode.papervault.core.model.Conflict
import com.worloncode.papervault.core.model.FileStore
import com.worloncode.papervault.core.model.LibraryStore
import com.worloncode.papervault.core.model.SaveService
import com.worloncode.papervault.core.model.SaveTarget
import com.worloncode.papervault.core.model.fake.EmptyFiles

object FilesModule {
    /** Track 05: return the real file store. */
    @Suppress("UNUSED_PARAMETER")
    fun store(context: Context): FileStore = EmptyFiles()

    /** Track 05: save to a phone folder or into the library. */
    @Suppress("UNUSED_PARAMETER")
    fun saver(context: Context, files: FileStore, library: LibraryStore): SaveService = object : SaveService {
        override suspend fun save(name: String, target: SaveTarget, conflict: Conflict, content: suspend (java.io.OutputStream) -> Unit): String? =
            throw UnsupportedOperationException("Saving is not built yet")
    }
}

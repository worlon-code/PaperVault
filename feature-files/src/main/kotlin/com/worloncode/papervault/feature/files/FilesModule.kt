package com.worloncode.papervault.feature.files

import android.content.Context
import android.os.Environment
import android.os.SystemClock
import android.os.storage.StorageManager
import android.provider.Settings
import com.worloncode.papervault.core.model.*
import kotlinx.coroutines.*

object FilesModule {
    internal fun roots(context: Context): List<java.io.File> {
        val primary = Environment.getExternalStorageDirectory()
        val secondary = context.getSystemService(StorageManager::class.java).storageVolumes.mapNotNull {
            if (it.isPrimary || it.state != Environment.MEDIA_MOUNTED) null
            else if (android.os.Build.VERSION.SDK_INT >= 30) it.directory
            else it.uuid?.let { id -> java.io.File("/storage", id) }
        }
        return listOf(primary) + secondary
    }

    fun store(context: Context): FileStore {
        val app = context.applicationContext
        val store = DeviceFiles(roots(app), app.filesDir, BinClock {
            Tick(Settings.Global.getInt(app.contentResolver, Settings.Global.BOOT_COUNT, -1), SystemClock.elapsedRealtime())
        })
        store.mounted = { roots(app) }
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            while (isActive) {
                try { store.recycled() } catch (e: CancellationException) { throw e } catch (_: Exception) {
                    // Try again when the volume is available.
                }
                delay(3600000)
            }
        }
        return store
    }

    fun saver(context: Context, files: FileStore, library: LibraryStore): SaveService =
        FileSaver(files as DeviceFiles, library)
}

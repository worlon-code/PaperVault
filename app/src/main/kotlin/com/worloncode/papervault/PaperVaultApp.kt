package com.worloncode.papervault

import android.app.Application
import com.worloncode.papervault.core.data.AppDatabase
import com.worloncode.papervault.core.data.KeystoreCipher
import com.worloncode.papervault.core.data.MemoryLog
import com.worloncode.papervault.core.data.PrefsSettings
import com.worloncode.papervault.core.data.RoomPlaces
import com.worloncode.papervault.core.data.RoomInspector
import com.worloncode.papervault.core.data.RoomSignatures
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.model.JobRunner
import com.worloncode.papervault.core.ui.ServicesProvider
import com.worloncode.papervault.engine.EngineModule
import com.worloncode.papervault.feature.files.FilesModule
import com.worloncode.papervault.feature.library.LibraryModule
import com.worloncode.papervault.feature.lock.LockModule
import com.worloncode.papervault.feature.passwords.PasswordsModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class PaperVaultApp : Application(), ServicesProvider {
    override val services: AppServices by lazy { Services(this) }
}

/** Builds each store once, through the factory of the module that owns it. */
private class Services(app: Application) : AppServices {
    private val data by lazy { AppDatabase.open(app) }
    override val settings = PrefsSettings(app)
    override val log = MemoryLog { settings.settings.value.maxLogCount }
    override val database by lazy { RoomInspector(data) }
    override val cipher = KeystoreCipher()
    override val lock = LockModule.lock(app, settings)
    override val identity = LockModule.identity(app)
    override val passwords by lazy { PasswordsModule.vault(app, data, cipher) }
    override val files by lazy { FilesModule.store(app) }
    override val library by lazy { LibraryModule.store(app, data) }
    override val signatures by lazy { RoomSignatures(app, data.documents(), cipher) }
    override val places by lazy { RoomPlaces(data.documents()) }
    override val saver by lazy { FilesModule.saver(app, files, library) }
    override val pdf by lazy { EngineModule.pdf(app) }
    override val office by lazy { EngineModule.office(app) }
    override val jobs = JobRunner(CoroutineScope(SupervisorJob() + Dispatchers.Default))
}

package com.worloncode.papervault.core.model

import com.worloncode.papervault.core.model.engine.OfficeEngine
import com.worloncode.papervault.core.model.engine.PdfEngine

/** Everything a screen, service or widget may use. The app builds it once. */
interface AppServices {
    val settings: SettingsStore
    val log: AppLog
    val database: DatabaseInspector
    val cipher: SecretCipher
    val lock: AppLock
    val identity: IdentityGate
    val passwords: PasswordVault
    val files: FileStore
    val library: LibraryStore
    val signatures: SignatureStore
    val places: PlaceStore
    val saver: SaveService
    val pdf: PdfEngine
    val office: OfficeEngine
    val jobs: JobRunner
}

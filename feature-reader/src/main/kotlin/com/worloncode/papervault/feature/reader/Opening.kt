package com.worloncode.papervault.feature.reader

import com.worloncode.papervault.core.model.PasswordVault
import com.worloncode.papervault.core.model.engine.DamagedFile
import com.worloncode.papervault.core.model.engine.NeedsCertificate
import com.worloncode.papervault.core.model.engine.NeedsPassword
import com.worloncode.papervault.core.model.engine.PdfDocument
import com.worloncode.papervault.core.model.engine.PdfEngine
import com.worloncode.papervault.core.model.engine.UnsupportedLock
import com.worloncode.papervault.core.model.engine.WrongCertificate
import com.worloncode.papervault.core.model.engine.WrongPassword
import kotlinx.coroutines.CancellationException
import java.io.File

internal enum class Failure { NotFound, Damaged, Unreadable, NeedsCertificate, UnsupportedLock }

internal sealed interface Opened {
    class Document(val document: PdfDocument) : Opened
    /** Needs a password, or the one given was wrong. */
    data object Locked : Opened
    data class Refused(val why: Failure) : Opened
}

internal suspend fun openAt(engine: PdfEngine, path: String, password: String? = null): Opened {
    if (!File(path).isFile) return Opened.Refused(Failure.NotFound)
    return try {
        Opened.Document(engine.open(path, password))
    } catch (e: CancellationException) {
        throw e
    } catch (e: NeedsPassword) {
        Opened.Locked
    } catch (e: WrongPassword) {
        Opened.Locked
    } catch (e: NeedsCertificate) {
        Opened.Refused(Failure.NeedsCertificate)
    } catch (e: WrongCertificate) {
        Opened.Refused(Failure.NeedsCertificate)
    } catch (e: UnsupportedLock) {
        Opened.Refused(Failure.UnsupportedLock)
    } catch (e: DamagedFile) {
        Opened.Refused(Failure.Damaged)
    } catch (e: Exception) {
        // The file is there but could not be read (permission, storage): not "damaged".
        Opened.Refused(Failure.Unreadable)
    }
}

/**
 * For where track 04's unlock screen cannot be shown: tries the saved passwords in the vault's
 * order and remembers the one that opens the file.
 */
internal suspend fun openWithSaved(engine: PdfEngine, vault: PasswordVault, path: String): Opened {
    val first = openAt(engine, path)
    if (first != Opened.Locked) return first
    for (password in vault.candidatesFor(path)) {
        val result = openAt(engine, path, password)
        if (result == Opened.Locked) continue
        if (result is Opened.Document) remembering(result, vault, path, password)
        return result
    }
    return Opened.Locked
}

/** Records that [password] opened [path], and does not leave the document open if that is cancelled. */
internal suspend fun remembering(opened: Opened.Document, vault: PasswordVault, path: String, password: String) {
    try {
        vault.remember(path, password)
    } catch (e: Throwable) {
        opened.document.close()
        throw e
    }
}

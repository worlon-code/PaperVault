package com.worloncode.papervault.feature.reader

import com.worloncode.papervault.core.model.PasswordVault
import com.worloncode.papervault.core.model.engine.DamagedFile
import com.worloncode.papervault.core.model.engine.EngineFailed
import com.worloncode.papervault.core.model.engine.NeedsCertificate
import com.worloncode.papervault.core.model.engine.PdfEngine
import com.worloncode.papervault.core.model.fake.FakePdfEngine
import com.worloncode.papervault.core.model.fake.FakeVault
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OpeningTest {
    private val path = File.createTempFile("sample", ".pdf").apply { deleteOnExit() }.path

    private class Vault(private val tries: List<String>) : PasswordVault by FakeVault() {
        val remembered = mutableListOf<String>()
        override suspend fun candidatesFor(file: String, given: String?) = tries
        override suspend fun remember(file: String, password: String) {
            remembered.add(password)
        }
    }

    private fun engine(failure: Throwable) = object : PdfEngine by FakePdfEngine() {
        override suspend fun open(path: String, password: String?, certificate: com.worloncode.papervault.core.model.engine.CertificateFile?) =
            throw failure
    }

    @Test fun aMissingFileIsNotFound() = runBlocking {
        assertEquals(Opened.Refused(Failure.NotFound), openAt(FakePdfEngine(), "$path.missing"))
    }

    @Test fun anOpenFileNeedsNoSavedPassword() = runBlocking {
        val vault = Vault(listOf("one"))
        assertTrue(openWithSaved(FakePdfEngine(), vault, path) is Opened.Document)
        assertEquals(emptyList<String>(), vault.remembered)
    }

    @Test fun savedPasswordsAreTriedInOrderAndTheRightOneRemembered() = runBlocking {
        val vault = Vault(listOf("wrong", "right", "later"))
        val engine = FakePdfEngine(passwords = mapOf(path to "right"))
        assertTrue(openWithSaved(engine, vault, path) is Opened.Document)
        assertEquals(listOf("right"), vault.remembered)
    }

    @Test fun whenNoneOpensItTheFileStaysLocked() = runBlocking {
        val vault = Vault(listOf("wrong"))
        val engine = FakePdfEngine(passwords = mapOf(path to "right"))
        assertEquals(Opened.Locked, openWithSaved(engine, vault, path))
        assertEquals(Opened.Locked, openAt(engine, path, "typed"))
        assertEquals(emptyList<String>(), vault.remembered)
    }

    @Test fun eachFailureHasItsOwnAnswer() = runBlocking {
        assertEquals(Opened.Refused(Failure.Damaged), openAt(engine(DamagedFile()), path))
        assertEquals(Opened.Refused(Failure.NeedsCertificate), openAt(engine(NeedsCertificate()), path))
        assertEquals(Opened.Refused(Failure.Unreadable), openAt(engine(EngineFailed("no access")), path))
    }
}

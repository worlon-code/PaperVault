package com.worloncode.papervault.engine

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.worloncode.papervault.core.model.engine.CertificateFile
import com.worloncode.papervault.core.model.engine.NotAllowed
import com.worloncode.papervault.core.model.engine.OfficeFormat
import com.worloncode.papervault.core.model.engine.PageRect
import com.worloncode.papervault.core.model.engine.SignRequest
import com.worloncode.papervault.core.model.engine.SignaturePlace
import com.worloncode.papervault.core.model.engine.SignatureState
import com.worloncode.papervault.core.model.engine.WrongPassword
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.zip.ZipInputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PdfSigningTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val engine = EngineModule.pdf(instrumentation.targetContext)
    private val cache = instrumentation.targetContext.cacheDir

    private fun fixture(name: String): String {
        val file = File(cache, name.substringAfterLast('/'))
        instrumentation.context.assets.open(name).use { input -> file.outputStream().use { input.copyTo(it) } }
        return file.path
    }

    /** Made up on the spot: no key is kept in the repository. */
    private suspend fun certificate(): CertificateFile {
        val file = CertificateFile(File(cache, "test-signer.p12").path, "test password")
        File(file.path).delete()
        engine.createCertificate(file, "Test Signer")
        return file
    }

    private suspend fun signed(place: SignaturePlace?): File {
        val out = File(cache, "signed.pdf")
        val certificate = certificate()
        engine.open(fixture("square.pdf")).use { document ->
            out.outputStream().use { document.signing.sign(certificate, SignRequest(place, reason = "Testing"), it) }
            assertTrue(document.info.signed)
            assertFalse(document.unsaved)
        }
        return out
    }

    @Test
    fun aSignatureIsFoundIntact(): Unit = runBlocking {
        engine.open(signed(null).path).use { document ->
            val signature = document.signing.signatures().single()
            assertEquals("Test Signer", signature.signer)
            assertEquals("Testing", signature.reason)
            // Self-signed: intact, but nobody vouches for the name.
            assertEquals(SignatureState.Unknown, signature.state)
            assertFalse(signature.changedAfter)
            assertEquals(null, signature.rect)
        }
    }

    @Test
    fun aVisibleSignatureStandsWhereAsked(): Unit = runBlocking {
        val place = SignaturePlace(0, PageRect(20f, 200f, 180f, 260f))
        engine.open(signed(place).path).use { document ->
            val rect = document.signing.signatures().single().rect!!
            assertEquals(20f, rect.left, 1f)
            assertEquals(260f, rect.bottom, 1f)
        }
    }

    @Test
    fun aChangedByteBreaksTheSignature(): Unit = runBlocking {
        val file = signed(null)
        val bytes = file.readBytes()
        val at = bytes.toString(Charsets.ISO_8859_1).indexOf("50 50 100 100")
        bytes[at] = '6'.code.toByte()
        file.writeBytes(bytes)
        engine.open(file.path).use { document ->
            assertEquals(SignatureState.Invalid, document.signing.signatures().single().state)
        }
    }

    @Test
    fun aSavedSignedFileKeepsItsSignature(): Unit = runBlocking {
        val file = signed(null)
        val copy = File(cache, "signed-copy.pdf")
        engine.open(file.path).use { document ->
            assertThrows(NotAllowed::class.java) { runBlocking { document.security.protect("another") } }
            assertThrows(NotAllowed::class.java) { runBlocking { document.redactor.markText(listOf("Hello")) } }
            copy.outputStream().use { document.save(it) }
        }
        engine.open(copy.path).use {
            assertEquals(SignatureState.Unknown, it.signing.signatures().single().state)
        }
    }

    @Test
    fun aSignatureWhoseCopyFailedCanStillBeSaved(): Unit = runBlocking {
        val certificate = certificate()
        val copy = File(cache, "signed-later.pdf")
        engine.open(fixture("square.pdf")).use { document ->
            assertThrows(IOException::class.java) {
                runBlocking { document.signing.sign(certificate, SignRequest(), broken()) }
            }
            assertTrue(document.info.signed)
            assertTrue(document.unsaved)
            assertThrows(IOException::class.java) { runBlocking { document.save(broken()) } }
            assertTrue(document.unsaved)
            copy.outputStream().use { document.save(it) }
            assertFalse(document.unsaved)
        }
        engine.open(copy.path).use {
            assertEquals(SignatureState.Unknown, it.signing.signatures().single().state)
        }
    }

    private fun broken() = object : OutputStream() {
        override fun write(b: Int) = throw IOException("disk full")
    }

    @Test
    fun theCertificatePasswordMustBeRight(): Unit = runBlocking {
        val certificate = certificate()
        engine.open(fixture("square.pdf")).use { document ->
            assertThrows(WrongPassword::class.java) {
                runBlocking {
                    val wrong = CertificateFile(certificate.path, "not the password")
                    document.signing.sign(wrong, SignRequest(), ByteArrayOutputStream())
                }
            }
        }
    }

    private fun parts(zip: ByteArray): Map<String, String> = ZipInputStream(zip.inputStream()).use { input ->
        generateSequence { input.nextEntry }.associate { it.name to input.readBytes().decodeToString() }
    }

    @Test
    fun exportsOfficeFilesAndText(): Unit = runBlocking {
        engine.open(fixture("square.pdf")).use { document ->
            val main = mapOf(
                OfficeFormat.Word to "word/document.xml",
                OfficeFormat.Excel to "xl/worksheets/sheet1.xml",
                OfficeFormat.PowerPoint to "ppt/slides/slide1.xml",
            )
            for ((format, part) in main) {
                val out = ByteArrayOutputStream()
                document.export.office(format, out)
                val found = parts(out.toByteArray())
                assertTrue("$format has no $part", part in found)
                assertTrue("$format lost the text", found.values.any { "Hello engine" in it })
            }
            val text = ByteArrayOutputStream().also { document.export.text(it) }
            assertTrue(text.toString().contains("Hello engine"))
            val small = ByteArrayOutputStream()
            assertEquals(document.export.reducedCopy(small), small.size() > 0)
        }
    }
}

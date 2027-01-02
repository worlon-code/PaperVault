package com.worloncode.papervault.engine

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.worloncode.papervault.core.model.engine.CertificateFile
import com.worloncode.papervault.core.model.engine.NeedsCertificate
import com.worloncode.papervault.core.model.engine.NotAllowed
import com.worloncode.papervault.core.model.engine.OfficeFormat
import com.worloncode.papervault.core.model.engine.UnsupportedLock
import com.worloncode.papervault.core.model.engine.WrongCertificate
import com.worloncode.papervault.core.model.engine.WrongPassword
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Files written by pyHanko. Their keys are never committed: put the Flutter app's made-up
 * `signatures/modern.p12`, `signatures/legacy.p12` and `pubsec/other_rc2.p12` in the test app's
 * `files/` folder first (see engine/README.md). Without them these tests are skipped.
 */
@RunWith(AndroidJUnit4::class)
class CertificateLockTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val engine = EngineModule.pdf(instrumentation.targetContext)
    private val cache = instrumentation.targetContext.cacheDir

    private fun fixture(name: String): String {
        val file = File(cache, name)
        instrumentation.context.assets.open("pubsec/$name").use { input -> file.outputStream().use { input.copyTo(it) } }
        return file.path
    }

    private fun identity(name: String): CertificateFile {
        val file = File(instrumentation.targetContext.filesDir, name)
        assumeTrue("$name was not put on the device", file.isFile)
        return CertificateFile(file.path, "Test@123")
    }

    @Test
    fun opensWithARecipientsCertificate(): Unit = runBlocking {
        val modern = identity("modern.p12")
        val legacy = identity("legacy.p12")
        val cases = listOf(
            "rc4_s4.pdf" to modern, "aes128.pdf" to legacy, "aes256.pdf" to modern,
            "aes256_oaep.pdf" to modern, "aes256_mac.pdf" to legacy, "aes256_signed.pdf" to modern,
        )
        for ((name, certificate) in cases) {
            engine.open(fixture(name), certificate = certificate).use { document ->
                assertTrue(name, document.info.certificateLocked)
                assertTrue(name, document.text.page(0).contains("Secret words ALBATROSS"))
                val image = document.render(0, 300)
                assertTrue("$name draws nothing", image.pixels.any { it != -1 })
            }
        }
    }

    @Test
    fun isReadOnlyAndCopiesOnlyWhenAsked(): Unit = runBlocking {
        val path = fixture("aes256.pdf")
        val copy = File(cache, "unprotected.pdf")
        engine.open(path, certificate = identity("modern.p12")).use { document ->
            assertThrows(NotAllowed::class.java) { runBlocking { document.save(ByteArrayOutputStream()) } }
            assertThrows(NotAllowed::class.java) { runBlocking { document.editor.rotate(listOf(0), 90) } }
            // Nothing else may write the content out either.
            val sink = ByteArrayOutputStream()
            assertThrows(NotAllowed::class.java) { runBlocking { document.export.reducedCopy(sink) } }
            assertThrows(NotAllowed::class.java) { runBlocking { document.export.text(sink) } }
            assertThrows(NotAllowed::class.java) { runBlocking { document.export.office(OfficeFormat.Word, sink) } }
            assertTrue(sink.size() == 0)
            copy.outputStream().use { document.saveUnprotectedCopy(it) }
        }
        engine.open(copy.path).use { assertTrue(it.text.page(0).contains("ALBATROSS")) }
    }

    @Test
    fun saysWhyItDoesNotOpen(): Unit = runBlocking {
        val path = fixture("aes256.pdf")
        assertThrows(NeedsCertificate::class.java) { runBlocking { engine.open(path) } }
        val other = identity("other_rc2.p12")
        assertThrows(WrongCertificate::class.java) { runBlocking { engine.open(path, certificate = other) } }
        val wrong = CertificateFile(identity("modern.p12").path, "not the password")
        assertThrows(WrongPassword::class.java) { runBlocking { engine.open(path, certificate = wrong) } }
        val modern = identity("modern.p12")
        assertThrows(UnsupportedLock::class.java) {
            runBlocking { engine.open(fixture("gcm.pdf"), certificate = modern) }
        }
    }
}

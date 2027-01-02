package com.worloncode.papervault.engine

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.worloncode.papervault.core.model.engine.Allowed
import com.worloncode.papervault.core.model.engine.NeedsPassword
import com.worloncode.papervault.core.model.engine.NotAllowed
import com.worloncode.papervault.core.model.engine.PageArea
import com.worloncode.papervault.core.model.engine.PageRect
import com.worloncode.papervault.core.model.engine.PageSize
import com.worloncode.papervault.core.model.engine.PdfDocument
import java.io.File
import java.util.zip.Inflater
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Each change is saved, and the saved file is what gets checked. */
@RunWith(AndroidJUnit4::class)
class PdfEditingTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val engine = EngineModule.pdf(instrumentation.targetContext)
    private val cache = instrumentation.targetContext.cacheDir

    private fun fixture(name: String): String {
        val file = File(cache, name.substringAfterLast('/'))
        instrumentation.context.assets.open(name).use { input -> file.outputStream().use { input.copyTo(it) } }
        return file.path
    }

    private suspend fun PdfDocument.saved(): File {
        val file = File(cache, "saved.pdf")
        file.outputStream().use { save(it) }
        return file
    }

    private suspend fun PdfDocument.numbers() = (0 until pages).map { text.page(it).trim() }

    /** The three-page repair fixture. */
    private suspend fun three() = engine.open(fixture("damaged/noxref.pdf"))

    @Test
    fun pagesMoveTurnAndGo(): Unit = runBlocking {
        three().use { document ->
            document.editor.move(listOf(0), before = 3)
            document.editor.delete(listOf(0))
            document.editor.rotate(listOf(0), 90)
            document.editor.insertBlank(0, PageSize(200f, 300f))
            assertTrue(document.unsaved)
            val file = document.saved()
            assertFalse(document.unsaved)
            engine.open(file.path).use { saved ->
                assertEquals(listOf("", "Repair page 3", "Repair page 1"), saved.numbers())
                assertEquals(PageSize(200f, 300f), saved.size(0))
                assertEquals(PageSize(792f, 612f), saved.size(1))
            }
        }
    }

    @Test
    fun changesAreTakenBack(): Unit = runBlocking {
        three().use { document ->
            assertFalse(document.editor.undo())
            document.editor.delete(listOf(1))
            assertEquals(2, document.pages)
            assertTrue(document.editor.undo())
            assertEquals(3, document.pages)
            assertTrue(document.editor.redo())
            assertEquals(2, document.pages)
        }
    }

    @Test
    fun aPasswordIsSetAndRemoved(): Unit = runBlocking {
        val locked = File(cache, "protected.pdf")
        engine.open(fixture("square.pdf")).use { document ->
            document.security.protect("pass one")
            document.saved().copyTo(locked, overwrite = true)
        }
        assertThrows(NeedsPassword::class.java) { runBlocking { engine.open(locked.path) } }
        val open = engine.open(locked.path, "pass one").use { document ->
            document.security.unprotect()
            document.saved()
        }
        engine.open(open.path).use { assertFalse(it.info.passwordLocked) }
    }

    @Test
    fun redactedTextIsGoneFromTheFile(): Unit = runBlocking {
        val file = engine.open(fixture("square.pdf")).use { document ->
            assertEquals(1, document.redactor.markText(listOf("engine")))
            document.redactor.apply()
            document.saved()
        }
        engine.open(file.path).use { saved ->
            assertFalse(saved.text.page(0).contains("engine"))
            assertTrue(saved.text.page(0).contains("Hello"))
        }
        assertFalse(decoded(file).contains("engine) Tj"))
        assertFalse(decoded(file).contains("Hello engine"))
    }

    @Test
    fun anAreaIsRedacted(): Unit = runBlocking {
        val file = engine.open(fixture("square.pdf")).use { document ->
            document.redactor.mark(0, PageRect(40f, 30f, 180f, 60f))
            document.redactor.apply()
            document.saved()
        }
        engine.open(file.path).use { assertFalse(it.text.page(0).contains("Hello")) }
    }

    @Test
    fun aRestrictedFileSaysNotAllowed(): Unit = runBlocking {
        val locked = File(cache, "restricted.pdf")
        engine.open(fixture("square.pdf")).use { document ->
            document.security.protect("reader", "the owner", Allowed(change = false))
            document.saved().copyTo(locked, overwrite = true)
        }
        engine.open(locked.path, "reader").use { document ->
            assertFalse(document.info.canComment)
            assertThrows(NotAllowed::class.java) { runBlocking { document.editor.rotate(listOf(0), 90) } }
        }
    }

    @Test
    fun aDrawingLargerThanOneTileIsComplete(): Unit = runBlocking {
        engine.open(fixture("square.pdf")).use { document ->
            // At 5000 wide the red square runs from x 1250 and covers rows 3750 to 6250.
            val strip = document.render(0, 5000, PageArea(1300, 0, 10, 6000))
            assertEquals(0xFFFF0000.toInt(), strip.pixels[5000 * 10])
            assertEquals(-1, strip.pixels[3000 * 10])
        }
    }

    /** The file with every Flate stream unpacked, so that nothing hides in one. */
    private fun decoded(file: File): String {
        val raw = file.readBytes().toString(Charsets.ISO_8859_1)
        val unpacked = StringBuilder(raw)
        var from = 0
        while (true) {
            val start = raw.indexOf("stream\n", from).takeIf { it >= 0 } ?: break
            val end = raw.indexOf("endstream", start)
            val inflater = Inflater()
            inflater.setInput(raw.substring(start + 7, end).toByteArray(Charsets.ISO_8859_1))
            runCatching {
                val buffer = ByteArray(65536)
                while (!inflater.finished()) {
                    val n = inflater.inflate(buffer)
                    if (n == 0) break
                    unpacked.append(String(buffer, 0, n, Charsets.ISO_8859_1))
                }
            }
            inflater.end()
            from = end + 9
        }
        return unpacked.toString()
    }
}

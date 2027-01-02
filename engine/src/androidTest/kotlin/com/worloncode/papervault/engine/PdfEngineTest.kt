package com.worloncode.papervault.engine

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.worloncode.papervault.core.model.engine.DamagedFile
import com.worloncode.papervault.core.model.engine.NeedsPassword
import com.worloncode.papervault.core.model.engine.PageArea
import com.worloncode.papervault.core.model.engine.PageSize
import com.worloncode.papervault.core.model.engine.PdfDocument
import com.worloncode.papervault.core.model.engine.NeedsCertificate
import com.worloncode.papervault.core.model.engine.WrongPassword
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PdfEngineTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val engine = EngineModule.pdf(instrumentation.targetContext)

    private fun fixture(name: String): String {
        val file = File(instrumentation.targetContext.cacheDir, name.substringAfterLast('/'))
        instrumentation.context.assets.open(name).use { input -> file.outputStream().use { input.copyTo(it) } }
        return file.path
    }

    /** The page is 200 x 300 with a red square from (50, 50) to (150, 150), measured from below. */
    private suspend fun assertSquare(document: PdfDocument) {
        assertEquals(1, document.pages)
        assertEquals(PageSize(200f, 300f), document.size(0))
        val image = document.render(0, 400)
        assertEquals(400 to 600, image.width to image.height)
        val pixels = image.pixels
        assertEquals(0xFFFF0000.toInt(), pixels[400 * 400 + 200])
        assertEquals(-1, pixels[400 * 100 + 200])
    }

    @Test
    fun rendersAPage(): Unit = runBlocking {
        engine.open(fixture("square.pdf")).use { assertSquare(it) }
    }

    @Test
    fun opensALockedFileWithItsPasswordOnly() {
        val path = fixture("locked.pdf")
        assertThrows(NeedsPassword::class.java) { runBlocking { engine.open(path) } }
        assertThrows(WrongPassword::class.java) { runBlocking { engine.open(path, "wrong") } }
        runBlocking { engine.open(path, "open sesame").use { assertSquare(it) } }
    }

    @Test
    fun drawsOnlyTheAreaAsked(): Unit = runBlocking {
        engine.open(fixture("square.pdf")).use { document ->
            val part = document.render(0, 400, PageArea(200, 400, 10, 20))
            assertEquals(10 * 20, part.pixels.size)
            assertTrue(part.pixels.all { it == 0xFFFF0000.toInt() })
        }
    }

    @Test
    fun readsFindsAndSelectsText(): Unit = runBlocking {
        engine.open(fixture("square.pdf")).use { document ->
            val text = document.text
            assertTrue(text.page(0).contains("Hello engine"))
            val hit = text.find(0, "ENGINE").single()
            assertEquals("engine", text.textOf(hit.range))
            val box = hit.rects.single()
            // The line's baseline is 50 points below the top of the page.
            assertTrue(box.top < 50f && box.bottom >= 49f && box.left > 60f)
            val word = text.wordAt(0, (box.left + box.right) / 2, (box.top + box.bottom) / 2)
            assertEquals(hit.range, word)
            assertTrue(text.paragraphs(0).single().text.startsWith("Hello"))
            assertTrue(text.find(0, "engine", matchCase = true).size == 1)
        }
    }

    @Test
    fun refusesWhatItCannotOpen() {
        val other = File(instrumentation.targetContext.cacheDir, "not.pdf").apply { writeText("not a PDF at all") }
        assertThrows(DamagedFile::class.java) { runBlocking { engine.open(other.path) } }
        assertThrows(NeedsCertificate::class.java) { runBlocking { engine.open(fixture("certificate-locked.pdf")) } }
    }

    @Test
    fun repairsDamagedFiles(): Unit = runBlocking {
        val expected = mapOf<String, Any>(
            "noxref" to 3, "length" to 3, "cut" to 2, "junk" to 3,
            "noheader" to 3, "nopages" to 3, "startxref" to 3,
            // The Flutter app rebuilds this one; the engine cannot (a GitHub issue).
            "nocatalog" to "DamagedFile",
        )
        val found = expected.mapValues { (name, _) ->
            runCatching {
                engine.open(fixture("damaged/$name.pdf")).use { document ->
                    (0 until document.pages).count { document.text.page(it).contains("Repair page ${it + 1}") }
                }
            }.getOrElse { it.javaClass.simpleName }
        }
        assertEquals(expected.toString(), found.toString())
    }

    @Test
    fun savedCopyOpensAgain(): Unit = runBlocking {
        val copy = File(instrumentation.targetContext.cacheDir, "copy.pdf")
        engine.open(fixture("square.pdf")).use { document -> copy.outputStream().use { document.save(it) } }
        engine.open(copy.path).use { assertSquare(it) }
    }

    @Test
    fun aSavedLockedFileStaysLocked(): Unit = runBlocking {
        val copy = File(instrumentation.targetContext.cacheDir, "locked-copy.pdf")
        engine.open(fixture("locked.pdf"), "open sesame").use { document ->
            assertTrue(document.info.passwordLocked)
            copy.outputStream().use { document.save(it) }
        }
        assertThrows(NeedsPassword::class.java) { runBlocking { engine.open(copy.path) } }
        engine.open(copy.path, "open sesame").use { assertSquare(it) }
    }
}

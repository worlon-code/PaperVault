package com.worloncode.papervault.engine

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.worloncode.papervault.core.model.engine.NeedsPassword
import com.worloncode.papervault.core.model.engine.PageSize
import com.worloncode.papervault.core.model.engine.PdfDocument
import com.worloncode.papervault.core.model.engine.WrongPassword
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PdfEngineTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val engine = EngineModule.pdf(instrumentation.targetContext)

    private fun fixture(name: String): String {
        val file = File(instrumentation.targetContext.cacheDir, name)
        instrumentation.context.assets.open(name).use { input -> file.outputStream().use { input.copyTo(it) } }
        return file.path
    }

    /** The page is 200 x 300 with a red square from (50, 50) to (150, 150), measured from below. */
    private suspend fun assertSquare(document: PdfDocument) {
        assertEquals(1, document.pages)
        assertEquals(PageSize(200f, 300f), document.size(0))
        val pixels = document.render(0, 400)
        assertEquals(400 * 600, pixels.size)
        assertEquals(0xFFFF0000.toInt(), pixels[400 * 400 + 200])
        assertEquals(-1, pixels[400 * 100 + 200])
    }

    @Test
    fun rendersAPage() = runBlocking {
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
    fun savedCopyOpensAgain() = runBlocking {
        val copy = File(instrumentation.targetContext.cacheDir, "copy.pdf")
        engine.open(fixture("square.pdf")).use { document -> copy.outputStream().use { document.save(it) } }
        engine.open(copy.path).use { assertSquare(it) }
    }
}

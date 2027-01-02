package com.worloncode.papervault.engine

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.worloncode.papervault.core.model.engine.MarkupStyle
import com.worloncode.papervault.core.model.engine.NotAllowed
import com.worloncode.papervault.core.model.engine.PageNumbers
import com.worloncode.papervault.core.model.engine.PagePoint
import com.worloncode.papervault.core.model.engine.PageRect
import com.worloncode.papervault.core.model.engine.PageSize
import com.worloncode.papervault.core.model.engine.PdfDocument
import com.worloncode.papervault.core.model.engine.PdfInput
import com.worloncode.papervault.core.model.engine.RecognizedWord
import com.worloncode.papervault.core.model.engine.Watermark
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Each change is saved, and the saved file is what gets checked. */
@RunWith(AndroidJUnit4::class)
class PdfContentTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val engine = EngineModule.pdf(instrumentation.targetContext)
    private val cache = instrumentation.targetContext.cacheDir

    private fun fixture(name: String): String {
        val file = File(cache, name.substringAfterLast('/'))
        instrumentation.context.assets.open(name).use { input -> file.outputStream().use { input.copyTo(it) } }
        return file.path
    }

    private suspend fun PdfDocument.reopened(): PdfDocument {
        val file = File(cache, "content.pdf")
        file.outputStream().use { save(it) }
        return engine.open(file.path)
    }

    private fun picture(color: Int): String {
        val file = File(cache, "picture-$color.png")
        val bitmap = Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file.path
    }

    private suspend fun PdfDocument.pixel(x: Int, y: Int): Int = render(0, 200).let { it.pixels[y * it.width + x] }

    @Test
    fun marksAreAddedAndRemoved(): Unit = runBlocking {
        engine.open(fixture("square.pdf")).use { document ->
            val line = document.text.find(0, "Hello engine").single().rects
            document.marks.markText(0, line, MarkupStyle.Highlight, 0xFFFF00)
            document.marks.draw(0, listOf(listOf(PagePoint(10f, 270f), PagePoint(190f, 270f))), 0x0000FF, 4f)
            document.marks.note(0, PagePoint(150f, 20f), "a note")
            document.reopened().use { saved ->
                // The list is not in the order they were made.
                val made = saved.comments().associateBy { it.type }
                assertEquals(setOf("Highlight", "Ink", "Text"), made.keys)
                assertEquals("a note", made.getValue("Text").contents)
                assertEquals(0xFF0000FF.toInt(), saved.pixel(100, 270))
                saved.marks.removeComment(0, made.getValue("Ink").index)
                assertEquals(setOf("Highlight", "Text"), saved.comments().map { it.type }.toSet())
            }
        }
    }

    @Test
    fun textAndPicturesArePutOnThePageAndChanged(): Unit = runBlocking {
        engine.open(fixture("square.pdf")).use { document ->
            document.marks.write(0, PageRect(20f, 270f, 180f, 295f), "Signed today")
            document.marks.picture(0, PageRect(0f, 0f, 20f, 20f), picture(0xFF00FF00.toInt()))
            document.reopened().use { saved ->
                assertTrue(saved.text.page(0).contains("Signed today"))
                assertEquals(0xFF00FF00.toInt(), saved.pixel(10, 10))
                val added = saved.content.pictures(0).single()
                saved.content.movePicture(0, added.index, PageRect(170f, 0f, 190f, 20f))
                assertEquals(0xFF00FF00.toInt(), saved.pixel(180, 10))
                assertEquals(-1, saved.pixel(10, 10))
                saved.content.replacePicture(0, added.index, picture(0xFF0000FF.toInt()))
                assertEquals(0xFF0000FF.toInt(), saved.pixel(180, 10))
                saved.content.removePicture(0, added.index)
                assertEquals(-1, saved.pixel(180, 10))
            }
        }
    }

    @Test
    fun aParagraphIsRewritten(): Unit = runBlocking {
        engine.open(fixture("square.pdf")).use { document ->
            val block = document.content.blocks(0).single { "Hello" in it.text }
            document.content.setParagraph(0, block.index, "Goodbye engine")
            document.reopened().use { saved ->
                assertTrue(saved.text.page(0).contains("Goodbye engine"))
                assertTrue(!saved.text.page(0).contains("Hello"))
            }
        }
    }

    @Test
    fun aWatermarkAndPageNumbersAreAdded(): Unit = runBlocking {
        engine.open(fixture("damaged/noxref.pdf")).use { document ->
            document.marks.watermark(Watermark("DRAFT"))
            document.marks.pageNumbers(PageNumbers("Page <<1>> of <<n>>"))
            document.reopened().use { saved ->
                for (page in 0 until 3) {
                    val text = saved.text.page(page)
                    assertTrue(text, "DRAFT" in text && "Page ${page + 1} of 3" in text)
                }
            }
        }
    }

    @Test
    fun linksAreAddedAndRemoved(): Unit = runBlocking {
        engine.open(fixture("damaged/noxref.pdf")).use { document ->
            document.links.addWeb(0, PageRect(10f, 10f, 100f, 30f), "https://example.org/")
            document.links.addJump(0, PageRect(10f, 40f, 100f, 60f), 2)
            document.reopened().use { saved ->
                val links = saved.links(0)
                assertEquals(listOf("https://example.org/", null), links.map { it.uri })
                assertEquals(2, links[1].page)
                saved.links.removeLink(0, 0)
                assertEquals(2, saved.links(0).single().page)
            }
        }
    }

    @Test
    fun pagesAreCroppedExtractedAndCombined(): Unit = runBlocking {
        val part = File(cache, "part.pdf")
        val whole = File(cache, "whole.pdf")
        engine.open(fixture("damaged/noxref.pdf")).use { document ->
            part.outputStream().use { document.editor.extract(listOf(2, 0), it) }
            assertEquals(3, document.pages)
            document.editor.crop(listOf(0), left = 12f, top = 20f, right = 100f, bottom = 72f)
            document.reopened().use { assertEquals(PageSize(500f, 700f), it.size(0)) }
        }
        engine.open(part.path).use { assertEquals(2, it.pages) }
        val inputs = listOf(PdfInput(part.path), PdfInput(fixture("square.pdf")))
        whole.outputStream().use { engine.combine(inputs, it) }
        engine.open(whole.path).use { combined ->
            assertEquals(3, combined.pages)
            assertTrue(combined.text.page(2).contains("Hello engine"))
        }
    }

    @Test
    fun aLockedFileIsOnlyCopiedUnlockedWhenAsked(): Unit = runBlocking {
        val locked = fixture("locked.pdf")
        val out = File(cache, "unlocked-copy.pdf")
        val inputs = listOf(PdfInput(locked, "open sesame"), PdfInput(fixture("square.pdf")))
        assertThrows(NotAllowed::class.java) { runBlocking { out.outputStream().use { engine.combine(inputs, it) } } }
        out.outputStream().use { engine.combine(inputs, it, allowUnlocked = true) }
        engine.open(out.path).use { assertEquals(2, it.pages) }
        engine.open(locked, "open sesame").use { document ->
            assertThrows(NotAllowed::class.java) {
                runBlocking { out.outputStream().use { document.editor.extract(listOf(0), it) } }
            }
        }
    }

    @Test
    fun aScannedPageBecomesSearchable(): Unit = runBlocking {
        engine.open(fixture("square.pdf")).use { document ->
            document.editor.insertBlank(1, PageSize(200f, 300f))
            var seen = 0
            val added = document.addTextLayer { page ->
                seen++
                listOf(RecognizedWord("findable", page.width / 4, page.height / 4, page.width / 2, page.height / 3))
            }
            assertEquals(1 to 1, seen to added)
            document.reopened().use { assertEquals(1, it.text.find(1, "findable").size) }
        }
    }
}

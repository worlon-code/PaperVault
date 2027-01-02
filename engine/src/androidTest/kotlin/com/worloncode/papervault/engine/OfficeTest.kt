package com.worloncode.papervault.engine

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.worloncode.papervault.core.model.engine.CellFormat
import com.worloncode.papervault.core.model.engine.CellRange
import com.worloncode.papervault.core.model.engine.CharStyle
import com.worloncode.papervault.core.model.engine.NotAllowed
import com.worloncode.papervault.core.model.engine.OfficeDocument
import com.worloncode.papervault.core.model.engine.OfficeFormat
import com.worloncode.papervault.core.model.engine.Slides
import com.worloncode.papervault.core.model.engine.WordDocument
import com.worloncode.papervault.core.model.engine.Workbook
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** sample.docx and sample.xlsx are written by make_fixtures.py, not by the engine. */
@RunWith(AndroidJUnit4::class)
class OfficeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val office = EngineModule.office(instrumentation.targetContext)
    private val cache = instrumentation.targetContext.cacheDir

    private fun fixture(name: String): String {
        val file = File(cache, name)
        instrumentation.context.assets.open(name).use { input -> file.outputStream().use { input.copyTo(it) } }
        return file.path
    }

    private suspend fun OfficeDocument.saved(extension: String): File {
        val file = File(cache, "saved.$extension")
        file.outputStream().use { save(it, extension) }
        return file
    }

    private fun parts(file: File): Map<String, ByteArray> = ZipInputStream(file.inputStream()).use { input ->
        generateSequence { input.nextEntry }.associate { it.name to input.readBytes() }
    }

    private suspend fun assertPdf(document: OfficeDocument) {
        val out = ByteArrayOutputStream()
        document.exportPdf(out)
        assertTrue(out.toByteArray().decodeToString(0, 5) == "%PDF-")
    }

    @Test
    fun aWordFileIsReadChangedAndSaved(): Unit = runBlocking {
        val word = office.open(fixture("sample.docx")) as WordDocument
        word.use {
            assertEquals(listOf("docx"), word.savesAs)
            assertTrue(word.text.page(0).contains("The first paragraph"))
            assertEquals(6, word.words())
            assertTrue(word.render(0, 300).pixels.any { it != -1 })
            assertEquals("Heading", word.outline().single().title)
            assertEquals(1, word.replaceAll("first", "edited"))
            assertTrue(word.unsaved)
            word.selectAll()
            word.toggle(CharStyle.Italic)
            assertEquals(true, word.style().italic)
            val file = word.saved("docx")
            // A part the engine does not edit is kept.
            val kept = parts(file)
            assertTrue(
                kept.keys.sorted().toString(),
                kept.values.any { "not to be touched" in it.decodeToString() },
            )
            (office.open(file.path) as WordDocument).use { again ->
                assertTrue(again.text.page(0).contains("The edited paragraph"))
            }
            assertPdf(word)
        }
    }

    @Test
    fun aWordFileCanBeTypedIn(): Unit = runBlocking {
        (office.open(fixture("sample.docx")) as WordDocument).use { word ->
            val hit = word.text.find(0, "paragraph").single().rects.single()
            word.tap(0, hit.right, (hit.top + hit.bottom) / 2)
            word.type(" typed")
            assertTrue(word.text.page(0).contains("paragraph typed"))
            word.undo()
            assertTrue(!word.text.page(0).contains("typed"))
        }
    }

    @Test
    fun aSpreadsheetIsReadChangedAndSaved(): Unit = runBlocking {
        val book = office.open(fixture("sample.xlsx")) as Workbook
        book.use {
            assertEquals("Data", book.sheets().single().name)
            val all = CellRange(0, 0, 9, 3)
            assertEquals(setOf("Item", "Price", "Tea", "40", "Rice", "60"), book.cells(0, all).map { it.text }.toSet())
            book.set(0, 3, 1, "=SUM(B2:B3)")
            assertEquals("=SUM(B2:B3)", book.input(0, 3, 1))
            assertEquals("100", book.cells(0, CellRange(3, 1)).single().text)
            book.format(0, CellRange(0, 0, 0, 1), CellFormat.Bold(true))
            book.insertRows(0, CellRange(1, 0))
            assertEquals("Tea", book.cells(0, CellRange(2, 0)).single().text)
            book.addSheet("More")
            book.renameSheet(1, "Other")
            val file = book.saved("xlsx")
            (office.open(file.path) as Workbook).use { again ->
                assertEquals(listOf("Data", "Other"), again.sheets().map { it.name })
                assertTrue(again.cells(0, CellRange(0, 0)).single().bold)
                assertEquals("100", again.cells(0, CellRange(4, 1)).single().text)
                again.deleteSheet(1)
                assertEquals(1, again.sheets().size)
            }
            val csv = ByteArrayOutputStream().also { book.exportCsv(0, it) }
            assertTrue(csv.toString().contains("Rice,60"))
            assertPdf(book)
        }
    }

    @Test
    fun slidesAreViewedNotEdited(): Unit = runBlocking {
        // The slides come from the engine's own export of a PDF.
        val file = File(cache, "sample.pptx")
        EngineModule.pdf(instrumentation.targetContext).open(fixture("square.pdf")).use { pdf ->
            file.outputStream().use { pdf.export.office(OfficeFormat.PowerPoint, it) }
        }
        (office.open(file.path) as Slides).use { slides ->
            assertEquals(1, slides.slides)
            assertTrue(slides.text.page(0).contains("Hello engine"))
            assertTrue(slides.render(0, 300).pixels.any { it != -1 })
            assertTrue(slides.savesAs.isEmpty())
            assertThrows(NotAllowed::class.java) { runBlocking { slides.save(ByteArrayOutputStream(), "pptx") } }
            assertPdf(slides)
        }
    }
}

package com.worloncode.papervault.core.model

import com.worloncode.papervault.core.model.engine.MarkupStyle
import com.worloncode.papervault.core.model.engine.NotAllowed
import com.worloncode.papervault.core.model.engine.PageRect
import com.worloncode.papervault.core.model.engine.PdfInput
import com.worloncode.papervault.core.model.engine.RecognizedWord
import com.worloncode.papervault.core.model.fake.FakePdfEngine
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EngineContentTest {
    @Test
    fun marksAndLinksAreListedAndRemoved() = runTest {
        val document = FakePdfEngine(listOf("text")).open("/a.pdf")
        document.marks.markText(0, listOf(PageRect(0f, 0f, 9f, 9f)), MarkupStyle.Highlight)
        document.links.addWeb(0, PageRect(0f, 0f, 9f, 9f), "https://example.org")
        assertEquals("Highlight", document.comments().single().type)
        document.marks.removeComment(0, 0)
        document.links.removeLink(0, document.links(0).single().index)
        assertEquals(0, document.comments().size + document.links(0).size)
    }

    @Test
    fun aLockedFileIsNotCopiedUnlockedWithoutBeingAsked() {
        val engine = FakePdfEngine(passwords = mapOf("/a.pdf" to "secret"))
        val out = ByteArrayOutputStream()
        assertThrows(NotAllowed::class.java) { runTest { engine.combine(listOf(PdfInput("/a.pdf", "secret")), out) } }
        runTest { engine.combine(listOf(PdfInput("/a.pdf", "secret")), out, allowUnlocked = true) }
    }

    @Test
    fun pagesWithoutTextGainWhatIsRecognized() = runTest {
        val document = FakePdfEngine(listOf("typed", "")).open("/a.pdf")
        assertEquals(1, document.addTextLayer { listOf(RecognizedWord("scanned", 0, 0, 9, 9)) })
        assertEquals("scanned", document.text.page(1))
    }
}

package com.worloncode.papervault.engine

import com.worloncode.papervault.engine.core.DocumentKind
import org.junit.Assert.assertEquals
import org.junit.Test

class SaveFormatsTest {
    private fun word(name: String, locked: Boolean = false) = savesAs(DocumentKind.WORD, name, locked)
    private fun sheets(name: String, locked: Boolean = false) = savesAs(DocumentKind.SHEETS, name, locked)

    @Test
    fun aFileIsSavedAsItsOwnKind() {
        assertEquals(listOf("docx"), word("a.DOCX"))
        assertEquals(listOf("docx"), word("a.doc"))
        assertEquals(listOf("rtf"), word("a.rtf"))
        assertEquals(listOf("xlsx"), sheets("a.xls"))
        assertEquals(listOf("csv"), sheets("a.csv"))
    }

    @Test
    fun nothingThatWouldDropAPasswordOrFormulasIsOffered() {
        assertEquals(listOf("docx"), word("a.rtf", locked = true))
        assertEquals(listOf("odt"), word("a.odt", locked = true))
        assertEquals(emptyList<String>(), sheets("a.xlsx", locked = true))
        assertEquals(emptyList<String>(), sheets("a.xlsb"))
        assertEquals(emptyList<String>(), savesAs(DocumentKind.SLIDES, "a.pptx", false))
    }
}

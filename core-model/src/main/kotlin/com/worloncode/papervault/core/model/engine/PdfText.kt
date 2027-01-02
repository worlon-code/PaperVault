package com.worloncode.papervault.core.model.engine

/** Characters [start] until [end] of a page's text, counted as glyphs. */
data class TextRange(val page: Int, val start: Int, val end: Int)

/** A search result: its range, one rectangle per line it covers, and the line around it. */
data class TextHit(val range: TextRange, val rects: List<PageRect>, val context: String)

/** A paragraph as read aloud speaks it. [glyphOfChar] finds the word being spoken on the page. */
data class Paragraph(val text: String, val range: TextRange, val glyphOfChar: List<Int>)

/** The text of an open document. */
interface PdfText {
    suspend fun page(page: Int): String

    suspend fun find(page: Int, query: String, matchCase: Boolean = false, wholeWords: Boolean = false): List<TextHit>

    /** The word at a place, or within [slop] points of it. */
    suspend fun wordAt(page: Int, x: Float, y: Float, slop: Float = 0f): TextRange?

    /** The glyph closest to a place, for dragging a selection; null on a page with no text. */
    suspend fun nearestGlyph(page: Int, x: Float, y: Float): Int?

    suspend fun glyphs(page: Int): Int

    /** What to highlight for [range]. */
    suspend fun rects(range: TextRange): List<PageRect>

    suspend fun textOf(range: TextRange): String

    suspend fun paragraphs(page: Int): List<Paragraph>
}

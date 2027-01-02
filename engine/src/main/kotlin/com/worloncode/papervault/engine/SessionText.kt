package com.worloncode.papervault.engine

import com.worloncode.papervault.core.model.engine.PageRect
import com.worloncode.papervault.core.model.engine.Paragraph
import com.worloncode.papervault.core.model.engine.PdfText
import com.worloncode.papervault.core.model.engine.TextHit
import com.worloncode.papervault.core.model.engine.TextRange
import com.worloncode.papervault.engine.core.MobileSession
import com.worloncode.papervault.engine.core.TextRange as CoreRange

internal fun pageRect(r: List<Float>) = PageRect(r[0], r[1], r[2], r[3])

/** Runs [block] for one page of an open document, off the main thread and while it is open. */
internal interface OnPage {
    suspend operator fun <T> invoke(page: Int, block: (UInt) -> T): T
}

/** The text of an open document: PDF pages, Word pages and slides alike. */
internal class SessionText(private val session: MobileSession, private val id: ULong, private val onPage: OnPage) : PdfText {
    override suspend fun page(page: Int): String = onPage(page) { session.pagePlainText(id, it) }

    override suspend fun find(page: Int, query: String, matchCase: Boolean, wholeWords: Boolean): List<TextHit> =
        onPage(page) { p ->
            session.findInPage(id, p, query, matchCase, wholeWords).map { hit ->
                TextHit(range(hit.range), hit.rects.chunked(4).map(::pageRect), hit.context)
            }
        }

    override suspend fun wordAt(page: Int, x: Float, y: Float, slop: Float): TextRange? =
        onPage(page) { p -> session.wordAt(id, p, x, y, slop)?.let(::range) }

    override suspend fun nearestGlyph(page: Int, x: Float, y: Float): Int? =
        onPage(page) { session.nearestGlyph(id, it, x, y)?.toInt() }

    override suspend fun glyphs(page: Int): Int = onPage(page) { session.glyphCount(id, it).toInt() }

    override suspend fun rects(range: TextRange): List<PageRect> =
        onPage(range.page) { session.textRects(id, core(range)).chunked(4).map(::pageRect) }

    override suspend fun textOf(range: TextRange): String = onPage(range.page) { session.textOf(id, core(range)) }

    override suspend fun paragraphs(page: Int): List<Paragraph> = onPage(page) { p ->
        session.readingBlocks(id, p).map { block ->
            Paragraph(block.text, range(block.range), block.glyphOfChar.map { it.toInt() })
        }
    }

    private fun range(r: CoreRange) = TextRange(r.page.toInt(), r.start.toInt(), r.end.toInt())

    private fun core(r: TextRange) = CoreRange(r.page.toUInt(), r.start.toUInt(), r.end.toUInt())
}

package com.worloncode.papervault.core.model.fake

import com.worloncode.papervault.core.model.engine.*
import java.io.File
import java.io.OutputStream

/**
 * A stand-in for the engine: every file has the pages of [texts], one line each. [passwords] maps
 * a file's path to the password that opens it. Glyphs are characters, 6 points wide, in one line.
 */
class FakePdfEngine(
    private val texts: List<String> = listOf("First page of a sample", "Second page"),
    private val passwords: Map<String, String> = emptyMap(),
) : PdfEngine {
    override suspend fun open(path: String, password: String?, certificate: CertificateFile?): PdfDocument {
        val needed = passwords[path]
        if (needed != null) {
            if (password == null) throw NeedsPassword()
            if (password != needed) throw WrongPassword()
        }
        return FakePdfDocument(File(path).name, texts, needed != null)
    }
}

private class FakePdfDocument(name: String, private val texts: List<String>, locked: Boolean) : PdfDocument, PdfText {
    override val info = PdfInfo(name, passwordLocked = locked)
    override val pages = texts.size
    override val text: PdfText = this

    override fun size(page: Int): PageSize {
        texts[page]
        return PageSize(595f, 842f)
    }

    override suspend fun render(page: Int, width: Int, area: PageArea?): PageImage {
        val height = (width * size(page).height / size(page).width).toInt()
        val part = area ?: PageArea(0, 0, width, height)
        return PageImage(part.width, part.height, IntArray(part.width * part.height) { -1 })
    }

    override suspend fun outline() = texts.indices.map { OutlineEntry("Page ${it + 1}", 0, it) }
    override suspend fun links(page: Int) = emptyList<PageLink>()
    override suspend fun comments() = emptyList<PdfComment>()
    override suspend fun attachments() = emptyList<PdfAttachment>()
    override suspend fun saveAttachment(index: Int, to: OutputStream) = throw IndexOutOfBoundsException("No attachments")
    override suspend fun save(to: OutputStream) = to.write("%PDF-1.7 fake\n%%EOF\n".toByteArray())
    override suspend fun saveUnprotectedCopy(to: OutputStream) = throw NotAllowed()
    override fun close() = Unit

    private fun rect(start: Int, end: Int) = PageRect(36f + start * 6f, 36f, 36f + end * 6f, 48f)

    override suspend fun page(page: Int) = texts[page]

    override suspend fun find(page: Int, query: String, matchCase: Boolean, wholeWords: Boolean): List<TextHit> {
        if (query.isEmpty()) return emptyList()
        val line = texts[page]
        val pattern = Regex.escape(query).let { if (wholeWords) "\\b$it\\b" else it }
        val options = if (matchCase) emptySet() else setOf(RegexOption.IGNORE_CASE)
        return Regex(pattern, options).findAll(line).map {
            val end = it.range.last + 1
            TextHit(TextRange(page, it.range.first, end), listOf(rect(it.range.first, end)), line)
        }.toList()
    }

    override suspend fun wordAt(page: Int, x: Float, y: Float, slop: Float): TextRange? {
        if (y < 36f - slop || y > 48f + slop) return null
        val at = ((x - 36f) / 6f).toInt()
        val word = Regex("\\S+").findAll(texts[page]).firstOrNull { at in it.range } ?: return null
        return TextRange(page, word.range.first, word.range.last + 1)
    }

    override suspend fun nearestGlyph(page: Int, x: Float, y: Float): Int? =
        texts[page].takeIf { it.isNotEmpty() }?.let { ((x - 36f) / 6f).toInt().coerceIn(0, it.length - 1) }

    override suspend fun glyphs(page: Int) = texts[page].length

    override suspend fun rects(range: TextRange) =
        if (range.end > range.start) listOf(rect(range.start, range.end)) else emptyList()

    override suspend fun textOf(range: TextRange) = texts[range.page].substring(range.start, range.end)

    override suspend fun paragraphs(page: Int) = texts[page].takeIf { it.isNotEmpty() }?.let {
        listOf(Paragraph(it, TextRange(page, 0, it.length), it.indices.toList()))
    }.orEmpty()
}

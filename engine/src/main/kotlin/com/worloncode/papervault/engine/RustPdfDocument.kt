package com.worloncode.papervault.engine

import com.worloncode.papervault.core.model.engine.EngineFailed
import com.worloncode.papervault.core.model.engine.NotAllowed
import com.worloncode.papervault.core.model.engine.OutlineEntry
import com.worloncode.papervault.core.model.engine.PageArea
import com.worloncode.papervault.core.model.engine.PageImage
import com.worloncode.papervault.core.model.engine.PageLink
import com.worloncode.papervault.core.model.engine.PageRect
import com.worloncode.papervault.core.model.engine.PageSize
import com.worloncode.papervault.core.model.engine.Paragraph
import com.worloncode.papervault.core.model.engine.PdfAttachment
import com.worloncode.papervault.core.model.engine.PdfComment
import com.worloncode.papervault.core.model.engine.PdfDocument
import com.worloncode.papervault.core.model.engine.PdfInfo
import com.worloncode.papervault.core.model.engine.PdfText
import com.worloncode.papervault.core.model.engine.TextHit
import com.worloncode.papervault.core.model.engine.TextRange
import com.worloncode.papervault.engine.core.DocumentInfo
import com.worloncode.papervault.engine.core.MobileException
import com.worloncode.papervault.engine.core.MobileSession
import com.worloncode.papervault.engine.core.TileRect
import java.io.File
import java.io.OutputStream
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import com.worloncode.papervault.engine.core.TextRange as CoreRange

/** The largest drawing asked for at once, in pixels: 64 MB. */
private const val MAX_PIXELS = 16L * 1024 * 1024

internal class RustPdfDocument(
    private val session: MobileSession,
    private val opened: DocumentInfo,
    private val scratch: File,
    private val commands: CoroutineDispatcher,
    private val renders: CoroutineDispatcher,
    private val closing: CoroutineScope,
) : PdfDocument, PdfText {
    private val id = opened.id

    // Calls hold it shared; closing takes it alone, so it waits for the calls in progress.
    private val inUse = ReentrantReadWriteLock()

    @Volatile private var closed = false

    override val info = PdfInfo(
        name = opened.name,
        title = opened.title,
        author = opened.author,
        signed = opened.signed,
        passwordLocked = opened.encrypted,
        readOnlyReason = opened.readOnlyReason,
        canPrint = opened.allowsPrinting,
        canCopy = opened.allowsCopying,
        canComment = opened.allowsAnnotation,
        canFillForms = opened.allowsFormFilling,
        fields = opened.fields.toInt(),
    )

    override val pages: Int = opened.pages.size
    override val text: PdfText get() = this

    override fun size(page: Int): PageSize = opened.pages[page].let { PageSize(it.width, it.height) }

    private suspend fun <T> call(dispatcher: CoroutineDispatcher, block: () -> T): T = withContext(dispatcher) {
        inUse.read {
            check(!closed) { "The document is closed" }
            try {
                block()
            } catch (e: MobileException) {
                throw EngineFailed(e.message ?: "The engine failed", e)
            }
        }
    }

    private suspend fun <T> onPage(page: Int, block: (UInt) -> T): T {
        size(page) // an IndexOutOfBoundsException for a page that is not there
        return call(renders) { block(page.toUInt()) }
    }

    override suspend fun render(page: Int, width: Int, area: PageArea?): PageImage {
        val size = size(page)
        require(width in 1..16384) { "width must be from 1 to 16384" }
        val scale = width / size.width
        val part = area ?: PageArea(0, 0, width, (size.height * scale).roundToInt().coerceAtLeast(1))
        require(part.x >= 0 && part.y >= 0 && part.width > 0 && part.height > 0) { "empty area" }
        require(part.width.toLong() * part.height <= MAX_PIXELS) { "area too large: draw it in parts" }
        return onPage(page) {
            val tile = TileRect(part.x.toUInt(), part.y.toUInt(), part.width.toUInt(), part.height.toUInt())
            val image = session.renderPage(id, it, scale, tile)
            val pixels = toArgb(image.rgba, image.width.toInt(), image.height.toInt(), part.width, part.height)
            PageImage(part.width, part.height, pixels)
        }
    }

    override suspend fun outline(): List<OutlineEntry> = call(commands) {
        session.outline(id).map { OutlineEntry(it.title, it.level.toInt(), it.page?.toInt()) }
    }

    override suspend fun links(page: Int): List<PageLink> = onPage(page) { p ->
        session.links(id, p).map { PageLink(pageRect(it.rect), it.uri, it.page?.toInt(), it.top) }
    }

    override suspend fun comments(): List<PdfComment> = call(commands) {
        session.comments(id).map {
            PdfComment(
                page = it.page.toInt(),
                index = it.index.toInt(),
                type = it.subtype,
                rect = pageRect(it.rect),
                author = it.author,
                contents = it.contents,
                modified = it.modified,
                color = it.color?.toInt(),
                name = it.name,
                replyTo = it.replyTo,
            )
        }
    }

    override suspend fun attachments(): List<PdfAttachment> = call(commands) {
        session.attachments(id).map { PdfAttachment(it.name, it.description, it.size?.toLong()) }
    }

    override suspend fun saveAttachment(index: Int, to: OutputStream) = call(commands) {
        if (index !in session.attachments(id).indices) throw IndexOutOfBoundsException("No attachment $index")
        throughFile(to) { session.saveAttachment(id, index.toUInt(), it.path) }
    }

    override suspend fun save(to: OutputStream) = call(commands) {
        val args = JSONObject().put("doc", id.toLong())
        // Saving to a new path rewrites the file, which would break its signatures.
        if (opened.signed) args.put("full", false)
        throughFile(to) { session.execute("doc_save", args.put("path", it.path).toString()) }
    }

    override suspend fun saveUnprotectedCopy(to: OutputStream): Unit = throw NotAllowed()

    /** The engine writes only to paths: give it one in [scratch] and copy the result. */
    private fun throughFile(to: OutputStream, write: (File) -> Unit) {
        scratch.mkdirs()
        val file = File.createTempFile("out", ".tmp", scratch)
        try {
            // The engine writes a new file itself, so it must not exist.
            file.delete()
            write(file)
            file.inputStream().use { it.copyTo(to) }
            to.flush()
        } finally {
            file.delete()
        }
    }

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

    override fun close() {
        closing.launch {
            inUse.write {
                if (!closed) {
                    closed = true
                    session.close(id, true)
                }
            }
        }
    }

    private fun range(r: CoreRange) = TextRange(r.page.toInt(), r.start.toInt(), r.end.toInt())

    private fun core(r: TextRange) = CoreRange(r.page.toUInt(), r.start.toUInt(), r.end.toUInt())

    private fun pageRect(r: List<Float>) = PageRect(r[0], r[1], r[2], r[3])
}

/** The engine's RGBA rows as [width] x [height] ARGB pixels, white where the image is smaller. */
internal fun toArgb(rgba: ByteArray, imageWidth: Int, imageHeight: Int, width: Int, height: Int): IntArray {
    val out = IntArray(width * height) { -1 }
    for (y in 0 until minOf(height, imageHeight)) {
        for (x in 0 until minOf(width, imageWidth)) {
            val i = (y * imageWidth + x) * 4
            out[y * width + x] = (rgba[i + 3].toInt() and 0xFF shl 24) or
                (rgba[i].toInt() and 0xFF shl 16) or
                (rgba[i + 1].toInt() and 0xFF shl 8) or
                (rgba[i + 2].toInt() and 0xFF)
        }
    }
    return out
}

package com.worloncode.papervault.core.model.engine

// Adding to pages and changing what is on them. As for the rest of editing: places are points from
// the top left of the shown page, pages are counted from 0, colours are 0xRRGGBB, changes stay in
// memory until saved, and [NotAllowed] is thrown where the file does not permit one.

data class PagePoint(val x: Float, val y: Float)

enum class MarkupStyle { Highlight, Underline, StrikeOut }

data class Watermark(
    val text: String,
    val color: Int = 0x808080,
    /** 0 is invisible, 1 solid. */
    val opacity: Float = 0.3f,
    /** Degrees counter-clockwise. */
    val rotation: Float = 45f,
    /** Null fits the text to the page. */
    val size: Float? = null,
    val behind: Boolean = false,
)

data class PageNumbers(
    /** `<<1>>` is the page's number, `<<n>>` the page count: "Page <<1>> of <<n>>". */
    val format: String = "<<1>>",
    val top: Boolean = false,
    val align: TextAlign = TextAlign.Center,
    val start: Int = 1,
    val size: Float = 10f,
)

/** Comments, drawings and things put on a page. Indexes move with every change: list again. */
interface PdfMarks {
    /** Highlights, underlines or strikes the lines [areas] cover (a selection's rectangles). */
    suspend fun markText(page: Int, areas: List<PageRect>, style: MarkupStyle, color: Int? = null)

    /** A freehand drawing; each stroke is a line through its points. */
    suspend fun draw(page: Int, strokes: List<List<PagePoint>>, color: Int = 0, width: Float = 2f)

    /** A sticky note. */
    suspend fun note(page: Int, at: PagePoint, text: String)

    /** Writes [text] into the page itself, inside [area]: a date, a tick, a typed line. */
    suspend fun write(page: Int, area: PageRect, text: String, size: Float = 12f, color: Int = 0)

    /** Puts a PNG or JPEG file onto the page. */
    suspend fun picture(page: Int, area: PageRect, path: String)

    /** Removes a comment, by [PdfComment.index] on its page. */
    suspend fun removeComment(page: Int, index: Int)

    suspend fun watermark(watermark: Watermark, pages: List<Int>? = null)

    suspend fun pageNumbers(numbers: PageNumbers, pages: List<Int>? = null)
}

/** A paragraph of a page's own text. */
data class TextBlock(val index: Int, val text: String, val rect: PageRect)

/** A picture that is part of a page. */
data class PagePicture(val index: Int, val rect: PageRect)

/** Changing the text and pictures a page already has. */
interface PdfContent {
    suspend fun blocks(page: Int): List<TextBlock>

    /** Replaces a paragraph's text; it is laid out again in its own font where that has the letters. */
    suspend fun setParagraph(page: Int, index: Int, text: String)

    suspend fun pictures(page: Int): List<PagePicture>

    suspend fun movePicture(page: Int, index: Int, to: PageRect)

    suspend fun replacePicture(page: Int, index: Int, path: String)

    suspend fun removePicture(page: Int, index: Int)
}

/** Links of a page; [PdfDocument.links] lists them, and [removeLink] takes a [PageLink.index]. */
interface PdfLinks {
    suspend fun addWeb(page: Int, area: PageRect, address: String)

    suspend fun addJump(page: Int, area: PageRect, toPage: Int)

    suspend fun removeLink(page: Int, index: Int)
}

/** A word found in a picture of a page, in that picture's pixels. */
data class RecognizedWord(val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int)

fun interface TextRecognizer {
    /** Called for one page at a time, away from the main thread. */
    fun words(page: PageImage): List<RecognizedWord>
}

/** One file to put into a combined PDF. */
class PdfInput(val path: String, val password: String? = null, val pages: List<Int>? = null)

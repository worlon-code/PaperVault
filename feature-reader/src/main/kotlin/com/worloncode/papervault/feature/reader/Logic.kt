package com.worloncode.papervault.feature.reader

import com.worloncode.papervault.core.model.ReadingPlace
import com.worloncode.papervault.core.model.engine.PageSize
import java.net.URLDecoder
import java.net.URLEncoder
import kotlin.math.sqrt

// The parts of the reader that need no Android, so that they can be tested.

internal const val MAX_TABS = 12

internal enum class ViewMode { Continuous, Single, Two }

/** The choices of the View sheet (screen E20). */
internal data class ViewSettings(
    val mode: ViewMode = ViewMode.Continuous,
    val dark: Boolean = false,
    val lockBrightness: Boolean = false,
    val keepScreenOn: Boolean = true,
) {
    fun encoded() = "$mode,$dark,$lockBrightness,$keepScreenOn"
}

internal fun viewSettings(text: String?): ViewSettings {
    val parts = text?.split(',') ?: return ViewSettings()
    if (parts.size != 4) return ViewSettings()
    val mode = ViewMode.entries.firstOrNull { it.name == parts[0] } ?: ViewMode.Continuous
    return ViewSettings(mode, parts[1] == "true", parts[2] == "true", parts[3] == "true")
}

internal fun withTab(tabs: List<String>, path: String): List<String> =
    if (path in tabs) tabs else (tabs + path).takeLast(MAX_TABS)

/** One line per path. A path can itself hold a line break, so each line is encoded. */
internal fun encodeTabs(tabs: List<String>): String = tabs.joinToString("\n") { URLEncoder.encode(it, "UTF-8") }

internal fun decodeTabs(text: String?): List<String> =
    text.orEmpty().split("\n").filter { it.isNotEmpty() }
        .mapNotNull { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrNull() }

internal fun ReadingPlace.bookmarked(page: Int): ReadingPlace =
    copy(bookmarks = if (page in bookmarks) bookmarks - page else (bookmarks + page).sorted())

/** The page to reopen at: the saved one, if the document still has it. */
internal fun resumePage(place: ReadingPlace, pages: Int): Int = place.page.coerceIn(0, (pages - 1).coerceAtLeast(0))

/** What is typed into "Go to page", counted from 1, as a page counted from 0. */
internal fun pageAsked(text: String, pages: Int): Int? = text.trim().toIntOrNull()?.takeIf { it in 1..pages }?.minus(1)

internal const val MAX_RENDER_WIDTH = 2400
internal const val MAX_RENDER_PIXELS = 6_000_000

/** How wide to draw a page that is [shownWidth] pixels wide on screen, within the memory limits. */
internal fun renderWidth(shownWidth: Int, page: PageSize): Int {
    val ratio = if (page.width > 0f && page.height > 0f) page.height / page.width else 1.414f
    val byPixels = sqrt(MAX_RENDER_PIXELS / ratio).toInt()
    return minOf(shownWidth, MAX_RENDER_WIDTH, byPixels).coerceAtLeast(1)
}

/** The most pages of a locked file printed in one go. */
internal const val MAX_PRINTED_PICTURES = 400
private const val PRINT_PIXELS = 100_000_000

/** How wide to draw a page for printing [pages] of them: 144 dots to the inch, less for long files. */
internal fun printWidth(page: PageSize, pages: Int): Int {
    val each = PRINT_PIXELS / pages.coerceAtLeast(1)
    return minOf(renderWidth((page.width * 2).toInt(), page), sqrt(each / ratioOf(page)).toInt()).coerceAtLeast(1)
}

/** The height of a page over its width, as it is laid out. */
internal fun ratioOf(page: PageSize): Float =
    if (page.width > 0f && page.height > 0f) (page.height / page.width).coerceIn(0.05f, 20f) else 1.414f

/** The next search result, going round at the ends; -1 when there are none. */
internal fun stepHit(current: Int, count: Int, by: Int): Int = if (count == 0) -1 else Math.floorMod(current + by, count)

/**
 * The pieces read aloud speaks: sentences, none longer than [max] characters. The ranges cover the
 * text except for the spaces between pieces.
 */
internal fun sentences(text: String, max: Int): List<IntRange> {
    val out = mutableListOf<IntRange>()
    var start = 0
    while (start < text.length) {
        if (text[start].isWhitespace()) {
            start++
            continue
        }
        var end = start
        while (end < text.length && end - start < max) {
            val c = text[end]
            end++
            if ((c == '.' || c == '!' || c == '?') && (end == text.length || text[end].isWhitespace())) break
        }
        val cut = end < text.length && end - start == max && !text[end].isWhitespace()
        if (cut) {
            val space = text.lastIndexOf(' ', end - 1)
            if (space > start) end = space
        }
        out.add(start until end)
        start = end
    }
    return out
}

/**
 * Moves [by] characters from [offset] in piece [index] of the pieces of [lengths]. Returns the new
 * piece and offset, or null past the end of them.
 */
internal fun skipFrom(lengths: List<Int>, index: Int, offset: Int, by: Int): Pair<Int, Int>? {
    var at = (lengths.take(index).sum() + offset + by).coerceAtLeast(0)
    lengths.forEachIndexed { i, length ->
        if (at < length) return i to at
        at -= length
    }
    return null
}

/** One highlight to export. */
internal data class Marked(val page: Int, val text: String, val note: String?)

internal fun exportHighlights(name: String, marks: List<Marked>, markdown: Boolean): String = buildString {
    append(if (markdown) "# Highlights from $name\n" else "Highlights from $name\n")
    marks.groupBy { it.page }.toSortedMap().forEach { (page, onPage) ->
        append(if (markdown) "\n## Page ${page + 1}\n\n" else "\nPage ${page + 1}\n")
        onPage.forEach { mark ->
            val text = mark.text.replace(Regex("\\s+"), " ").trim()
            val note = mark.note?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
            if (markdown) append("- ")
            append(text.ifEmpty { "(no text)" })
            if (note.isNotEmpty()) append(" (note: $note)")
            append('\n')
        }
    }
}

/** Only web and mail links are ever handed to another app. */
internal fun opensOutside(uri: String): Boolean {
    val scheme = uri.substringBefore(':', "").lowercase()
    return scheme == "http" || scheme == "https" || scheme == "mailto"
}

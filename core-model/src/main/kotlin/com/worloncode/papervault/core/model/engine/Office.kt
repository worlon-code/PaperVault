package com.worloncode.papervault.core.model.engine

import java.io.OutputStream

// Word files, spreadsheets and slides. Pages, rows and columns are counted from 0; places are in
// points from the top left. Calls that can take long are suspending and main-safe. Errors are
// [PdfError]s.

interface OfficeEngine {
    /**
     * Opens a Word (.docx, .doc, .odt, .rtf, Markdown, text), spreadsheet (.xlsx, .xls, .ods,
     * .csv) or PowerPoint (.pptx) file. Throws [NeedsPassword], [WrongPassword] or [DamagedFile].
     */
    suspend fun open(path: String, password: String? = null): OfficeDocument
}

sealed interface OfficeDocument : AutoCloseable {
    val name: String

    /** Changes not yet written by [save]. */
    val unsaved: Boolean

    /** The extensions [save] can write: the file's own kind. Empty when it cannot be edited. */
    val savesAs: List<String>

    /** Writes the document in the format of [extension], one of [savesAs]. */
    suspend fun save(to: OutputStream, extension: String)

    suspend fun exportPdf(to: OutputStream)
}

data class Caret(val page: Int, val rect: PageRect, val hasSelection: Boolean)

/** The formatting at the caret; null where a selection mixes both. */
data class TextStyle(val bold: Boolean?, val italic: Boolean?, val underline: Boolean?, val align: TextAlign?)

enum class CharStyle { Bold, Italic, Underline, Strikethrough, Highlight }

enum class TextAlign { Left, Center, Right, Justify }

enum class ListKind { None, Bullets, Numbers }

interface WordDocument : OfficeDocument {
    val pages: Int

    /** Finding, selecting and reading aloud, as for a PDF. */
    val text: PdfText

    fun size(page: Int): PageSize

    suspend fun render(page: Int, width: Int, area: PageArea? = null): PageImage

    suspend fun outline(): List<OutlineEntry>

    suspend fun words(): Int

    /** Puts the caret at a place; [extend] selects from where it was. */
    suspend fun tap(page: Int, x: Float, y: Float, extend: Boolean = false)

    suspend fun selectAll()

    /** Null before the first [tap]. */
    suspend fun caret(): Caret?

    suspend fun style(): TextStyle

    suspend fun type(text: String)

    suspend fun backspace()

    suspend fun newParagraph()

    suspend fun toggle(style: CharStyle)

    suspend fun align(align: TextAlign)

    suspend fun list(kind: ListKind)

    suspend fun insertTable(rows: Int, columns: Int)

    suspend fun insertDivider()

    suspend fun insertPageBreak()

    /** Returns how many places were changed. */
    suspend fun replaceAll(find: String, with: String, matchCase: Boolean = false): Int

    suspend fun undo()

    suspend fun redo()
}

data class Sheet(
    val name: String,
    val rows: Int,
    val columns: Int,
    val frozenRows: Int = 0,
    val frozenColumns: Int = 0,
    val gridlines: Boolean = true,
    val hidden: Boolean = false,
)

/** An area of cells, both corners included. */
data class CellRange(val row: Int, val column: Int, val lastRow: Int = row, val lastColumn: Int = column)

/** A cell with something to show: its formatted text and look. Colours are 0xRRGGBB. */
data class Cell(
    val row: Int,
    val column: Int,
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false,
    val size: Float = 11f,
    val textColor: Int = 0,
    val fill: Int? = null,
    /** "left", "center", "right" or empty for the usual side. */
    val align: String = "",
    val wrap: Boolean = false,
)

/** Column widths and row heights, in points, of the area asked for. */
data class CellSizes(val columnWidths: List<Float>, val rowHeights: List<Float>)

data class CellStats(val filled: Int, val numbers: Int, val sum: Double, val min: Double, val max: Double)

sealed interface CellFormat {
    data class Bold(val on: Boolean) : CellFormat

    data class Italic(val on: Boolean) : CellFormat

    data class Align(val align: TextAlign) : CellFormat

    data class Fill(val color: Int) : CellFormat

    data class TextColor(val color: Int) : CellFormat

    /** An Excel number format such as `#,##0.00` or `0%`. */
    data class Number(val code: String) : CellFormat

    data object Wrap : CellFormat

    /** A thin line around every cell of the area. */
    data object Borders : CellFormat
}

interface Workbook : OfficeDocument {
    suspend fun sheets(): List<Sheet>

    suspend fun cells(sheet: Int, range: CellRange): List<Cell>

    suspend fun sizes(sheet: Int, range: CellRange): CellSizes

    suspend fun merges(sheet: Int): List<CellRange>

    /** What the formula bar shows: the formula, else the value as typed. */
    suspend fun input(sheet: Int, row: Int, column: Int): String

    /** Puts text, a number or `=formula` in a cell. */
    suspend fun set(sheet: Int, row: Int, column: Int, input: String)

    suspend fun stats(sheet: Int, range: CellRange): CellStats

    suspend fun find(sheet: Int, query: String, matchCase: Boolean = false): List<CellRange>

    suspend fun format(sheet: Int, range: CellRange, format: CellFormat)

    suspend fun clear(sheet: Int, range: CellRange)

    /** Rows of [range] are pushed down by as many new ones. */
    suspend fun insertRows(sheet: Int, range: CellRange)

    suspend fun deleteRows(sheet: Int, range: CellRange)

    suspend fun insertColumns(sheet: Int, range: CellRange)

    suspend fun deleteColumns(sheet: Int, range: CellRange)

    /** Sorts the rows of [range] by its first column. */
    suspend fun sort(sheet: Int, range: CellRange, ascending: Boolean)

    suspend fun addSheet(name: String)

    suspend fun renameSheet(sheet: Int, name: String)

    suspend fun deleteSheet(sheet: Int)

    suspend fun exportCsv(sheet: Int, to: OutputStream)

    suspend fun undo()

    suspend fun redo()
}

/** A presentation: viewed, presented and exported, not edited. */
interface Slides : OfficeDocument {
    val slides: Int

    val text: PdfText

    fun size(slide: Int): PageSize

    suspend fun render(slide: Int, width: Int, area: PageArea? = null): PageImage

    suspend fun notes(slide: Int): String
}

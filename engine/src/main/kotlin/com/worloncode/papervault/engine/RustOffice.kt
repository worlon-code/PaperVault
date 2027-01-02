package com.worloncode.papervault.engine

import com.worloncode.papervault.core.model.engine.*
import com.worloncode.papervault.engine.core.CellSpan
import com.worloncode.papervault.engine.core.DocumentInfo
import com.worloncode.papervault.engine.core.DocumentKind
import com.worloncode.papervault.engine.core.MobileException
import com.worloncode.papervault.engine.core.MobileSession
import java.io.File
import java.io.OutputStream
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** What the three kinds of office document share. Calls queue on [commands], drawing on [renders]. */
internal abstract class OfficeFile(
    protected val session: MobileSession,
    private val opened: DocumentInfo,
    private val scratch: File,
    private val commands: CoroutineDispatcher,
    private val renders: CoroutineDispatcher,
    private val closing: CoroutineScope,
) : AutoCloseable {
    protected val id = opened.id
    val name: String = opened.name

    @Volatile var unsaved = false
        protected set

    protected val sizes: List<PageSize> get() = session.document(id).pages.map { PageSize(it.width, it.height) }

    private val inUse = ReentrantReadWriteLock()

    @Volatile private var closed = false

    private suspend fun <T> on(dispatcher: CoroutineDispatcher, block: () -> T): T = withContext(dispatcher) {
        inUse.read {
            check(!closed) { "The document is closed" }
            try {
                block()
            } catch (e: MobileException) {
                throw EngineFailed(e.message ?: "The engine failed", e)
            }
        }
    }

    protected suspend fun <T> call(block: () -> T): T = on(commands, block)

    protected val onPage = object : OnPage {
        override suspend fun <T> invoke(page: Int, block: (UInt) -> T): T {
            require(page >= 0) { "No page $page" }
            return on(renders) { block(page.toUInt()) }
        }
    }

    protected fun outputFile(to: OutputStream, extension: String, write: (File) -> Unit) {
        scratch.mkdirs()
        val file = File.createTempFile("office", ".$extension", scratch)
        try {
            file.delete()
            write(file)
            file.inputStream().use { it.copyTo(to) }
            to.flush()
        } finally {
            file.delete()
        }
    }

    // Decided when the file is opened: asking the engine later would block the caller.
    val savesAs: List<String> = savesAs(opened.kind, opened.name, opened.encrypted)

    suspend fun save(to: OutputStream, extension: String) = call {
        if (extension !in savesAs) throw NotAllowed("This file cannot be saved as .$extension")
        outputFile(to, extension) { session.saveOffice(id, it.path) }
        unsaved = false
    }

    suspend fun exportPdf(to: OutputStream) = call {
        outputFile(to, "pdf") { session.exportOffice(id, "pdf", it.path) }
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
}

internal class RustWord(
    session: MobileSession,
    opened: DocumentInfo,
    scratch: File,
    commands: CoroutineDispatcher,
    renders: CoroutineDispatcher,
    closing: CoroutineScope,
) : OfficeFile(session, opened, scratch, commands, renders, closing), WordDocument {
    @Volatile private var known = opened.pages.map { PageSize(it.width, it.height) }

    override val pages: Int get() = known.size

    override val text: PdfText by lazy { SessionText(session, id, onPage) }

    override fun size(page: Int) = known[page]

    override suspend fun render(page: Int, width: Int, area: PageArea?) =
        drawPage(session, id, size(page), page, width, area, onPage)

    override suspend fun outline() = call {
        session.outline(id).map { OutlineEntry(it.title, it.level.toInt(), it.page?.toInt()) }
    }

    private fun run(command: String, args: JSONObject = JSONObject()): JSONObject {
        val result = session.wordCommand(id, command, args.toString())
        return if (result.startsWith("{")) JSONObject(result) else JSONObject()
    }

    /** A command that changes the document: pages may come and go. */
    private suspend fun edit(command: String, args: JSONObject = JSONObject()): JSONObject = call {
        val result = run(command, args)
        known = sizes
        unsaved = true
        result
    }

    override suspend fun words() = call { run("review.wordCount").getInt("words") }

    override suspend fun tap(page: Int, x: Float, y: Float, extend: Boolean) {
        size(page)
        val args = JSONObject().put("page", page).put("x", x.toDouble()).put("y", y.toDouble())
        call { run("caret.set", args.put("extend", extend)) }
    }

    override suspend fun selectAll() {
        call { run("select.all") }
    }

    override suspend fun caret() = call {
        session.wordCaret(id)?.let {
            Caret(it.page.toInt(), PageRect(it.x, it.top, it.x, it.top + it.height), it.selection.isNotEmpty())
        }
    }

    override suspend fun style() = call {
        val state = run("format.state")
        fun flag(key: String) = if (state.isNull(key)) null else state.optBoolean(key)
        val underline = if (state.isNull("underline")) null else state.optString("underline") !in listOf("", "none", "false")
        val align = TextAlign.entries.firstOrNull { it.name.equals(state.optString("align"), true) }
        TextStyle(flag("bold"), flag("italic"), underline, align)
    }

    override suspend fun type(text: String) {
        edit("text.insert", JSONObject().put("text", text))
    }

    override suspend fun backspace() {
        edit("text.backspace")
    }

    override suspend fun newParagraph() {
        edit("text.newParagraph")
    }

    override suspend fun toggle(style: CharStyle) {
        edit(
            when (style) {
                CharStyle.Bold -> "format.bold"
                CharStyle.Italic -> "format.italic"
                CharStyle.Underline -> "format.underline"
                CharStyle.Strikethrough -> "format.strikethrough"
                CharStyle.Highlight -> "format.highlight"
            },
        )
    }

    override suspend fun align(align: TextAlign) {
        edit("para.align", JSONObject().put("value", align.name.lowercase()))
    }

    override suspend fun list(kind: ListKind) {
        when (kind) {
            ListKind.Bullets -> edit("para.bullets")
            ListKind.Numbers -> edit("para.numbering")
            ListKind.None -> edit("para.bullets", JSONObject().put("off", true))
        }
    }

    override suspend fun insertTable(rows: Int, columns: Int) {
        require(rows in 1..100 && columns in 1..30) { "A table has 1 to 100 rows and 1 to 30 columns" }
        edit("insert.table", JSONObject().put("rows", rows).put("cols", columns))
    }

    override suspend fun insertDivider() {
        edit("insert.horizontalLine")
    }

    override suspend fun insertPageBreak() {
        edit("insert.pageBreak")
    }

    override suspend fun replaceAll(find: String, with: String, matchCase: Boolean): Int {
        require(find.isNotEmpty()) { "Nothing to find" }
        val args = JSONObject().put("text", find).put("with", with).put("matchCase", matchCase)
        return edit("edit.replaceAll", args).getInt("replaced")
    }

    override suspend fun undo() {
        edit("edit.undo")
    }

    override suspend fun redo() {
        edit("edit.redo")
    }
}

internal class RustWorkbook(
    session: MobileSession,
    opened: DocumentInfo,
    scratch: File,
    commands: CoroutineDispatcher,
    renders: CoroutineDispatcher,
    closing: CoroutineScope,
) : OfficeFile(session, opened, scratch, commands, renders, closing), Workbook {
    override suspend fun sheets() = call {
        session.sheets(id).map {
            Sheet(
                it.name, it.rows.toInt(), it.cols.toInt(), it.frozenRows.toInt(), it.frozenCols.toInt(),
                it.gridlines, it.hidden,
            )
        }
    }

    private fun span(r: CellRange) = CellSpan(r.row.toUInt(), r.column.toUInt(), r.lastRow.toUInt(), r.lastColumn.toUInt())

    private fun range(s: CellSpan) = CellRange(s.row0.toInt(), s.col0.toInt(), s.row1.toInt(), s.col1.toInt())

    private fun rows(r: CellRange) = (r.lastRow - r.row + 1).toUInt()

    private fun columns(r: CellRange) = (r.lastColumn - r.column + 1).toUInt()

    override suspend fun cells(sheet: Int, range: CellRange) = call {
        session.sheetCells(id, sheet.toUInt(), range.row.toUInt(), rows(range), range.column.toUInt(), columns(range)).map {
            Cell(
                it.row.toInt(), it.col.toInt(), it.text, it.bold, it.italic, it.underline, it.strike, it.size,
                it.ink.toInt() and 0xFFFFFF, it.fill?.toInt()?.and(0xFFFFFF), it.align, it.wrap,
            )
        }
    }

    override suspend fun sizes(sheet: Int, range: CellRange) = call {
        val axes = session.sheetAxes(
            id, sheet.toUInt(), range.row.toUInt(), rows(range), range.column.toUInt(), columns(range),
        )
        CellSizes(axes.colWidths, axes.rowHeights)
    }

    override suspend fun merges(sheet: Int) = call { session.sheetMerges(id, sheet.toUInt()).map(::range) }

    override suspend fun input(sheet: Int, row: Int, column: Int) = call {
        session.sheetInput(id, sheet.toUInt(), row.toUInt(), column.toUInt())
    }

    override suspend fun set(sheet: Int, row: Int, column: Int, input: String) = call {
        session.sheetSetCell(id, sheet.toUInt(), row.toUInt(), column.toUInt(), input)
        unsaved = true
    }

    override suspend fun stats(sheet: Int, range: CellRange) = call {
        val s = session.sheetStats(id, sheet.toUInt(), span(range))
        CellStats(s.filled.toInt(), s.numbers.toInt(), s.sum, s.min, s.max)
    }

    override suspend fun find(sheet: Int, query: String, matchCase: Boolean) = call {
        session.sheetFind(id, sheet.toUInt(), query, matchCase, 1000u).map(::range)
    }

    private suspend fun command(sheet: Int, range: CellRange, name: String, args: JSONObject = JSONObject()) = call {
        session.sheetCommand(id, sheet.toUInt(), span(range), name, args.toString())
        unsaved = true
    }

    private fun color(value: Int) = JSONObject().put("color", "#%06X".format(value and 0xFFFFFF))

    override suspend fun format(sheet: Int, range: CellRange, format: CellFormat) {
        when (format) {
            is CellFormat.Bold -> command(sheet, range, "home.bold", JSONObject().put("value", format.on))
            is CellFormat.Italic -> command(sheet, range, "home.italic", JSONObject().put("value", format.on))
            is CellFormat.Align -> command(
                sheet,
                range,
                when (format.align) {
                    TextAlign.Center -> "home.alignCenter"
                    TextAlign.Right -> "home.alignRight"
                    else -> "home.alignLeft"
                },
            )
            is CellFormat.Fill -> command(sheet, range, "home.fillColor", color(format.color))
            is CellFormat.TextColor -> command(sheet, range, "home.fontColor", color(format.color))
            is CellFormat.Number -> command(sheet, range, "home.numberFormat", JSONObject().put("code", format.code))
            CellFormat.Wrap -> command(sheet, range, "home.wrapText")
            CellFormat.Borders -> command(sheet, range, "home.borders", JSONObject().put("preset", "all"))
        }
    }

    override suspend fun clear(sheet: Int, range: CellRange) = command(sheet, range, "edit.clearContents")

    override suspend fun insertRows(sheet: Int, range: CellRange) = command(sheet, range, "home.insertRows")

    override suspend fun deleteRows(sheet: Int, range: CellRange) = command(sheet, range, "home.deleteRows")

    override suspend fun insertColumns(sheet: Int, range: CellRange) = command(sheet, range, "home.insertColumns")

    override suspend fun deleteColumns(sheet: Int, range: CellRange) = command(sheet, range, "home.deleteColumns")

    override suspend fun sort(sheet: Int, range: CellRange, ascending: Boolean) =
        command(sheet, range, if (ascending) "data.sortAscending" else "data.sortDescending")

    private val first = CellRange(0, 0)

    override suspend fun addSheet(name: String) =
        command(0, first, "home.insertSheet", JSONObject().put("name", name))

    override suspend fun renameSheet(sheet: Int, name: String) =
        command(sheet, first, "sheet.rename", JSONObject().put("sheet", sheet).put("name", name))

    override suspend fun deleteSheet(sheet: Int) =
        command(sheet, first, "home.deleteSheet", JSONObject().put("sheet", sheet))

    override suspend fun exportCsv(sheet: Int, to: OutputStream) = call {
        // The engine writes the sheet that was last worked on.
        session.sheetCommand(id, sheet.toUInt(), span(first), "sheet.activate", JSONObject().put("sheet", sheet).toString())
        outputFile(to, "csv") { session.exportOffice(id, "csv", it.path) }
    }

    override suspend fun undo() = command(0, first, "edit.undo")

    override suspend fun redo() = command(0, first, "edit.redo")
}

internal class RustSlides(
    session: MobileSession,
    opened: DocumentInfo,
    scratch: File,
    commands: CoroutineDispatcher,
    renders: CoroutineDispatcher,
    closing: CoroutineScope,
) : OfficeFile(session, opened, scratch, commands, renders, closing), Slides {
    private val known = opened.pages.map { PageSize(it.width, it.height) }

    override val slides: Int get() = known.size

    override val text: PdfText by lazy { SessionText(session, id, onPage) }

    override fun size(slide: Int) = known[slide]

    override suspend fun render(slide: Int, width: Int, area: PageArea?) =
        drawPage(session, id, size(slide), slide, width, area, onPage)

    override suspend fun notes(slide: Int) = call { session.slideNotes(id, slide.toUInt()) }
}

internal fun officeDocument(
    session: MobileSession,
    info: DocumentInfo,
    scratch: File,
    commands: CoroutineDispatcher,
    renders: CoroutineDispatcher,
    closing: CoroutineScope,
): OfficeDocument? = when (info.kind) {
    DocumentKind.WORD -> RustWord(session, info, scratch, commands, renders, closing)
    DocumentKind.SHEETS -> RustWorkbook(session, info, scratch, commands, renders, closing)
    DocumentKind.SLIDES -> RustSlides(session, info, scratch, commands, renders, closing)
    DocumentKind.PDF -> null
}

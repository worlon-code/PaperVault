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

    override suspend fun combine(inputs: List<PdfInput>, to: OutputStream, allowUnlocked: Boolean) {
        if (!allowUnlocked && inputs.any { it.path in passwords }) throw NotAllowed()
        to.write(inputs.joinToString("\n") { it.path }.toByteArray())
    }

    override suspend fun createCertificate(file: CertificateFile, name: String, email: String?, organization: String?, years: Int) {
        require(file.password.length >= 8) { "The password needs 8 characters" }
        File(file.path).writeText("fake certificate of $name")
    }
}

private class FakePdfDocument(name: String, original: List<String>, locked: Boolean) :
    PdfDocument, PdfText, PdfEditor, PdfForms, PdfSecurity, PdfRedactor, PdfSigning, PdfExport, PdfMarks,
    PdfContent, PdfLinks {
    override val marks: PdfMarks = this
    override val content: PdfContent = this
    override val links: PdfLinks = this
    private val addedLinks = mutableListOf<Pair<Int, PageLink>>()
    private var nextLink = 0
    private val notes = mutableListOf<PdfComment>()
    private val signed = mutableListOf<PdfSignature>()
    override val signing: PdfSigning = this
    override val export: PdfExport = this
    private var texts = original
    private val before = mutableListOf<List<String>>()
    private val after = mutableListOf<List<String>>()
    private val marked = mutableListOf<Pair<Int, String>>()
    private val filled = mutableMapOf("name" to "")
    override var info = PdfInfo(name, passwordLocked = locked, fields = 1)
        private set
    override val pages get() = texts.size
    override val text: PdfText = this
    override val editor: PdfEditor = this
    override val forms: PdfForms = this
    override val security: PdfSecurity = this
    override val redactor: PdfRedactor = this
    override var unsaved = false
        private set

    private fun change(to: List<String>) {
        before.add(texts)
        after.clear()
        texts = to
        unsaved = true
    }

    override suspend fun rotate(pages: List<Int>, degrees: Int) {
        require(degrees % 90 == 0)
        change(texts)
    }

    override suspend fun delete(pages: List<Int>) {
        require(pages.size < texts.size) { "A document keeps at least one page" }
        change(texts.filterIndexed { i, _ -> i !in pages })
    }

    override suspend fun move(pages: List<Int>, before: Int) {
        val moved = pages.sorted().map { texts[it] }
        val rest = texts.indices.filter { it !in pages }
        val at = rest.count { it < before }
        val kept = rest.map { texts[it] }
        change(kept.take(at) + moved + kept.drop(at))
    }

    override suspend fun insertBlank(before: Int, size: PageSize) =
        change(texts.take(before) + "" + texts.drop(before))

    override suspend fun insertFrom(path: String, before: Int, pages: List<Int>?) =
        change(texts.take(before) + "Inserted page" + texts.drop(before))

    override suspend fun undo(): Boolean {
        val last = before.removeLastOrNull() ?: return false
        after.add(texts)
        texts = last
        unsaved = true
        return true
    }

    override suspend fun redo(): Boolean {
        val next = after.removeLastOrNull() ?: return false
        before.add(texts)
        texts = next
        unsaved = true
        return true
    }

    override suspend fun widgets() =
        listOf(FormWidget("name", FieldKind.Text, 0, PageRect(36f, 60f, 236f, 80f), filled["name"]))

    override suspend fun fill(values: Map<String, FieldValue>) {
        values.forEach { (field, value) ->
            require(field in filled) { "No field $field" }
            filled[field] = (value as FieldValue.Text).text
        }
        unsaved = true
    }

    override suspend fun flatten() {
        info = info.copy(fields = 0)
        unsaved = true
    }

    override suspend fun protect(openPassword: String?, ownerPassword: String?, allowed: Allowed) {
        require(openPassword != null || ownerPassword != null)
        info = info.copy(passwordLocked = true)
        unsaved = true
    }

    override suspend fun unprotect() {
        info = info.copy(passwordLocked = false)
        unsaved = true
    }

    override suspend fun mark(page: Int, area: PageRect) {
        marked.add(page to texts[page])
    }

    override suspend fun markText(words: List<String>, pages: List<Int>?, matchCase: Boolean): Int {
        var count = 0
        for (page in pages ?: texts.indices.toList()) for (word in words) {
            if (texts[page].contains(word, ignoreCase = !matchCase)) {
                marked.add(page to word)
                count++
            }
        }
        return count
    }

    override suspend fun apply() {
        var next = texts
        marked.forEach { (page, word) -> next = next.mapIndexed { i, t -> if (i == page) t.replace(word, "", true) else t } }
        marked.clear()
        change(next)
    }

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
    override suspend fun links(page: Int) = addedLinks.filter { it.first == page }.map { it.second }
    override suspend fun comments(): List<PdfComment> = notes.toList()
    override suspend fun attachments() = emptyList<PdfAttachment>()
    override suspend fun saveAttachment(index: Int, to: OutputStream) = throw IndexOutOfBoundsException("No attachments")
    override suspend fun save(to: OutputStream) {
        to.write("%PDF-1.7 fake\n%%EOF\n".toByteArray())
        unsaved = false
    }
    override suspend fun saveUnprotectedCopy(to: OutputStream) = throw NotAllowed()
    override fun close() = Unit

    override suspend fun signatures(): List<PdfSignature> = signed

    override suspend fun sign(certificate: CertificateFile, request: SignRequest, to: OutputStream) {
        signed.add(PdfSignature("Signature${signed.size + 1}", "Sample signer", SignatureState.Unknown, "Signed", reason = request.reason))
        info = info.copy(signed = true)
        save(to)
    }

    override suspend fun office(format: OfficeFormat, to: OutputStream) = to.write(format.extension.toByteArray())

    override suspend fun text(to: OutputStream) = to.write(texts.joinToString("\u000c").toByteArray())

    override suspend fun reducedCopy(to: OutputStream) = false

    override suspend fun crop(pages: List<Int>, left: Float, top: Float, right: Float, bottom: Float) {
        unsaved = true
    }

    override suspend fun extract(pages: List<Int>, to: OutputStream, allowUnlocked: Boolean) {
        if (info.passwordLocked && !allowUnlocked) throw NotAllowed()
        to.write(pages.joinToString("\n") { texts[it] }.toByteArray())
    }

    private fun addNote(page: Int, type: String, area: PageRect, contents: String? = null) {
        notes.add(PdfComment(page, notes.count { it.page == page }, type, area, contents = contents))
        unsaved = true
    }

    override suspend fun markText(page: Int, areas: List<PageRect>, style: MarkupStyle, color: Int?) =
        areas.forEach { addNote(page, style.name, it) }

    override suspend fun draw(page: Int, strokes: List<List<PagePoint>>, color: Int, width: Float) =
        addNote(page, "Ink", PageRect(0f, 0f, 1f, 1f))

    override suspend fun note(page: Int, at: PagePoint, text: String) =
        addNote(page, "Text", PageRect(at.x, at.y, at.x + 20f, at.y + 20f), text)

    override suspend fun write(page: Int, area: PageRect, text: String, size: Float, color: Int) =
        change(texts.mapIndexed { i, t -> if (i == page) "$t $text" else t })

    override suspend fun picture(page: Int, area: PageRect, path: String) {
        unsaved = true
    }

    override suspend fun removeComment(page: Int, index: Int) {
        if (!notes.removeAll { it.page == page && it.index == index }) throw IndexOutOfBoundsException("No comment")
        unsaved = true
    }

    override suspend fun removeLink(page: Int, index: Int) {
        if (!addedLinks.removeAll { it.first == page && it.second.index == index }) {
            throw IndexOutOfBoundsException("No link")
        }
        unsaved = true
    }

    override suspend fun watermark(watermark: Watermark, pages: List<Int>?) {
        unsaved = true
    }

    override suspend fun pageNumbers(numbers: PageNumbers, pages: List<Int>?) {
        unsaved = true
    }

    override suspend fun blocks(page: Int): List<TextBlock> = texts[page].takeIf { it.isNotEmpty() }?.let {
        listOf(TextBlock(0, it, rect(0, it.length)))
    }.orEmpty()

    override suspend fun setParagraph(page: Int, index: Int, text: String) =
        change(texts.mapIndexed { i, t -> if (i == page) text else t })

    override suspend fun pictures(page: Int) = emptyList<PagePicture>()

    override suspend fun movePicture(page: Int, index: Int, to: PageRect) = throw IndexOutOfBoundsException("No pictures")

    override suspend fun replacePicture(page: Int, index: Int, path: String) = throw IndexOutOfBoundsException("No pictures")

    override suspend fun removePicture(page: Int, index: Int) = throw IndexOutOfBoundsException("No pictures")

    override suspend fun addWeb(page: Int, area: PageRect, address: String) {
        addedLinks.add(page to PageLink(area, uri = address, index = nextLink++))
        unsaved = true
    }

    override suspend fun addJump(page: Int, area: PageRect, toPage: Int) {
        addedLinks.add(page to PageLink(area, page = toPage, index = nextLink++))
        unsaved = true
    }

    override suspend fun addTextLayer(recognizer: TextRecognizer): Int {
        var added = 0
        change(texts.mapIndexed { i, t ->
            if (t.isNotEmpty()) return@mapIndexed t
            val words = recognizer.words(render(i, 100, null))
            if (words.isNotEmpty()) added++
            words.joinToString(" ") { it.text }
        })
        return added
    }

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

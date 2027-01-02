package com.worloncode.papervault.engine

import com.worloncode.papervault.core.model.engine.Allowed
import com.worloncode.papervault.core.model.engine.CertificateFile
import com.worloncode.papervault.core.model.engine.OfficeFormat
import com.worloncode.papervault.core.model.engine.PdfExport
import com.worloncode.papervault.core.model.engine.PdfSignature
import com.worloncode.papervault.core.model.engine.PdfSigning
import com.worloncode.papervault.core.model.engine.SignRequest
import com.worloncode.papervault.core.model.engine.SignatureState
import com.worloncode.papervault.core.model.engine.WrongPassword
import com.worloncode.papervault.core.model.engine.EngineFailed
import com.worloncode.papervault.core.model.engine.FieldKind
import com.worloncode.papervault.core.model.engine.FieldValue
import com.worloncode.papervault.core.model.engine.FormWidget
import com.worloncode.papervault.core.model.engine.PdfEditor
import com.worloncode.papervault.core.model.engine.PdfForms
import com.worloncode.papervault.core.model.engine.PdfRedactor
import com.worloncode.papervault.core.model.engine.PdfSecurity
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
import org.json.JSONArray
import org.json.JSONObject
import com.worloncode.papervault.engine.core.TextRange as CoreRange

/** The largest drawing asked for at once, in pixels: 64 MB. */
private const val MAX_PIXELS = 16L * 1024 * 1024

internal class RustPdfDocument(
    private val session: MobileSession,
    opened: DocumentInfo,
    private val certificateLocked: Boolean,
    private val scratch: File,
    private val commands: CoroutineDispatcher,
    private val renders: CoroutineDispatcher,
    private val closing: CoroutineScope,
) : PdfDocument, PdfText, PdfEditor, PdfForms, PdfSecurity, PdfRedactor, PdfSigning, PdfExport {
    private val id = opened.id

    // The name stays the one the file was opened with: saving goes through temporary files.
    private val name = opened.name

    @Volatile private var now = opened

    @Volatile override var unsaved = false
        private set

    // Calls hold it shared; closing takes it alone, so it waits for the calls in progress.
    private val inUse = ReentrantReadWriteLock()

    @Volatile private var closed = false

    override val info: PdfInfo
        get() = now.let {
            PdfInfo(
                name = name,
                title = it.title,
                author = it.author,
                signed = it.signed,
                passwordLocked = it.encrypted,
                certificateLocked = certificateLocked,
                readOnlyReason = if (certificateLocked) "Locked for a certificate" else it.readOnlyReason,
                canPrint = it.allowsPrinting,
                canCopy = it.allowsCopying,
                canComment = it.allowsAnnotation,
                canFillForms = it.allowsFormFilling,
                fields = it.fields.toInt(),
            )
        }

    override val pages: Int get() = now.pages.size
    override val text: PdfText get() = this
    override val editor: PdfEditor get() = this
    override val forms: PdfForms get() = this
    override val security: PdfSecurity get() = this
    override val redactor: PdfRedactor get() = this
    override val signing: PdfSigning get() = this
    override val export: PdfExport get() = this

    override fun size(page: Int): PageSize = now.pages[page].let { PageSize(it.width, it.height) }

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

    override suspend fun save(to: OutputStream) {
        checkWritable()
        write(to)
    }

    private suspend fun write(to: OutputStream) = call(commands) {
        val args = JSONObject()
        // Saving to a new path rewrites the file, which would break its signatures.
        if (now.signed) args.put("full", false)
        throughFile(to) { tool("doc_save", args.put("path", it.path)) }
        unsaved = false
        now = session.document(id)
    }

    override suspend fun saveUnprotectedCopy(to: OutputStream) {
        if (!certificateLocked) throw NotAllowed("The file is not locked for a certificate")
        write(to)
    }

    /** A certificate-locked file is read-only: saving it would drop its lock unasked. */
    private fun checkWritable() {
        if (certificateLocked) throw NotAllowed("A certificate-locked file can only be read")
    }

    /** The engine writes only to paths: give it one in [scratch] and copy the result. */
    private fun throughFile(to: OutputStream, suffix: String = ".tmp", write: (File) -> Unit) {
        scratch.mkdirs()
        val file = File.createTempFile("out", suffix, scratch)
        try {
            // The engine writes a new file itself, so it must not exist.
            file.delete()
            write(file)
            // A tool may decide to write nothing.
            if (file.exists()) file.inputStream().use { it.copyTo(to) }
            to.flush()
        } finally {
            file.delete()
        }
    }

    // Changes. Pages are counted from 1 by the engine's tools.

    private fun tool(name: String, args: JSONObject = JSONObject()): JSONObject = try {
        JSONObject(session.execute(name, args.put("doc", id.toLong()).toString()))
    } catch (e: MobileException) {
        val message = e.message.orEmpty()
        if (listOf("permission", "signed", "not allow", "read-only").any { message.contains(it, ignoreCase = true) }) {
            throw NotAllowed(message)
        }
        throw e
    }

    private suspend fun change(name: String, args: JSONObject = JSONObject()): JSONObject = call(commands) {
        checkWritable()
        val result = tool(name, args)
        now = session.document(id)
        unsaved = true
        result
    }

    /** Refuses what can only be done by rewriting a file, which would break its signatures. */
    private fun checkNotSigned() {
        if (now.signed) throw NotAllowed("This document is signed: that would break its signatures")
    }

    private fun numbers(pages: List<Int>) = JSONArray(pages.map { size(it); it + 1 })

    override suspend fun rotate(pages: List<Int>, degrees: Int) {
        require(degrees % 90 == 0) { "degrees must be a multiple of 90" }
        change("page_rotate", JSONObject().put("pages", numbers(pages)).put("degrees", degrees))
    }

    override suspend fun delete(pages: List<Int>) {
        change("page_delete", JSONObject().put("pages", numbers(pages)))
    }

    override suspend fun move(pages: List<Int>, before: Int) {
        change("page_move", JSONObject().put("pages", numbers(pages)).put("to", before + 1))
    }

    override suspend fun insertBlank(before: Int, size: PageSize) {
        val args = JSONObject().put("at", before + 1)
        change("page_insert_blank", args.put("width", size.width.toDouble()).put("height", size.height.toDouble()))
    }

    override suspend fun insertFrom(path: String, before: Int, pages: List<Int>?) {
        val args = JSONObject().put("path", File(path).absolutePath).put("at", before + 1)
        if (pages != null) args.put("pages", JSONArray(pages.map { it + 1 }))
        change("page_insert_file", args)
    }

    override suspend fun undo(): Boolean = step("edit_undo", now.undo)

    override suspend fun redo(): Boolean = step("edit_redo", now.redo)

    private suspend fun step(name: String, possible: String?): Boolean {
        if (possible == null) return false
        change(name)
        return true
    }

    override suspend fun widgets(): List<FormWidget> = call(commands) {
        session.widgets(id).map {
            FormWidget(
                field = it.field,
                kind = when (it.kind) {
                    "checkbox" -> FieldKind.CheckBox
                    "radio" -> FieldKind.Radio
                    "combo" -> FieldKind.Combo
                    "list" -> FieldKind.List
                    "button" -> FieldKind.Button
                    "signature" -> FieldKind.Signature
                    else -> FieldKind.Text
                },
                page = it.page.toInt(),
                rect = pageRect(it.rect),
                value = it.value,
                export = it.export,
                on = it.on,
                options = it.options.chunked(2).map { pair -> pair[0] to pair[1] },
                readOnly = it.readOnly,
                multiline = it.multiline,
                password = it.password,
                maxLength = it.maxLength?.toInt(),
                editable = it.editable,
                multiSelect = it.multiSelect,
            )
        }
    }

    override suspend fun fill(values: Map<String, FieldValue>) {
        val json = JSONObject()
        values.forEach { (field, value) ->
            json.put(
                field,
                when (value) {
                    is FieldValue.Text -> value.text
                    is FieldValue.Check -> value.on
                    is FieldValue.Radio -> value.export ?: JSONObject.NULL
                    is FieldValue.Choice -> JSONArray(value.values)
                },
            )
        }
        change("form_fill", JSONObject().put("values", json))
    }

    override suspend fun flatten() {
        checkNotSigned()
        change("doc_flatten", JSONObject().put("fields", true).put("comments", false))
    }

    override suspend fun protect(openPassword: String?, ownerPassword: String?, allowed: Allowed) {
        require(!openPassword.isNullOrEmpty() || !ownerPassword.isNullOrEmpty()) { "A password is needed" }
        checkNotSigned()
        val args = JSONObject()
        if (!openPassword.isNullOrEmpty()) args.put("open_password", openPassword)
        if (!ownerPassword.isNullOrEmpty()) {
            args.put("permissions_password", ownerPassword)
            args.put("printing", if (allowed.print) "high" else "none")
            args.put("copy", allowed.copy)
            args.put("changes", if (allowed.change) "any-except-extract" else "none")
        }
        change("doc_protect", args)
    }

    override suspend fun unprotect() {
        checkNotSigned()
        change("doc_unprotect")
    }

    override suspend fun mark(page: Int, area: PageRect) {
        size(page)
        checkNotSigned()
        val rect = JSONArray(listOf(area.left, area.top, area.right, area.bottom).map { it.toDouble() })
        change("redact_mark", JSONObject().put("page", page + 1).put("rect", rect))
    }

    override suspend fun markText(words: List<String>, pages: List<Int>?, matchCase: Boolean): Int {
        checkNotSigned()
        val before = comments().count { it.type == "Redact" }
        val args = JSONObject().put("words", JSONArray(words)).put("case_sensitive", matchCase)
        if (pages != null) args.put("pages", numbers(pages))
        change("redact_mark", args)
        return comments().count { it.type == "Redact" } - before
    }

    override suspend fun apply() {
        checkNotSigned()
        change("redact_apply")
    }

    override suspend fun signatures(): List<PdfSignature> = call(commands) {
        val list = tool("sign_list").getJSONArray("signatures")
        (0 until list.length()).map { list.getJSONObject(it) }.filter { it.getBoolean("signed") }.map { s ->
            val rect = s.optJSONArray("rect")
            PdfSignature(
                field = s.getString("field"),
                signer = s.textOrNull("signer").orEmpty(),
                // The check needs the file's own bytes, and these are the decrypted ones.
                state = if (certificateLocked) SignatureState.Unknown else when (s.getString("status")) {
                    "valid" -> SignatureState.Valid
                    "unknown" -> SignatureState.Unknown
                    else -> SignatureState.Invalid
                },
                summary = if (certificateLocked) "Cannot be checked in a certificate-locked file"
                else s.textOrNull("summary").orEmpty(),
                date = s.textOrNull("date"),
                reason = s.textOrNull("reason"),
                location = s.textOrNull("location"),
                page = if (s.isNull("page")) null else s.getInt("page") - 1,
                rect = rect?.let { r -> pageRect((0 until 4).map { r.getDouble(it).toFloat() }) },
                changedAfter = !certificateLocked && s.getString("modification") == "disallowed",
            )
        }
    }

    private fun JSONObject.textOrNull(key: String): String? = if (isNull(key)) null else getString(key)

    override suspend fun sign(certificate: CertificateFile, request: SignRequest, to: OutputStream) {
        checkWritable()
        val args = JSONObject().put("id", File(certificate.path).absolutePath).put("password", certificate.password)
        request.reason?.let { args.put("reason", it) }
        request.location?.let { args.put("location", it) }
        request.place?.let { place ->
            size(place.page)
            val r = place.rect
            args.put("page", place.page + 1)
            args.put("rect", JSONArray(listOf(r.left, r.top, r.right, r.bottom).map { it.toDouble() }))
            place.imagePath?.let { args.put("graphic", JSONObject().put("image", File(it).absolutePath)) }
        }
        call(commands) {
            throughFile(to, ".pdf") {
                try {
                    tool("sign_document", args.put("out", it.path))
                } catch (e: MobileException) {
                    if (e.message.orEmpty().contains("password is incorrect")) throw WrongPassword()
                    throw e
                }
            }
            now = session.document(id)
            unsaved = false
        }
    }

    override suspend fun office(format: OfficeFormat, to: OutputStream) = call(commands) {
        throughFile(to, "." + format.extension) { tool("doc_export_office", JSONObject().put("path", it.path)) }
    }

    override suspend fun text(to: OutputStream) = call(commands) {
        throughFile(to, ".txt") { tool("doc_export_text", JSONObject().put("path", it.path)) }
    }

    override suspend fun reducedCopy(to: OutputStream): Boolean {
        checkNotSigned()
        return call(commands) {
            var written = false
            throughFile(to, ".pdf") { written = tool("doc_reduce", JSONObject().put("path", it.path)).getBoolean("written") }
            written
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

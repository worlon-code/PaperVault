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
import com.worloncode.papervault.core.model.engine.PdfAttachment
import com.worloncode.papervault.core.model.engine.PdfContent
import com.worloncode.papervault.core.model.engine.PdfLinks
import com.worloncode.papervault.core.model.engine.PdfMarks
import com.worloncode.papervault.core.model.engine.TextRecognizer
import com.worloncode.papervault.core.model.engine.PdfComment
import com.worloncode.papervault.core.model.engine.PdfDocument
import com.worloncode.papervault.core.model.engine.PdfInfo
import com.worloncode.papervault.core.model.engine.PdfText
import com.worloncode.papervault.engine.core.DocumentInfo
import com.worloncode.papervault.engine.core.MobileException
import com.worloncode.papervault.engine.core.MobileSession
import com.worloncode.papervault.engine.core.PageRecognizer
import com.worloncode.papervault.engine.core.RecognizedWord as EngineWord
import java.io.File
import java.io.OutputStream
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

internal class RustPdfDocument(
    private val session: MobileSession,
    opened: DocumentInfo,
    private val certificateLocked: Boolean,
    private val scratch: File,
    private val commands: CoroutineDispatcher,
    private val renders: CoroutineDispatcher,
    private val closing: CoroutineScope,
) : PdfDocument, PdfEditor, PdfForms, PdfSecurity, PdfRedactor, PdfSigning, PdfExport {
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
                canComment = it.allowsAnnotation && !certificateLocked,
                canFillForms = it.allowsFormFilling && !certificateLocked,
                fields = it.fields.toInt(),
            )
        }

    override val pages: Int get() = now.pages.size
    override val text: PdfText by lazy { SessionText(session, id, onPage) }
    override val editor: PdfEditor get() = this
    override val forms: PdfForms get() = this
    override val security: PdfSecurity get() = this
    override val redactor: PdfRedactor get() = this
    override val signing: PdfSigning get() = this
    override val export: PdfExport get() = this
    private val onPages by lazy { RustContent(this) }
    override val marks: PdfMarks get() = onPages
    override val content: PdfContent get() = onPages
    override val links: PdfLinks get() = onPages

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

    private val onPage = object : OnPage {
        override suspend fun <T> invoke(page: Int, block: (UInt) -> T): T {
            size(page) // an IndexOutOfBoundsException for a page that is not there
            return call(renders) { block(page.toUInt()) }
        }
    }

    override suspend fun render(page: Int, width: Int, area: PageArea?): PageImage =
        drawPage(session, id, size(page), page, width, area, onPage)

    override suspend fun outline(): List<OutlineEntry> = call(commands) {
        session.outline(id).map { OutlineEntry(it.title, it.level.toInt(), it.page?.toInt()) }
    }

    override suspend fun links(page: Int): List<PageLink> = onPage(page) { p ->
        session.links(id, p).map {
            PageLink(pageRect(it.rect), it.uri, it.page?.toInt(), it.top, it.index.toInt())
        }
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
        checkWritable()
        if (index !in session.attachments(id).indices) throw IndexOutOfBoundsException("No attachment $index")
        throughFile(to, write = { session.saveAttachment(id, index.toUInt(), it.path) })
    }

    override suspend fun save(to: OutputStream) {
        checkWritable()
        write(to)
    }

    private suspend fun write(to: OutputStream) = call(commands) {
        val args = JSONObject()
        // Saving to a new path rewrites the file, which would break its signatures.
        if (now.signed) args.put("full", false)
        throughFile(to, write = { tool("doc_save", args.put("path", it.path)) })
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
    private fun throughFile(
        to: OutputStream,
        suffix: String = ".tmp",
        write: (File) -> Unit,
        written: () -> Unit = {},
    ) {
        scratch.mkdirs()
        val file = File.createTempFile("out", suffix, scratch)
        try {
            // The engine writes a new file itself, so it must not exist.
            file.delete()
            write(file)
            written()
            // A tool may decide to write nothing.
            if (file.exists()) file.inputStream().use { it.copyTo(to) }
            to.flush()
        } finally {
            file.delete()
        }
    }

    // Changes. Pages are counted from 1 by the engine's tools.

    /** A tool that only reads. */
    internal suspend fun read(name: String, args: JSONObject): JSONObject = call(commands) { tool(name, args) }

    private fun tool(name: String, args: JSONObject = JSONObject()): JSONObject = try {
        JSONObject(session.execute(name, args.put("doc", id.toLong()).toString()))
    } catch (e: MobileException) {
        throwIfRefused(e)
        throw e
    }

    internal suspend fun change(name: String, args: JSONObject = JSONObject()): JSONObject = call(commands) {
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

    internal fun numbers(pages: List<Int>) = JSONArray(pages.map { size(it); it + 1 })

    override suspend fun rotate(pages: List<Int>, degrees: Int) {
        require(degrees % 90 == 0) { "degrees must be a multiple of 90" }
        change("page_rotate", JSONObject().put("pages", numbers(pages)).put("degrees", degrees))
    }

    override suspend fun delete(pages: List<Int>) {
        change("page_delete", JSONObject().put("pages", numbers(pages)))
    }

    override suspend fun move(pages: List<Int>, before: Int) {
        require(before in 0..this.pages) { "No page $before" }
        // The tool counts where to put them after they have been taken out.
        val to = before - pages.distinct().count { it < before } + 1
        change("page_move", JSONObject().put("pages", numbers(pages)).put("to", to))
    }

    override suspend fun insertBlank(before: Int, size: PageSize) {
        val args = JSONObject().put("at", before + 1)
        change("page_insert_blank", args.put("width", size.width.toDouble()).put("height", size.height.toDouble()))
    }

    override suspend fun insertFrom(path: String, before: Int, pages: List<Int>?) {
        require(pages == null || pages.isNotEmpty() && pages.all { it >= 0 }) { "No pages" }
        // Its lock would not come with its pages, even a lock that opens without a password.
        val locked = call(commands) {
            try {
                session.hasLock(File(path).absolutePath)
            } catch (e: MobileException.NeedsPassword) {
                true
            }
        }
        if (locked) throw NotAllowed("A locked file cannot be inserted")
        val args = JSONObject().put("path", File(path).absolutePath).put("at", before + 1)
        if (pages != null) args.put("pages", JSONArray(pages.map { it + 1 }))
        change("page_insert_file", args)
    }

    override suspend fun crop(pages: List<Int>, left: Float, top: Float, right: Float, bottom: Float) {
        require(left >= 0 && top >= 0 && right >= 0 && bottom >= 0) { "A crop only cuts inwards" }
        // The tool takes fractions of each page, so pages of one size go together. All are checked
        // before any is cropped.
        val bySize = pages.groupBy { size(it) }
        require(bySize.keys.all { left + right < it.width && top + bottom < it.height }) {
            "Nothing of a page would be left"
        }
        for ((size, same) in bySize) {
            val kept = listOf(left / size.width, top / size.height, 1 - right / size.width, 1 - bottom / size.height)
            val args = JSONObject().put("pages", numbers(same)).put("box", "crop")
            change("page_set_box", args.put("rect_fractions", JSONArray(kept.map { it.toDouble() })))
        }
    }

    override suspend fun extract(pages: List<Int>, to: OutputStream, allowUnlocked: Boolean) = call(commands) {
        checkWritable()
        require(pages.isNotEmpty()) { "No pages" }
        if (now.encrypted && !allowUnlocked) throw NotAllowed("The copy would have no password")
        val args = JSONObject().put("pages", numbers(pages)).put("open", false)
        throughFile(to, ".pdf", write = { tool("page_extract", args.put("out", it.path)) })
    }

    override suspend fun addTextLayer(recognizer: TextRecognizer): Int {
        val caller = currentCoroutineContext()
        return call(commands) {
            checkWritable()
            var failure: Throwable? = null
            val reader = object : PageRecognizer {
                override fun words(rgba: ByteArray, width: UInt, height: UInt): List<EngineWord>? {
                    if (!caller.isActive) return null
                    return try {
                        val w = width.toInt()
                        val h = height.toInt()
                        recognizer.words(PageImage(w, h, toArgb(rgba, w, h, w, h)))
                            .map { EngineWord(it.text, it.left, it.top, it.right, it.bottom) }
                            // Cancelled while reading the page: nothing is to be applied.
                            .takeIf { caller.isActive }
                    } catch (e: Throwable) {
                        // Must not cross into Rust: keep it for the caller.
                        failure = e
                        null
                    }
                }
            }
            val added = try {
                session.recognizeWithModel(id, reader)
            } catch (e: MobileException) {
                caller.ensureActive()
                failure?.let { throw it }
                throwIfRefused(e)
                throw e
            }
            now = session.document(id)
            if (added > 0u) unsaved = true
            added.toInt()
        }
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
            throughFile(
                to,
                ".pdf",
                write = {
                    try {
                        tool("sign_document", args.put("out", it.path))
                    } catch (e: MobileException) {
                        if (e.message.orEmpty().contains("password is incorrect")) throw WrongPassword()
                        throw e
                    }
                },
                // The document is signed from here on, whether or not the copy below succeeds.
                written = {
                    now = session.document(id)
                    unsaved = true
                },
            )
            unsaved = false
        }
    }

    override suspend fun office(format: OfficeFormat, to: OutputStream) = call(commands) {
        checkWritable()
        throughFile(to, "." + format.extension, write = { tool("doc_export_office", JSONObject().put("path", it.path)) })
    }

    override suspend fun text(to: OutputStream) = call(commands) {
        checkWritable()
        throughFile(to, ".txt", write = { tool("doc_export_text", JSONObject().put("path", it.path)) })
    }

    override suspend fun reducedCopy(to: OutputStream): Boolean {
        checkWritable()
        checkNotSigned()
        return call(commands) {
            var written = false
            throughFile(to, ".pdf", write = {
                written = tool("doc_reduce", JSONObject().put("path", it.path)).getBoolean("written")
            })
            written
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

}

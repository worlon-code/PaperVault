package com.worloncode.papervault.core.model.engine

import java.io.OutputStream

// Track 02 owns this package. Editing, forms, redaction, passwords, signing, export and office
// files are added here with their implementations; see docs/tracks/design/02-engine.md.
//
// Pages are counted from 0. Places on a page are in points from its top left corner, as the page
// is shown (turned pages included). Calls that can take long are suspending and main-safe.

/** What the engine refuses with. No other exception type leaves it on purpose. */
sealed class PdfError(message: String, cause: Throwable? = null) : Exception(message, cause)

class NeedsPassword : PdfError("This file needs a password")

class WrongPassword : PdfError("Wrong password")

/** The file is locked for a certificate: open it with one. */
class NeedsCertificate : PdfError("This file needs a certificate")

/** The certificate is not one the file was locked for. */
class WrongCertificate : PdfError("This certificate cannot open the file")

/** A kind of lock the engine has no way to open. */
class UnsupportedLock : PdfError("Cannot open this kind of lock yet")

class DamagedFile(cause: Throwable? = null) : PdfError("The file is damaged or not a PDF", cause)

/** The file's permissions, its signatures or how it was opened do not allow this. */
class NotAllowed(message: String = "This file does not allow that") : PdfError(message)

class EngineFailed(message: String, cause: Throwable? = null) : PdfError(message, cause)

data class PageSize(val width: Float, val height: Float)

/** A rectangle on a page, in points. */
data class PageRect(val left: Float, val top: Float, val right: Float, val bottom: Float)

/** Part of a page drawn at some width, in pixels of that drawing. */
data class PageArea(val x: Int, val y: Int, val width: Int, val height: Int)

/** Opaque ARGB pixels, row by row: what `Bitmap.setPixels` takes. */
class PageImage(val width: Int, val height: Int, val pixels: IntArray)

/** A `.p12` or `.pfx` file and its password. Not a data class: the password must not be printed. */
class CertificateFile(val path: String, val password: String)

data class PdfInfo(
    val name: String,
    val title: String? = null,
    val author: String? = null,
    val signed: Boolean = false,
    /** Locked with a password. */
    val passwordLocked: Boolean = false,
    /** Opened with a certificate: read-only, and saved only by [PdfDocument.saveUnprotectedCopy]. */
    val certificateLocked: Boolean = false,
    /** Why the document cannot be changed, if it cannot. */
    val readOnlyReason: String? = null,
    val canPrint: Boolean = true,
    val canCopy: Boolean = true,
    val canComment: Boolean = true,
    val canFillForms: Boolean = true,
    /** Interactive form fields. */
    val fields: Int = 0,
)

/** A bookmark; [level] 0 is the top. */
data class OutlineEntry(val title: String, val level: Int, val page: Int?)

data class PageLink(
    val rect: PageRect,
    /** A web or mail address. Show it before opening it. */
    val uri: String? = null,
    /** A page of this document, and where on it. */
    val page: Int? = null,
    val top: Float? = null,
    /** What [PdfLinks.removeLink] takes. Not the place in the list; read again after a change. */
    val index: Int = 0,
)

data class PdfComment(
    val page: Int,
    /** Its place among the page's comments. */
    val index: Int,
    /** The PDF subtype: `Highlight`, `Text`, `Ink` and so on. */
    val type: String,
    val rect: PageRect,
    val author: String? = null,
    val contents: String? = null,
    /** As the file writes it: `D:20261011171900Z`. */
    val modified: String? = null,
    /** 0xRRGGBB. */
    val color: Int? = null,
    val name: String? = null,
    val replyTo: String? = null,
)

data class PdfAttachment(val name: String, val description: String?, val size: Long?)

/**
 * One open file. Close it when done; [close] returns at once and frees in the background.
 *
 * Changes made through [editor], [forms], [security] and [redactor] stay in memory until [save].
 * After a change, read [info], [pages] and [size] again and draw again.
 */
interface PdfDocument : AutoCloseable {
    val info: PdfInfo
    val pages: Int
    val text: PdfText
    val editor: PdfEditor
    val forms: PdfForms
    val security: PdfSecurity
    val redactor: PdfRedactor
    val marks: PdfMarks
    val content: PdfContent
    val links: PdfLinks

    /**
     * Makes scanned pages searchable: [recognizer] reads the words of each page without text, and
     * they are added unseen. Returns how many pages gained text. Cancelling stops it with nothing
     * changed.
     */
    suspend fun addTextLayer(recognizer: TextRecognizer): Int
    val signing: PdfSigning
    val export: PdfExport

    /** Changes not yet written by [save]. */
    val unsaved: Boolean

    fun size(page: Int): PageSize

    /**
     * The page drawn [width] pixels wide, or only [area] of that drawing. Sticky notes are not
     * drawn: show them from [comments].
     */
    suspend fun render(page: Int, width: Int, area: PageArea? = null): PageImage

    suspend fun outline(): List<OutlineEntry>

    suspend fun links(page: Int): List<PageLink>

    suspend fun comments(): List<PdfComment>

    suspend fun attachments(): List<PdfAttachment>

    /** Writes attachment [index] of [attachments]. */
    suspend fun saveAttachment(index: Int, to: OutputStream)

    /**
     * Writes the whole file. A password-locked file stays locked. Throws [NotAllowed] for a
     * certificate-locked one.
     */
    suspend fun save(to: OutputStream)

    /**
     * For a certificate-locked file only: writes a copy with no lock at all. Warn first: the
     * certificate lock is gone from the copy, and signatures in it no longer verify.
     */
    suspend fun saveUnprotectedCopy(to: OutputStream)
}

interface PdfEngine {
    /**
     * Opens the PDF at [path]. Throws [NeedsPassword], [WrongPassword], [NeedsCertificate],
     * [WrongCertificate], [UnsupportedLock] or [DamagedFile].
     */
    suspend fun open(path: String, password: String? = null, certificate: CertificateFile? = null): PdfDocument

    /**
     * Writes one PDF from [inputs], in order. The result has no lock, so it is refused with
     * [NotAllowed] when an input is locked and [allowUnlocked] is false: warn first.
     */
    suspend fun combine(inputs: List<PdfInput>, to: OutputStream, allowUnlocked: Boolean = false)

    /**
     * Writes a new self-signed certificate with its key to [file] (a `.p12`, which the caller keeps
     * private). The password needs 8 characters or more.
     */
    suspend fun createCertificate(
        file: CertificateFile,
        name: String,
        email: String? = null,
        organization: String? = null,
        years: Int = 5,
    )
}

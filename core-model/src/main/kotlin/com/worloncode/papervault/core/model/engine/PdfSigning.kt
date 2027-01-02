package com.worloncode.papervault.core.model.engine

import java.io.OutputStream

enum class SignatureState {
    /** The signed bytes are intact and the signer's certificate is trusted. */
    Valid,

    /** Intact, but nothing says who the signer really is: a self-signed certificate, say. */
    Unknown,

    /** The signed bytes were changed, or the signature is broken. */
    Invalid,
}

data class PdfSignature(
    val field: String,
    val signer: String,
    val state: SignatureState,
    /** One sentence for the user, in English. */
    val summary: String,
    val date: String? = null,
    val reason: String? = null,
    val location: String? = null,
    /** Where it shows, for a visible signature. */
    val page: Int? = null,
    val rect: PageRect? = null,
    /** The file was changed after signing in a way the signature does not allow. */
    val changedAfter: Boolean = false,
)

/** Where a visible signature goes, and the picture it shows (a PNG or JPEG file). */
data class SignaturePlace(val page: Int, val rect: PageRect, val imagePath: String? = null)

data class SignRequest(
    /** Null signs without anything on the page. */
    val place: SignaturePlace? = null,
    val reason: String? = null,
    val location: String? = null,
)

interface PdfSigning {
    /** The signed signatures of the file, checked. */
    suspend fun signatures(): List<PdfSignature>

    /**
     * Signs with [certificate] and writes the signed file to [to]; the document then shows it.
     * Throws [WrongPassword] for the certificate's password.
     */
    suspend fun sign(certificate: CertificateFile, request: SignRequest, to: OutputStream)
}

enum class OfficeFormat(val extension: String) { Word("docx"), Excel("xlsx"), PowerPoint("pptx") }

interface PdfExport {
    /** The text, headings and tables, as an office file. Fonts and drawings are only partly kept. */
    suspend fun office(format: OfficeFormat, to: OutputStream)

    /** The pages' text, separated by form feeds. */
    suspend fun text(to: OutputStream)

    /**
     * Writes a copy with smaller pictures and no unused objects. False, with nothing written, when
     * it would not be smaller. Signed files are refused with [NotAllowed].
     */
    suspend fun reducedCopy(to: OutputStream): Boolean
}

package com.worloncode.papervault.core.model.engine

// Changing an open document. Every call throws [NotAllowed] where the file does not permit it.

/** The pages of an open document, and taking changes back. */
interface PdfEditor {
    /** Turns [pages] clockwise by [degrees], a multiple of 90. */
    suspend fun rotate(pages: List<Int>, degrees: Int)

    suspend fun delete(pages: List<Int>)

    /** Moves [pages] to stand before the page now at [before]; [PdfDocument.pages] puts them last. */
    suspend fun move(pages: List<Int>, before: Int)

    suspend fun insertBlank(before: Int, size: PageSize)

    /** Inserts the pages of the PDF at [path], all of them or [pages]. It must not be locked. */
    suspend fun insertFrom(path: String, before: Int, pages: List<Int>? = null)

    /** Cuts the shown part of [pages] in by these many points from each side. Nothing is removed. */
    suspend fun crop(pages: List<Int>, left: Float, top: Float, right: Float, bottom: Float)

    /**
     * Writes [pages] as a new PDF, leaving this one as it is. The copy has no lock, so a
     * password-locked file is refused with [NotAllowed] unless [allowUnlocked]: warn first.
     */
    suspend fun extract(pages: kotlin.collections.List<Int>, to: java.io.OutputStream, allowUnlocked: Boolean = false)

    /** False when there is nothing to take back. */
    suspend fun undo(): Boolean

    suspend fun redo(): Boolean
}

enum class FieldKind { Text, CheckBox, Radio, Combo, List, Button, Signature }

/** One place a field is filled; a radio group has several with one [field] name. */
data class FormWidget(
    val field: String,
    val kind: FieldKind,
    val page: Int,
    val rect: PageRect,
    val value: String? = null,
    /** Check boxes and radio buttons: what this one stands for, and whether it is on. */
    val export: String? = null,
    val on: Boolean = false,
    /** Choice fields: value to label, in order. */
    val options: kotlin.collections.List<Pair<String, String>> = emptyList(),
    val readOnly: Boolean = false,
    val multiline: Boolean = false,
    val password: Boolean = false,
    val maxLength: Int? = null,
    /** A choice field where other text may be typed. */
    val editable: Boolean = false,
    val multiSelect: Boolean = false,
)

sealed interface FieldValue {
    data class Text(val text: String) : FieldValue

    data class Check(val on: Boolean) : FieldValue

    /** A radio group's chosen [FormWidget.export], or null for none. */
    data class Radio(val export: String?) : FieldValue

    data class Choice(val values: kotlin.collections.List<String>) : FieldValue
}

interface PdfForms {
    suspend fun widgets(): List<FormWidget>

    /** Sets fields by [FormWidget.field] name, as one change. */
    suspend fun fill(values: Map<String, FieldValue>)

    /** Makes filled fields part of the page: they can no longer be changed. */
    suspend fun flatten()
}

/** What someone who opens the file with [PdfSecurity.protect]'s open password may do. */
data class Allowed(val print: Boolean = true, val copy: Boolean = true, val change: Boolean = true)

interface PdfSecurity {
    /**
     * Locks the file with AES-256 from the next save on. [openPassword] is asked to open it.
     * [ownerPassword] is needed to change the lock, and is what makes [allowed] restrict anything.
     */
    suspend fun protect(openPassword: String?, ownerPassword: String? = null, allowed: Allowed = Allowed())

    /** Removes the password lock from the next save on. */
    suspend fun unprotect()
}

/** Removing content for good: mark first, then [apply], then save. */
interface PdfRedactor {
    /** Marks an area of a page. */
    suspend fun mark(page: Int, area: PageRect)

    /** Marks every place [words] stand, on [pages] or all of them. Returns how many marks. */
    suspend fun markText(words: List<String>, pages: List<Int>? = null, matchCase: Boolean = false): Int

    /** Removes what is under the marks. Nothing is removed before this. */
    suspend fun apply()
}

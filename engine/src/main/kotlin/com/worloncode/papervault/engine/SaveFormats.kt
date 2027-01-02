package com.worloncode.papervault.engine

import com.worloncode.papervault.engine.core.DocumentKind

/**
 * What [save][com.worloncode.papervault.core.model.engine.OfficeDocument.save] can write: the file's
 * own kind only, so that saving never quietly drops formulas, formatting or a password. Empty when
 * there is no safe way.
 */
internal fun savesAs(kind: DocumentKind, fileName: String, passwordLocked: Boolean): List<String> {
    val own = fileName.substringAfterLast('.', "").lowercase()
    return when (kind) {
        DocumentKind.WORD -> {
            // Only these are written back with their password.
            val kept = if (passwordLocked) listOf("docx", "odt") else listOf("docx", "odt", "rtf", "md", "txt")
            listOf(if (own in kept) own else "docx")
        }
        // The engine cannot lock a workbook again, and reads no formulas from .xlsb.
        DocumentKind.SHEETS -> when {
            passwordLocked || own == "xlsb" -> emptyList()
            own == "csv" -> listOf("csv")
            else -> listOf("xlsx")
        }
        DocumentKind.SLIDES, DocumentKind.PDF -> emptyList()
    }
}

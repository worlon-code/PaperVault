package com.worloncode.papervault.core.model.engine

import java.io.OutputStream

// Track 02 owns this package and widens it: text, search, outline, links, forms, signing, office.

class WrongPassword : Exception("Wrong password")

class NeedsPassword : Exception("This file needs a password")

data class PageSize(val width: Float, val height: Float)

interface PdfDocument : AutoCloseable {
    val pages: Int
    fun size(page: Int): PageSize
    /** ARGB pixels, row by row, of the page drawn [width] wide. */
    suspend fun render(page: Int, width: Int): IntArray
    suspend fun save(to: OutputStream)
}

interface PdfEngine {
    /** Throws [NeedsPassword] or [WrongPassword]. */
    suspend fun open(path: String, password: String? = null): PdfDocument
}

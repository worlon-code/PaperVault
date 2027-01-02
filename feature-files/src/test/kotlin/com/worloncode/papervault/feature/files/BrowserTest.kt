package com.worloncode.papervault.feature.files

import com.worloncode.papervault.core.model.FileEntry
import org.junit.Assert.*
import org.junit.Test

class BrowserTest {
    private val folder = FileEntry("/root/Docs", true)
    private val pdf = FileEntry("/root/Report.PDF", false, 11000000, 1000)
    private val other = FileEntry("/root/pic.jpg", false, 2, 100)
    private val files = listOf(other, pdf, folder)

    @Test fun restrictionsKeepFoldersAndMatchCase() {
        val browser = Browser(listOf(".pdf"), false)
        assertEquals(listOf(folder, pdf), browser.visible(files))
        browser.query = "REPORT"
        assertEquals(listOf(pdf), browser.visible(files))
        browser.query = ""
        browser.large = true
        assertEquals(listOf(pdf), browser.visible(files))
    }

    @Test fun singleAndMultipleSelection() {
        val one = Browser(emptyList(), false)
        one.select(pdf)
        one.select(other)
        assertEquals(listOf(other.path), one.selection.toList())
        val several = Browser(emptyList(), true)
        several.select(pdf)
        several.select(other)
        assertEquals(listOf(pdf.path, other.path), several.selection.toList())
        several.select(pdf)
        assertEquals(listOf(other.path), several.selection.toList())
    }

    @Test fun sortKeepsFoldersFirst() {
        val browser = Browser(emptyList(), true)
        browser.orderBy(Order.Size)
        assertEquals(listOf(folder, other, pdf), browser.visible(files))
        browser.orderBy(Order.Size)
        assertEquals(listOf(folder, pdf, other), browser.visible(files))
    }
}

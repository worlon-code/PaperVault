package com.worloncode.papervault.feature.files

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ArchiveTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun roundTripAndEscape() = runBlocking {
        val root = temp.newFolder("phone")
        val store = DeviceFiles(listOf(root), temp.newFolder("private"))
        val archive = Archive(store)
        val folder = File(root, "docs").apply { mkdir() }
        File(folder, "a.txt").writeText("demo")
        val zip = archive.compress(listOf(folder.path), root, "test.zip")
        val extracted = archive.extract(zip, root)
        assertEquals("demo", File(extracted, "docs/a.txt").readText())
        val bad = File(root, "bad.zip")
        ZipOutputStream(bad.outputStream()).use {
            it.putNextEntry(ZipEntry("../outside"))
            it.write(1)
        }
        assertTrue(runCatching { archive.extract(bad, root) }.isFailure)
        assertFalse(File(root, "bad").exists())
        assertFalse(File(root, "outside").exists())
    }
}

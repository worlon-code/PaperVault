package com.worloncode.papervault.feature.files

import com.worloncode.papervault.core.model.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DeviceFilesTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun listingAndPathSafety() = runBlocking {
        val root = temp.newFolder("phone")
        val store = DeviceFiles(listOf(root), temp.newFolder("private"))
        val folder = store.createFolder(root.path, "Sample")
        val file = File(folder.path, "a.pdf")
        store.openWrite(file.path).use { it.write(byteArrayOf(1, 2)) }
        File(folder.path, ".hidden").writeText("hidden")
        assertEquals(1, store.list(folder.path).size)
        assertEquals(2, store.list(folder.path, true).size)
        assertNull(store.entry(File(root, "missing").path))
        assertEquals(2L, store.entry(file.path)?.size)
        assertTrue(runCatching { store.createFolder(root.path, "../outside") }.isFailure)
        assertTrue(runCatching { store.openWrite(file.path) }.isFailure)
        assertTrue(runCatching { store.list(temp.root.path) }.isFailure)
        assertTrue(runCatching { store.rename(file.path, "../file") }.isFailure)
        assertArrayEquals(byteArrayOf(1, 2), store.openRead(file.path).use { it.readBytes() })
    }
}

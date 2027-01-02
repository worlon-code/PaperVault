package com.worloncode.papervault.feature.files

import com.worloncode.papervault.core.model.*
import com.worloncode.papervault.core.model.fake.FakeLibrary
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileSaverTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun failedWritePreservesExistingFile() = runBlocking {
        val root = temp.newFolder("phone")
        val private = temp.newFolder("private")
        val saver = FileSaver(DeviceFiles(listOf(root), private), FakeLibrary())
        val target = SaveTarget.Phone(root.path)
        val path = saver.save("a.pdf", target) { it.write(1) }!!
        val failed = runCatching {
            saver.save("a.pdf", target, Conflict.Replace) {
                it.write(2)
                error("Interrupted")
            }
        }
        assertTrue(failed.isFailure)
        assertArrayEquals(byteArrayOf(1), File(path).readBytes())
        assertNull(saver.save("a.pdf", target, Conflict.Skip) { it.write(3) })
        assertEquals("a (2).pdf", File(saver.save("a.pdf", target) { it.write(4) }!!).name)
        assertEquals(2, root.listFiles()!!.size)
    }

    @Test fun replacesSameLibraryCopy() = runBlocking {
        val root = temp.newFolder("phone")
        val library = FakeLibrary()
        val saver = FileSaver(DeviceFiles(listOf(root), temp.newFolder("private")), library)
        val target = SaveTarget.Library(null)
        val path = saver.save("a.pdf", target) { it.write(1) }!!
        val id = library.all().single().id
        assertEquals(path, saver.save("a.pdf", target, Conflict.Replace) { it.write(2) })
        assertEquals(id, library.all().single().id)
        assertArrayEquals(byteArrayOf(2), File(path).readBytes())
    }
}

package com.worloncode.papervault.feature.files

import com.worloncode.papervault.core.model.Conflict
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TransfersTest {
    @get:Rule val temp = TemporaryFolder()
    private val day = 86400000L

    @Test fun expiresFromMoveNotFileDateOrForwardClockChange() = runBlocking {
        val root = temp.newFolder("phone")
        val private = temp.newFolder("private")
        var now = Tick(7, 1000, 1767225600000L)
        val clock = BinClock { now }
        val store = DeviceFiles(listOf(root), private, clock)
        val old = File(root, "old.pdf").apply { writeText("example") }
        assertTrue(old.setLastModified(946684800000L))
        assertTrue(old.lastModified() < now.wall - 30 * day)
        store.delete(listOf(old.path)).collect()
        assertFalse(old.exists())
        now = now.copy(wall = now.wall + 365 * day)
        assertEquals(1, store.recycled().size)
        now = now.copy(elapsed = 1000 + 30 * day - 1)
        assertEquals(1, DeviceFiles(listOf(root), private, clock).recycled().size)
        now = now.copy(elapsed = 1000 + 30 * day)
        assertTrue(store.recycled().isEmpty())
    }

    @Test fun rebootDoesNotCauseEarlyExpiry() = runBlocking {
        val root = temp.newFolder("phone")
        val private = temp.newFolder("private")
        var now = Tick(7, 1000, 1000)
        val store = DeviceFiles(listOf(root), private, BinClock { now })
        val file = File(root, "file").apply { writeText("sample") }
        store.delete(listOf(file.path)).collect()
        now = now.copy(elapsed = 1000 + 10 * day)
        assertEquals(1, store.recycled().size)
        now = Tick(8, 500, 900 * day)
        assertEquals(1, store.recycled().size)
        now = now.copy(elapsed = 500 + 20 * day - 1)
        assertEquals(1, store.recycled().size)
        now = now.copy(elapsed = 500 + 20 * day)
        assertTrue(store.recycled().isEmpty())
    }

    @Test fun separateRecycledCopiesRestoreIndependently() = runBlocking {
        val root = temp.newFolder("phone")
        val store = DeviceFiles(listOf(root), temp.newFolder("private"))
        val file = File(root, "file.txt")
        for (text in listOf("one", "two")) {
            file.writeText(text)
            store.delete(listOf(file.path)).collect()
        }
        val entries = store.recycled()
        assertEquals(2, entries.size)
        assertNotEquals(entries.first().path, entries.last().path)
        store.restore(entries.map { it.path }) { Conflict.KeepBoth }.collect()
        assertEquals(setOf("one", "two"), root.listFiles()!!.filter { it.isFile }.map { it.readText() }.toSet())
    }

    @Test fun copyMoveAndRename() = runBlocking {
        val root = temp.newFolder("phone")
        val store = DeviceFiles(listOf(root), temp.newFolder("private"))
        val target = File(root, "out").apply { mkdir() }
        val file = File(root, "file.txt").apply { writeText("demo") }
        store.copy(listOf(file.path), target.path) { Conflict.KeepBoth }.collect()
        assertEquals("demo", File(target, file.name).readText())
        store.move(listOf(file.path), target.path) { Conflict.KeepBoth }.collect()
        assertFalse(file.exists())
        val renamed = store.rename(File(target, "file (2).txt").path, "test.txt")
        assertEquals("demo", File(renamed.path).readText())
        assertTrue(runCatching { store.copy(listOf(target.path), target.path) { Conflict.Replace }.collect() }.isFailure)
    }

    @Test fun changedChildDuringConfirmationSurvives() = runBlocking {
        val root = temp.newFolder("phone")
        val store = DeviceFiles(listOf(root), temp.newFolder("private"))
        val source = File(root, "docs").apply { mkdir() }
        File(source, "file").writeText("source")
        val output = File(root, "output").apply { mkdir() }
        val old = File(output, "docs").apply { mkdir() }
        val file = File(old, "file").apply { writeText("before") }
        val result = runCatching {
            store.copy(listOf(source.path), output.path) {
                file.writeText("newer and longer")
                Conflict.Replace
            }.collect()
        }
        assertTrue(result.isFailure)
        assertEquals("newer and longer", file.readText())
        assertEquals("source", File(source, "file").readText())
    }

    @Test fun rejectOverlappingTargetsBeforeAnyWrite() = runBlocking {
        val root = temp.newFolder("phone")
        val store = DeviceFiles(listOf(root), temp.newFolder("private"))
        val a = File(root, "a").apply { mkdir() }
        val b = File(root, "b").apply { mkdir() }
        val first = File(a, "report").apply { writeText("first") }
        val second = File(b, "report").apply { writeText("second") }
        val result = runCatching {
            store.move(listOf(first.path, second.path), b.path) { Conflict.Replace }.collect()
        }
        assertTrue(result.isFailure)
        assertEquals("first", first.readText())
        assertEquals("second", second.readText())
        assertTrue(runCatching { store.copy(listOf(second.path), b.path) { Conflict.Replace }.collect() }.isFailure)
        assertEquals("second", second.readText())
    }

    @Test fun interruptedRecycleWithBothVersionsKeepsBoth() = runBlocking {
        val root = temp.newFolder("phone")
        val private = temp.newFolder("private")
        var now = Tick(7, 1000)
        val store = DeviceFiles(listOf(root), private, BinClock { now })
        val source = File(root, "file").apply { writeText("original") }
        store.delete(listOf(source.path)).collect()
        val record = File(private, "recycle").listFiles()!!.single()
        val data = java.util.Properties()
        record.inputStream().use(data::load)
        data.setProperty("pending", "true")
        record.outputStream().use { data.store(it, null) }
        source.writeText("new version")
        now = now.copy(elapsed = 1000 + 60 * day)
        val entry = store.recycled().single()
        assertTrue(store.bin.details(entry.path)!!.needsDecision)
        assertEquals("new version", source.readText())
        assertEquals("original", File(entry.path).readText())
    }

    @Test fun backwardsElapsedTimeCannotAdvanceExpiry() = runBlocking {
        val root = temp.newFolder("phone")
        var now = Tick(7, 0)
        val store = DeviceFiles(listOf(root), temp.newFolder("private"), BinClock { now })
        val file = File(root, "old").apply { writeText("sample") }
        store.delete(listOf(file.path)).collect()
        now = Tick(7, 20 * day)
        assertEquals(1, store.recycled().size)
        now = Tick(7, day)
        assertEquals(1, store.recycled().size)
        now = Tick(7, 12 * day)
        assertEquals(1, store.recycled().size)
        now = Tick(7, 30 * day)
        assertTrue(store.recycled().isEmpty())
    }

    @Test fun cancelDuringCopyPreservesBothSides() = runBlocking {
        val root = temp.newFolder("phone")
        val store = DeviceFiles(listOf(root), temp.newFolder("private"))
        val target = File(root, "out").apply { mkdir() }
        val source = File(root, "file").apply { writeBytes(ByteArray(200000)) }
        val previous = File(target, "file").apply { writeText("keep") }
        val task = launch {
            store.transfers.transfer(listOf(source.path), target.path, false, { Conflict.Replace }) {
                cancel()
            }.collect()
        }
        task.join()
        assertTrue(task.isCancelled)
        assertEquals("keep", previous.readText())
        assertEquals(200000L, source.length())
        assertEquals(1, target.listFiles()!!.size)
    }
}

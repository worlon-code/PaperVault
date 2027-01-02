package com.worloncode.papervault.feature.reader

import com.worloncode.papervault.core.model.LibraryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files

class IncomingTest {
    private val dir = Files.createTempDirectory("incoming").toFile().apply { deleteOnExit() }
    private val own = "com.worloncode.papervault"

    private fun accepts(scheme: String?, authority: String?, holder: String? = "com.example.mail") =
        acceptableAddress(scheme, authority, own) { holder }

    @Test fun onlyOtherAppsContentIsAccepted() {
        assertTrue(accepts("content", "com.example.mail.files"))
        assertTrue(accepts("content", "gone.provider", holder = null))
        assertFalse(accepts("file", "com.example.mail.files"))
        assertFalse(accepts("content", null))
        assertFalse(accepts("content", "$own.backup"))
        assertFalse(accepts("content", "0@$own.backup"))
        assertFalse(accepts("content", "0@other.name", holder = own))
    }

    @Test fun theSendersNameCannotLeaveTheFolder() {
        assertEquals("passwd.pdf", safeName("../../etc/passwd"))
        assertEquals("Bill.PDF", safeName("Bill.PDF"))
        assertEquals("Document.pdf", safeName(".."))
        assertEquals("Document.pdf", safeName(null))
        assertEquals("ab.xml", safeName("a:b.xml", "file", null))
    }

    @Test fun theCopyHoldsTheSameBytes() {
        val copy = copyIn("hello".byteInputStream(), File(dir, "one"), "a.pdf", 100)
        assertEquals("hello", copy.readText())
    }

    @Test fun aCopyTooLargeOrStoppedLeavesNothing() {
        val big = File(dir, "big")
        assertTrue(runCatching { copyIn("hello".byteInputStream(), big, "a.pdf", 3) }.exceptionOrNull() is IOException)
        assertFalse(big.exists())
        val stopped = File(dir, "stopped")
        runCatching { copyIn("hello".byteInputStream(), stopped, "a.pdf", 100) { error("stop") } }
        assertFalse(stopped.exists())
    }

    @Test fun onlyOldCopiesAreRemoved() {
        val root = File(dir, "cache")
        val old = copyIn("a".byteInputStream(), File(root, "old"), "a.pdf", 10)
        val new = copyIn("b".byteInputStream(), File(root, "new"), "b.pdf", 10)
        val now = System.currentTimeMillis()
        old.parentFile!!.setLastModified(now - 2 * KEEP_COPIES_MS)
        cleanOld(root, now)
        assertFalse(old.exists())
        assertTrue(new.exists())
    }

    @Test fun aFileAlreadyInTheLibraryIsFound() {
        val held = File(dir, "held.pdf").apply { writeText("same") }
        val other = File(dir, "other.pdf").apply { writeText("diff") }
        val copy = File(dir, "copy.pdf").apply { writeText("same") }
        val items = listOf(
            LibraryItem("1", "other", false, sourcePath = other.path),
            LibraryItem("2", "held", false, sourcePath = held.path),
        )
        assertEquals(held.path, inLibrary(copy, items))
        assertNull(inLibrary(copy, items.take(1)))
    }

    @Test
    fun longNamesInOtherScriptsFitAFileName() {
        val telugu = safeName("\u0c05".repeat(150) + ".pdf")
        assertTrue(telugu.toByteArray().size <= 200)
        assertTrue(telugu.endsWith(".pdf"))
        val emoji = safeName("\uD83D\uDCC4".repeat(80) + ".pdf")
        assertTrue(emoji.toByteArray().size <= 200)
        assertTrue(emoji[0].isHighSurrogate())
    }

    @Test
    fun anotherAppCannotFillThePhone() {
        assertEquals(0L, copyLimit(0))
        assertEquals(500L, copyLimit(1000))
        assertEquals(1L shl 30, copyLimit(Long.MAX_VALUE))
    }
}

package com.worloncode.papervault.core.model

import com.worloncode.papervault.core.model.engine.NeedsPassword
import com.worloncode.papervault.core.model.engine.TextRange
import com.worloncode.papervault.core.model.engine.WrongPassword
import com.worloncode.papervault.core.model.fake.FakePdfEngine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EngineContractsTest {
    @Test
    fun aLockedFileAsksForItsPassword() {
        val engine = FakePdfEngine(passwords = mapOf("/a.pdf" to "secret"))
        assertThrows(NeedsPassword::class.java) { runTest { engine.open("/a.pdf") } }
        assertThrows(WrongPassword::class.java) { runTest { engine.open("/a.pdf", "other") } }
        runTest { assertEquals(true, engine.open("/a.pdf", "secret").info.passwordLocked) }
    }

    @Test
    fun foundTextCanBeHighlightedAndCopied() = runTest {
        FakePdfEngine(listOf("one two One")).open("/a.pdf").use { document ->
            val hits = document.text.find(0, "one")
            assertEquals(listOf(TextRange(0, 0, 3), TextRange(0, 8, 11)), hits.map { it.range })
            assertEquals("One", document.text.textOf(hits[1].range))
            assertEquals(1, document.text.find(0, "one", matchCase = true).size)
        }
    }
}

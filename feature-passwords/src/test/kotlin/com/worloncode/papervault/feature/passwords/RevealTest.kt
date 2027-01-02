package com.worloncode.papervault.feature.passwords

import com.worloncode.papervault.core.model.IdentityGate
import com.worloncode.papervault.core.model.PasswordVault
import com.worloncode.papervault.core.model.SaveResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Every password here is made up.
class RevealTest {
    private class Gate(var answer: Boolean) : IdentityGate {
        var askedTheQuestion: Boolean? = null
        override suspend fun confirm(reason: String, askSecurityQuestion: Boolean): Boolean {
            askedTheQuestion = askSecurityQuestion
            return answer
        }
    }

    private val vault = RoomPasswordVault(FakePasswordDao(), FakeDocumentDao(), FakeCipher())
    private val reveal = Reveal()
    private fun saved() = runBlocking { (vault.add("Made up", "blue-kite-7") as SaveResult.Saved).id }

    @Test
    fun `nothing is shown or read when the check says no`() = runBlocking {
        val id = saved()
        val gate = Gate(false)
        reveal.show(vault, gate, id, "test")
        assertNull(reveal.shown)
        assertNull(reveal.read(vault, gate, id, null, "test"))
    }

    @Test
    fun `a passed check shows it, with the security question asked`() = runBlocking {
        val gate = Gate(true)
        reveal.show(vault, gate, saved(), "test")
        assertEquals("blue-kite-7", reveal.shown)
        assertEquals(true, gate.askedTheQuestion)
        reveal.hide()
        assertNull(reveal.shown)
    }

    @Test
    fun `leaving while it is being read shows nothing`() = runBlocking {
        val id = saved()
        val slow = object : PasswordVault by vault {
            override suspend fun reveal(id: Long, oldId: Long?): String? {
                reveal.hide()
                return vault.reveal(id, oldId)
            }
        }
        reveal.show(slow, Gate(true), id, "test")
        assertNull(reveal.shown)
    }

    @Test
    fun `an old version is read only after the check`() = runBlocking {
        val id = saved()
        vault.change(id, "red-kite-8")
        val old = vault.history(id).single().id
        assertNull(reveal.read(vault, Gate(false), id, old, "test"))
        assertEquals("blue-kite-7", reveal.read(vault, Gate(true), id, old, "test"))
    }
}

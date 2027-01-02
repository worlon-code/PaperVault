package com.worloncode.papervault.feature.passwords

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnlockFlowTest {
    private val cipher = FakeCipher()
    private val documents = FakeDocumentDao()
    private val vault = RoomPasswordVault(FakePasswordDao(), documents, cipher, Dispatchers.Unconfined) { 0 }
    private val tried = mutableListOf<String>()
    private var right = "right one"
    private var broken = false

    private fun flow() = UnlockFlow("/nowhere/locked.pdf", vault) { password ->
        tried += password
        when {
            broken -> Opening.Failed
            password == right -> Opening.Opens
            else -> Opening.WrongPassword
        }
    }

    private suspend fun names() = vault.entries.first().map { it.name }
    private fun rememberedValue() = documents.remembered["/nowhere/locked.pdf"]?.let { cipher.decrypt(it.locked) }

    @Test fun `a saved password opens the file without asking`() = runBlocking {
        vault.add("Alpha", "wrong one")
        vault.add("Bank", right)
        val flow = flow()
        flow.start()
        val state = flow.state.value
        assertEquals(UnlockPhase.Done, state.phase)
        assertEquals(right, state.password)
        assertEquals("Bank", state.savedName)
        assertEquals(2, state.trying)
        assertEquals(right, rememberedValue())
    }

    @Test fun `asks when nothing saved opens it`() = runBlocking {
        vault.add("Alpha", "wrong one")
        val flow = flow()
        flow.start()
        assertEquals(UnlockPhase.Ask, flow.state.value.phase)
        assertTrue(flow.state.value.allFailed)

        val empty = UnlockFlow("/nowhere/other.pdf", RoomPasswordVault(FakePasswordDao(), FakeDocumentDao(), cipher, Dispatchers.Unconfined)) { Opening.WrongPassword }
        empty.start()
        assertEquals(UnlockPhase.Ask, empty.state.value.phase)
        assertFalse(empty.state.value.allFailed)
    }

    @Test fun `a wrong typed password is neither saved nor remembered`() = runBlocking {
        val flow = flow()
        flow.start()
        flow.open("guess", save = true, name = "Bank")
        assertEquals(UnlockNote.WrongPassword, flow.state.value.note)
        assertEquals(UnlockPhase.Ask, flow.state.value.phase)
        assertTrue(names().isEmpty())
        assertNull(rememberedValue())
        assertFalse(flow.state.value.busy)
    }

    @Test fun `a typed password is saved after it opens the file`() = runBlocking {
        val flow = flow()
        flow.start()
        flow.open(right, save = true, name = " Bank ")
        assertEquals(UnlockPhase.Done, flow.state.value.phase)
        assertEquals(listOf("Bank"), names())
        assertNull(flow.state.value.savedName)
    }

    @Test fun `without save it is only remembered for the file`() = runBlocking {
        val flow = flow()
        flow.start()
        flow.open(right, save = false, name = "")
        assertEquals(UnlockPhase.Done, flow.state.value.phase)
        assertTrue(names().isEmpty())
        assertEquals(right, rememberedValue())
    }

    @Test fun `saving needs a name that is free`() = runBlocking {
        vault.add("Bank", "wrong one")
        val flow = flow()
        flow.start()
        tried.clear()
        flow.open(right, save = true, name = " ")
        assertEquals(UnlockNote.NameNeeded, flow.state.value.note)
        assertTrue(tried.isEmpty())
        flow.open(right, save = true, name = "Bank")
        assertEquals(UnlockNote.NameTaken, flow.state.value.note)
        assertEquals(UnlockPhase.Ask, flow.state.value.phase)
        flow.open(right, save = true, name = "Work")
        assertEquals(UnlockPhase.Done, flow.state.value.phase)
    }

    @Test fun `spaces are tried as typed and then trimmed`() = runBlocking {
        val flow = flow()
        flow.start()
        flow.open("$right  ", save = false, name = "")
        assertEquals(listOf("$right  ", right), tried)
        assertEquals(right, flow.state.value.password)

        tried.clear()
        right = " spaced "
        val other = flow()
        other.open(" spaced ", save = false, name = "")
        assertEquals(" spaced ", other.state.value.password)
    }

    @Test fun `trying can be left for the saved list, and a saved one typed again is said`() = runBlocking {
        vault.add("Bank", right)
        val flow = flow()
        flow.choose()
        assertEquals(UnlockPhase.Saved, flow.state.value.phase)
        flow.type()
        flow.open(right, save = true, name = "Again")
        assertEquals("Bank", flow.state.value.alreadySaved)
        flow.changeTyped()
        assertNull(flow.state.value.alreadySaved)
        flow.open(right, save = true, name = "Again")
        flow.useSaved()
        assertEquals(UnlockPhase.Done, flow.state.value.phase)
        assertEquals("Bank", flow.state.value.savedName)
        assertEquals(listOf("Bank"), names())
    }

    @Test fun `picking a saved password tries only that one`() = runBlocking {
        vault.add("Alpha", "wrong one")
        vault.add("Bank", right)
        val flow = flow()
        flow.choose()
        val (alpha, bank) = vault.entries.first()
        flow.pick(alpha)
        assertEquals(UnlockNote.WrongPassword, flow.state.value.note)
        flow.pick(bank)
        assertEquals("Bank", flow.state.value.savedName)
        assertEquals(listOf("wrong one", right), tried)
    }

    @Test fun `a file no password can open stops the tries`() = runBlocking {
        vault.add("Alpha", "one")
        vault.add("Beta", "two")
        broken = true
        val flow = flow()
        flow.start()
        assertEquals(UnlockPhase.CannotOpen, flow.state.value.phase)
        assertEquals(1, tried.size)
        flow.choose()
        assertEquals(UnlockPhase.CannotOpen, flow.state.value.phase)
    }

    @Test fun `the file opens even when the phone cannot save the password`() = runBlocking {
        val flow = flow()
        flow.start()
        cipher.broken = true
        flow.open(right, save = true, name = "Bank")
        assertEquals(UnlockPhase.Done, flow.state.value.phase)
        assertTrue(flow.state.value.notSaved)
    }

    @Test fun `a try left behind changes nothing`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val flow = UnlockFlow("/nowhere/locked.pdf", vault) { gate.await(); Opening.Opens }
        flow.choose()
        flow.type()
        val trying = launch(start = CoroutineStart.UNDISPATCHED) { flow.open("typed", save = true, name = "Bank") }
        flow.choose()
        gate.complete(Unit)
        trying.join()
        assertEquals(UnlockPhase.Saved, flow.state.value.phase)
        assertFalse(flow.state.value.busy)
        assertTrue(names().isEmpty())
        assertNull(rememberedValue())
    }

    @Test fun `the state never prints a password`() = runBlocking {
        val flow = flow()
        flow.open(right, save = false, name = "")
        assertFalse(flow.state.value.toString().contains(right))
    }
}

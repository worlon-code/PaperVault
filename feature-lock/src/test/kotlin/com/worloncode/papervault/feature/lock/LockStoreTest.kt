package com.worloncode.papervault.feature.lock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Every PIN and answer here is made up.
class LockStoreTest {
    private val phone = Phone0()
    private val store = phone.store()

    @Test
    fun `a PIN verifies and another does not`() {
        assertTrue(store.setPin("2468"))
        assertEquals(Check.Right, store.checkPin("2468"))
        assertEquals(Check.Wrong(4), store.checkPin("1357"))
        assertFalse(phone.values.map.values.any { "2468" in it })
    }

    @Test
    fun `only four digits make a PIN`() {
        listOf("123", "12345", "12a4", "").forEach { assertFalse(it, store.setPin(it)) }
        assertFalse(store.hasPin)
    }

    @Test
    fun `an answer ignores case and outer spaces`() {
        assertTrue(store.setQuestion("Made-up question?", "  Blue Kite "))
        assertEquals("Made-up question?", store.question())
        assertEquals(Check.Right, store.checkAnswer("blue kite"))
        assertEquals(Check.Wrong(4), store.checkAnswer("bluekite"))
    }

    @Test
    fun `a short answer or empty question is refused`() {
        assertFalse(store.setQuestion("Made-up question?", " a "))
        assertFalse(store.setQuestion("  ", "abc"))
        assertFalse(store.hasQuestion)
    }

    @Test
    fun `a new record that cannot be read back keeps the old PIN`() {
        store.setPin("2468")
        phone.cipher.broken = true
        assertFalse(store.setPin("1357"))
        assertEquals(Check.Right, store.checkPin("2468"))
    }

    @Test
    fun `an unreadable record matches nothing and stays`() {
        store.setPin("2468")
        phone.cipher.key = "k2"
        assertTrue(store.hasPin)
        assertFalse(store.pinReadable)
        assertEquals(Check.Unreadable, store.checkPin("2468"))
    }

    @Test
    fun `five wrong tries wait half a minute and each five more double it`() {
        store.setPin("2468")
        repeat(4) { store.checkPin("0000") }
        assertEquals(Check.Wait(30_000), store.checkPin("0000"))
        assertEquals(Check.Wait(30_000), store.checkPin("2468"))
        phone.now += 30_000
        repeat(4) { assertTrue(store.checkPin("0000") is Check.Wrong) }
        assertEquals(Check.Wait(60_000), store.checkPin("0000"))
    }

    @Test
    fun `the wait never passes a quarter of an hour`() {
        store.setPin("2468")
        var last = 0L
        repeat(60) {
            phone.now += last
            val result = store.checkPin("0000")
            if (result is Check.Wait) last = result.millis
        }
        assertEquals(15 * 60_000L, last)
    }

    @Test
    fun `a wait survives a new process and starts again after a reboot`() {
        store.setPin("2468")
        repeat(5) { store.checkPin("0000") }
        phone.now += 20_000
        assertEquals(10_000L, phone.store().pinTries.waitLeft())
        phone.boot = 2
        phone.now = 5_000
        assertEquals(30_000L, phone.store().pinTries.waitLeft())
    }

    @Test
    fun `a wait that has run out does not come back after a reboot`() {
        store.setPin("2468")
        repeat(5) { store.checkPin("0000") }
        phone.now += 30_000
        assertEquals(0L, store.pinTries.waitLeft())
        phone.boot = 2
        assertEquals(0L, phone.store().pinTries.waitLeft())
    }

    @Test
    fun `the PIN and the answer are counted apart`() {
        store.setPin("2468")
        store.setQuestion("Made-up question?", "blue kite")
        repeat(4) { store.checkAnswer("no") }
        store.checkPin("2468")
        assertEquals(1, store.answerTries.triesLeft)
        assertEquals(5, store.pinTries.triesLeft)
        assertTrue(store.checkAnswer("no") is Check.Wait)
        assertEquals(Check.Right, store.checkPin("2468"))
    }
}

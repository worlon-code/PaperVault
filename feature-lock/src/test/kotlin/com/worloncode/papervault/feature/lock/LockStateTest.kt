package com.worloncode.papervault.feature.lock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LockStateTest {
    private val phone = Phone0()
    private var minutes = 5

    private fun lock(withPin: Boolean = true): LockState {
        if (withPin) phone.store().setPin("2468")
        return LockState(phone.store(), { minutes }, { phone.now })
    }

    private fun LockState.away(millis: Long) {
        hidden()
        phone.now += millis
        shown()
    }

    private val minute = 60_000L

    @Test
    fun `locked from the start only when something guards the app`() {
        assertFalse(lock(withPin = false).locked.value)
        assertTrue(lock().locked.value)
    }

    @Test
    fun `locks after the auto-lock time, not before`() {
        val lock = lock().apply { unlocked() }
        lock.away(5 * minute - 1)
        assertFalse(lock.locked.value)
        lock.away(5 * minute)
        assertTrue(lock.locked.value)
    }

    @Test
    fun `an exempt pause gets ten minutes more, once`() {
        val lock = lock().apply { unlocked() }
        lock.exemptNextPause()
        lock.away(15 * minute - 1)
        assertFalse(lock.locked.value)
        lock.away(5 * minute)
        assertTrue(lock.locked.value)
    }

    @Test
    fun `an exempt pause left too long still locks`() {
        val lock = lock().apply { unlocked() }
        lock.exemptNextPause()
        lock.away(15 * minute)
        assertTrue(lock.locked.value)
    }

    @Test
    fun `the exemption is gone after half a minute`() {
        val lock = lock().apply { unlocked() }
        lock.exemptNextPause()
        phone.now += 30_001
        lock.away(5 * minute)
        assertTrue(lock.locked.value)
    }

    @Test
    fun `a resume without a pause does not lock for an old absence`() {
        val lock = lock().apply { unlocked() }
        lock.away(minute)
        phone.now += 60 * minute
        lock.shown()
        assertFalse(lock.locked.value)
    }

    @Test
    fun `nothing set never locks`() {
        val lock = lock(withPin = false)
        lock.away(60 * minute)
        lock.lockNow()
        assertFalse(lock.locked.value)
    }

    @Test
    fun `a PIN saved after its screen has gone still guards the app`() {
        val store = phone.store()
        val lock = LockState(store, { minutes }, { phone.now })
        store.setPin("2468")
        assertTrue(lock.protection.value.pin)
    }

    @Test
    fun `locking withdraws the permission for the PIN and question screens`() {
        val lock = lock().apply { unlocked() }
        lock.allow("lock/pin")
        lock.away(5 * minute)
        assertNull(lock.permit.value)
    }

    @Test
    fun `a second activity and a rotation are not trips away`() {
        val seen = mutableListOf<String>()
        val visibility = Visibility({ seen += "hidden" }, { seen += "shown" })
        visibility.started()
        visibility.started()
        visibility.stopped(changingConfiguration = false)
        visibility.stopped(changingConfiguration = true)
        visibility.started()
        assertEquals(listOf("shown", "shown"), seen)
        visibility.stopped(changingConfiguration = false)
        assertEquals(listOf("shown", "shown", "hidden"), seen)
    }

    @Test
    fun `removing the last guard opens the app`() {
        val store = phone.store().apply { setPin("2468") }
        val lock = LockState(store, { minutes }, { phone.now })
        store.removePin()
        assertFalse(lock.locked.value)
        assertFalse(lock.protection.value.any)
    }
}

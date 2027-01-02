package com.worloncode.papervault.feature.lock

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class IdentityTest {
    private val phone = Phone0()
    private val store = phone.store()
    private val locked = MutableStateFlow(false)
    private var has = Phone(Biometric.Ready, screenLock = true)
    private val identity = Identity(store, locked) { has }

    private fun TestScope.ask(question: Boolean) = async { identity.confirm("test", question) }.also { runCurrent() }
    private val step get() = identity.pending.value?.step
    private fun TestScope.pass(step: Step) {
        identity.passed(step)
        runCurrent()
    }

    @Test
    fun `a fingerprint is enough without the question`() = runTest {
        val result = ask(false)
        assertEquals(Step.Fingerprint, step)
        pass(Step.Fingerprint)
        assertTrue(result.await())
        assertNull(identity.pending.value)
    }

    @Test
    fun `without a biometric the app PIN is asked`() = runTest {
        has = Phone(Biometric.None, screenLock = true)
        store.setPin("2468")
        val result = ask(false)
        assertEquals(Step.Pin, step)
        pass(Step.Pin)
        assertTrue(result.await())
    }

    @Test
    fun `an unavailable sensor is not treated as none`() = runTest {
        has = Phone(Biometric.Unavailable, screenLock = true)
        val result = ask(false)
        assertEquals(Step.Fingerprint, step)
        identity.cancel()
        assertFalse(result.await())
    }

    @Test
    fun `with nothing to check the answer is asked even for backups`() = runTest {
        has = Phone(Biometric.None, screenLock = false)
        store.setQuestion("Made-up question?", "blue kite")
        val result = ask(false)
        assertEquals(Step.Answer, step)
        pass(Step.Answer)
        assertTrue(result.await())
    }

    @Test
    fun `a missing question is set behind the screen lock and then asked`() = runTest {
        val result = ask(true)
        pass(Step.Fingerprint)
        assertEquals(Step.Before(Guard.ScreenLock), step)
        pass(Step.Before(Guard.ScreenLock))
        assertEquals(Step.NewQuestion, step)
        pass(Step.NewQuestion)
        assertEquals(Step.Answer, step)
        pass(Step.Answer)
        assertTrue(result.await())
    }

    @Test
    fun `with nothing on the phone the first question needs no guard`() = runTest {
        has = Phone(Biometric.None, screenLock = false)
        val result = ask(false)
        assertEquals(Step.NewQuestion, step)
        identity.cancel()
        assertFalse(result.await())
    }

    @Test
    fun `a step that is not shown cannot be passed`() = runTest {
        val result = ask(true)
        pass(Step.Answer)
        pass(Step.Pin)
        assertEquals(Step.Fingerprint, step)
        identity.cancel()
        assertFalse(result.await())
    }

    @Test
    fun `refused while locked or while another check is open`() = runTest {
        locked.value = true
        assertFalse(identity.confirm("test", false))
        locked.value = false
        val first = ask(false)
        assertFalse(identity.confirm("test", false))
        pass(Step.Fingerprint)
        assertTrue(first.await())
    }

    @Test
    fun `locking during a check refuses it`() = runTest {
        val result = ask(false)
        locked.value = true
        assertFalse(result.await())
        assertNull(identity.pending.value)
    }

    @Test
    fun `a caller that goes away leaves nothing behind`() = runTest {
        val result = ask(false)
        result.cancel()
        runCurrent()
        assertNull(identity.pending.value)
    }

    @Test
    fun `what each change in the lock settings needs`() {
        assertEquals(Needs.Nothing, needs(Change.SetPin, fingerprint = false, pin = false))
        assertEquals(Needs.LockPrompt, needs(Change.SetPin, fingerprint = true, pin = false))
        assertEquals(Needs.Pin, needs(Change.RemovePin, fingerprint = false, pin = true))
        assertEquals(Needs.PinOrScan, needs(Change.ChangePin, fingerprint = true, pin = true))
        assertEquals(Needs.PinThenScan, needs(Change.FingerprintOn, fingerprint = false, pin = true))
        assertEquals(Needs.Scan, needs(Change.FingerprintOn, fingerprint = false, pin = false))
        assertEquals(Needs.PinOrScan, needs(Change.FingerprintOff, fingerprint = true, pin = true))
        assertEquals(Needs.LockPrompt, needs(Change.FingerprintOff, fingerprint = true, pin = false))
    }

    @Test
    fun `what guards the question`() {
        assertEquals(Guard.ScreenLock, questionGuard(screenLock = true, hasPin = true, hasQuestion = true))
        assertEquals(Guard.Pin, questionGuard(screenLock = false, hasPin = true, hasQuestion = true))
        assertEquals(Guard.Answer, questionGuard(screenLock = false, hasPin = false, hasQuestion = true))
        assertEquals(Guard.Nothing, questionGuard(screenLock = false, hasPin = false, hasQuestion = false))
    }
}

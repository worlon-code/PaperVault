package com.worloncode.papervault.feature.settings

import com.worloncode.papervault.core.model.LockProtection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LockTextTest {
    @Test
    fun `settings say what guards the app`() {
        assertNull(lockBanner(LockProtection()))
        assertEquals("Protected by fingerprint", lockBanner(LockProtection(fingerprint = true)))
        assertEquals("Protected by PIN", lockBanner(LockProtection(pin = true)))
        assertEquals("Protected by fingerprint and PIN", lockBanner(LockProtection(fingerprint = true, pin = true)))
    }

    @Test
    fun `the row says how and when it locks`() {
        assertEquals("Set one up", lockDetail(LockProtection(), 10))
        assertEquals("PIN, 10 minutes", lockDetail(LockProtection(pin = true), 10))
        assertEquals("Fingerprint, 5 minutes", lockDetail(LockProtection(fingerprint = true, pin = true), 5))
    }
}

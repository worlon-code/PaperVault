package com.worloncode.papervault.feature.backup

import org.junit.Assert.*
import org.junit.Test

class LeftOutTest {
    @Test fun saysHowManyWereLeftOut() {
        assertNull(leftOutMessage(0))
        assertTrue(leftOutMessage(1)!!.startsWith("1 saved password could"))
        assertTrue(leftOutMessage(3)!!.startsWith("3 saved passwords could"))
    }

    @Test fun anUnreadableVaultIsNotCalledEmpty() {
        assertEquals("No saved passwords to back up", nothingToBackUpMessage(0))
        assertTrue(nothingToBackUpMessage(1).contains("could not be read"))
        assertTrue(nothingToBackUpMessage(2).startsWith("None of your 2"))
    }
}

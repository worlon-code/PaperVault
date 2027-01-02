package com.worloncode.papervault.core.ui

import androidx.lifecycle.SavedStateHandle
import org.junit.Assert.assertEquals
import org.junit.Test

class SecretAnswerTest {
    private val state = SavedStateHandle()
    private val got = mutableListOf<Any?>()

    private fun saved() = state.keys().map { state.get<Any>(it) }

    @Test
    fun aPasswordNeverGoesIntoSavedState() {
        val secret = SecretAnswer()
        leaveAnswer(state, secret, "hunter2")
        assertEquals(false, "hunter2" in saved())
        collectAnswer(state, secret) { got.add(it) }
        assertEquals(listOf<Any?>("hunter2"), got)
        assertEquals(emptySet<String>(), state.keys())
        assertEquals(null, secret.take())
    }

    @Test
    fun aPasswordThatWentWithTheAppIsNotReadAsBackedOut() {
        leaveAnswer(state, SecretAnswer(), "hunter2")
        // A new process has the saved state and a new, empty holder.
        collectAnswer(state, SecretAnswer()) { got.add(it) }
        assertEquals(emptyList<Any?>(), got)
        assertEquals(emptySet<String>(), state.keys())
    }

    @Test
    fun backingOutOfTheUnlockScreenSaysSo() {
        val secret = SecretAnswer()
        leaveAnswer(state, secret, null)
        collectAnswer(state, secret) { got.add(it) }
        assertEquals(listOf<Any?>(null), got)
    }

    @Test
    fun aPasswordNobodyCollectedIsNotGivenToTheNextQuestion() {
        val secret = SecretAnswer()
        leaveAnswer(state, secret, "hunter2")
        leaveAnswer(state, null, "Download")
        collectAnswer(state, secret) { got.add(it) }
        assertEquals(listOf<Any?>("Download"), got)
    }

    @Test
    fun otherAnswersStillSurviveAsSavedState() {
        leaveAnswer(state, null, "Download")
        collectAnswer(state, SecretAnswer()) { got.add(it) }
        assertEquals(listOf<Any?>("Download"), got)
    }
}

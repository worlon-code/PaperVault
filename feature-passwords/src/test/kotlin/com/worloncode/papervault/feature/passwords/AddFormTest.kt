package com.worloncode.papervault.feature.passwords

import com.worloncode.papervault.core.model.PasswordVault
import com.worloncode.papervault.core.model.SaveResult
import com.worloncode.papervault.core.model.fake.FakeVault
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AddFormTest {
    /** Each save waits until the test answers it. */
    private class SlowVault : PasswordVault by FakeVault() {
        val answers = mutableListOf<CompletableDeferred<SaveResult>>()
        override suspend fun add(name: String, value: String, tags: List<String>, favorite: Boolean): SaveResult =
            CompletableDeferred<SaveResult>().also { answers += it }.await()
    }

    private val vault = SlowVault()
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val form = AddForm()

    private fun save(value: String) {
        form.name = "Bank"
        form.password = value
        form.confirm = value
        form.save(vault, scope)
    }

    @Test fun `a save from a dismissed sheet does not close the next one`() {
        save("made-up-one")
        form.clear()
        save("made-up-two")
        vault.answers[0].complete(SaveResult.Saved(1))
        assertFalse(form.saved)
        assertTrue(form.saving)
        vault.answers[1].complete(SaveResult.Saved(2))
        assertTrue(form.saved)
        assertFalse(form.saving)
    }

    @Test fun `a failure from a dismissed sheet does not show on the next one`() {
        save("made-up-one")
        form.clear()
        vault.answers[0].complete(SaveResult.NameTaken)
        assertNull(form.failed)
        assertFalse(form.saved)
        assertFalse(form.saving)
    }
}

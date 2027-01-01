package com.worloncode.papervault.core.backup

import com.worloncode.papervault.core.model.*
import com.worloncode.papervault.core.model.fake.FakeLibrary
import com.worloncode.papervault.core.model.fake.FakeVault
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class RestoreTest {
    private fun row(name: String, secret: String) = SavedPassword(PasswordEntry(0, name), secret)

    @Test fun conflicts() = runBlocking {
        val vault = FakeVault()
        vault.add("a", "1")
        vault.add("b", "2")
        vault.add("a (2)", "3")
        val incoming = listOf(row("a", "1"), row("a", "2"), row("c", "1"), row("d", "4"))
        val plan = PasswordPlan(vault, incoming).review()
        assertEquals("a", plan.conflicts.getValue(2))
        assertEquals(2, plan.apply())
        assertEquals(listOf("a", "b", "a (2)", "a (3)", "d"), plan.snapshot().map { it.entry.name })
        assertEquals(1, PasswordPlan(vault, listOf(row("c", "1"))).review().apply(mapOf(0 to "renamed")))
        assertEquals("1", plan.snapshot().last().secret)
    }

    @Test fun selectionAndUndo() = runBlocking {
        val library = FakeLibrary()
        val old = LibraryItem("1", "Old", true)
        library.put(listOf(old))
        val folder = LibraryItem("1", "New", true)
        val file = LibraryItem("2", "Example", false, "/demo", "1")
        val data = DocumentBackup(listOf(folder, file), emptyList(), emptyMap(), false)
        val plan = LibraryPlan(library.all(), data)
        val selection = plan.select(emptySet(), "2", true)
        assertEquals(setOf("1", "2"), selection)
        val merged = plan.result(selection)
        assertEquals(3, merged.size)
        assertNotEquals("1", merged.last().parentId)
        assertEquals(merged[1].id, merged.last().parentId)
        val undo = plan.apply(library, replace = true)
        assertEquals(listOf(folder, file), library.all())
        assertTrue(undo.restore(library))
        assertEquals(listOf(old), library.all())
        assertFalse(undo.restore(library))
    }

    @Test fun rejectStaleAndIncompleteReview() = runBlocking {
        val library = FakeLibrary()
        val data = DocumentBackup(emptyList(), emptyList(), emptyMap(), false)
        val plan = LibraryPlan(library.all(), data)
        library.put(listOf(LibraryItem("1", "New", true)))
        assertTrue(runCatching { plan.apply(library, replace = true) }.isFailure)
        val partial = LibraryPlan(library.all(), DocumentBackup(emptyList(), emptyList(), emptyMap(), true))
        assertTrue(runCatching { partial.apply(library, replace = true) }.isFailure)
        assertEquals(1, library.all().size)
    }
}

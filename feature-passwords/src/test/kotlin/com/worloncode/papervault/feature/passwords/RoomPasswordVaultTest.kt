package com.worloncode.papervault.feature.passwords

import com.worloncode.papervault.core.model.PasswordEntry
import com.worloncode.papervault.core.model.SaveResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RoomPasswordVaultTest {
    @get:Rule val folder = TemporaryFolder()

    private val cipher = FakeCipher()
    private val passwords = FakePasswordDao()
    private val documents = FakeDocumentDao()
    private var clock = 0L
    private val vault = RoomPasswordVault(passwords, documents, cipher, Dispatchers.Unconfined) { ++clock }

    private suspend fun add(name: String, value: String, favorite: Boolean = false) =
        (vault.add(name, value, favorite = favorite) as SaveResult.Saved).id

    private fun file(name: String, content: String) = folder.newFile(name).apply { writeText(content) }.path

    @Test fun `values and tags are never stored in clear`() = runBlocking {
        vault.add("Bank", "made-up-one", listOf("Banking", "Tax"))
        val row = passwords.rows.value.single()
        assertFalse(row.locked.contains("made-up-one"))
        assertFalse(row.tags!!.contains("Banking"))
        assertEquals(listOf("Banking", "Tax"), vault.entries.first().single().tags)
    }

    @Test fun `a used name and a saved password are refused`() = runBlocking {
        add("Bank", "made-up-one")
        assertEquals(SaveResult.NameTaken, vault.add("Bank", "made-up-two"))
        assertEquals(SaveResult.AlreadySaved("Bank"), vault.add("Other", "made-up-one"))
        assertEquals(1, passwords.rows.value.size)
    }

    @Test fun `nothing is written when the phone key is unusable`() = runBlocking {
        cipher.broken = true
        assertEquals(SaveResult.Unavailable, vault.add("Bank", "made-up-one"))
        assertEquals(SaveResult.Unavailable, vault.import(PasswordEntry(0, "Bank"), "made-up-one"))
        assertTrue(passwords.rows.value.isEmpty())
    }

    @Test fun `import keeps the details and never overwrites`() = runBlocking {
        add("Bank", "made-up-one")
        vault.import(PasswordEntry(0, "Bank", favorite = true, tags = listOf("Tax"), createdAt = 42), "made-up-two")
        vault.import(PasswordEntry(0, "Bank", createdAt = 43), "made-up-three")
        val saved = vault.entries.first()
        assertEquals(listOf("Bank", "Bank (2)", "Bank (3)"), saved.map { it.name })
        assertEquals(PasswordEntry(saved[1].id, "Bank (2)", true, listOf("Tax"), 42), saved[1])
        assertEquals("made-up-one", vault.reveal(saved[0].id))
    }

    @Test fun `renaming to another saved name is refused`() = runBlocking {
        val bank = add("Bank", "made-up-one")
        add("Work", "made-up-two")
        assertEquals(SaveResult.NameTaken, vault.rename(bank, "Work"))
        assertEquals(SaveResult.Saved(bank), vault.rename(bank, "Bank"))
        assertEquals(SaveResult.Saved(bank), vault.rename(bank, "Savings"))
        assertEquals(listOf("Savings", "Work"), vault.entries.first().map { it.name })
    }

    @Test fun `history keeps the newest five and an old one can be restored`() = runBlocking {
        val id = add("Bank", "v0")
        (1..7).forEach { vault.change(id, "v$it") }
        val old = vault.history(id)
        assertEquals(listOf("v6", "v5", "v4", "v3", "v2"), old.map { vault.reveal(id, it.id) })

        vault.restoreOld(id, old.last().id)
        assertEquals("v2", vault.reveal(id))
        assertEquals("v7", vault.reveal(id, vault.history(id).first().id))
        assertEquals(5, vault.history(id).size)
    }

    @Test fun `changing to the same value or another saved one writes nothing`() = runBlocking {
        val bank = add("Bank", "made-up-one")
        add("Work", "made-up-two")
        assertEquals(SaveResult.Saved(bank), vault.change(bank, "made-up-one"))
        assertEquals(SaveResult.AlreadySaved("Work"), vault.change(bank, "made-up-two"))
        assertTrue(vault.history(bank).isEmpty())
    }

    @Test fun `a row this key cannot read is marked and never tried`() = runBlocking {
        add("Bank", "made-up-one")
        add("Work", "made-up-two")
        cipher.unreadable += passwords.rows.value.first { it.name == "Bank" }.locked
        assertEquals(listOf(false, true), vault.entries.first().map { it.readable })
        assertEquals(listOf("made-up-two"), vault.candidatesFor(file("a.pdf", "a")))
    }

    @Test fun `tries this file's password, the one given, favourites, then the rest, each once`() = runBlocking {
        add("Alpha", "other")
        add("Beta", "favourite", favorite = true)
        val path = file("locked.pdf", "content")
        vault.remember(path, "for-this-file")
        assertEquals(listOf("for-this-file", "given", "favourite", "other"), vault.candidatesFor(path, "given"))
        assertEquals(listOf("for-this-file", "favourite", "other"), vault.candidatesFor(path, "for-this-file"))
    }

    @Test fun `a renamed, moved or changed file still finds its password`() = runBlocking {
        val first = file("statement.pdf", "content")
        vault.remember(first, "made-up-one")
        assertEquals("made-up-one", documents.remembered[first]?.let { cipher.decrypt(it.locked) })

        val renamed = file("renamed.pdf", "content")
        assertEquals(listOf("made-up-one"), vault.candidatesFor(renamed))

        val sameName = folder.newFolder("elsewhere").resolve("statement.pdf").apply { writeText("new content") }
        assertEquals(listOf("made-up-one"), vault.candidatesFor(sameName.path))

        assertEquals(emptyList<String>(), vault.candidatesFor(file("unrelated.pdf", "zzz")))
    }

    @Test fun `a file that cannot be read has no hash, and remembering never throws`() = runBlocking {
        vault.remember("/nowhere/gone.pdf", "made-up-one")
        assertNull(documents.remembered.getValue("/nowhere/gone.pdf").hash)
        assertEquals(emptyList<String>(), vault.candidatesFor("/nowhere/other.pdf"))
        documents.failing = true
        vault.remember(file("a.pdf", "a"), "made-up-two")
        cipher.broken = true
        vault.remember(file("b.pdf", "b"), "made-up-two")
    }

    @Test fun `tries name the saved password that holds each one`() = runBlocking {
        add("Bank", "made-up-one")
        val path = file("locked.pdf", "content")
        vault.remember(path, "typed-only")
        assertEquals(listOf(Try("typed-only", null), Try("made-up-one", "Bank")), vault.tries(path))
        assertEquals("made-up-one", vault.useValue(passwords.rows.value.single().id))
    }

    @Test fun `a deleted password is gone with its history`() = runBlocking {
        val id = add("Bank", "made-up-one")
        vault.change(id, "made-up-two")
        vault.delete(id)
        assertTrue(vault.entries.first().isEmpty())
        assertTrue(vault.history(id).isEmpty())
    }

    @Test fun `deleting forgets the files that used it or an old one`() = runBlocking {
        val id = add("Bank", "made-up-one")
        add("Work", "made-up-other")
        vault.change(id, "made-up-two")
        vault.remember("/gone/old.pdf", "made-up-one")
        vault.remember("/gone/new.pdf", "made-up-two")
        vault.remember("/gone/work.pdf", "made-up-other")
        vault.delete(id)
        assertEquals(setOf("/gone/work.pdf"), documents.remembered.keys)
        assertEquals(listOf("made-up-other"), vault.candidatesFor("/gone/old.pdf"))
    }

    @Test fun `deleting keeps the files whose password another entry still holds`() = runBlocking {
        val id = add("Bank", "made-up-one")
        vault.change(id, "made-up-two")
        add("Work", "made-up-one")
        vault.import(PasswordEntry(0, "Copy"), "made-up-two")
        vault.remember("/gone/old.pdf", "made-up-one")
        vault.remember("/gone/new.pdf", "made-up-two")
        vault.delete(id)
        assertEquals(setOf("/gone/old.pdf", "/gone/new.pdf"), documents.remembered.keys)
    }

    @Test fun `a value another entry only keeps as an old one still counts as held`() = runBlocking {
        val id = add("Bank", "made-up-one")
        vault.change(id, "made-up-two")
        val work = add("Work", "made-up-one")
        vault.change(work, "made-up-three")
        vault.remember("/gone/old.pdf", "made-up-one")
        vault.delete(id)
        assertEquals(setOf("/gone/old.pdf"), documents.remembered.keys)
        vault.delete(work)
        assertTrue(documents.remembered.isEmpty())
    }

    @Test fun `an unreadable password can still be deleted and forgets nothing else`() = runBlocking {
        val id = add("Bank", "made-up-one")
        add("Work", "made-up-other")
        vault.remember("/gone/work.pdf", "made-up-other")
        cipher.unreadable += passwords.rows.value.first { it.id == id }.locked
        vault.delete(id)
        assertEquals(listOf("Work"), vault.entries.first().map { it.name })
        assertEquals(setOf("/gone/work.pdf"), documents.remembered.keys)
    }

    @Test fun `favourite can be set`() = runBlocking {
        val id = add("Bank", "made-up-one")
        vault.setFavorite(id, true)
        assertTrue(vault.entries.first().single().favorite)
    }

    @Test fun `a try never prints its password`() {
        assertFalse(Try("made-up-one", "Bank").toString().contains("made-up-one"))
    }
}

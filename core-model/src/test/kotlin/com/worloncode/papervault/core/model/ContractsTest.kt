package com.worloncode.papervault.core.model

import com.worloncode.papervault.core.model.fake.FakeVault
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ContractsTest {
    @Test
    fun passwordsAreTriedFileFirstThenGivenThenFavourites() {
        assertEquals(
            listOf("file", "given", "fav", "other"),
            passwordOrder("file", "given", listOf("fav", "file"), listOf("other", "given", "")),
        )
    }

    @Test
    fun aRememberedFileTriesItsOwnFirst() = runTest {
        val vault = FakeVault()
        vault.add("one", "1")
        vault.add("two", "2", favorite = true)
        assertEquals(listOf("2", "1"), vault.candidatesFor("/a.pdf"))
        vault.remember("/a.pdf", "1")
        assertEquals(listOf("1", "2"), vault.candidatesFor("/a.pdf"))
    }

    @Test
    fun deletingAPasswordForgetsTheFilesThatUsedIt() = runTest {
        val vault = FakeVault()
        val one = (vault.add("one", "1") as SaveResult.Saved).id
        vault.add("two", "2")
        vault.remember("/a.pdf", "1")
        vault.delete(one)
        assertEquals(listOf("2"), vault.candidatesFor("/a.pdf"))
    }

    @Test
    fun deletingAPasswordKeepsFilesWhosePasswordAnotherEntryHolds() = runTest {
        val vault = FakeVault()
        val one = (vault.add("one", "1") as SaveResult.Saved).id
        vault.import(PasswordEntry(0, "copy"), "1")
        vault.add("two", "2")
        vault.remember("/a.pdf", "1")
        vault.delete(one)
        assertEquals(listOf("1", "2"), vault.candidatesFor("/a.pdf"))
        vault.add("three", "3", favorite = true)
        assertEquals(listOf("1", "3", "2"), vault.candidatesFor("/a.pdf"))
    }

    @Test
    fun importNeverOverwritesAName() = runTest {
        val vault = FakeVault()
        vault.add("Bank", "1")
        vault.import(PasswordEntry(0, "Bank"), "2")
        assertEquals(listOf("Bank", "Bank (2)"), vault.entries.first().map { it.name })
    }

    @Test
    fun settingsComeBackFromTheOldKeys() {
        val restored = AppSettings().applyBackupMap(
            mapOf(
                "theme_mode" to "ThemeMode.dark",
                "accent_color" to 4284955312L,
                "font_size_adjustment" to -99,
                "default_screen_index" to 1,
                "auto_lock_timeout" to "soon",
            ),
        )
        assertEquals(ThemeMode.Dark, restored.themeMode)
        assertEquals(4284955312L, restored.accentColor)
        assertEquals(-7, restored.fontSizeAdjustment)
        assertEquals(StartScreen.Library, restored.startScreen)
        assertEquals(10, restored.autoLockMinutes)
        assertEquals(restored, AppSettings().applyBackupMap(restored.toBackupMap()))
    }

    @Test
    fun aFileNameCannotReachAnotherFolderAndKeepsItsKind() {
        for (bad in listOf("", "  ", ".", "..", "a/b.pdf", "../x.pdf", "a\\b")) assertEquals(bad, false, isValidFileName(bad))
        assertEquals(true, isValidFileName("Statement (2).pdf"))
        assertEquals("Statement.pdf", keepExtension("Statement", "x.pdf"))
        assertEquals("Statement.PDF", keepExtension("Statement.PDF", "x.pdf"))
        assertEquals("notes", keepExtension("notes", "untitled"))
    }

    @Test
    fun secretsAreBlankedInLogs() {
        assertEquals("password=***, PIN: ***", redact("password=hunter2, PIN: 1234"))
        assertEquals("{\"password\":***}", redact("{\"password\":\"a b, c\"}"))
        assertEquals("store_password=***; access_token=***", redact("store_password=x y; access_token=abc"))
        assertEquals("passphrase: ***", redact("passphrase: correct horse battery staple"))
        assertEquals("spin=3 mapping: ok", redact("spin=3 mapping: ok"))
    }
}

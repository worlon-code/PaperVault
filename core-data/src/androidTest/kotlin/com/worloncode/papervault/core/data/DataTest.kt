package com.worloncode.papervault.core.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DataTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun theKeystoreLocksAndUnlocks() {
        val cipher = KeystoreCipher("test.key")
        val locked = cipher.encrypt("hunter2")
        assertNotEquals("hunter2", locked)
        assertNotEquals(locked, cipher.encrypt("hunter2"))
        assertEquals("hunter2", cipher.decrypt(locked))
        assertNull(cipher.decrypt("not a locked value"))
    }

    @Test
    fun aTakenPasswordNameIsRefusedAndHistoryGoesWithThePassword() = runTest {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val dao = db.passwords()
        val id = dao.insert(PasswordRow(name = "Bank", locked = "a", createdAt = 1))
        assertEquals(true, runCatching { dao.insert(PasswordRow(name = "Bank", locked = "b", createdAt = 2)) }.isFailure)
        dao.addHistory(HistoryRow(passwordId = id, locked = "old", changedAt = 1))
        dao.delete(id)
        assertEquals(emptyList<HistoryRow>(), dao.history(id))
        db.close()
    }

    @Test
    fun aRememberedPasswordCanBeForgottenByFile() = runTest {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val dao = db.documents()
        dao.rememberPassword(FilePasswordRow("/a.pdf", "a.pdf", null, "x"))
        dao.rememberPassword(FilePasswordRow("/b.pdf", "b.pdf", null, "y"))
        dao.forgetPassword("/a.pdf")
        assertEquals(listOf("/b.pdf"), dao.filePasswords().map { it.path })
        db.close()
    }

    @Test
    fun theInspectorRefusesUnknownNames() = runTest {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val inspector = RoomInspector(db)
        assertEquals(true, "passwords" in inspector.tables())
        assertEquals(true, runCatching { inspector.rows("passwords; DROP TABLE passwords", 1, 0) }.isFailure)
        db.close()
    }
}

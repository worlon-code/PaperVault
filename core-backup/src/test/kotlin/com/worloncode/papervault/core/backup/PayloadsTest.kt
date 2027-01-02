package com.worloncode.papervault.core.backup

import com.worloncode.papervault.core.model.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class PayloadsTest {
    private val codec = BackupFiles()
    private suspend fun json(name: String): String {
        val bytes = checkNotNull(javaClass.getResourceAsStream("/flutter.$name")).use { it.readBytes() }
        return codec.open(bytes, "sample phrase 🐾").json
    }

    @Test fun passwords() = runBlocking {
        val rows = Payloads.passwords(json("pw"))
        val row = rows.single()
        assertEquals("Example", row.entry.name)
        assertTrue(row.entry.favorite)
        assertEquals(listOf("a", "b"), row.entry.tags)
        assertEquals("mock value", row.secret)
        assertEquals(row.entry, Payloads.passwords(Payloads.encodePasswords(rows)).single().entry)
    }

    @Test fun documents() = runBlocking {
        val data = Payloads.documents(json("docs"))
        assertEquals("1", data.items.last().parentId)
        assertEquals(4294967295L, AppSettings().applyBackupMap(data.settings).accentColor)
        assertEquals(45L, data.recents.single().size)
        val copy = Payloads.documents(Payloads.encodeDocuments(data.items, data.recents, AppSettings().applyBackupMap(data.settings)))
        assertEquals(data.items, copy.items)
        assertEquals(data.recents, copy.recents)
    }

    @Test fun unreadableRowsPreventReplacement() {
        val data = Payloads.documents("""{"documents":[{"id":"1","name":"bad","parentId":"1"},false],"settings":{},"recents":[]}""")
        assertTrue(data.incomplete)
        assertTrue(data.items.isEmpty())
    }
}

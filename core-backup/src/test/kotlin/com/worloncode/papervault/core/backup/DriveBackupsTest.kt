package com.worloncode.papervault.core.backup

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class DriveBackupsTest {
    private class Store : DriveTransport {
        val files = mutableMapOf<DriveFile, ByteArray>()
        var damaged = false
        override suspend fun list() = files.keys.toList()
        override suspend fun upload(name: String, bytes: ByteArray): DriveFile {
            val file = DriveFile("id-${files.size}", name, bytes.size.toLong())
            files[file] = bytes
            return file
        }
        override suspend fun download(file: DriveFile) = if (damaged) byteArrayOf() else files.getValue(file)
        override suspend fun delete(file: DriveFile) {
            files.remove(file)
        }
    }

    @Test fun verificationAndRetention() = runBlocking {
        val store = Store()
        val app = "com.worloncode.papervault"
        val old = store.upload("com.passwordpdf.passwordpdf_manager~20260101T012345Z~phone~id.ppdfbak", byteArrayOf())
        val unknown = store.upload("$app~20260101T012345.12Z.ppdfbak", byteArrayOf())
        val other = store.upload("$app~20260101T012345.001Z~phone~other.ppdfbak", byteArrayOf())
        val backups = DriveBackups(store, "phone", "id")
        val first = Instant.parse("2026-01-02T01:23:45Z")
        repeat(4) { backups.upload(byteArrayOf(1), first.plusSeconds(it.toLong())) }
        assertEquals(6, store.files.size)
        assertFalse(old in backups.list().map { it.file })
        assertEquals(listOf(unknown, other), backups.list().takeLast(2).map { it.file })
        assertTrue(other in store.files)
        assertEquals(first.plusSeconds(3), backups.list().first().time)
        val before = store.files.keys.toSet()
        store.damaged = true
        assertTrue(runCatching { backups.upload(byteArrayOf(2), first.plusSeconds(4)) }.isFailure)
        assertEquals(before, store.files.keys)
        assertTrue(runCatching { backups.delete(unknown) }.isFailure)
    }

    @Test fun anIncompleteBackupDeletesNothing() = runBlocking {
        val store = Store()
        val backups = DriveBackups(store, "phone", "id")
        val first = Instant.parse("2026-01-02T01:23:45Z")
        repeat(3) { backups.upload(byteArrayOf(1), first.plusSeconds(it.toLong())) }
        repeat(2) { backups.upload(byteArrayOf(2), first.plusSeconds(3L + it), prune = false) }
        assertEquals(5, backups.list().size)
    }
}

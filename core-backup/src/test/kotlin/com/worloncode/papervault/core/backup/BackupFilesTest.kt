package com.worloncode.papervault.core.backup

import com.worloncode.papervault.core.model.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class BackupFilesTest {
    private val codec = BackupFiles()
    private val phrase = "sample phrase 🐾"
    private fun fixture(name: String) = checkNotNull(javaClass.getResourceAsStream("/$name")).use { it.readBytes() }

    @Test fun flutterFiles() = runBlocking {
        val passwords = codec.open(fixture("flutter.pw"), phrase)
        assertEquals(BackupKind.Passwords, passwords.kind)
        assertTrue(passwords.json.contains("mock value"))
        assertEquals(passwords.json, codec.open(fixture("short.pw"), "x").json)
        val docs = codec.open(fixture("flutter.docs"), phrase)
        assertEquals(BackupKind.Documents, docs.kind)
        assertTrue(docs.json.contains("4294967295"))
        val parts = codec.openDrive(fixture("flutter.cloud"), phrase)
        assertArrayEquals(fixture("flutter.docs"), parts.documents)
        assertArrayEquals(fixture("flutter.pw"), parts.passwords)
        assertArrayEquals(byteArrayOf(4), parts.signature)
        assertArrayEquals(byteArrayOf(5), parts.certificate)
        assertTrue(parts.drawn!!.decodeToString().contains("Sample"))
    }

    @Test fun rejectsDamagedFiles() = runBlocking {
        for (name in listOf("flutter.pw", "flutter.docs", "flutter.cloud")) {
            val file = fixture(name)
            suspend fun open(bytes: ByteArray, key: String) {
                if (name.endsWith("cloud")) codec.openDrive(bytes, key) else codec.open(bytes, key)
            }
            suspend fun reject(bytes: ByteArray, key: String = phrase) {
                try {
                    open(bytes, key)
                    fail("Accepted $name")
                } catch (_: BackupUnreadable) {
                }
            }
            reject(file, "wrong")
            reject(file.copyOf(file.size - 1))
            if (name.endsWith("cloud")) {
                reject(file.copyOf().also { it[it.lastIndex] = (it.last() + 1).toByte() })
                reject(byteArrayOf(32) + file)
            } else {
                val json = Json.parseToJsonElement(file.decodeToString()).jsonObject
                val cipher = json.getValue("ciphertext").jsonPrimitive.content
                val changed = (if (cipher.startsWith("A")) "B" else "A") + cipher.drop(1)
                reject(JsonObject(json + ("ciphertext" to JsonPrimitive(changed))).toString().encodeToByteArray())
            }
        }
    }

    @Test fun rejectsUntrustedCosts() = runBlocking {
        val local = fixture("flutter.pw").decodeToString()
        for ((key, value) in listOf("memory" to 262145, "memory" to 8191, "iterations" to 11, "parallelism" to 0)) {
            val changed = local.replace(Regex("\"$key\":\\d+"), "\"$key\":$value")
            assertTrue(runCatching { codec.open(changed.encodeToByteArray(), phrase) }.exceptionOrNull() is BackupUnreadable)
        }
        val cloud = fixture("flutter.cloud")
        val header = cloud.indexOf(10)
        val changed = cloud.copyOfRange(0, header).decodeToString().replace("49152", "999999999")
        assertTrue(runCatching { codec.openDrive(changed.encodeToByteArray() + cloud.copyOfRange(header, cloud.size), phrase) }
            .exceptionOrNull() is BackupUnreadable)
    }

    @Test fun writesCompatibleFiles(): Unit = runBlocking {
        val original = codec.openDrive(fixture("flutter.cloud"), phrase)
        val pw = codec.seal(BackupKind.Passwords, Payloads.encodePasswords(Payloads.passwords(codec.open(original.passwords!!, phrase).json)), mapOf("count" to 1), phrase)
        val data = Payloads.documents(codec.open(original.documents!!, phrase).json)
        val docs = codec.seal(BackupKind.Documents, Payloads.encodeDocuments(data.items, data.recents, AppSettings().applyBackupMap(data.settings)),
            mapOf("documentCount" to 2, "recentCount" to 1), phrase)
        val cloud = codec.sealDrive(BackupParts(docs, pw, original.signature, original.certificate, original.drawn), phrase)
        val opened = codec.openDrive(cloud, phrase)
        assertArrayEquals(pw, opened.passwords)
        assertArrayEquals(docs, opened.documents)
        assertEquals(codec.open(original.passwords!!, phrase).json, codec.open(pw, phrase).json)
        assertEquals(data.items, Payloads.documents(codec.open(docs, phrase).json).items)
        System.getenv("PPV_INTEROP")?.let { File(it, "kotlin.cloud").writeBytes(cloud) }
    }

    @Test fun creationLimits() = runBlocking {
        assertTrue(runCatching { codec.seal(BackupKind.Passwords, "{}", emptyMap(), " ") }.isFailure)
        assertTrue(runCatching { codec.seal(BackupKind.Documents, "{}", emptyMap(), "1234567") }.isFailure)
        assertTrue(runCatching { codec.sealDrive(BackupParts(), "12345678901") }.isFailure)
    }
}

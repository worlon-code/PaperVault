package com.worloncode.papervault.core.backup

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.format.DateTimeParseException

data class DriveFile(val id: String, val name: String, val size: Long)
data class DriveBackup(val file: DriveFile, val time: Instant, val device: String?, val here: Boolean)

interface DriveTransport {
    suspend fun list(): List<DriveFile>
    suspend fun upload(name: String, bytes: ByteArray): DriveFile
    suspend fun download(file: DriveFile): ByteArray
    suspend fun delete(file: DriveFile)
}

class DriveBackups(private val store: DriveTransport, device: String, deviceId: String) {
    private companion object {
        const val prefix = "com.worloncode.papervault~"
        const val ending = ".ppdfbak"
        val uploads = Mutex()
        val timePattern = Regex("""(\d{4})(\d{2})(\d{2})T(\d{2})(\d{2})(\d{2})(\.\d{1,9})?Z""")
        fun plain(text: String) = text.replace(Regex("[^A-Za-z0-9 ._-]"), "-")
    }

    private val model = plain(device)
    private val id = plain(deviceId).also { require(it.isNotBlank()) }

    private fun parse(file: DriveFile): DriveBackup? {
        if (!file.name.startsWith(prefix) || !file.name.endsWith(ending)) return null
        val parts = file.name.removePrefix(prefix).removeSuffix(ending).split("~")
        val match = timePattern.matchEntire(parts.first()) ?: return null
        val (year, month, day, hour, min, sec, fraction) = match.destructured
        val time = try {
            Instant.parse("$year-$month-${day}T$hour:$min:$sec${fraction}Z")
        } catch (_: DateTimeParseException) {
            return null
        }
        val known = parts.size == 3 && parts[1].isNotBlank() && parts[2].isNotBlank()
        return DriveBackup(file, time, if (known) parts[1] else null, known && parts[2] == id)
    }

    suspend fun list() = store.list().mapNotNull(::parse).sortedByDescending { it.time }

    suspend fun delete(file: DriveFile) {
        require(parse(file)?.device != null)
        store.delete(file)
    }

    suspend fun download(file: DriveFile): ByteArray {
        require(parse(file) != null && file.size in 1..MAX_BACKUP_BYTES.toLong())
        return store.download(file).also { require(it.size.toLong() == file.size) }
    }

    /** Pass [prune] = false when [bytes] holds less than older backups may: then none is deleted. */
    suspend fun upload(bytes: ByteArray, now: Instant = Instant.now(), prune: Boolean = true, progress: (Int) -> Unit = {}) {
        uploads.withLock {
            require(bytes.size in 1..MAX_BACKUP_BYTES)
            val time = now.toString().replace("-", "").replace(":", "")
            val file = store.upload("$prefix$time~$model~$id$ending", bytes)
            progress(70)
            if (!store.download(file).contentEquals(bytes)) {
                store.delete(file)
                error("The uploaded backup could not be verified")
            }
            progress(96)
            if (prune) try {
                val others = list().filter { it.here && it.file.id != file.id }
                for (old in others.drop(2)) store.delete(old.file)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Retry pruning on the next verified upload.
            }
        }
    }
}

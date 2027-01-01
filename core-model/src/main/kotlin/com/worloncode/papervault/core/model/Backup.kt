package com.worloncode.papervault.core.model

/** The parts of a Google Drive backup; each is a whole file. See docs/BACKUP-FORMATS.md. */
class BackupParts(
    val documents: ByteArray? = null,
    val passwords: ByteArray? = null,
    val signature: ByteArray? = null,
    val certificate: ByteArray? = null,
    val drawn: ByteArray? = null,
)

class BackupUnreadable : Exception("Wrong passphrase or damaged backup")

/** [magic] of the two file backups. */
enum class BackupKind(val magic: String) { Passwords("PWDBAK"), Documents("DOCSETV1") }

class OpenedBackup(val kind: BackupKind, val json: String)

/** The three formats (track 01, in core-backup). Opening throws [BackupUnreadable]. */
interface BackupCodec {
    suspend fun seal(kind: BackupKind, json: String, count: Map<String, Int>, passphrase: String): ByteArray
    suspend fun open(file: ByteArray, passphrase: String): OpenedBackup
    suspend fun sealDrive(parts: BackupParts, passphrase: String): ByteArray
    suspend fun openDrive(file: ByteArray, passphrase: String): BackupParts
}

package com.worloncode.papervault.core.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** [locked] is the value under the phone's Keystore key; [tags] is locked the same way. */
@Entity(tableName = "passwords", indices = [Index("name", unique = true)])
data class PasswordRow(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val locked: String,
    val favorite: Boolean = false,
    val tags: String? = null,
    val createdAt: Long,
)

@Entity(
    tableName = "password_history",
    indices = [Index("passwordId")],
    foreignKeys = [ForeignKey(PasswordRow::class, ["id"], ["passwordId"], onDelete = ForeignKey.CASCADE)],
)
data class HistoryRow(@PrimaryKey(autoGenerate = true) val id: Long = 0, val passwordId: Long, val locked: String, val changedAt: Long)

@Entity(tableName = "library", indices = [Index("parentId"), Index("sourcePath")])
data class LibraryRow(
    @PrimaryKey val id: String,
    val name: String,
    val isFolder: Boolean,
    val sourcePath: String?,
    val parentId: String?,
    val size: Long,
    val createdAt: Long,
    val modifiedAt: Long,
    val addedAt: Long?,
    val lastSynced: Long?,
    val favorite: Boolean,
    /** A JSON array. */
    val tags: String,
    val encryptedTags: String?,
    val synced: Boolean,
    val isImportedFile: Boolean,
    val isNew: Boolean,
    val missing: Boolean,
)

@Entity(tableName = "recents")
data class RecentRow(@PrimaryKey val path: String, val name: String, val size: Long, val openedAt: Long)

@Entity(tableName = "signatures")
data class SignatureRow(@PrimaryKey val id: String, val name: String, val locked: String, val createdAt: Long)

/** The password that last opened a file, found by path, then content hash, then name. */
@Entity(tableName = "file_passwords", indices = [Index("hash"), Index("name")])
data class FilePasswordRow(@PrimaryKey val path: String, val name: String, val hash: String?, val locked: String)

/** Where the user was in a document, and their own bookmarks (a JSON array of pages). */
@Entity(tableName = "reading_places")
data class PlaceRow(@PrimaryKey val path: String, val page: Int, val bookmarks: String)

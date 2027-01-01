package com.worloncode.papervault.core.model

import kotlinx.coroutines.flow.Flow

/** A document or folder in My Library. Renaming or moving it never touches the file on the phone. */
data class LibraryItem(
    val id: String,
    val name: String,
    val isFolder: Boolean,
    val sourcePath: String? = null,
    val parentId: String? = null,
    val size: Long = 0,
    val createdAt: Long = 0,
    val modifiedAt: Long = 0,
    val addedAt: Long? = null,
    val lastSynced: Long? = null,
    val favorite: Boolean = false,
    val tags: List<String> = emptyList(),
    val encryptedTags: String? = null,
    /** A folder imported from the phone and kept in step with it. */
    val synced: Boolean = false,
    val isImportedFile: Boolean = false,
    val isNew: Boolean = false,
    val missing: Boolean = false,
)

data class RecentItem(val path: String, val name: String, val size: Long, val openedAt: Long)

/** My Library and the recent list (track 06). */
interface LibraryStore {
    val items: Flow<List<LibraryItem>>
    val recents: Flow<List<RecentItem>>
    suspend fun all(): List<LibraryItem>
    suspend fun put(items: List<LibraryItem>)
    suspend fun remove(ids: List<String>)
    /** Swaps the whole library and returns what was there, so that a restore can be undone. */
    suspend fun replaceAll(items: List<LibraryItem>): List<LibraryItem>
    suspend fun opened(item: RecentItem)
    suspend fun clearRecents()
}

data class Signature(val id: String, val name: String, val png: ByteArray, val createdAt: Long)

/** Drawn signatures and the user's own certificate (track 08; restored by track 01). */
interface SignatureStore {
    suspend fun drawn(): List<Signature>
    suspend fun addDrawn(signature: Signature)
    suspend fun deleteDrawn(id: String)
    /** The .p12 (still locked by its password) and the certificate, if there is one. */
    suspend fun own(): Pair<ByteArray, ByteArray>?
    suspend fun setOwn(p12: ByteArray, certificate: ByteArray)
    suspend fun deleteOwn()
}

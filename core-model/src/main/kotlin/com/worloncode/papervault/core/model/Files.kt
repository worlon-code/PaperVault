package com.worloncode.papervault.core.model

import kotlinx.coroutines.flow.Flow
import java.io.InputStream
import java.io.OutputStream

/** A file or folder, by absolute path on the phone. */
data class FileEntry(val path: String, val isFolder: Boolean, val size: Long = 0, val modified: Long = 0) {
    val name: String get() = path.substringAfterLast('/')
    val extension: String get() = if (isFolder) "" else name.substringAfterLast('.', "").lowercase()
}

/** What to do when a name is already taken. */
enum class Conflict { KeepBoth, Replace, Skip }

data class Progress(val done: Int, val total: Int, val current: String = "")

/** The phone's files (track 05). Long work reports progress and can be cancelled with its job. */
interface FileStore {
    suspend fun list(folder: String, showHidden: Boolean = false): List<FileEntry>
    suspend fun entry(path: String): FileEntry?
    suspend fun createFolder(parent: String, name: String): FileEntry
    suspend fun rename(path: String, newName: String): FileEntry
    fun copy(paths: List<String>, into: String, conflict: suspend (String) -> Conflict): Flow<Progress>
    fun move(paths: List<String>, into: String, conflict: suspend (String) -> Conflict): Flow<Progress>
    /** To the recycle bin unless [forGood]. */
    fun delete(paths: List<String>, forGood: Boolean = false): Flow<Progress>
    suspend fun recycled(): List<FileEntry>
    fun restore(paths: List<String>, conflict: suspend (String) -> Conflict): Flow<Progress>
    /** Streams, never whole arrays: a PDF or ZIP can be larger than memory. The caller closes them. */
    suspend fun openRead(path: String): InputStream
    suspend fun openWrite(path: String): OutputStream
}

/** Where a new or changed document goes: the app library or a folder on the phone. */
sealed interface SaveTarget {
    data class Library(val folderId: String?) : SaveTarget
    data class Phone(val folder: String) : SaveTarget
}

interface SaveService {
    /**
     * Writes what [content] gives as [name] into [target] and adds it to the library when that is the target.
     * Returns the file's path, or null if the user chose to skip. Saving again to the returned
     * path with [Conflict.Replace] updates the same copy.
     */
    suspend fun save(name: String, target: SaveTarget, conflict: Conflict = Conflict.KeepBoth, content: suspend (OutputStream) -> Unit): String?
}

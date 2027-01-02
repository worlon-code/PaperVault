package com.worloncode.papervault.feature.files

import com.worloncode.papervault.core.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

internal fun availableName(name: String, taken: (String) -> Boolean): String {
    if (!taken(name)) return name
    val dot = name.lastIndexOf('.')
    val stem = if (dot > 0) name.take(dot) else name
    val suffix = if (dot > 0) name.drop(dot) else ""
    var n = 2
    while (taken("$stem ($n)$suffix")) n++
    return "$stem ($n)$suffix"
}

internal class FileSaver(private val files: DeviceFiles, private val library: LibraryStore) : SaveService {
    override suspend fun save(
        name: String, target: SaveTarget, conflict: Conflict, content: suspend (OutputStream) -> Unit,
    ): String? = withContext(Dispatchers.IO) {
        require(isValidFileName(name))
        files.mutations.withLock {
            val requested = name.trim()
            val rows = if (target is SaveTarget.Library) library.all() else emptyList()
            val parent = (target as? SaveTarget.Library)?.folderId
            if (parent != null) require(rows.any { it.id == parent && it.isFolder })
            val siblings = rows.filter { it.parentId == parent }
            val existing = siblings.firstOrNull { it.name.equals(requested, true) }
            val prior = if (conflict == Conflict.Replace) existing else null
            val id = prior?.id ?: UUID.randomUUID().toString()
            val folder = when (target) {
                is SaveTarget.Phone -> files.checked(target.folder)
                is SaveTarget.Library -> File(files.libraryRoot, id).apply { mkdirs() }
            }
            val occupied: (String) -> Boolean = { candidate ->
                File(folder, candidate).exists() || siblings.any { it.name.equals(candidate, true) }
            }
            if (conflict == Conflict.Skip && occupied(requested)) return@withLock null
            val finalName = if (conflict == Conflict.KeepBoth) availableName(requested, occupied) else requested
            val destination = files.child(folder, finalName)
            if (prior != null) require(prior.sourcePath == destination.path && !prior.isFolder)
            val stage = Files.createTempFile(folder.toPath(), ".ppv-save-", ".part").toFile()
            val original = if (destination.exists()) files.describe(destination) else null
            try {
                stage.outputStream().use { content(it) }
                currentCoroutineContext().ensureActive()
                check((if (destination.exists()) files.describe(destination) else null) == original)
                if (target is SaveTarget.Phone) {
                    if (original == null) Files.move(stage.toPath(), destination.toPath())
                    else Files.move(stage.toPath(), destination.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                } else {
                    val now = System.currentTimeMillis()
                    val row = (prior ?: LibraryItem(id, finalName, false, destination.path, parent, createdAt = now))
                        .copy(size = stage.length(), modifiedAt = now)
                    val backup = File(folder, ".ppv-old-${UUID.randomUUID()}")
                    if (original != null) Files.move(destination.toPath(), backup.toPath())
                    try {
                        Files.move(stage.toPath(), destination.toPath())
                        library.put(listOf(row))
                    } catch (error: Throwable) {
                        if (backup.exists()) Files.move(backup.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING)
                        else if (!stage.exists()) destination.delete()
                        throw error
                    }
                    backup.delete()
                }
                destination.path
            } finally {
                stage.delete()
            }
        }
    }
}

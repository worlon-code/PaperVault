package com.worloncode.papervault.feature.files

import com.worloncode.papervault.core.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.attribute.BasicFileAttributes
import java.util.UUID

internal class Transfers(private val store: DeviceFiles) {
    data class Stamp(val key: Any?, val size: Long, val modified: Long)

    fun stamp(file: File): Stamp? {
        if (!Files.exists(file.toPath(), LinkOption.NOFOLLOW_LINKS)) return null
        val attrs = Files.readAttributes(file.toPath(), BasicFileAttributes::class.java, LinkOption.NOFOLLOW_LINKS)
        require(attrs.isDirectory || attrs.isRegularFile)
        return Stamp(attrs.fileKey(), attrs.size(), attrs.lastModifiedTime().toMillis())
    }

    fun tree(file: File): Map<File, Stamp> {
        val result = mutableMapOf<File, Stamp>()
        val queue = ArrayDeque(listOf(file))
        while (queue.isNotEmpty()) {
            val next = queue.removeFirst()
            val current = stamp(next) ?: continue
            result[next] = current
            if (next.isDirectory) Files.newDirectoryStream(next.toPath()).use { children ->
                children.forEach { queue.addLast(it.toFile()) }
            }
        }
        return result
    }

    fun transfer(
        paths: List<String>, into: String, move: Boolean, conflict: suspend (String) -> Conflict,
        bytes: (Long) -> Unit = {},
    ): Flow<Progress> = flow {
        val folder = store.checked(into)
        require(folder.isDirectory)
        val sources = paths.distinct().map(store::mutable)
        require(sources.none { source ->
            folder.toPath().startsWith(source.toPath()) ||
                sources.any { other -> other != source && other.toPath().startsWith(source.toPath()) }
        })
        val targets = sources.map { store.child(folder, it.name) }
        require(targets.none { target -> sources.any { it.toPath().startsWith(target.toPath()) } })
        for ((index, source) in sources.withIndex()) {
            currentCoroutineContext().ensureActive()
            val target = targets[index]
            val original = tree(source)
            check(original.isNotEmpty())
            val previous = tree(target)
            val choice = if (previous.isNotEmpty()) conflict(target.path) else Conflict.KeepBoth
            var emitResult = ""
            if (choice != Conflict.Skip) {
                store.mutations.withLock {
                    check(tree(source) == original && tree(target) == previous)
                    val destination = if (choice == Conflict.KeepBoth) {
                        store.child(folder, availableName(source.name) { File(folder, it).exists() })
                    } else target
                    val replace = choice == Conflict.Replace && previous.isNotEmpty()
                    currentCoroutineContext().ensureActive()
                    if (move && store.volume(source) == store.volume(folder)) {
                        publish(source, destination, replace)
                    } else {
                        val stage = File(folder, ".ppv-copy-${UUID.randomUUID()}")
                        try {
                            val verified = mutableMapOf<File, Stamp>()
                            copyTree(source, stage, bytes, verified)
                            currentCoroutineContext().ensureActive()
                            check(verified == original && tree(source) == original && tree(target) == previous)
                            publish(stage, destination, replace)
                            if (move) {
                                currentCoroutineContext().ensureActive()
                                check(tree(source) == original)
                                store.bin.recycle(source)
                            }
                        } finally {
                            if (stage.exists()) removeTree(stage)
                        }
                    }
                    emitResult = destination.path
                }
            }
            emit(Progress(index + 1, sources.size, if (choice == Conflict.Skip) "" else emitResult))
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun copyTree(source: File, stage: File, bytes: (Long) -> Unit, verified: MutableMap<File, Stamp>) {
        currentCoroutineContext().ensureActive()
        val before = checkNotNull(stamp(source))
        verified[source] = before
        if (source.isDirectory) {
            Files.createDirectory(stage.toPath())
            Files.newDirectoryStream(source.toPath()).use { children ->
                for (item in children) {
                    val child = store.checked(item.toString())
                    copyTree(child, File(stage, child.name), bytes, verified)
                }
            }
        } else {
            val buffer = ByteArray(65536)
            Files.newInputStream(source.toPath(), LinkOption.NOFOLLOW_LINKS).use { input ->
                Files.newOutputStream(stage.toPath(), java.nio.file.StandardOpenOption.CREATE_NEW).use { out ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        out.write(buffer, 0, read)
                        bytes(read.toLong())
                    }
                }
            }
            check(stage.length() == before.size)
            Files.newInputStream(source.toPath(), LinkOption.NOFOLLOW_LINKS).use { input ->
                stage.inputStream().use { result ->
                    val copied = ByteArray(buffer.size)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        java.io.DataInputStream(result).readFully(copied, 0, count)
                        check(java.util.Arrays.equals(buffer, 0, count, copied, 0, count))
                    }
                }
            }
        }
        check(stamp(source) == before)
    }

    fun publish(source: File, destination: File, replace: Boolean) {
        if (!replace) {
            Files.move(source.toPath(), destination.toPath())
            return
        }
        val backup = File(destination.parentFile, ".ppv-old-${UUID.randomUUID()}")
        Files.move(destination.toPath(), backup.toPath())
        try {
            Files.move(source.toPath(), destination.toPath())
        } catch (error: Exception) {
            Files.move(backup.toPath(), destination.toPath())
            throw error
        }
        removeTree(backup)
    }
}

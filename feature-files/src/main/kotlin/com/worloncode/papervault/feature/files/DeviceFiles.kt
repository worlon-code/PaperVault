package com.worloncode.papervault.feature.files

import com.worloncode.papervault.core.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.NoSuchFileException
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.BasicFileAttributes

internal class DeviceFiles(
    private val initialVolumes: List<File>,
    val privateRoot: File,
    val clock: BinClock = BinClock { Tick(0, System.nanoTime() / 1000000) },
) : FileStore {
    var mounted: () -> List<File> = { initialVolumes }
    private val volumes get() = mounted()
    val libraryRoot = File(privateRoot, "library")
    val mutations = Mutex()
    val transfers = Transfers(this)
    val bin = RecycleBin(this)

    fun volume(file: File) = volumes.first { file.toPath().startsWith(it.toPath()) }

    fun checked(path: String): File {
        val file = File(path)
        require(file.isAbsolute && file.toPath().normalize() == file.toPath())
        val root = (volumes + libraryRoot).firstOrNull { file.toPath().startsWith(it.toPath()) }
            ?: throw SecurityException("Outside storage")
        val relative = root.toPath().relativize(file.toPath())
        var current = root
        for (part in relative) {
            val name = part.toString()
            if (name.isEmpty()) continue
            require(!name.startsWith(".ppv-"))
            current = File(current, name)
            if (Files.isSymbolicLink(current.toPath())) throw SecurityException("Symbolic link")
        }
        if (relative.startsWith("Android/data") || relative.startsWith("Android/obb")) {
            throw SecurityException("This folder is private")
        }
        return file
    }

    fun mutable(path: String): File = checked(path).also {
        require(it !in volumes && it != libraryRoot)
    }

    fun child(folder: File, name: String): File {
        require(isValidFileName(name) && !name.startsWith(".ppv-"))
        return checked(File(folder, name.trim()).path)
    }

    fun describe(file: File): FileEntry {
        val attrs = Files.readAttributes(file.toPath(), BasicFileAttributes::class.java, LinkOption.NOFOLLOW_LINKS)
        require(attrs.isDirectory || attrs.isRegularFile)
        return FileEntry(file.path, attrs.isDirectory, if (attrs.isDirectory) 0 else attrs.size(), attrs.lastModifiedTime().toMillis())
    }

    override suspend fun list(folder: String, showHidden: Boolean): List<FileEntry> = withContext(Dispatchers.IO) {
        val directory = checked(folder)
        Files.newDirectoryStream(directory.toPath()).use { paths ->
            paths.mapNotNull { path ->
                val item = path.toFile()
                if (item.name.startsWith(".ppv-") || !showHidden && item.name.startsWith('.') || Files.isSymbolicLink(path)) {
                    null
                } else try {
                    describe(item)
                } catch (_: NoSuchFileException) {
                    null
                }
            }
        }
    }

    override suspend fun entry(path: String): FileEntry? = withContext(Dispatchers.IO) {
        try {
            describe(checked(path))
        } catch (_: NoSuchFileException) {
            null
        }
    }

    override suspend fun createFolder(parent: String, name: String): FileEntry = withContext(Dispatchers.IO) {
        mutations.withLock {
            val folder = child(checked(parent), name)
            Files.createDirectory(folder.toPath())
            describe(folder)
        }
    }

    override suspend fun rename(path: String, newName: String): FileEntry = withContext(Dispatchers.IO) {
        mutations.withLock {
            val source = mutable(path)
            val target = child(source.parentFile!!, newName)
            if (source != target) Files.move(source.toPath(), target.toPath())
            describe(target)
        }
    }

    override suspend fun openRead(path: String): InputStream = withContext(Dispatchers.IO) {
        Files.newInputStream(checked(path).toPath(), LinkOption.NOFOLLOW_LINKS)
    }

    override suspend fun openWrite(path: String): OutputStream = withContext(Dispatchers.IO) {
        Files.newOutputStream(mutable(path).toPath(), StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)
    }

    override fun copy(paths: List<String>, into: String, conflict: suspend (String) -> Conflict) =
        transfers.transfer(paths, into, false, conflict)

    override fun move(paths: List<String>, into: String, conflict: suspend (String) -> Conflict) =
        transfers.transfer(paths, into, true, conflict)

    override fun delete(paths: List<String>, forGood: Boolean): Flow<Progress> = flow {
        paths.distinct().forEachIndexed { index, path ->
            withContext(Dispatchers.IO) {
                mutations.withLock {
                    if (forGood) bin.erase(path) else bin.recycle(mutable(path))
                }
            }
            emit(Progress(index + 1, paths.size, path))
        }
    }

    override suspend fun recycled() = withContext(Dispatchers.IO) { mutations.withLock { bin.entries() } }

    override fun restore(paths: List<String>, conflict: suspend (String) -> Conflict) = flow {
        paths.distinct().forEachIndexed { index, path ->
            withContext(Dispatchers.IO) { mutations.withLock { bin.restore(path, conflict) } }
            emit(Progress(index + 1, paths.size, path))
        }
    }
}

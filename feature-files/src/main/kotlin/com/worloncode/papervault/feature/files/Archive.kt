package com.worloncode.papervault.feature.files

import com.worloncode.papervault.core.model.isValidFileName
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.nio.file.Files
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

internal class Archive(private val store: DeviceFiles) {
    private val maxBytes = 1L shl 30
    private val maxEntries = 10000

    private suspend fun copy(input: java.io.InputStream, output: java.io.OutputStream, limit: Long): Long {
        val buffer = ByteArray(65536)
        var bytes = 0L
        while (true) {
            currentCoroutineContext().ensureActive()
            val count = input.read(buffer)
            if (count < 0) return bytes
            bytes += count
            require(bytes <= limit)
            output.write(buffer, 0, count)
        }
    }

    suspend fun compress(paths: List<String>, folder: File, name: String): File = withContext(Dispatchers.IO) {
        store.mutations.withLock {
            val target = store.child(folder, availableName(name) { File(folder, it).exists() })
            val sources = paths.map(store::checked)
            require(sources.none { folder.toPath().startsWith(it.toPath()) })
            val stage = Files.createTempFile(folder.toPath(), ".ppv-archive-", ".zip").toFile()
            var count = 0
            var bytes = 0L
            try {
                ZipOutputStream(stage.outputStream().buffered()).use { zip ->
                    suspend fun append(file: File, relative: String) {
                        currentCoroutineContext().ensureActive()
                        require(++count <= maxEntries)
                        if (file.isDirectory) {
                            zip.putNextEntry(ZipEntry("$relative/"))
                            zip.closeEntry()
                            Files.newDirectoryStream(file.toPath()).use { entries ->
                                for (entry in entries) append(store.checked(entry.toString()), "$relative/${entry.fileName}")
                            }
                        } else {
                            zip.putNextEntry(ZipEntry(relative))
                            file.inputStream().use { bytes += copy(it, zip, maxBytes - bytes) }
                            zip.closeEntry()
                        }
                    }
                    for (file in sources) append(file, file.name)
                }
                currentCoroutineContext().ensureActive()
                Files.move(stage.toPath(), target.toPath())
                target
            } finally {
                stage.delete()
            }
        }
    }

    fun contents(zip: File): List<Pair<String, Long>> = ZipFile(store.checked(zip.path)).use { archive ->
        require(archive.size() <= maxEntries)
        archive.entries().asSequence().map { it.name to it.size }.toList()
    }

    suspend fun extract(zip: File, folder: File): File = withContext(Dispatchers.IO) {
        store.mutations.withLock {
            val base = zip.nameWithoutExtension.ifBlank { "Extracted" }
            val destination = store.child(folder, availableName(base) { File(folder, it).exists() })
            val stage = File(folder, ".ppv-extract-${UUID.randomUUID()}")
            Files.createDirectory(stage.toPath())
            var bytes = 0L
            try {
                ZipFile(store.checked(zip.path)).use { archive ->
                    require(archive.size() <= maxEntries)
                    val seen = mutableSetOf<String>()
                    for (entry in archive.entries().asSequence()) {
                        currentCoroutineContext().ensureActive()
                        val name = entry.name.removeSuffix("/")
                        require(name.split('/').all { isValidFileName(it) && !it.startsWith(".ppv-") && ':' !in it })
                        require(seen.add(name))
                        val file = File(stage, name)
                        require(file.toPath().normalize().startsWith(stage.toPath()))
                        if (entry.isDirectory) {
                            Files.createDirectories(file.toPath())
                        } else {
                            Files.createDirectories(file.parentFile!!.toPath())
                            val crc = java.util.zip.CRC32()
                            val size = archive.getInputStream(entry).use { data ->
                                java.util.zip.CheckedInputStream(data, crc).use { checked ->
                                    Files.newOutputStream(file.toPath(), java.nio.file.StandardOpenOption.CREATE_NEW).use {
                                        copy(checked, it, maxBytes - bytes)
                                    }
                                }
                            }
                            require(size == entry.size && crc.value == entry.crc)
                            bytes += size
                        }
                    }
                }
                currentCoroutineContext().ensureActive()
                Files.move(stage.toPath(), destination.toPath())
                destination
            } finally {
                if (stage.exists()) removeTree(stage)
            }
        }
    }
}

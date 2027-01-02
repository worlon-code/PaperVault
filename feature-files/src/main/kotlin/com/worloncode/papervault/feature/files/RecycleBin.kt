package com.worloncode.papervault.feature.files

import com.worloncode.papervault.core.model.*
import kotlinx.coroutines.ensureActive
import java.io.File
import java.nio.file.Files
import java.nio.file.LinkOption
import java.util.Properties
import java.util.UUID

internal data class Tick(val boot: Int, val elapsed: Long, val wall: Long = System.currentTimeMillis())
internal fun interface BinClock { fun now(): Tick }

internal class RecycleBin(private val store: DeviceFiles) {
    private val records = File(store.privateRoot, "recycle")
    private val month = 30L * 86400000

    private class Record(val info: File, val data: Properties) {
        val origin = File(data.getProperty("origin"))
        val item = File(data.getProperty("item"))
        val volume = File(data.getProperty("volume"))
        var age = data.getProperty("age").toLong()
        var boot = data.getProperty("boot").toInt()
        var elapsed = data.getProperty("elapsed").toLong()

        fun save() {
            data.setProperty("age", age.toString())
            data.setProperty("boot", boot.toString())
            data.setProperty("elapsed", elapsed.toString())
            val stage = Files.createTempFile(info.parentFile!!.toPath(), ".ppv-", ".tmp")
            try {
                stage.toFile().outputStream().use { data.store(it, null) }
                Files.move(stage, info.toPath(), java.nio.file.StandardCopyOption.ATOMIC_MOVE,
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING)
            } finally {
                Files.deleteIfExists(stage)
            }
        }
    }

    private fun records(): List<Record> = records.listFiles().orEmpty().filter { it.name.endsWith(".record") }.mapNotNull { file ->
        try {
            val data = Properties()
            file.inputStream().use(data::load)
            val record = Record(file, data)
            require(record.item.parentFile == File(record.volume, ".ppv-bin"))
            require(record.item.name == file.nameWithoutExtension)
            require(record.origin.toPath().startsWith(record.volume.toPath()))
            record
        } catch (_: Exception) {
            null
        }
    }

    fun recycle(source: File): String {
        val volume = store.volume(source)
        val bin = File(volume, ".ppv-bin")
        if (!bin.isDirectory) Files.createDirectory(bin.toPath())
        require(!Files.isSymbolicLink(bin.toPath()))
        records.mkdirs()
        val id = UUID.randomUUID().toString()
        val target = File(bin, id)
        val data = Properties().apply {
            setProperty("origin", source.path)
            setProperty("item", target.path)
            setProperty("volume", volume.path)
            setProperty("age", "0")
            setProperty("boot", "-1")
            setProperty("elapsed", "0")
            setProperty("pending", "true")
        }
        val record = Record(File(records, "$id.record"), data)
        record.save()
        Files.move(source.toPath(), target.toPath())
        start(record, store.clock.now())
        return target.path
    }

    private fun start(record: Record, now: Tick) {
        record.boot = now.boot
        record.elapsed = now.elapsed
        record.data.setProperty("pending", "false")
        record.data.setProperty("moved", now.wall.toString())
        record.save()
    }

    private fun update(record: Record, now: Tick): Boolean {
        if (!record.volume.isDirectory || Files.isSymbolicLink(record.item.parentFile!!.toPath()) || Files.isSymbolicLink(record.item.toPath())) return false
        if (!record.item.exists()) {
            if (record.origin.exists()) record.info.delete()
            return false
        }
        if (record.data.getProperty("pending") == "true") {
            if (record.origin.exists()) return true
            start(record, now)
            return true
        }
        if (record.data.getProperty("pending") != "false" || record.age !in 0..month || record.elapsed < 0 || now.elapsed < 0) return true
        if (now.boot < 0 || record.boot > now.boot || record.boot == now.boot && now.elapsed < record.elapsed) return true
        if (record.boot < 0) {
            if (record.age != 0L) return true
            start(record, now)
            return true
        }
        if (record.boot == now.boot && now.boot >= 0 && now.elapsed >= record.elapsed) {
            record.age += minOf(month - record.age, now.elapsed - record.elapsed)
        }
        record.boot = now.boot
        record.elapsed = now.elapsed
        record.save()
        if (record.age < month) return true
        removeTree(record.item)
        record.info.delete()
        return false
    }

    fun entries(): List<FileEntry> {
        val now = store.clock.now()
        val active = records().filter { update(it, now) }
        info = active.associate { it.item.path to Details(it.origin, ((month - it.age + 86399999) / 86400000).coerceAtLeast(0), it.data.getProperty("pending") == "true") }
        return active.map {
            store.describe(it.item).copy(modified = it.data.getProperty("moved", "0").toLong())
        }
    }

    data class Details(val original: File, val days: Long, val needsDecision: Boolean)
    private var info = emptyMap<String, Details>()
    fun details(path: String) = info[path]

    fun erase(path: String) {
        val record = records().firstOrNull { it.item.path == path }
        val item = record?.item ?: store.mutable(path)
        require(!Files.isSymbolicLink(item.parentFile!!.toPath()))
        removeTree(item)
        record?.info?.delete()
    }

    suspend fun restore(path: String, conflict: suspend (String) -> Conflict) {
        val record = records().first { it.item.path == path }
        val origin = store.mutable(record.origin.path)
        val parent = origin.parentFile!!
        check(parent.isDirectory)
        val existing = store.transfers.tree(origin)
        val source = store.transfers.tree(record.item)
        require(source.isNotEmpty())
        val choice = if (existing.isNotEmpty()) conflict(origin.path) else Conflict.KeepBoth
        kotlinx.coroutines.currentCoroutineContext().ensureActive()
        require(!Files.isSymbolicLink(record.item.parentFile!!.toPath()))
        check(store.transfers.tree(record.item) == source && store.transfers.tree(origin) == existing)
        val target = if (existing.isEmpty()) origin else when (choice) {
            Conflict.Skip -> return
            Conflict.KeepBoth -> store.child(parent, availableName(origin.name) { File(parent, it).exists() })
            Conflict.Replace -> {
                store.transfers.publish(record.item, origin, true)
                record.info.delete()
                return
            }
        }
        Files.move(record.item.toPath(), target.toPath())
        record.info.delete()
    }
}

internal fun removeTree(file: File) {
    if (Files.isDirectory(file.toPath(), LinkOption.NOFOLLOW_LINKS)) {
        Files.newDirectoryStream(file.toPath()).use { children -> children.forEach { removeTree(it.toFile()) } }
    }
    Files.delete(file.toPath())
}

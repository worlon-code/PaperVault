package com.worloncode.papervault.feature.files

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.*
import androidx.core.content.FileProvider
import com.worloncode.papervault.core.model.*
import com.worloncode.papervault.core.ui.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.UUID

internal enum class Sheet {
    Type, Filter, Sort, Menu, Options, More, NewFolder, Rename, Destination, Delete, Details, Zip, Extract,
    Unsupported, Empty, Conflict, Progress
}

internal class FileActions(private val state: FileSession, private val context: Context, private val nav: Navigator) {
    private val services = state.services
    private val store = state.store
    private val archive = Archive(store)
    var current by mutableStateOf<List<FileEntry>>(emptyList())
    var move by mutableStateOf(false)
    var target by mutableStateOf<File?>(null)
    var job by mutableStateOf<Long?>(null)
    var bytes by mutableLongStateOf(0L)
    var conflict by mutableStateOf<String?>(null)
    var answer by mutableStateOf<CompletableDeferred<Conflict>?>(null)
    var zipItems by mutableStateOf<List<Pair<String, Long>>>(emptyList())
    var permanent by mutableStateOf(false)
    var library by mutableStateOf(false)
    var folderId by mutableStateOf<String?>(null)

    fun options(entry: FileEntry) {
        current = listOf(entry)
        state.sheet = Sheet.Options
    }

    fun selection(sheet: Sheet) {
        current = state.selected.toList()
        permanent = false
        state.sheet = sheet
    }

    fun open(entry: FileEntry) {
        current = listOf(entry)
        when {
            entry.isFolder -> state.enter(File(entry.path))
            entry.extension == "pdf" -> nav.go(Route.reader(entry.path))
            entry.extension in Kind.Word.extensions + Kind.Excel.extensions + setOf("ppt", "pptx", "odp") ->
                nav.go(Route.office(entry.path))
            entry.extension == "zip" -> start("Reading ZIP") {
                zipItems = archive.contents(File(entry.path))
                state.sheet = Sheet.Zip
            }
            else -> state.sheet = Sheet.Unsupported
        }
    }

    fun share(open: Boolean = false) {
        val entries = current
        if (entries.isEmpty() || entries.any { it.isFolder }) return
        try {
            val uris = ArrayList(entries.map { FileProvider.getUriForFile(context, "${context.packageName}.files", File(it.path)) })
            val intent = Intent(if (open) Intent.ACTION_VIEW else if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE)
            val type = if (uris.size == 1) android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(entries.first().extension) else null
            if (open) intent.setDataAndType(uris.first(), type ?: "*/*")
            else {
                intent.type = type ?: "*/*"
                if (uris.size == 1) intent.putExtra(Intent.EXTRA_STREAM, uris.first())
                else intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            }
            intent.clipData = ClipData.newRawUri("File", uris.first()).apply {
                for (uri in uris.drop(1)) addItem(ClipData.Item(uri))
            }
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            services.lock.exemptNextPause()
            context.startActivity(Intent.createChooser(intent, if (open) "Open with" else "Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            state.error = "No app can open this file"
        }
    }

    fun destination(moving: Boolean, extract: Boolean = false) {
        move = moving
        target = state.folder
        library = false
        folderId = null
        state.sheet = if (extract) Sheet.Extract else Sheet.Destination
    }

    fun start(title: String, task: suspend ((Progress) -> Unit) -> Unit) {
        if (job != null) return
        state.sheet = Sheet.Progress
        bytes = 0
        job = services.jobs.start(title) { report ->
            try {
                task(report)
                if (state.sheet == Sheet.Progress) state.sheet = null
                state.refresh()
            } catch (e: CancellationException) {
                state.sheet = null
                state.refresh()
                throw e
            } catch (e: Exception) {
                state.sheet = null
                state.refresh()
                state.error = "Could not finish $title. Check storage and try again."
                throw IllegalStateException("Could not finish $title", e)
            } finally {
                job = null
                answer = null
            }
            null
        }
    }

    fun cancel() {
        job?.let(services.jobs::cancel)
    }

    private suspend fun choose(path: String): Conflict {
        val result = CompletableDeferred<Conflict>()
        conflict = path
        answer = result
        state.sheet = Sheet.Conflict
        return result.await()
    }

    fun answer(choice: Conflict) {
        state.sheet = Sheet.Progress
        answer?.complete(choice)
        answer = null
    }

    fun transfer() {
        val entries = current
        val destination = checkNotNull(target)
        val completed = mutableListOf<Triple<FileEntry, FileEntry, Map<File, Transfers.Stamp>>>()
        val moving = move
        val title = if (moving) "Moving" else "Copying"
        start(title) { progress ->
            val flow = store.transfers.transfer(entries.map { it.path }, destination.path, moving, ::choose) { bytes += it }
            flow.collect { item ->
                if (item.current.isNotEmpty()) {
                    store.entry(item.current)?.let { entry ->
                        val stamp = store.transfers.tree(File(entry.path))
                        completed.add(Triple(entries[item.done - 1], entry, stamp))
                    }
                }
                progress(item)
            }
            state.selected.clear()
            if (moving && completed.isNotEmpty() && completed.all { store.volume(File(it.first.path)) == store.volume(destination) }) {
                Messages.show("Moved ${completed.size} ${if (completed.size == 1) "file" else "files"} to ${destination.name}", "Undo") {
                    services.jobs.start("Undo move") {
                        for ((original, moved, stamp) in completed.asReversed()) {
                            check(store.entry(moved.path) == moved && store.entry(original.path) == null)
                            store.mutations.withLock {
                                val from = store.mutable(moved.path)
                                val to = store.mutable(original.path)
                                check(store.transfers.tree(from) == stamp && !to.exists())
                                java.nio.file.Files.move(from.toPath(), to.toPath())
                            }
                        }
                        state.refresh()
                        null
                    }
                }
            }
        }
    }

    fun saveLibrary(extract: Boolean = false) {
        val entries = current
        val parent = folderId
        val moving = move
        val recycled = mutableListOf<String>()
        start("Adding to library") { report ->
            if (extract) {
                val root = store.libraryRoot.apply { mkdirs() }
                val output = archive.extract(File(entries.single().path), root)
                publishLibraryTree(output, parent)
                return@start
            }
            entries.forEachIndexed { index, file ->
                val source = File(file.path)
                val identity = store.transfers.tree(source)
                if (file.isFolder) {
                    val root = store.libraryRoot.apply { mkdirs() }
                    var result: File? = null
                    store.copy(listOf(file.path), root.path) { Conflict.KeepBoth }.collect {
                        result = File(it.current)
                    }
                    publishLibraryTree(checkNotNull(result), parent)
                } else {
                    services.saver.save(file.name, SaveTarget.Library(parent)) { output ->
                        store.openRead(file.path).use { it.copyTo(output, 65536) }
                        check(store.transfers.tree(source) == identity)
                    }
                }
                if (moving) {
                    currentCoroutineContext().ensureActive()
                    store.mutations.withLock {
                        check(store.transfers.tree(source) == identity)
                        recycled.add(store.bin.recycle(source))
                    }
                }
                report(Progress(index + 1, entries.size, file.name))
            }
            state.selected.clear()
            if (recycled.isNotEmpty()) {
                Messages.show("Moved to My Library", "Undo") {
                    services.jobs.start("Restore originals") { report ->
                        var skipped = 0
                        for ((index, path) in recycled.withIndex()) {
                            try {
                                store.restore(listOf(path)) { skipped++; Conflict.Skip }.collect()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                skipped++
                            }
                            report(Progress(index + 1, recycled.size))
                        }
                        state.refresh()
                        if (skipped > 0) Messages.show("$skipped originals could not be restored")
                        null
                    }
                }
            }
        }
    }

    private suspend fun publishLibraryTree(root: File, parent: String?) {
        val rows = mutableListOf<LibraryItem>()
        val siblings = services.library.all().filter { it.parentId == parent }.map { it.name }.toSet()
        val name = availableName(root.name) { it in siblings }
        val queue = ArrayDeque(listOf(root to parent))
        while (queue.isNotEmpty()) {
            currentCoroutineContext().ensureActive()
            val (file, holder) = queue.removeFirst()
            val entry = store.describe(file)
            val id = UUID.randomUUID().toString()
            rows += LibraryItem(id, if (file == root) name else entry.name, entry.isFolder, entry.path,
                holder, entry.size, System.currentTimeMillis(), entry.modified)
            if (entry.isFolder) {
                for (child in store.list(file.path, true)) queue.addLast(File(child.path) to id)
            }
        }
        services.library.put(rows)
    }

    fun addToLibrary() {
        val entries = current
        start("Adding to library") {
            val existing = services.library.all().mapNotNull { it.sourcePath }.toSet()
            val rows = entries.filter { it.path !in existing }.map {
                LibraryItem(UUID.randomUUID().toString(), it.name, it.isFolder, it.path, size = it.size,
                    modifiedAt = it.modified, createdAt = System.currentTimeMillis(), synced = it.isFolder)
            }
            services.library.put(rows)
            state.selected.clear()
        }
    }

    fun rename(name: String) {
        val entries = current
        start("Renaming") {
            for ((index, file) in entries.withIndex()) {
                val next = if (entries.size == 1) name else "$name ${index + 1}"
                store.rename(file.path, if (file.isFolder) next else keepExtension(next, file.name))
            }
            state.selected.clear()
        }
    }

    fun delete() {
        val entries = current
        val erase = permanent
        start(if (erase) "Deleting" else "Moving to recycle bin") { report ->
            store.delete(entries.map { it.path }, erase).collect(report)
            state.selected.clear()
        }
    }

    fun restore(entry: FileEntry) {
        start("Restoring") { report -> store.restore(listOf(entry.path), ::choose).collect(report) }
    }

    fun compress() {
        val items = current
        val folder = checkNotNull(state.folder)
        val name = if (items.size == 1) File(items.first().path).nameWithoutExtension + ".zip" else "Files.zip"
        start("Compressing") {
            val output = archive.compress(items.map { it.path }, folder, name)
            state.selected.clear()
            Messages.show("Created ${output.name}")
        }
    }

    fun extract() {
        val zip = File(current.single().path)
        val folder = checkNotNull(target)
        start("Extracting") {
            val output = archive.extract(zip, folder)
            state.enter(output)
        }
    }
}

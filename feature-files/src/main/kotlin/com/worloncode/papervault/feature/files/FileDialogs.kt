package com.worloncode.papervault.feature.files

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.worloncode.papervault.core.design.*
import com.worloncode.papervault.core.model.*
import com.worloncode.papervault.core.ui.*
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date

@Composable
internal fun ActionsBar(state: FileSession, actions: FileActions) {
    if (state.selected.isEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.tab == Tab.Folder) Chip("New", false) { state.sheet = Sheet.NewFolder }
            Chip("More", false) { state.sheet = Sheet.Menu }
            if (actions.job != null) Chip("Progress", false) { state.sheet = Sheet.Progress }
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("Copy", false) { actions.selection(Sheet.Destination); actions.destination(false) }
            Chip("Move", false) { actions.selection(Sheet.Destination); actions.destination(true) }
            if (state.selected.none { it.isFolder }) Chip("Share", false) { actions.selection(Sheet.More); state.sheet = null; actions.share() }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("Delete", false) { actions.selection(Sheet.Delete) }
            Chip("More", false) { actions.selection(Sheet.More) }
            Chip("Cancel", false) { state.selected.clear() }
        }
    }
}

@Composable
internal fun ColumnScope.BinScreen(state: FileSession, actions: FileActions) {
    Text("Kept 30 days, then removed", style = Vault.type.body, color = Vault.colors.ink)
    val list = state.list
    if (list == null) {
        if (state.failure) Warning("Could not read the recycle bin") else LoadingRows()
        return
    }
    if (list.isEmpty()) {
        MessageState("Recycle bin is empty")
        return
    }
    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(list, key = { it.path }) { entry ->
            val details = state.store.bin.details(entry.path) ?: return@items
            val source = details.original
            val days = details.days
            val remaining = if (details.needsDecision) "Choose how to restore" else "$days ${if (days == 1L) "day" else "days"} left"
            FileRow(if (entry.isFolder) Lead.Folder else Lead.Type(source.extension), source.name,
                "$remaining · ${source.parentFile?.name}", end = com.worloncode.papervault.core.ui.R.drawable.ic_back,
                endLabel = "Restore", onEnd = { actions.restore(entry) }) { actions.restore(entry) }
        }
    }
    PrimaryButton("Empty bin", danger = true) {
        actions.current = list
        actions.permanent = true
        state.sheet = Sheet.Empty
    }
}

@Composable
internal fun FileDialogs(state: FileSession, actions: FileActions) {
    val sheet = state.sheet ?: return
    val close = {
        if (sheet == Sheet.Conflict) actions.cancel()
        state.sheet = null
    }
    val items = actions.current
    val first = items.firstOrNull()
    when (sheet) {
        Sheet.Type -> VaultSheet("Type", close) {
            for (type in Kind.entries) {
                if (type == Kind.Any || state.browser.allowed.isEmpty() || type.extensions.any { it in state.browser.allowed }) {
                    Chip(if (type == Kind.Any) "Any type" else type.name, state.type == type) {
                        state.type = type
                        close()
                    }
                }
            }
        }
        Sheet.Filter -> VaultSheet("Modified and size", close) {
            var week by remember { mutableStateOf(state.week) }
            var large by remember { mutableStateOf(state.large) }
            Chip("Any time", !week) { week = false }
            Chip("This week", week) { week = true }
            Chip("Any size", !large) { large = false }
            Chip("Over 10 MB", large) { large = true }
            PrimaryButton("Apply") { state.week = week; state.large = large; close() }
        }
        Sheet.Sort -> VaultSheet("Sort by", close) {
            for (order in Order.entries) Chip(order.name, state.order == order) { state.orderBy(order); close() }
            Text("Tap the same choice again to turn the order round", style = Vault.type.body, color = Vault.colors.ink)
        }
        Sheet.Menu -> VaultSheet("Folder", close) {
            if (state.tab == Tab.Folder) VaultRow("New folder") { state.sheet = Sheet.NewFolder }
            if (state.visible().isNotEmpty()) VaultRow("Select all") { state.selected.clear(); state.selected.addAll(state.visible()); close() }
            VaultRow(if (state.hidden) "Hide hidden files" else "Show hidden files") {
                state.hidden = !state.hidden
                close()
                if (state.hidden) Messages.show("Hidden files are shown", "Hide") { state.hidden = false }
            }
            VaultRow("Refresh") { state.refresh(); close() }
            VaultRow("Storage") { state.enter(null); close() }
        }
        Sheet.Options -> if (first != null) {
            val quick = if (first.isFolder) listOf(FileOption("Open") { actions.open(first) }) else listOf(
                FileOption("Open with") { actions.share(true) }, FileOption("Share") { actions.share() },
            )
            val others = listOf(
                FileOption("Select") { state.select(first) },
                FileOption("Add to library", actions::addToLibrary),
                FileOption("Rename") { state.sheet = Sheet.Rename },
                FileOption("Copy") { actions.destination(false) },
                FileOption("Move") { actions.destination(true) },
                FileOption("Compress", actions::compress),
                FileOption("Details") { state.sheet = Sheet.Details },
                FileOption("Delete") { actions.permanent = false; state.sheet = Sheet.Delete },
            )
            FileOptionsSheet(first.name, quick, others, close)
        }
        Sheet.More -> VaultSheet("${items.size} ${if (items.size == 1) "file" else "files"}", close) {
            VaultRow("Add to library", onClick = actions::addToLibrary)
            VaultRow("Compress to ZIP", onClick = actions::compress)
            VaultRow("Rename all") { state.sheet = Sheet.Rename }
            VaultRow("Details") { state.sheet = Sheet.Details }
        }
        Sheet.NewFolder, Sheet.Rename -> {
            val creating = sheet == Sheet.NewFolder
            val scope = rememberCoroutineScope()
            var name by remember(sheet) { mutableStateOf(if (creating) "" else first?.name.orEmpty()) }
            VaultSheet(if (creating) "New folder" else "Rename file", close) {
                VaultField(if (creating) "Folder name" else "File name", name, { name = it })
                SecondaryButton("Cancel", onClick = close)
                PrimaryButton(if (creating) "Create" else "Rename", enabled = isValidFileName(name)) {
                    if (!creating) actions.rename(name)
                    else scope.launch {
                        try {
                            val folder = state.store.createFolder(checkNotNull(state.folder).path, name)
                            state.enter(File(folder.path))
                            close()
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            state.error = "Could not create this folder"
                            close()
                        }
                    }
                }
            }
        }
        Sheet.Destination, Sheet.Extract -> Destination(state, actions, close)
        Sheet.Delete, Sheet.Empty -> VaultSheet(if (sheet == Sheet.Empty) "Empty bin?" else "Delete ${items.size} ${if (items.size == 1) "file" else "files"}?", close) {
            if (sheet == Sheet.Delete) {
                Text(if (items.size == 1) "It goes to the recycle bin for 30 days." else "They go to the recycle bin for 30 days.", color = Vault.colors.ink, style = Vault.type.body)
                Chip("Delete for good instead", actions.permanent) { actions.permanent = !actions.permanent }
            }
            if (actions.permanent) Warning("These files will be permanently deleted.")
            for (item in items) Text(if (sheet == Sheet.Empty) state.store.bin.details(item.path)?.original?.name.orEmpty() else item.name,
                style = Vault.type.body, color = Vault.colors.ink)
            SecondaryButton("Cancel", onClick = close)
            PrimaryButton("Delete", danger = true, onClick = actions::delete)
        }
        Sheet.Details -> VaultSheet("Details", close) {
            for (file in items) {
                Text(file.name, color = Vault.colors.ink, style = Vault.type.title)
                Text(file.path, color = Vault.colors.ink, style = Vault.type.body)
                Text(DateFormat.getDateTimeInstance().format(Date(file.modified)), color = Vault.colors.inkSoft, style = Vault.type.caption)
                Text(if (file.name.startsWith('.')) "Hidden" else "Visible", color = Vault.colors.ink, style = Vault.type.body)
            }
        }
        Sheet.Zip -> VaultSheet(first?.name.orEmpty(), close) {
            for ((name, size) in actions.zipItems.take(100)) {
                Text("$name · $size B", color = Vault.colors.ink, style = Vault.type.body)
            }
            PrimaryButton("Extract all") { actions.destination(false, true) }
        }
        Sheet.Unsupported -> VaultSheet(first?.name.orEmpty(), close) {
            VaultRow("Open with another app") { close(); actions.share(true) }
            VaultRow("Share") { close(); actions.share() }
        }
        Sheet.Conflict -> VaultSheet("File already exists", close) {
            var choice by remember { mutableStateOf(Conflict.KeepBoth) }
            Text(actions.conflict.orEmpty(), style = Vault.type.body, color = Vault.colors.ink)
            for (option in Conflict.entries) {
                Chip(if (option == Conflict.KeepBoth) "Keep both" else option.name, choice == option) { choice = option }
            }
            PrimaryButton("Continue") { actions.answer(choice) }
            SecondaryButton("Cancel", onClick = close)
        }
        Sheet.Progress -> {
            val jobs by state.services.jobs.jobs.collectAsState()
            val job = jobs.firstOrNull { it.id == actions.job }
            VaultSheet(job?.title.orEmpty(), close) {
                val progress = job?.progress
                LoadingState("${progress?.current.orEmpty()} · ${actions.bytes} B",
                    progress?.takeIf { it.total > 0 }?.let { it.done.toFloat() / it.total })
                SecondaryButton("Run in background", onClick = close)
                PrimaryButton("Stop", danger = true, onClick = actions::cancel)
            }
        }
    }
}

@Composable
private fun Destination(state: FileSession, actions: FileActions, close: () -> Unit) {
    val extract = state.sheet == Sheet.Extract
    val folder = actions.target ?: return
    val roots = FilesModule.roots(androidx.compose.ui.platform.LocalContext.current)
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val children by produceState(emptyList<FileEntry>(), folder, state.revision) {
        value = try { state.store.list(folder.path).filter { it.isFolder } }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { emptyList() }
    }
    val library by state.services.library.items.collectAsState(emptyList())
    VaultSheet(if (extract) "Extract to" else if (actions.move) "Move files" else "Copy files", close) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("App library", actions.library) { actions.library = true }
            Chip("Phone", !actions.library) { actions.library = false }
        }
        if (creating) {
            state.error?.let { Warning(it) }
            VaultField("Folder name", name, { name = it })
            PrimaryButton("Create", enabled = isValidFileName(name)) {
                scope.launch {
                    try {
                        if (actions.library) {
                            val id = java.util.UUID.randomUUID().toString()
                            state.services.library.put(listOf(LibraryItem(id, name.trim(), true, parentId = actions.folderId)))
                            actions.folderId = id
                        } else {
                            val created = state.store.createFolder(folder.path, name)
                            actions.target = File(created.path)
                        }
                        creating = false
                        state.refresh()
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        state.error = "Could not create this folder"
                    }
                }
            }
            SecondaryButton("Cancel") { creating = false }
            return@VaultSheet
        }
        Chip("+ New folder", false) { creating = true; name = "" }
        if (extract) Text("${File(actions.current.single().path).nameWithoutExtension} · Will be created", style = Vault.type.body, color = Vault.colors.ink)
        if (actions.library) {
            VaultRow("My Library") { actions.folderId = null }
            for (entry in library.filter { it.isFolder }) {
                Chip(entry.name, actions.folderId == entry.id) { actions.folderId = entry.id }
            }
        } else {
            Text(folder.path, color = Vault.colors.ink, style = Vault.type.body)
            if (folder !in roots) VaultRow("Up") { actions.target = folder.parentFile }
            else for (root in roots) if (root != folder) VaultRow(root.name) { actions.target = root }
            for (entry in children) FileRow(Lead.Folder, entry.name) { actions.target = File(entry.path) }
        }
        val crossVolume = actions.move && (actions.library || actions.current.any { state.store.volume(File(it.path)) != state.store.volume(folder) })
        var confirmed by remember(folder, actions.library) { mutableStateOf(false) }
        if (crossVolume) {
            Warning("After copying, the originals go to the recycle bin.")
            Chip("Confirm removal of originals", confirmed) { confirmed = !confirmed }
        }
        PrimaryButton(if (extract) "Extract here" else "Paste here", enabled = !crossVolume || confirmed) {
            if (actions.library) actions.saveLibrary(extract) else if (extract) actions.extract() else actions.transfer()
        }
        SecondaryButton("Cancel", onClick = close)
    }
}

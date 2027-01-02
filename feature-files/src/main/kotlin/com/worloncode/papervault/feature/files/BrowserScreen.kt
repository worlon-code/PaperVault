package com.worloncode.papervault.feature.files

import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.worloncode.papervault.core.design.*
import com.worloncode.papervault.core.model.*
import com.worloncode.papervault.core.ui.*
import com.worloncode.papervault.core.ui.R as Ui
import kotlinx.coroutines.*
import java.io.File
import java.text.DateFormat
import java.util.Date

internal class FileSession(val mode: Mode, extensions: List<String>, many: Boolean, val services: AppServices) {
    val browser = Browser(extensions, many)
    val store = services.files as DeviceFiles
    val selected = mutableStateListOf<FileEntry>()
    var folder by mutableStateOf(if (mode == Mode.Manage) null else Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS))
    var tab by mutableStateOf(Tab.Folder)
    var revision by mutableIntStateOf(0)
    var query by mutableStateOf("")
    var hidden by mutableStateOf(false)
    var grid by mutableStateOf(services.settings.getString("files.grid") == "true")
    var sheet by mutableStateOf<Sheet?>(null)
    var recycling by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var type by mutableStateOf(Kind.Any)
    var week by mutableStateOf(false)
    var large by mutableStateOf(false)
    var order by mutableStateOf(Order.Name)
    var answering by mutableStateOf(false)
    var ascending by mutableStateOf(true)
    var list by mutableStateOf<List<FileEntry>?>(null)
    var failure by mutableStateOf(false)
    val choosing get() = mode != Mode.Manage || selected.isNotEmpty()

    init {
        order = Order.entries.firstOrNull { it.name == services.settings.getString("files.order") } ?: Order.Name
        ascending = services.settings.getString("files.asc") != "false"
    }

    fun refresh() {
        error = null
        revision++
    }

    fun select(entry: FileEntry) {
        if (entry in selected) selected.remove(entry)
        else {
            if (!browser.many) selected.clear()
            selected.add(entry)
        }
    }

    fun enter(dir: File?) {
        folder = dir
        recycling = false
        query = ""
        tab = Tab.Folder
        refresh()
    }

    fun orderBy(value: Order) {
        ascending = if (order == value) !ascending else true
        order = value
        services.settings.putString("files.order", value.name)
        services.settings.putString("files.asc", ascending.toString())
    }

    fun visible(): List<FileEntry> {
        browser.query = query
        browser.kind = type
        browser.large = large
        browser.week = week
        browser.order = order
        browser.ascending = ascending
        return browser.visible(list.orEmpty())
    }

    fun back(roots: List<File>, close: () -> Unit) {
        when {
            sheet != null -> sheet = null
            selected.isNotEmpty() && mode == Mode.Manage -> selected.clear()
            query.isNotEmpty() -> query = ""
            recycling -> enter(null)
            tab != Tab.Folder -> tab = Tab.Folder
            folder != null && folder !in roots -> enter(folder?.parentFile)
            mode == Mode.Manage && folder != null -> enter(null)
            else -> close()
        }
    }

    suspend fun load(context: Context) {
        list = null
        failure = false
        try {
            list = when {
                recycling -> store.recycled()
                tab != Tab.Folder -> index(context)
                folder == null -> emptyList()
                else -> store.list(checkNotNull(folder).path, hidden)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failure = true
        }
    }

    private suspend fun index(context: Context) = withContext(Dispatchers.IO) {
        val uri = MediaStore.Files.getContentUri("external")
        val items = mutableListOf<FileEntry>()
        val columns = arrayOf(MediaStore.MediaColumns.DATA)
        val sort = MediaStore.MediaColumns.DATE_MODIFIED + " DESC"
        val docs = Kind.PDF.extensions + Kind.Word.extensions + Kind.Excel.extensions + setOf("ppt", "pptx", "odp")
        context.contentResolver.query(uri, columns, null, null, sort)?.use { cursor ->
            while (cursor.moveToNext()) {
                ensureActive()
                val path = cursor.getString(0) ?: continue
                val file = try {
                    store.entry(path)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                } ?: continue
                if (file.isFolder || tab == Tab.Documents && file.extension !in docs) continue
                if (!hidden && file.name.startsWith('.')) continue
                items.add(file)
                if (tab == Tab.Recent && items.size == 100) break
            }
        }
        items
    }
}

@Composable
internal fun BrowserScreen(
    navigator: Navigator, services: AppServices, mode: Mode, extensions: List<String>,
    many: Boolean, action: String, close: () -> Unit,
) {
    val context = LocalContext.current
    val state = remember { FileSession(mode, extensions, many, services) }
    val roots = remember(state.revision) { FilesModule.roots(context) }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { state.refresh() }
    val scope = rememberCoroutineScope()
    val back = { state.back(roots, close) }
    val actions = remember { FileActions(state, context.applicationContext, navigator) }
    BackHandler(onBack = back)
    fun confirm() {
        if (state.answering) return
        state.answering = true
        scope.launch {
            try {
                val paths = state.selected.map { it.path }
                val answer = if (mode == Mode.Folder) {
                    val folder = checkNotNull(state.folder)
                    check(services.files.entry(folder.path)?.isFolder == true)
                    folder.path
                } else {
                    check(paths.isNotEmpty() && paths.all { services.files.entry(it)?.let(state.browser::accepts) == true })
                    ArrayList(paths)
                }
                navigator.answer(answer)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                state.error = "A file or folder is no longer available"
                state.answering = false
            }
        }
    }
    LaunchedEffect(state.folder, state.tab, state.revision, state.hidden, state.recycling) { state.load(context) }
    LaunchedEffect(state.recycling) {
        while (state.recycling) {
            delay(60000)
            state.refresh()
        }
    }
    val title = when {
        state.recycling -> "Recycle bin"
        state.selected.isNotEmpty() -> "${state.selected.size} selected"
        state.folder == null -> "Files"
        else -> state.folder?.name.orEmpty()
    }
    Page(title, onBack = back, scroll = false) {
        state.error?.let { Warning(it) }
        when {
            state.recycling -> BinScreen(state, actions)
            state.folder == null -> Storage(state, roots)
            else -> {
                val folder = checkNotNull(state.folder)
                val hint = when (state.tab) {
                    Tab.Folder -> folder.name
                    Tab.Documents -> "documents"
                    Tab.Recent -> "recent files"
                }
                SearchField(state.query, { state.query = it }, "Search in $hint")
                if (mode != Mode.Folder) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Tab.entries.forEach { tab ->
                            Chip(tab.name, tab == state.tab) {
                                state.tab = tab
                                if (tab == Tab.Recent) { state.order = Order.Date; state.ascending = false }
                            }
                        }
                    }
                }
                if (state.tab == Tab.Folder) {
                    val root = roots.firstOrNull { folder.toPath().startsWith(it.toPath()) } ?: roots.first()
                    val parts = listOf(if (root == roots.first()) "Internal storage" else "SD card") +
                        root.toPath().relativize(folder.toPath()).map { it.toString() }.filter { it.isNotEmpty() }
                    Crumbs(parts) { index -> state.enter(parts.drop(1).take(index).fold(root) { parent, name -> File(parent, name) }) }
                }
                if (mode != Mode.Folder && state.selected.isEmpty()) Filters(state)
                when {
                    state.failure -> MessageState("Android does not allow this", "This folder cannot be read", "Back", onAction = back)
                    state.list == null -> LoadingRows()
                    else -> {
                        val entries = state.visible().filter { mode != Mode.Folder || it.isFolder }
                        if (entries.isEmpty()) {
                            MessageState("No files found", action = if (mode == Mode.Manage && state.tab == Tab.Folder) "New folder" else null,
                                icon = Ui.drawable.ic_folder, quiet = true) { state.sheet = Sheet.NewFolder }
                        } else {
                            Entries(state, entries, actions, Modifier.weight(1f))
                        }
                    }
                }
                if (!state.failure && state.list != null) {
                    when (mode) {
                        Mode.Folder -> PrimaryButton("Use this folder (${folder.name})", enabled = !state.answering, onClick = ::confirm)
                        Mode.Files -> {
                            val label = action.ifBlank { "Choose" }
                            val count = state.selected.size
                            PrimaryButton(if (many) "$label $count ${if (count == 1) "file" else "files"}" else label, enabled = count > 0 && !state.answering, onClick = ::confirm)
                        }
                        Mode.Manage -> if (state.visible().isNotEmpty() || state.query.isNotBlank()) ActionsBar(state, actions)
                    }
                }
            }
        }
    }
    FileDialogs(state, actions)
}

@Composable
private fun Storage(state: FileSession, roots: List<File>) {
    val context = LocalContext.current
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(roots) { root ->
            val free = android.text.format.Formatter.formatFileSize(context, root.usableSpace)
            val total = android.text.format.Formatter.formatFileSize(context, root.totalSpace)
            FileRow(Lead.Folder, if (root == roots.first()) "Internal storage" else "SD card", "$free free of $total") {
                state.enter(root)
            }
            if (root.totalSpace > 0) {
                val used = root.totalSpace - root.usableSpace
                LoadingState("${android.text.format.Formatter.formatFileSize(context, used)} used", used.toFloat() / root.totalSpace)
            }
        }
        item { Text("Quick places", style = Vault.type.title, color = Vault.colors.ink) }
        item { VaultRow("Downloads") { state.enter(File(roots.first(), "Download")) } }
        item { VaultRow("Documents", "PDF, Word, Excel") { state.enter(roots.first()); state.tab = Tab.Documents } }
        item { VaultRow("Images") { state.enter(File(roots.first(), "Pictures")); state.type = Kind.Images } }
        item { VaultRow("Recent", "Last 100") { state.enter(roots.first()); state.tab = Tab.Recent } }
        item { VaultRow("Recycle bin") { state.recycling = true } }
    }
}

@Composable
private fun Filters(state: FileSession) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Chip(if (state.type == Kind.Any) "Type" else state.type.name, state.type != Kind.Any) { state.sheet = Sheet.Type }
        Chip(if (state.week) "This week" else "Modified", state.week) { state.sheet = Sheet.Filter }
        Chip(if (state.large) "Over 10 MB" else "Size", state.large) { state.sheet = Sheet.Filter }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Chip("${state.order.name} ${if (state.ascending) "↑" else "↓"}", false) { state.sheet = Sheet.Sort }
        Chip(if (state.grid) "List" else "Grid", false) {
            state.grid = !state.grid
            state.services.settings.putString("files.grid", state.grid.toString())
        }
    }
}

@Composable
private fun Entries(state: FileSession, entries: List<FileEntry>, actions: FileActions, modifier: Modifier) {
    val context = LocalContext.current
    val date = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    val click: (FileEntry) -> Unit = { entry ->
        if (entry.isFolder && state.mode == Mode.Manage && state.choosing) state.select(entry)
        else if (entry.isFolder) state.enter(File(entry.path))
        else if (state.choosing) state.select(entry)
        else actions.open(entry)
    }
    LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (folder in listOf(true, false)) {
            val rows = entries.filter { it.isFolder == folder }
            if (rows.isEmpty()) continue
            item { Text(if (folder) "Folders" else "Files", color = Vault.colors.ink, style = Vault.type.title) }
            if (state.grid && !folder) {
                items(rows.chunked(3)) { group ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        group.forEach { entry ->
                            GlassSurface(Panel, Modifier.weight(1f).pressable { click(entry) }) {
                                Column(Modifier.padding(10.dp)) {
                                    LeadTile(Lead.Type(entry.extension))
                                    Text(entry.name, style = Vault.type.label, color = Vault.colors.ink, maxLines = 2)
                                    Text(android.text.format.Formatter.formatShortFileSize(context, entry.size),
                                        style = Vault.type.caption, color = Vault.colors.inkSoft)
                                    if (state.choosing) Text(if (entry in state.selected) "✓" else "○", color = Vault.colors.accent)
                                    if (!state.choosing) Chip("More", false) { actions.options(entry) }
                                }
                            }
                        }
                        repeat(3 - group.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            } else items(rows, key = { it.path }) { entry ->
                val details = if (folder) {
                    val count by produceState<Int?>(null, entry.path, state.revision) {
                        value = try { state.store.list(entry.path).size } catch (e: CancellationException) { throw e }
                        catch (_: Exception) { null }
                    }
                    count?.let { if (it == 1) "1 item" else "$it items" }
                } else {
                    val size = android.text.format.Formatter.formatShortFileSize(context, entry.size)
                    val where = if (state.tab == Tab.Folder) date.format(Date(entry.modified)) else File(entry.path).parentFile?.name
                    "${entry.extension.uppercase()} · $size · $where"
                }
                FileRow(if (folder) Lead.Folder else Lead.Type(entry.extension),
                    (if (entry in state.selected) "✓ " else "") + entry.name, details,
                    end = if (state.mode == Mode.Manage) Ui.drawable.ic_more else null,
                    endLabel = "More", onEnd = { actions.options(entry) }) { click(entry) }
            }
        }
    }
}

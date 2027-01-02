package com.worloncode.papervault.core.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.activity.compose.BackHandler
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.model.LibraryItem
import com.worloncode.papervault.core.model.isValidFileName
import com.worloncode.papervault.core.model.keepExtension
import com.worloncode.papervault.core.model.SaveTarget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

private const val PHONE_TOP = "/storage/emulated/0"
private enum class Step { Choose, Library, Phone }

/** Like runCatching, but leaving the screen still cancels. */
private inline fun <T> attempt(work: () -> T): Result<T> =
    runCatching(work).onFailure { if (it is CancellationException) throw it }

/** Screens F35, F56 and F57: app library or phone, then the name and folder. */
fun NavGraphBuilder.saveTargetGraph(navigator: Navigator, services: AppServices) {
    composable(Route.PickSaveTarget) { entry ->
        var step by rememberSaveable { mutableStateOf(Step.Choose) }
        var name by rememberSaveable { mutableStateOf(entry.arguments?.getString("name").orEmpty()) }
        val suggested = entry.arguments?.getString("name").orEmpty()
        fun done(target: SaveTarget) = navigator.answer(arrayListOf(keepExtension(name, suggested), target.encode()))
        BackHandler { if (step == Step.Choose) navigator.answer(null) else step = Step.Choose }
        when (step) {
            Step.Choose -> SaveFileSheet(
                onLibrary = { step = Step.Library },
                onPhone = { step = Step.Phone },
                onDismiss = { navigator.answer(null) },
            )
            // Back from the folder list returns to the first choice, keeping the typed name.
            Step.Library -> LibraryStep(services, name, { name = it }, onDismiss = { step = Step.Choose }) { done(SaveTarget.Library(it)) }
            Step.Phone -> PhoneStep(services, name, { name = it }, onClose = { navigator.answer(null) }) { done(SaveTarget.Phone(it)) }
        }
    }
}

@Composable
private fun NewFolderDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val locked by androidx.compose.ui.platform.LocalContext.current.services.lock.locked.collectAsState()
    if (locked) return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_folder)) },
        text = { VaultField(stringResource(R.string.folder_name), text, { text = it }) },
        confirmButton = { TextButton(enabled = isValidFileName(text), onClick = { onCreate(text.trim()) }) { Text(stringResource(R.string.create)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun LibraryStep(services: AppServices, name: String, onName: (String) -> Unit, onDismiss: () -> Unit, onSave: (String?) -> Unit) {
    val items by remember { services.library.items }.collectAsState(emptyList())
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val notMade = stringResource(R.string.folder_not_made)
    var failed by remember { mutableStateOf(false) }
    VaultSheet(stringResource(R.string.choose_folder), onDismiss) {
        if (failed) Warning(notMade)
        val folders = items.filter { it.isFolder }.sortedBy { it.name.lowercase() }
        LibraryDestination(name, onName, folders, selected, { selected = it }, { creating = true }) { onSave(selected) }
    }
    if (creating) NewFolderDialog({ creating = false }) { folder ->
        creating = false
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        scope.launch {
            attempt { services.library.put(listOf(LibraryItem(id, folder, isFolder = true, createdAt = now, modifiedAt = now))) }
                .onSuccess { selected = id; failed = false }
                .onFailure { failed = true }
        }
    }
}

@Composable
private fun PhoneStep(services: AppServices, name: String, onName: (String) -> Unit, onClose: () -> Unit, onSave: (String) -> Unit) {
    var folder by rememberSaveable { mutableStateOf("$PHONE_TOP/Download") }
    var creating by rememberSaveable { mutableStateOf(false) }
    var changes by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()
    // Null when this folder cannot be read; one unreadable child only loses its own count.
    val folders by produceState<List<FolderEntry>?>(emptyList(), folder, changes) {
        value = attempt { services.files.list(folder) }.getOrNull()
            ?.filter { it.isFolder }?.sortedBy { it.name.lowercase() }
            ?.map { FolderEntry(it.path, it.name, attempt { services.files.list(it.path).size }.getOrDefault(0)) }
    }
    val notMade = stringResource(R.string.folder_not_made)
    val below = folder.removePrefix(PHONE_TOP).split('/').filter { it.isNotEmpty() }
    val crumbs = listOf(stringResource(R.string.internal_storage)) + below
    PhoneDestination(
        name = name,
        onName = onName,
        crumbs = crumbs,
        folders = folders.orEmpty(),
        unreadable = folders == null,
        onCrumb = { i -> folder = (listOf(PHONE_TOP) + below.take(i)).joinToString("/") },
        onFolder = { folder = it.path },
        onNewFolder = { creating = true },
        onClose = onClose,
        onSave = { onSave(folder) },
    )
    if (creating) NewFolderDialog({ creating = false }) { child ->
        creating = false
        scope.launch {
            attempt { services.files.createFolder(folder, child) }
                .onSuccess { folder = it.path; changes++ }
                .onFailure { Messages.show(notMade) }
        }
    }
}

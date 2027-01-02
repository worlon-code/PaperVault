package com.worloncode.papervault.feature.passwords

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.worloncode.papervault.core.design.Chip
import com.worloncode.papervault.core.design.PrimaryButton
import com.worloncode.papervault.core.design.SecondaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.model.PasswordEntry
import com.worloncode.papervault.core.model.PasswordVault
import com.worloncode.papervault.core.model.SaveResult
import com.worloncode.papervault.core.ui.LoadingRows
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.R as CoreR
import com.worloncode.papervault.core.ui.SearchField
import com.worloncode.papervault.core.ui.VaultField
import com.worloncode.papervault.core.ui.VaultRow
import com.worloncode.papervault.core.ui.VaultSheet
import com.worloncode.papervault.core.ui.Warning
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What is typed in the add sheet. Kept here so that no password goes into saved instance state. */
internal class AddForm : ViewModel() {
    var name by mutableStateOf("")
    var password by mutableStateOf("")
    var confirm by mutableStateOf("")
    var tags by mutableStateOf("")
    var favorite by mutableStateOf(false)
    var problem by mutableStateOf<AddProblem?>(null)
    var failed by mutableStateOf<SaveResult?>(null)
    var saving by mutableStateOf(false)
    var saved by mutableStateOf(false)

    /** Goes up when the sheet is cleared, so that a save left behind cannot touch the next one. */
    private var sheet = 0

    /** Runs here, so that turning the screen does not cut a save off. */
    fun save(vault: PasswordVault, scope: CoroutineScope = viewModelScope) {
        failed = null
        problem = addProblem(name, password, confirm)
        if (problem != null || saving) return
        saving = true
        val mine = sheet
        scope.launch {
            try {
                val result = vault.add(name.trim(), password, tagsFrom(tags), favorite)
                if (mine == sheet) {
                    if (result is SaveResult.Saved) saved = true else failed = result
                }
            } finally {
                if (mine == sheet) saving = false
            }
        }
    }

    fun clear() {
        sheet++
        name = ""
        password = ""
        confirm = ""
        tags = ""
        favorite = false
        problem = null
        failed = null
        saving = false
        saved = false
    }
}

/** C01 to C04, C06 to C08, C17 and C18. */
@Composable
internal fun ListScreen(navigator: Navigator, vault: PasswordVault) {
    val loaded by vault.entries.collectAsState(initial = null)
    var query by rememberSaveable { mutableStateOf("") }
    // "" is All, "*" is Favorites, "#name" is a tag.
    var chip by rememberSaveable { mutableStateOf("") }
    var adding by rememberSaveable { mutableStateOf(false) }
    var menu by rememberSaveable { mutableStateOf<Long?>(null) }
    var renaming by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleting by rememberSaveable { mutableStateOf<Long?>(null) }
    val form = viewModel { AddForm() }
    // Writes outlive a turned screen.
    val scope = form.viewModelScope
    // Here, not in the menu sheet: the check must outlive the sheet.
    val copy = rememberCopy(vault)

    Page(stringResource(R.string.passwords_title), onBack = navigator::back, scroll = false) {
        val entries = loaded
        when {
            entries == null -> LoadingRows()
            entries.isEmpty() -> MessageState(
                stringResource(R.string.passwords_empty),
                action = stringResource(R.string.passwords_add_password),
                icon = CoreR.drawable.ic_key,
            ) { adding = true }
            else -> {
                val unreadable = entries.count { !it.readable }
                if (unreadable > 0) Warning(pluralStringResource(R.plurals.passwords_unreadable, unreadable, unreadable))
                SearchField(query, { query = it }, stringResource(R.string.passwords_search))
                val tags = allTags(entries)
                // A tag that is gone falls back to All.
                val filter = when {
                    chip == "*" -> Filter.Favorites
                    chip.startsWith("#") && chip.drop(1) in tags -> Filter.Tag(chip.drop(1))
                    else -> Filter.All
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(stringResource(R.string.passwords_all), filter == Filter.All) { chip = "" }
                    Chip(stringResource(R.string.passwords_favorites), filter == Filter.Favorites) { chip = "*" }
                    tags.forEach { tag -> Chip(tag, filter == Filter.Tag(tag)) { chip = "#$tag" } }
                }
                val shown = filtered(entries, query, filter)
                LazyColumn(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (shown.isEmpty()) item { MessageState(stringResource(R.string.passwords_none_match)) }
                    items(shown, key = { it.id }) { entry ->
                        EntryRow(entry, onClick = { navigator.go("$ITEM_ROUTE/${entry.id}") }, onMenu = { menu = entry.id })
                    }
                }
                PrimaryButton(stringResource(R.string.passwords_add), Modifier.padding(bottom = 8.dp)) { adding = true }
            }
        }
    }

    fun entry(id: Long?) = loaded?.firstOrNull { it.id == id }

    entry(menu)?.let { picked ->
        VaultSheet(picked.name, { menu = null }) {
            if (IDENTITY_CHECK_READY && picked.readable) {
                VaultRow(stringResource(R.string.passwords_copy)) {
                    copy(picked.id, null)
                    menu = null
                }
            }
            VaultRow(stringResource(R.string.passwords_toggle_favorite)) {
                scope.launch { vault.setFavorite(picked.id, !picked.favorite) }
                menu = null
            }
            VaultRow(stringResource(R.string.passwords_rename)) {
                renaming = picked.id
                menu = null
            }
            VaultRow(stringResource(R.string.passwords_delete)) {
                deleting = picked.id
                menu = null
            }
        }
    }
    entry(renaming)?.let { picked -> RenameDialog(picked, vault) { renaming = null } }
    entry(deleting)?.let { picked ->
        PasswordDialog(stringResource(R.string.passwords_delete_title), { deleting = null }) {
            DialogText(stringResource(R.string.passwords_delete_text, picked.name))
            SecondaryButton(stringResource(R.string.passwords_cancel)) { deleting = null }
            PrimaryButton(stringResource(R.string.passwords_delete), danger = true) {
                deleting = null
                scope.launch { vault.delete(picked.id) }
            }
        }
    }
    if (adding) {
        AddSheet(form, vault) {
            adding = false
            form.clear()
        }
    }
}

@Composable
private fun EntryRow(entry: PasswordEntry, onClick: () -> Unit, onMenu: () -> Unit) {
    val detail = when {
        !entry.readable -> stringResource(R.string.passwords_unreadable_row)
        entry.tags.isEmpty() -> stringResource(R.string.passwords_no_tags)
        else -> stringResource(R.string.passwords_tags_line, entry.tags.joinToString(", "))
    }
    ItemRow(entry.name, detail, onClick) {
        if (entry.favorite) {
            Icon(painterResource(R.drawable.passwords_star), stringResource(R.string.passwords_favorite_mark), Modifier.size(20.dp), tint = Vault.colors.accent)
        }
        RowButton(CoreR.drawable.ic_more, stringResource(R.string.passwords_options, entry.name), onMenu)
    }
}

/** C07, and C04 when the name is taken. */
@Composable
private fun RenameDialog(entry: PasswordEntry, vault: PasswordVault, onDone: () -> Unit) {
    var name by rememberSaveable(entry.id) { mutableStateOf(entry.name) }
    var taken by rememberSaveable(entry.id) { mutableStateOf(false) }
    val scope = viewModel { Writes() }.viewModelScope
    if (taken) {
        ExistsDialog(stringResource(R.string.passwords_name_taken)) { taken = false }
        return
    }
    PasswordDialog(stringResource(R.string.passwords_rename_title), onDone) {
        VaultField(stringResource(R.string.passwords_new_name), name, { name = it })
        SecondaryButton(stringResource(R.string.passwords_cancel), onClick = onDone)
        PrimaryButton(stringResource(R.string.passwords_rename), enabled = name.isNotBlank()) {
            scope.launch {
                if (vault.rename(entry.id, name.trim()) == SaveResult.NameTaken) taken = true else onDone()
            }
        }
    }
}

@Composable
private fun ExistsDialog(text: String, onDone: () -> Unit) {
    PasswordDialog(stringResource(R.string.passwords_exists_title), onDone) {
        DialogText(text)
        PrimaryButton(stringResource(R.string.passwords_ok), onClick = onDone)
    }
}

/** C03, C04 and C18. */
@Composable
private fun AddSheet(form: AddForm, vault: PasswordVault, onDone: () -> Unit) {
    LaunchedEffect(form.saved) { if (form.saved) onDone() }
    VaultSheet(stringResource(R.string.passwords_add_title), onDone) {
        VaultField(stringResource(R.string.passwords_key_name), form.name, { form.name = it })
        SecretField(stringResource(R.string.passwords_password), form.password, { form.password = it })
        SecretField(stringResource(R.string.passwords_confirm), form.confirm, { form.confirm = it })
        VaultField(stringResource(R.string.passwords_tags), form.tags, { form.tags = it })
        ToggleRow(stringResource(R.string.passwords_mark_favorite), form.favorite) { form.favorite = it }
        when (form.problem) {
            AddProblem.NoName -> Warning(stringResource(R.string.passwords_need_name))
            AddProblem.NoPassword -> Warning(stringResource(R.string.passwords_need_password))
            AddProblem.Mismatch -> Warning(stringResource(R.string.passwords_mismatch))
            null -> Unit
        }
        if (form.failed == SaveResult.Unavailable) Warning(stringResource(R.string.passwords_not_saved))
        PrimaryButton(stringResource(R.string.passwords_save), enabled = !form.saving) { form.save(vault) }
    }
    when (val failed = form.failed) {
        SaveResult.NameTaken -> ExistsDialog(stringResource(R.string.passwords_name_taken)) { form.failed = null }
        is SaveResult.AlreadySaved -> ExistsDialog(stringResource(R.string.passwords_value_taken, failed.name)) { form.failed = null }
        else -> Unit
    }
}

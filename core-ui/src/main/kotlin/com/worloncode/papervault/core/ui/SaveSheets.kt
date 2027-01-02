package com.worloncode.papervault.core.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.worloncode.papervault.core.design.GlassCircle
import com.worloncode.papervault.core.design.PrimaryButton
import com.worloncode.papervault.core.design.SecondaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.pressable
import com.worloncode.papervault.core.model.LibraryItem
import com.worloncode.papervault.core.model.isValidFileName

/** Screen F35: app library or phone. */
@Composable
fun SaveFileSheet(onLibrary: () -> Unit, onPhone: () -> Unit, onDismiss: () -> Unit) {
    VaultSheet(stringResource(R.string.save_file), onDismiss) { SaveFileChoices(onLibrary, onPhone, onDismiss) }
}

@Composable
fun SaveFileChoices(onLibrary: () -> Unit, onPhone: () -> Unit, onCancel: () -> Unit) {
    FileRow(Lead.Symbol(R.drawable.ic_folder), stringResource(R.string.save_library), stringResource(R.string.save_library_detail), onClick = onLibrary)
    FileRow(Lead.Symbol(R.drawable.ic_share), stringResource(R.string.save_phone), stringResource(R.string.save_phone_detail), onClick = onPhone)
    SecondaryButton(stringResource(R.string.cancel), onClick = onCancel)
}

/** Screen F38: what was saved, with Open and Share. */
@Composable
fun SavedSheet(name: String, place: String, onOpen: () -> Unit, onShare: () -> Unit, onDismiss: () -> Unit) {
    VaultSheet(stringResource(R.string.saved_copy), onDismiss) { SavedChoices(name, place, onOpen, onShare) }
}

@Composable
fun SavedChoices(name: String, place: String, onOpen: () -> Unit, onShare: () -> Unit) {
    FileRow(Lead.Type(name.substringAfterLast('.', "")), name, place, onClick = onOpen)
    PrimaryButton(stringResource(R.string.open), onClick = onOpen)
    SecondaryButton(stringResource(R.string.share), onClick = onShare)
}

@Composable
private fun Option(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onClick).padding(vertical = 12.dp, horizontal = 4.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Box(Modifier.size(22.dp).border(if (selected) 7.dp else 2.dp, if (selected) Vault.colors.accent else Vault.colors.inkSoft, CircleShape))
        Text(text, style = Vault.type.body, color = Vault.colors.ink)
    }
}

/** Screen F56: a file name and a library folder. */
@Composable
fun LibraryDestination(
    name: String,
    onName: (String) -> Unit,
    folders: List<LibraryItem>,
    selected: String?,
    onSelect: (String?) -> Unit,
    onNewFolder: () -> Unit,
    onSave: () -> Unit,
) {
    VaultField(stringResource(R.string.file_name), name, onName)
    Option(stringResource(R.string.top_of_library), selected == null) { onSelect(null) }
    folders.forEach { folder -> Option(folder.name, selected == folder.id) { onSelect(folder.id) } }
    SecondaryButton(stringResource(R.string.new_folder), onClick = onNewFolder)
    PrimaryButton(stringResource(R.string.save_here), enabled = isValidFileName(name), onClick = onSave)
}

data class FolderEntry(val path: String, val name: String, val items: Int)

/** Screen F57: a file name and a folder on the phone. */
@Composable
fun PhoneDestination(
    name: String,
    onName: (String) -> Unit,
    crumbs: List<String>,
    folders: List<FolderEntry>,
    onCrumb: (Int) -> Unit,
    onFolder: (FolderEntry) -> Unit,
    onNewFolder: () -> Unit,
    onClose: () -> Unit,
    onSave: () -> Unit,
    unreadable: Boolean = false,
) {
    Page(
        title = stringResource(R.string.save_phone),
        actions = { GlassCircle(painterResource(R.drawable.ic_add), stringResource(R.string.new_folder), onClick = onNewFolder) },
        leading = { GlassCircle(painterResource(R.drawable.ic_close), stringResource(R.string.cancel), onClick = onClose) },
    ) {
        VaultField(stringResource(R.string.file_name), name, onName)
        Crumbs(crumbs, onCrumb)
        if (unreadable) Warning(stringResource(R.string.folder_unreadable))
        folders.forEach { folder -> FileRow(Lead.Folder, folder.name, folderItems(folder.items), onClick = { onFolder(folder) }) }
        PrimaryButton(stringResource(R.string.save_here), enabled = isValidFileName(name) && !unreadable, onClick = onSave)
    }
}

package com.worloncode.papervault.feature.backup

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.worloncode.papervault.core.design.*
import com.worloncode.papervault.core.model.BackupKind
import com.worloncode.papervault.core.ui.*
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
private fun Section(text: String) {
    Text(text, Modifier.padding(top = 12.dp), style = Vault.type.label, color = Vault.colors.inkSoft)
}

@Composable
private fun Detail(text: String) {
    Text(text, style = Vault.type.body, color = Vault.colors.ink)
}

@Composable
private fun Field(label: String, value: String, password: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (password) KeyboardType.Password else KeyboardType.Text),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        shape = Panel,
    )
}

@Composable
internal fun Home(state: BackupState) {
    Section("Google Drive")
    if (state.account == null) {
        BackupRow("Google Drive", "Connect", R.drawable.backup_cloud) { state.show(Screen.Connect) }
    } else {
        BackupRow("Connected", "${state.account} · Disconnect", R.drawable.backup_done) { state.authorize(Screen.Disconnect) }
        PrimaryButton("Back up now") { state.authorize(Screen.Signatures) }
        Section("Backups on Drive")
        DriveList(state)
    }
    Section("File on this phone")
    BackupRow("Back up to a file", "Documents and settings", R.drawable.backup_file) {
        state.kind = BackupKind.Documents
        state.show(Screen.Create)
    }
    BackupRow("Restore from a file", "You review changes first", R.drawable.backup_share) { state.show(Screen.Pick) }
    BackupRow("Back up passwords", "A separate file", R.drawable.backup_key) {
        state.kind = BackupKind.Passwords
        state.show(Screen.Create)
    }
    BackupRow("Restore passwords", "You review changes first", R.drawable.backup_undo) { state.show(Screen.Pick) }
}

@Composable
internal fun Passphrase(state: BackupState) {
    var key by remember(state.screen) { mutableStateOf("") }
    var confirm by remember(state.screen) { mutableStateOf("") }
    val creating = state.screen == Screen.Create || state.screen == Screen.DrivePhrase && state.selected == null
    val minimum = when {
        state.screen == Screen.DrivePhrase -> 12
        state.kind == BackupKind.Documents -> 8
        else -> 1
    }
    DialogTitle("Backup passphrase")
    if (creating) Detail("Drive: 12 characters or more. Documents file: 8 or more. It cannot be recovered.")
    Field("Passphrase", key, true) { key = it }
    if (creating && state.screen == Screen.Create) Field("Confirm passphrase", confirm, true) { confirm = it }
    SecondaryButton("Cancel", onClick = state::back)
    PrimaryButton("OK", enabled = !creating || key.isNotBlank() && key.length >= minimum && (state.screen == Screen.DrivePhrase || key == confirm)) {
        when (state.screen) {
            Screen.Create -> state.create(key)
            Screen.Open -> state.open(key)
            else -> if (state.selected == null) state.upload(key) else state.fetch(key)
        }
    }
}

@Composable
internal fun Ready(onSave: () -> Unit, onShare: () -> Unit) {
    Section("Backup ready")
    Detail("Save it to your device, or share it?")
    PrimaryButton("Save to device", onClick = onSave)
    SecondaryButton("Share", onClick = onShare)
}

@Composable
private fun DialogTitle(text: String) {
    Text(text, style = Vault.type.title, color = Vault.colors.ink)
}

@Composable
internal fun PasswordReview(state: BackupState) {
    val plan = state.passwordPlan ?: return
    if (state.screen == Screen.Rename) {
        val index = state.renameIndex
        var name by remember { mutableStateOf(state.choices[index] ?: plan.rows[index].entry.name) }
        DialogTitle("Rename on import")
        Field("New key name", name) { name = it }
        SecondaryButton("Cancel", onClick = state::back)
        PrimaryButton("OK", enabled = name.isNotBlank()) {
            state.choices[index] = name
            state.back()
        }
        return
    }
    Detail("Only the same password under another name is asked. New and changed ones are imported, changed ones as \"name (2)\".")
    if (plan.conflicts.isNotEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Import all", state.choices.size == plan.conflicts.size) {
                for (index in plan.conflicts.keys) state.choices[index] = plan.rows[index].entry.name
            }
            Chip("Skip all", state.choices.isEmpty()) { state.choices.clear() }
        }
    }
    for ((index, local) in plan.conflicts) {
        val name = plan.rows[index].entry.name
        val action = state.choices[index]?.let { if (it == name) "Import" else "Rename to $it" } ?: "Skip"
        BackupRow(
            title = name,
            detail = "Same password as \"$local\"",
            icon = R.drawable.backup_key,
            trailing = action,
            onTrailingClick = if (index in state.choices) ({ state.choices.remove(index) }) else null,
        ) {
            state.renameIndex = index
            state.show(Screen.Rename)
        }
    }
    PrimaryButton("Restore", onClick = state::restorePasswords)
}

@Composable
private fun Option(label: String, on: Boolean, radio: Boolean = false, icon: Int? = null, click: () -> Unit) {
    GlassSurface(Panel, Modifier.fillMaxWidth().pressable(onClick = click)) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (icon != null) {
                androidx.compose.material3.Icon(
                    androidx.compose.ui.res.painterResource(icon),
                    null,
                    Modifier.size(20.dp),
                    tint = Vault.colors.ink,
                )
            }
            Text(label, Modifier.weight(1f), style = Vault.type.bodyStrong, color = Vault.colors.ink)
            if (radio) androidx.compose.material3.RadioButton(selected = on, onClick = null)
            else androidx.compose.material3.Switch(checked = on, onCheckedChange = null)
        }
    }
}

@Composable
internal fun LibraryReview(state: BackupState) {
    val plan = state.libraryPlan ?: return
    when (state.screen) {
        Screen.Replace -> {
            Section("Replace the library?")
            Detail("These ${plan.removals.size} entries leave the library. Files stay on the phone.")
            for (item in plan.removals) VaultRow(item.name, if (item.isFolder) "Folder" else null) {}
            SecondaryButton("Cancel", onClick = state::back)
            PrimaryButton("Replace", danger = true, onClick = state::restoreDocuments)
        }
        Screen.Choose -> {
            for (item in plan.data.items) {
                if (item !in plan.additions) {
                    Detail("${item.name} · Already here")
                    continue
                }
                val checked = item.id in state.chosen
                val status = when {
                    item.isFolder -> "${plan.data.items.count { it.parentId == item.id }} items"
                    item.missing -> "Missing on this phone"
                    else -> "New"
                }
                VaultRow(item.name, if (checked) "✓ $status" else status) {
                    state.chosen = plan.select(state.chosen, item.id, !checked)
                }
            }
            if (plan.data.incomplete) Warning("Replace is off when parts of the backup cannot be read.")
            PrimaryButton("Restore ${state.chosen.size} items", enabled = state.chosen.isNotEmpty(), onClick = state::restoreDocuments)
        }
        Screen.Restored -> {
            StatusIcon(R.drawable.backup_done)
            MessageState("Restored", state.summary.lastOrNull()?.second)
            SecondaryButton("Undo library changes", onClick = state::undo)
            PrimaryButton("Done", onClick = state::finishDocuments)
        }
        else -> {
            Section("How to restore")
            Option("Add missing items, nothing is removed", state.mode == RestoreMode.Add, radio = true) { state.mode = RestoreMode.Add }
            Option("Choose items", state.mode == RestoreMode.Choose, radio = true) {
                state.mode = RestoreMode.Choose
            }
            if (plan.data.incomplete || plan.data.items.isEmpty()) Warning("This backup cannot replace the library.")
            else Option("Replace the library, asks first", state.mode == RestoreMode.Replace, radio = true) {
                state.mode = RestoreMode.Replace
            }
            Option("Also replace app settings", state.settings) { state.settings = !state.settings }
            val folders = plan.data.items.count { it.isFolder }
            Detail("$folders folders and ${plan.data.items.size - folders} files in this backup")
            PrimaryButton("Restore") {
                when (state.mode) {
                    RestoreMode.Add -> state.restoreDocuments()
                    RestoreMode.Replace -> state.show(Screen.Replace)
                    RestoreMode.Choose -> state.show(Screen.Choose)
                }
            }
            SecondaryButton("Cancel", onClick = state::back)
        }
    }
}

@Composable
private fun DriveList(state: BackupState) {
    val formatter = remember { DateTimeFormatter.ofPattern("d MMM HH:mm").withZone(ZoneId.systemDefault()) }
    for (backup in state.files) {
        val device = if (backup.here) "This phone" else backup.device ?: "Unknown device"
        val size = android.text.format.Formatter.formatShortFileSize(androidx.compose.ui.platform.LocalContext.current, backup.file.size)
        val selectable = state.screen == Screen.Drive && backup.device != null
        val selected = backup in state.removing
        BackupRow(
            title = formatter.format(backup.time),
            detail = "$device · $size",
            icon = R.drawable.backup_file,
            trailing = if (selected) "✓" else "",
            onTrailingClick = if (selectable) ({
                state.removing = if (selected) state.removing - backup else state.removing + backup
            }) else null,
        ) {
            if (selectable && state.removing.isNotEmpty()) {
                state.removing = if (selected) state.removing - backup else state.removing + backup
            } else {
                state.selected = backup
                state.authorize(Screen.DrivePhrase)
            }
        }
    }
}

@Composable
internal fun DriveScreens(state: BackupState) {
    when (state.screen) {
        Screen.Connect -> {
            StatusIcon(R.drawable.backup_cloud)
            MessageState("Keep your data safe",
            "Encrypted with your passphrase, in a hidden app folder. PDF files are not included",
                "Connect Google Drive") { state.authorize(Screen.Drive) }
        }
        Screen.Confirm -> {
            StatusIcon(R.drawable.backup_fingerprint)
            MessageState("Authenticate to use your Drive backups")
            SecondaryButton("Cancel", onClick = state::back)
            if (state.error != null) PrimaryButton("Authenticate", onClick = state::connect)
        }
        Screen.Drive -> {
            BackupRow("Connected", state.account, R.drawable.backup_cloud, trailing = "") { state.authorize(Screen.Disconnect) }
            PrimaryButton("Back up now") { state.authorize(Screen.Signatures) }
            Section("Backups")
            DriveList(state)
            if (state.removing.isNotEmpty()) {
                PrimaryButton("Delete selected (${state.removing.size})", danger = true) { state.authorize(Screen.Delete) }
            }
            Detail("PDF files are not included.")
            if (state.files.isNotEmpty()) SecondaryButton("Restore") {
                state.selected = state.files.first()
                state.authorize(Screen.DrivePhrase)
            }
            SecondaryButton("Disconnect") { state.authorize(Screen.Disconnect) }
        }
        Screen.Signatures -> {
            DialogTitle("Signatures to back up")
            Option("My digital signature", state.includeOwn, icon = R.drawable.backup_pen) { state.includeOwn = !state.includeOwn }
            Option("Official signature", state.includeDrawn, icon = R.drawable.backup_pen) { state.includeDrawn = !state.includeDrawn }
            SecondaryButton("Cancel", onClick = state::back)
            PrimaryButton("Next") { state.show(Screen.DrivePhrase) }
        }
        Screen.Parts -> {
            val data = state.cloud ?: return
            val available = buildList {
                if (data.documents != null) add("Documents and settings" to R.drawable.backup_file)
                if (data.passwords != null) add("Passwords" to R.drawable.backup_key)
                if (data.signature != null || data.certificate != null) add("Digital signature" to R.drawable.backup_pen)
                if (data.drawn != null) add("Drawn signatures" to R.drawable.backup_pen)
            }
            for ((part, icon) in available) Option(part, part in state.parts, icon = icon) {
                state.parts = if (part in state.parts) state.parts - part else state.parts + part
            }
            PrimaryButton("Restore", enabled = state.parts.isNotEmpty(), onClick = state::restoreParts)
        }
        Screen.Delete -> {
            DialogTitle("Delete selected (${state.removing.size})?")
            if (state.removing.any { !it.here }) Warning("A selected backup was made by another phone.")
            for (backup in state.removing) Detail(backup.file.name)
            Detail("They are removed from Google Drive for good.")
            if (state.files.size == state.removing.size) Warning("No backup will be left.")
            SecondaryButton("Cancel", onClick = state::back)
            PrimaryButton("Delete", danger = true, enabled = state.removing.isNotEmpty(), onClick = state::delete)
        }
        Screen.Offline -> {
            StatusIcon(R.drawable.backup_warning)
            MessageState("Google did not answer", "Check the connection", "Try again") {
                state.show(Screen.Confirm)
                state.connect()
            }
        }
        Screen.Disconnect -> {
            DialogTitle("Disconnect Google Drive?")
            Detail("Removing access in your Google account may delete the backups.")
            SecondaryButton("Cancel", onClick = state::back)
            PrimaryButton("Disconnect", danger = true, onClick = state::disconnect)
        }
        else -> Unit
    }
}

@Composable
internal fun Picker(state: BackupState, browse: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val files by produceState(emptyList<com.worloncode.papervault.core.model.FileEntry>(), state) {
        value = state.localFiles()
    }
    Field("Search in Backup", query) { query = it }
    Detail("Internal storage › Download › PDF Manager › Backup")
    for (file in files.filter { it.name.contains(query, ignoreCase = true) }) {
        val size = android.text.format.Formatter.formatShortFileSize(androidx.compose.ui.platform.LocalContext.current, file.size)
        BackupRow(file.name, size, R.drawable.backup_file) { state.pick(file.path) }
    }
    SecondaryButton("Browse files", onClick = browse)
}

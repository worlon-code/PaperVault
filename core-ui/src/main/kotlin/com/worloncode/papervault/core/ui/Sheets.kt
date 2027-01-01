package com.worloncode.papervault.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.worloncode.papervault.core.design.GlassSurface
import com.worloncode.papervault.core.design.Panel
import com.worloncode.papervault.core.design.SecondaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.pressable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultSheet(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    // A sheet or dialog is a window of its own and would show above the lock.
    val locked by LocalContext.current.services.lock.locked.collectAsState()
    if (locked) return
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Vault.colors.frost) {
        Column(Modifier.fillMaxWidth().padding(16.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = Vault.type.title, color = Vault.colors.ink)
            content()
        }
    }
}

/** A row of a list or sheet. */
@Composable
fun VaultRow(title: String, detail: String? = null, onClick: () -> Unit) {
    GlassSurface(Panel, Modifier.fillMaxWidth().pressable(onClick = onClick)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(title, style = Vault.type.bodyStrong, color = Vault.colors.ink)
            if (detail != null) Text(detail, style = Vault.type.caption, color = Vault.colors.inkSoft)
        }
    }
}

/** Screens F35: where a new or changed document goes. */
@Composable
fun SaveFileSheet(onLibrary: () -> Unit, onPhone: () -> Unit, onDismiss: () -> Unit) {
    VaultSheet(stringResource(R.string.save_file), onDismiss) {
        VaultRow(stringResource(R.string.save_library), stringResource(R.string.save_library_detail), onLibrary)
        VaultRow(stringResource(R.string.save_phone), stringResource(R.string.save_phone_detail), onPhone)
        SecondaryButton(stringResource(R.string.cancel), onClick = onDismiss)
    }
}

data class FileOption(val label: String, val action: () -> Unit)

/** The options of a file (screens B09, B14, N14): three quick ones on top, then the list. */
@Composable
fun FileOptionsSheet(name: String, quick: List<FileOption>, others: List<FileOption>, onDismiss: () -> Unit) {
    VaultSheet(name, onDismiss) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            quick.forEach { option ->
                SecondaryButton(option.label, Modifier.weight(1f)) {
                    onDismiss()
                    option.action()
                }
            }
        }
        others.forEach { option ->
            VaultRow(option.label) {
                onDismiss()
                option.action()
            }
        }
    }
}

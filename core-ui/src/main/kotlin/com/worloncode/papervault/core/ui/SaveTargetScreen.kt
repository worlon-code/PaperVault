package com.worloncode.papervault.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.model.SaveTarget
import com.worloncode.papervault.core.design.SecondaryButton

/** Screens F35, F56 and F57: app library or phone, then the folder. */
fun NavGraphBuilder.saveTargetGraph(navigator: Navigator, services: AppServices) {
    composable(Route.PickSaveTarget) { entry ->
        var library by rememberSaveable { mutableStateOf(false) }
        ResultEffect<String>(entry, "folder") { folder ->
            if (folder != null) navigator.answer(SaveTarget.Phone(folder).encode())
        }
        if (!library) {
            SaveFileSheet(onLibrary = { library = true }, onPhone = { navigator.ask(Request.PickFolder, "folder") }, onDismiss = { navigator.answer(null) })
        } else {
            val items by remember { services.library.items }.collectAsState(emptyList())
            VaultSheet(stringResource(R.string.choose_folder), onDismiss = { navigator.answer(null) }) {
                VaultRow(stringResource(R.string.top_of_library)) { navigator.answer(SaveTarget.Library(null).encode()) }
                items.filter { it.isFolder }.sortedBy { it.name.lowercase() }.forEach { folder ->
                    VaultRow(folder.name) { navigator.answer(SaveTarget.Library(folder.id).encode()) }
                }
                SecondaryButton(stringResource(R.string.cancel)) { navigator.answer(null) }
            }
        }
    }
}

/** Screen F38: what was saved, with Open and Share. */
@Composable
fun SavedSheet(name: String, place: String, onOpen: () -> Unit, onShare: () -> Unit, onDismiss: () -> Unit) {
    VaultSheet(stringResource(R.string.saved_copy), onDismiss) {
        VaultRow(name, place, onOpen)
        SecondaryButton(stringResource(R.string.open), onClick = onOpen)
        SecondaryButton(stringResource(R.string.share), onClick = onShare)
    }
}

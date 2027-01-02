package com.worloncode.papervault.feature.passwords

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.worloncode.papervault.core.design.PrimaryButton
import com.worloncode.papervault.core.design.SecondaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.model.PasswordEntry
import com.worloncode.papervault.core.model.engine.NeedsPassword
import com.worloncode.papervault.core.model.engine.PdfEngine
import com.worloncode.papervault.core.model.engine.WrongPassword
import com.worloncode.papervault.core.ui.LoadingState
import com.worloncode.papervault.core.ui.MessageState
import com.worloncode.papervault.core.ui.Messages
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.R as CoreR
import com.worloncode.papervault.core.ui.VaultField
import com.worloncode.papervault.core.ui.VaultSheet
import com.worloncode.papervault.core.ui.Warning
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.File

/** Opens the file with [password] and closes it again at once. */
private suspend fun PdfEngine.opening(path: String, password: String): Opening = try {
    open(path, password).close()
    Opening.Opens
} catch (e: CancellationException) {
    throw e
} catch (e: WrongPassword) {
    Opening.WrongPassword
} catch (e: NeedsPassword) {
    Opening.WrongPassword
} catch (e: Exception) {
    Opening.Failed
}

/** Holds the flow and what is typed, so that a turned screen keeps both. */
internal class UnlockModel(path: String, vault: UnlockVault, pdf: PdfEngine) : ViewModel() {
    val flow = UnlockFlow(path, vault) { pdf.opening(path, it) }
    var typed by mutableStateOf("")
    var save by mutableStateOf(true)
    var name by mutableStateOf("")
    private val trying = viewModelScope.launch { flow.start() }

    /** "Choose a saved password" while trying: stop, and show the list. */
    fun chooseSaved() {
        trying.cancel()
        flow.choose()
    }

    fun pick(entry: PasswordEntry) {
        viewModelScope.launch { flow.pick(entry) }
    }

    fun open() {
        viewModelScope.launch { flow.open(typed, save, name) }
    }

    fun useSaved() {
        viewModelScope.launch { flow.useSaved() }
    }
}

/** C11 to C13, E16, E24 to E26. */
@Composable
internal fun UnlockScreen(path: String, navigator: Navigator, model: UnlockModel) {
    val state by model.flow.state.collectAsState()
    val unlockedWith = state.savedName?.let { stringResource(R.string.passwords_unlocked_with, it) }
    val notSaved = stringResource(R.string.passwords_opened_not_saved)
    LaunchedEffect(state.phase) {
        if (state.phase == UnlockPhase.Done) {
            if (unlockedWith != null) Messages.show(unlockedWith)
            else if (state.notSaved) Messages.show(notSaved)
            navigator.answer(state.password)
        }
    }

    Page(File(path).name, onBack = { navigator.answer(null) }) {
        when (state.phase) {
            UnlockPhase.Trying -> {
                MessageState(
                    stringResource(R.string.passwords_opening),
                    stringResource(R.string.passwords_trying),
                    icon = R.drawable.passwords_lock,
                )
                if (state.total > 0) {
                    LoadingState(stringResource(R.string.passwords_count, state.trying, state.total), state.trying.toFloat() / state.total)
                }
                if (state.saved.isNotEmpty()) {
                    SecondaryButton(stringResource(R.string.passwords_choose_saved), onClick = model::chooseSaved)
                }
            }
            UnlockPhase.Ask -> {
                MessageState(
                    stringResource(R.string.passwords_needed),
                    if (state.allFailed) stringResource(R.string.passwords_all_failed) else null,
                    icon = R.drawable.passwords_lock,
                )
                TypedForm(model, state)
            }
            UnlockPhase.Saved, UnlockPhase.Typing -> {
                MessageState(stringResource(R.string.passwords_needed), icon = R.drawable.passwords_lock)
                Section(stringResource(R.string.passwords_saved))
                state.saved.forEach { entry ->
                    ItemRow(entry.name, stringResource(R.string.passwords_saved_on, dayOf(entry.createdAt)), { model.pick(entry) })
                }
                if (state.phase == UnlockPhase.Saved) {
                    if (state.note == UnlockNote.WrongPassword) Warning(stringResource(R.string.passwords_wrong))
                    if (state.note == UnlockNote.CannotRead) Warning(stringResource(R.string.passwords_unreadable_row))
                }
                PrimaryButton(stringResource(R.string.passwords_enter_new), onClick = model.flow::type)
                SecondaryButton(stringResource(R.string.passwords_cancel)) { navigator.answer(null) }
            }
            UnlockPhase.CannotOpen -> MessageState(stringResource(R.string.passwords_cannot_open), icon = CoreR.drawable.ic_warning)
            UnlockPhase.Done -> Unit
        }
    }

    if (state.phase == UnlockPhase.Typing) {
        VaultSheet(stringResource(R.string.passwords_required), model.flow::choose) {
            TypedForm(model, state)
            SecondaryButton(stringResource(R.string.passwords_back_to_saved), onClick = model.flow::choose)
        }
    }
    state.alreadySaved?.let { saved ->
        PasswordDialog(stringResource(R.string.passwords_already_title), model.flow::changeTyped) {
            DialogText(stringResource(R.string.passwords_already_text, saved))
            PrimaryButton(stringResource(R.string.passwords_use, saved)) { model.useSaved() }
            SecondaryButton(stringResource(R.string.passwords_change_typed), onClick = model.flow::changeTyped)
        }
    }
}

/** The typed password, on E16 and on the C12 sheet. */
@Composable
private fun TypedForm(model: UnlockModel, state: UnlockState) {
    SecretField(stringResource(R.string.passwords_password), model.typed, { model.typed = it })
    when (state.note) {
        UnlockNote.WrongPassword -> Warning(stringResource(R.string.passwords_wrong))
        UnlockNote.NameNeeded -> Warning(stringResource(R.string.passwords_name_to_save))
        UnlockNote.NameTaken -> Warning(stringResource(R.string.passwords_name_taken))
        UnlockNote.CannotRead, null -> Unit
    }
    ToggleRow(stringResource(R.string.passwords_save_this), model.save) { model.save = it }
    if (model.save) VaultField(stringResource(R.string.passwords_name_it), model.name, { model.name = it })
    Text(
        stringResource(if (model.save) R.string.passwords_only_if_opens else R.string.passwords_only_this_file),
        Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        style = Vault.type.caption,
        color = Vault.colors.inkSoft,
    )
    PrimaryButton(stringResource(R.string.passwords_open), enabled = model.typed.isNotEmpty() && !state.busy, onClick = model::open)
}

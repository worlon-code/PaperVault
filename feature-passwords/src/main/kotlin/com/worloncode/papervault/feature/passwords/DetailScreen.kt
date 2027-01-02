package com.worloncode.papervault.feature.passwords

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.worloncode.papervault.core.design.Candy
import com.worloncode.papervault.core.design.Capsule
import com.worloncode.papervault.core.design.GlassCircle
import com.worloncode.papervault.core.design.GlassSurface
import com.worloncode.papervault.core.design.PrimaryButton
import com.worloncode.papervault.core.design.SecondaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.model.OldPassword
import com.worloncode.papervault.core.model.PasswordVault
import com.worloncode.papervault.core.ui.LoadingRows
import com.worloncode.papervault.core.ui.Messages
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.R as CoreR
import com.worloncode.papervault.core.ui.RowShape
import com.worloncode.papervault.core.ui.services
import kotlinx.coroutines.launch

internal const val ITEM_ROUTE = "passwords/item"

/** Asks the identity check, then puts the password on the clipboard, marked as sensitive. */
@Composable
internal fun rememberCopy(vault: PasswordVault): (Long, Long?) -> Unit {
    val context = LocalContext.current.applicationContext
    val services = LocalContext.current.services
    val reveal = viewModel { Reveal() }
    val reason = stringResource(R.string.passwords_reveal_reason)
    val copied = stringResource(R.string.passwords_copied)
    return { id, oldId ->
        reveal.viewModelScope.launch {
            reveal.read(vault, services.identity, id, oldId, reason)?.let {
                copy(context, it)
                Messages.show(copied)
            }
        }
        Unit
    }
}

private fun copy(context: Context, value: String) {
    val clip = ClipData.newPlainText("", value)
    clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
}

/** C05 and C09. */
@Composable
internal fun DetailScreen(id: Long, navigator: Navigator, vault: UnlockVault) {
    val loaded by vault.entries.collectAsState(initial = null)
    val entry = loaded?.firstOrNull { it.id == id }
    var history by remember { mutableStateOf(emptyList<OldPassword>()) }
    var version by remember { mutableIntStateOf(0) }
    var restoring by rememberSaveable { mutableStateOf<Long?>(null) }
    var unreadable by remember { mutableStateOf(emptySet<Long>()) }
    val reveal = viewModel { Reveal() }
    val copy = rememberCopy(vault)
    // A password on screen is hidden again once the app or this screen is left. A rotation is not.
    val activity = LocalActivity.current
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (activity?.isChangingConfigurations != true) reveal.hide()
    }
    // While one is on screen the window is kept out of screenshots and the recent apps picture.
    val secureScreen = LocalContext.current.services.settings.settings.collectAsState().value.secureScreen
    val showing = reveal.shown != null
    DisposableEffect(activity, showing) {
        if (showing) activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            if (showing && !secureScreen) activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
    // Writes outlive a turned screen.
    val writes = viewModel { Writes() }.viewModelScope
    LaunchedEffect(id, version) {
        // A restored version replaces what was shown.
        if (version > 0) reveal.hide()
        unreadable = vault.unreadableOld(id)
        history = vault.history(id)
    }
    // Deleted while open: nothing is left to show.
    LaunchedEffect(loaded != null, entry == null) { if (loaded != null && entry == null) navigator.back() }

    Page(
        entry?.name ?: stringResource(R.string.passwords_title),
        onBack = navigator::back,
        actions = {
            if (entry != null) {
                GlassCircle(
                    painterResource(R.drawable.passwords_star),
                    stringResource(if (entry.favorite) R.string.passwords_remove_favorite else R.string.passwords_add_favorite),
                    tint = if (entry.favorite) Candy.Tangerine else null,
                ) { writes.launch { vault.setFavorite(id, !entry.favorite) } }
            }
        },
    ) {
        if (entry == null) {
            LoadingRows(2)
            return@Page
        }
        val shown = reveal.shown
        GlassSurface(RowShape, Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                Text(stringResource(R.string.passwords_password), style = Vault.type.caption, color = Vault.colors.inkSoft)
                val hidden = stringResource(if (entry.readable) R.string.passwords_hidden else R.string.passwords_unreadable_row)
                Text(shown ?: hidden, style = Vault.type.body, color = Vault.colors.ink)
            }
        }
        if (entry.readable) {
            val services = LocalContext.current.services
            val reason = stringResource(R.string.passwords_reveal_reason)
            PrimaryButton(stringResource(R.string.passwords_copy)) { copy(id, null) }
            SecondaryButton(stringResource(if (shown == null) R.string.passwords_show else R.string.passwords_hide)) {
                if (shown != null) reveal.hide()
                else reveal.viewModelScope.launch { reveal.show(vault, services.identity, id, reason) }
            }
        }
        if (entry.tags.isNotEmpty()) {
            Section(stringResource(R.string.passwords_section_tags))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                entry.tags.forEach { tag ->
                    GlassSurface(Capsule) {
                        Text(tag, Modifier.padding(horizontal = 16.dp, vertical = 10.dp), style = Vault.type.label, color = Vault.colors.ink)
                    }
                }
            }
        }
        if (history.isNotEmpty()) {
            Section(stringResource(R.string.passwords_history))
            history.forEach { old ->
                val readable = old.id !in unreadable
                val changed = stringResource(R.string.passwords_changed, dayOf(old.changedAt))
                ItemRow(
                    stringResource(R.string.passwords_dots),
                    if (readable) changed else "$changed. ${stringResource(R.string.passwords_unreadable_row)}",
                    onClick = { if (readable) restoring = old.id },
                ) {
                    if (readable) {
                        RowButton(CoreR.drawable.ic_copy, stringResource(R.string.passwords_copy_old)) { copy(id, old.id) }
                        RowButton(R.drawable.passwords_undo, stringResource(R.string.passwords_restore_old)) { restoring = old.id }
                    }
                }
            }
        }
    }

    history.firstOrNull { it.id == restoring }?.let { old ->
        PasswordDialog(stringResource(R.string.passwords_restore_title), { restoring = null }) {
            DialogText(stringResource(R.string.passwords_restore_text, dayOf(old.changedAt)))
            SecondaryButton(stringResource(R.string.passwords_cancel)) { restoring = null }
            PrimaryButton(stringResource(R.string.passwords_restore)) {
                restoring = null
                writes.launch {
                    vault.restoreOld(id, old.id)
                    // Here too: a screen turned meanwhile does not see the count change.
                    reveal.hide()
                    version++
                }
            }
        }
    }
}

package com.worloncode.papervault.feature.lock

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.fragment.app.FragmentActivity
import com.worloncode.papervault.core.design.SecondaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.ui.VaultSheet

/**
 * A sheet behind the system prompt (C15, J33). It closes by Cancel, by swiping it away, or by the
 * prompt being passed.
 */
@Composable
internal fun ConfirmSheet(
    headline: String,
    text: String?,
    screenLock: Boolean,
    beforePrompt: () -> Unit = {},
    onCancel: () -> Unit,
    onPassed: () -> Unit,
) {
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    var problem by remember { mutableStateOf<String?>(null) }
    VaultSheet(stringResource(R.string.lock_confirm_title), onCancel) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Gap()
            Mark(R.drawable.lock_ic_fingerprint, label = stringResource(R.string.lock_try_again)) { attempt++ }
            Gap()
            Headline(headline, text)
            problem?.let { Text(it, style = Vault.type.label, color = Vault.colors.ink, textAlign = TextAlign.Center) }
            Gap()
        }
        SecondaryButton(stringResource(R.string.lock_cancel), onClick = onCancel)
    }
    // Before the prompt below: effects run in this order.
    LaunchedEffect(attempt) { beforePrompt() }
    SystemPrompt(headline, attempt, screenLock) { result ->
        when (result) {
            PromptResult.Passed -> onPassed()
            // A message stays on the sheet to be read and tried again; Cancel in the prompt closes.
            is PromptResult.Stopped -> if (result.message == null) onCancel() else problem = result.message
            PromptResult.Other -> onCancel()
        }
    }
}

/** Draws the identity check that is open, if one is. */
@Composable
internal fun IdentityScreens(identity: Identity, store: LockStore, exempt: () -> Unit) {
    val pending by identity.pending.collectAsState()
    val activity = LocalActivity.current as? FragmentActivity
    // The screen going away for good ends the check.
    DisposableEffect(activity) {
        onDispose { if (activity?.isChangingConfigurations == false) identity.cancel() }
    }
    val now = pending ?: return
    when (val step = now.step) {
        Step.Fingerprint -> ConfirmSheet(now.reason, null, screenLock = false, onCancel = identity::cancel) { identity.passed(step) }
        Step.Pin -> FullDialog(identity::cancel) { PinStep(store, identity::cancel) { identity.passed(step) } }
        is Step.Before -> when (step.guard) {
            Guard.ScreenLock -> ConfirmSheet(
                stringResource(R.string.lock_confirm_change),
                stringResource(R.string.lock_confirm_change_text),
                screenLock = true,
                beforePrompt = exempt,
                onCancel = identity::cancel,
            ) { identity.passed(step) }
            Guard.Pin -> FullDialog(identity::cancel) { PinStep(store, identity::cancel) { identity.passed(step) } }
            // Not reached: a check only sets a question where none is saved.
            Guard.Answer, Guard.Nothing -> LaunchedEffect(Unit) { identity.cancel() }
        }
        Step.NewQuestion -> FullDialog(identity::cancel) { NewQuestion(store, identity::cancel) { identity.passed(step) } }
        Step.Answer -> AnswerDialog(store, identity::cancel) { identity.passed(step) }
    }
}

@Composable
internal fun PinStep(store: LockStore, onCancel: () -> Unit, onRight: () -> Unit) =
    PinCheck(store, stringResource(R.string.lock_current_pin), back = onCancel, fingerprint = null, onRight = onRight)

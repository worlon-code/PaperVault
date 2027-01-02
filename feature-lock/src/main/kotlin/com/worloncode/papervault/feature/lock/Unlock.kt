package com.worloncode.papervault.feature.lock

import android.app.Activity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.worloncode.papervault.core.design.PrimaryButton
import com.worloncode.papervault.core.design.SecondaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.Wallpaper
import com.worloncode.papervault.core.ui.Messages
import com.worloncode.papervault.core.ui.Warning

/** Back behind the lock only leaves the app. */
@Composable
private fun BackLeaves() {
    val activity: Activity? = LocalActivity.current
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher ?: return
    // Added on every resume: after a stop the screens underneath add theirs again, and the
    // last one added is the one that runs.
    LifecycleResumeEffect(dispatcher) {
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                activity?.moveTaskToBack(true)
            }
        }
        dispatcher.addCallback(callback)
        onPauseOrDispose { callback.remove() }
    }
}

/** The opaque layer over the whole app while it is locked: A06, A07, A12 and A15. */
@Composable
internal fun LockScreen(store: LockStore, state: LockState) {
    val context = LocalContext.current
    val protection by state.protection.collectAsState()
    BackLeaves()
    Wallpaper(Modifier.fillMaxSize()) {
        // Takes every touch that nothing above it wants.
        Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null) {})
        val open = {
            store.pinTries.clear()
            state.unlocked()
        }
        val phone = remember(protection) { phoneNow(context) }
        var typing by rememberSaveable { mutableStateOf(!protection.fingerprint) }
        var newPin by rememberSaveable { mutableStateOf(false) }
        val unreadable = remember(protection) { protection.pin && !store.pinReadable }
        val removed = stringResource(R.string.lock_removed_no_screen_lock)

        // A fingerprint lock with no PIN cannot outlive the phone's own lock.
        LaunchedEffect(protection, phone) {
            if (protection.fingerprint && !protection.pin && !phone.screenLock) {
                store.fingerprint = false
                state.refresh()
                Messages.show(removed)
            }
        }

        when {
            newPin -> NewPin(store, onBack = { newPin = false }) {
                state.refresh()
                open()
            }
            protection.fingerprint && !typing -> Fingerprint(
                screenLock = !protection.pin,
                usePin = if (protection.pin) ({ typing = true }) else null,
                onPassed = open,
            )
            unreadable -> Unreadable(phone.screenLock) { newPin = true }
            protection.pin -> PinCheck(
                store,
                stringResource(R.string.lock_enter_your_pin),
                back = null,
                fingerprint = if (protection.fingerprint) ({ typing = false }) else null,
                onRight = { state.unlocked() },
            )
        }
    }
}

/** A06. */
@Composable
private fun Fingerprint(screenLock: Boolean, usePin: (() -> Unit)?, onPassed: () -> Unit) {
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    var problem by remember { mutableStateOf<String?>(null) }
    Centred {
        Mark(R.drawable.lock_ic_fingerprint, label = stringResource(R.string.lock_scan)) { attempt++ }
        Headline(stringResource(R.string.lock_locked_title), stringResource(R.string.lock_touch))
        problem?.let { Text(it, style = Vault.type.label, color = Vault.colors.ink, textAlign = TextAlign.Center) }
        if (usePin != null) SecondaryButton(stringResource(R.string.lock_use_pin), onClick = usePin)
    }
    SystemPrompt(
        stringResource(R.string.lock_unlock_title),
        attempt,
        screenLock,
        otherButton = usePin?.let { stringResource(R.string.lock_use_pin) },
    ) { result ->
        when (result) {
            PromptResult.Passed -> onPassed()
            PromptResult.Other -> usePin?.invoke()
            is PromptResult.Stopped -> problem = result.message
        }
    }
}

/** The PIN record cannot be read: the phone's own lock is the way to a new one. */
@Composable
private fun Unreadable(screenLock: Boolean, onPassed: () -> Unit) {
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    var asking by rememberSaveable { mutableStateOf(false) }
    Centred {
        Mark(R.drawable.lock_ic_lock)
        Headline(stringResource(R.string.lock_locked_title))
        Warning(stringResource(if (screenLock) R.string.lock_pin_unreadable else R.string.lock_pin_lost))
        if (screenLock) {
            PrimaryButton(stringResource(R.string.lock_unlock_phone)) {
                attempt++
                asking = true
            }
        }
    }
    if (asking) {
        SystemPrompt(stringResource(R.string.lock_unlock_title), attempt, screenLock = true) { result ->
            asking = false
            if (result == PromptResult.Passed) onPassed()
        }
    }
}

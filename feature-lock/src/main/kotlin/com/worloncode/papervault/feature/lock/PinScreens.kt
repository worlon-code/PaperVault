package com.worloncode.papervault.feature.lock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.worloncode.papervault.core.design.SecondaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.ui.Page
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The four dots and the keys. [onPin] gets the digits once all four are in, and clears them when done. */
@Composable
internal fun PinEntry(busy: Boolean, round: Int, onPin: (String) -> Unit) {
    // Never saved: a rotation clears what was typed.
    var typed by remember(round) { mutableStateOf("") }
    PinDots(typed.length)
    Keypad(
        enabled = !busy,
        onDigit = {
            if (typed.length < 4) {
                typed += it
                if (typed.length == 4) onPin(typed)
            }
        },
        onDelete = { typed = typed.dropLast(1) },
    )
}

/**
 * A07, A12 and A15: asks for the app PIN until it is right. [fingerprint], when given, is offered
 * instead. With [back] the screen has a way out.
 */
@Composable
internal fun PinCheck(
    store: LockStore,
    prompt: String,
    back: (() -> Unit)?,
    fingerprint: (() -> Unit)?,
    onRight: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var round by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<Check?>(null) }
    val wait = waitLeft(store.pinTries, round)
    val below = @Composable {
        if (fingerprint != null) SecondaryButton(stringResource(R.string.lock_use_fingerprint), onClick = fingerprint)
        if (back != null) SecondaryButton(stringResource(R.string.lock_cancel), onClick = back)
    }
    Centred(top = wait == 0L) {
        Mark(R.drawable.lock_ic_lock, if (wait > 0) 104.dp else 56.dp)
        if (wait > 0) {
            // The whole wait, so that the bar starts full however the screen was reached.
            val whole = remember(round) { wait }
            Headline(stringResource(R.string.lock_wait_title), stringResource(R.string.lock_wait_text, duration(whole)))
            Text(stringResource(R.string.lock_wait_left, duration(wait)), Modifier.fillMaxWidth(), style = Vault.type.label, color = Vault.colors.ink)
            LinearProgressIndicator(
                { wait.toFloat() / whole },
                Modifier.fillMaxWidth(),
                Vault.colors.accent,
                Vault.colors.glass,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        } else {
            val text = when (val now = result) {
                Check.Unreadable -> stringResource(R.string.lock_pin_broken)
                is Check.Wrong -> pluralStringResource(R.plurals.lock_wrong_pin, now.triesLeft, now.triesLeft)
                else -> prompt
            }
            Headline(stringResource(R.string.lock_enter_pin), text)
            PinEntry(busy, round) { pin ->
                busy = true
                scope.launch {
                    val checked = withContext(Dispatchers.Default) { store.checkPin(pin) }
                    result = checked
                    busy = false
                    round++
                    if (checked == Check.Right) onRight()
                }
            }
        }
        below()
    }
}

/** A08 and A13: a new PIN, typed twice. */
@Composable
internal fun NewPin(store: LockStore, onBack: () -> Unit, onSet: () -> Unit) {
    val scope = rememberCoroutineScope()
    var first by remember { mutableStateOf<String?>(null) }
    var round by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf<Int?>(null) }
    val again = first != null
    Page(
        stringResource(if (again) R.string.lock_confirm_pin else R.string.lock_set_pin),
        onBack = { if (again) first = null else onBack() },
    ) {
        Text(
            stringResource(problem ?: if (again) R.string.lock_confirm_pin_text else R.string.lock_set_pin_text),
            style = Vault.type.body,
            color = Vault.colors.inkSoft,
        )
        Column(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PinEntry(busy, round) { pin ->
                round++
                val chosen = first
                when {
                    chosen == null -> {
                        first = pin
                        problem = null
                    }
                    chosen != pin -> {
                        first = null
                        problem = R.string.lock_pin_differs
                    }
                    else -> {
                        busy = true
                        scope.launch {
                            val saved = withContext(Dispatchers.Default) { store.setPin(pin) }
                            busy = false
                            if (saved) onSet() else {
                                first = null
                                problem = R.string.lock_pin_not_saved
                            }
                        }
                    }
                }
            }
        }
    }
}

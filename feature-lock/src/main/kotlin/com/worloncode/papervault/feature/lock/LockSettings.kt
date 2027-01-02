package com.worloncode.papervault.feature.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.worloncode.papervault.core.design.Capsule
import com.worloncode.papervault.core.design.GlassSurface
import com.worloncode.papervault.core.design.PrimaryButton
import com.worloncode.papervault.core.design.SecondaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.pressable
import com.worloncode.papervault.core.model.AppServices
import com.worloncode.papervault.core.ui.Lead
import com.worloncode.papervault.core.ui.LeadTile
import com.worloncode.papervault.core.ui.Messages
import com.worloncode.papervault.core.ui.Page
import com.worloncode.papervault.core.ui.RowShape
import com.worloncode.papervault.core.ui.VaultSheet
import com.worloncode.papervault.core.ui.Warning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val Times = listOf(3, 5, 10, 15, 30)

@Composable
private fun Section(text: String) = Text(text, Modifier.padding(top = 8.dp), style = Vault.type.label, color = Vault.colors.ink)

@Composable
private fun SettingRow(
    icon: Int,
    title: String,
    detail: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    end: @Composable () -> Unit = { Text("›", style = Vault.type.body, color = Vault.colors.inkSoft) },
) {
    GlassSurface(RowShape, Modifier.fillMaxWidth().pressable(enabled, onClick = onClick)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            LeadTile(Lead.Symbol(icon))
            Column(Modifier.weight(1f)) {
                Text(title, style = Vault.type.bodyStrong, color = Vault.colors.ink)
                if (detail != null) Text(detail, style = Vault.type.caption, color = Vault.colors.inkSoft)
            }
            end()
        }
    }
}

/** What J07 is in the middle of. Saved, so that a rotation does not drop it; it holds no secret. */
private enum class Doing { Nothing, SetPin, ChangePin, RemovePin, FingerprintOn, FingerprintOff, Question, Time }

/** J07, with J08, J09 and J33. [onNewPin] opens A08, [onQuestion] opens A09. */
@Composable
internal fun LockSettings(
    services: AppServices,
    store: LockStore,
    state: LockState,
    onBack: () -> Unit,
    onNewPin: () -> Unit,
    onQuestion: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by services.settings.settings.collectAsState()
    val protection by state.protection.collectAsState()
    var doing by rememberSaveable { mutableStateOf(Doing.Nothing) }
    // For a fingerprint lock turned on with a PIN set: the PIN has been given, the scan is next.
    var pinGiven by rememberSaveable { mutableStateOf(false) }
    // A fingerprint may have been added or removed while the phone's settings were open.
    var phone by remember { mutableStateOf(phoneNow(context)) }
    LifecycleResumeEffect(Unit) {
        phone = phoneNow(context)
        onPauseOrDispose { }
    }

    fun stop() {
        doing = Doing.Nothing
        pinGiven = false
    }

    /** The change has been allowed. */
    fun apply(allowed: Doing) {
        stop()
        when (allowed) {
            Doing.SetPin, Doing.ChangePin -> onNewPin()
            Doing.RemovePin -> store.removePin()
            Doing.FingerprintOn -> store.fingerprint = true
            Doing.FingerprintOff -> store.fingerprint = false
            Doing.Question -> onQuestion()
            Doing.Nothing, Doing.Time -> Unit
        }
        state.refresh()
    }

    val scanReady = phone.biometric == Biometric.Ready
    Page(stringResource(R.string.lock_privacy_title), onBack = onBack) {
        Section(stringResource(R.string.lock_unlock_with))
        val scanText = stringResource(
            when {
                phone.biometric == Biometric.None -> R.string.lock_scan_none
                phone.biometric == Biometric.Unavailable -> R.string.lock_scan_unavailable
                else -> R.string.lock_scan_needed
            },
        )
        // Turning it off stays possible whatever the sensor says.
        val canSwitch = protection.fingerprint || scanReady
        val flip = { doing = if (protection.fingerprint) Doing.FingerprintOff else Doing.FingerprintOn }
        SettingRow(R.drawable.lock_ic_fingerprint, stringResource(R.string.lock_scan), scanText, canSwitch, flip) {
            Switch(protection.fingerprint, { flip() }, enabled = canSwitch)
        }
        val newPin = { doing = if (protection.pin) Doing.ChangePin else Doing.SetPin }
        SettingRow(
            R.drawable.lock_ic_key,
            stringResource(R.string.lock_pin),
            stringResource(if (protection.pin) R.string.lock_pin_set else R.string.lock_pin_not_set),
            onClick = newPin,
        ) {
            Text(
                stringResource(if (protection.pin) R.string.lock_change else R.string.lock_set_pin),
                style = Vault.type.label,
                color = Vault.colors.inkSoft,
            )
        }
        if (protection.pin) SettingRow(R.drawable.lock_ic_trash, stringResource(R.string.lock_remove_pin), onClick = { doing = Doing.RemovePin })

        if (protection.any) {
            Section(stringResource(R.string.lock_after))
            TimeChoice(settings.autoLockMinutes) { minutes -> scope.launch { services.settings.update { it.copy(autoLockMinutes = minutes) } } }
            SecondaryButton(stringResource(R.string.lock_another_time)) { doing = Doing.Time }
        }

        Section(stringResource(R.string.lock_privacy))
        val hide = { scope.launch { services.settings.update { it.copy(secureScreen = !it.secureScreen) } } }
        SettingRow(R.drawable.lock_ic_eye, stringResource(R.string.lock_screenshots), stringResource(R.string.lock_screenshots_text), onClick = { hide() }) {
            Switch(settings.secureScreen, { hide() })
        }
        SettingRow(R.drawable.lock_ic_key, stringResource(R.string.lock_question_title), stringResource(R.string.lock_question_row), onClick = { doing = Doing.Question })
    }

    val usePin = stringResource(R.string.lock_use_pin)
    val prompt = stringResource(R.string.lock_unlock_title)
    val askPin = @Composable { onRight: () -> Unit -> FullDialog(::stop) { PinStep(store, ::stop, onRight) } }
    val scan = @Composable { screenLock: Boolean, allowed: Doing ->
        SystemPrompt(prompt, screenLock = screenLock) { result ->
            if (result == PromptResult.Passed) apply(allowed) else {
                (result as? PromptResult.Stopped)?.message?.let { Messages.show(it) }
                stop()
            }
        }
    }

    when (val now = doing) {
        Doing.Nothing -> Unit
        Doing.Time -> TimeSheet(settings.autoLockMinutes, ::stop) { minutes ->
            scope.launch { services.settings.update { it.copy(autoLockMinutes = minutes) } }
            stop()
        }
        Doing.RemovePin -> RemovePin(store, scanReady && protection.fingerprint, ::stop) { apply(Doing.RemovePin) }
        Doing.Question -> {
            val question = stringResource(R.string.lock_confirm_change)
            when (questionGuard(phone.screenLock, store.hasPin, store.hasQuestion)) {
                Guard.ScreenLock -> ConfirmSheet(
                    question,
                    stringResource(R.string.lock_confirm_change_text),
                    screenLock = true,
                    beforePrompt = state::exemptNextPause,
                    onCancel = ::stop,
                ) { apply(now) }
                Guard.Pin -> askPin { apply(now) }
                Guard.Answer -> AnswerDialog(store, ::stop) { apply(now) }
                Guard.Nothing -> LaunchedEffect(Unit) { apply(now) }
            }
        }
        Doing.SetPin, Doing.ChangePin, Doing.FingerprintOn, Doing.FingerprintOff -> {
            val change = when (now) {
                Doing.SetPin -> Change.SetPin
                Doing.ChangePin -> Change.ChangePin
                Doing.FingerprintOn -> Change.FingerprintOn
                else -> Change.FingerprintOff
            }
            when (needs(change, protection.fingerprint, protection.pin)) {
                Needs.Nothing -> LaunchedEffect(Unit) { apply(now) }
                Needs.Pin -> askPin { apply(now) }
                Needs.Scan -> scan(false, now)
                Needs.LockPrompt -> {
                    LaunchedEffect(Unit) { state.exemptNextPause() }
                    scan(true, now)
                }
                Needs.PinThenScan -> if (pinGiven) scan(false, now) else askPin { pinGiven = true }
                // A scan first when there is one to make; "Use PIN" or a sensor that cannot be used leads to the PIN.
                Needs.PinOrScan -> if (pinGiven || !scanReady) {
                    askPin { apply(now) }
                } else {
                    SystemPrompt(prompt, otherButton = usePin) { result ->
                        when (result) {
                            PromptResult.Passed -> apply(now)
                            PromptResult.Other -> pinGiven = true
                            is PromptResult.Stopped -> if (result.message == null) stop() else pinGiven = true
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeChoice(chosen: Int, onChoose: (Int) -> Unit) {
    GlassSurface(Capsule, Modifier.fillMaxWidth()) {
        Row(Modifier.padding(4.dp)) {
            Times.forEach { minutes ->
                val on = minutes == chosen
                val said = pluralStringResource(R.plurals.lock_minutes, minutes, minutes)
                Box(
                    Modifier.weight(1f).clip(Capsule).background(if (on) Vault.colors.accent else Color.Transparent)
                        .pressable { onChoose(minutes) }.padding(vertical = 10.dp)
                        .semantics { contentDescription = said },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.lock_min, minutes),
                        style = Vault.type.label,
                        color = if (on) Color.White else Vault.colors.ink,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** J08. */
@Composable
private fun TimeSheet(current: Int, onDismiss: () -> Unit, onDone: (Int) -> Unit) {
    var minutes by rememberSaveable { mutableIntStateOf(current) }
    VaultSheet(stringResource(R.string.lock_timeout_title), onDismiss) {
        Text(stringResource(R.string.lock_timeout_range), style = Vault.type.caption, color = Vault.colors.inkSoft)
        Slider(minutes.toFloat(), { minutes = it.roundToInt() }, valueRange = 3f..30f, steps = 26)
        Text(pluralStringResource(R.plurals.lock_minutes, minutes, minutes), style = Vault.type.body, color = Vault.colors.ink)
        PrimaryButton(stringResource(R.string.lock_done)) { onDone(minutes) }
    }
}

/** J09: the current PIN, or the fingerprint where that already opens the app. */
@Composable
private fun RemovePin(store: LockStore, scan: Boolean, onCancel: () -> Unit, onRemove: () -> Unit) {
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<Check?>(null) }
    var busy by remember { mutableStateOf(false) }
    var round by remember { mutableIntStateOf(0) }
    var scanning by rememberSaveable { mutableStateOf(scan) }
    val wait = waitLeft(store.pinTries, round)
    LockDialog(stringResource(R.string.lock_remove_pin), onCancel) {
        Text(
            stringResource(if (scan) R.string.lock_remove_text_scan else R.string.lock_remove_text),
            style = Vault.type.body,
            color = Vault.colors.inkSoft,
        )
        when {
            wait > 0 -> Warning(stringResource(R.string.lock_wait_title) + ". " + stringResource(R.string.lock_wait_text, duration(wait)))
            result == Check.Unreadable -> Warning(stringResource(R.string.lock_pin_lost))
            else -> (result as? Check.Wrong)?.let { Warning(pluralStringResource(R.plurals.lock_wrong_pin, it.triesLeft, it.triesLeft)) }
        }
        if (wait == 0L) {
            SecretField(stringResource(R.string.lock_current_pin_field), pin, digits = true) { typed -> pin = typed.filter(Char::isDigit).take(4) }
        }
        SecondaryButton(stringResource(R.string.lock_cancel), onClick = onCancel)
        PrimaryButton(stringResource(R.string.lock_remove), danger = true, enabled = !busy && wait == 0L && pin.length == 4) {
            busy = true
            scope.launch {
                val checked = withContext(Dispatchers.Default) { store.checkPin(pin) }
                busy = false
                result = checked
                pin = ""
                round++
                if (checked == Check.Right) onRemove()
            }
        }
    }
    if (scanning) {
        SystemPrompt(stringResource(R.string.lock_unlock_title), otherButton = stringResource(R.string.lock_use_pin)) { answer ->
            scanning = false
            if (answer == PromptResult.Passed) onRemove()
        }
    }
}

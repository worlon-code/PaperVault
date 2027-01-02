package com.worloncode.papervault.feature.lock

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.worloncode.papervault.core.design.GlassSurface
import com.worloncode.papervault.core.design.Panel
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.Wallpaper
import com.worloncode.papervault.core.design.pressable
import com.worloncode.papervault.core.ui.RowShape
import com.worloncode.papervault.core.ui.services
import kotlinx.coroutines.delay

/** The round mark above a title. */
@Composable
internal fun Mark(icon: Int, size: Dp = 104.dp, label: String? = null, onClick: (() -> Unit)? = null) {
    val tap = if (onClick == null) Modifier else Modifier.pressable(onClick = onClick)
    GlassSurface(CircleShape, Modifier.size(size).then(tap), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), label, Modifier.size(size * 0.46f), tint = Vault.colors.ink)
    }
}

/** A mark, a title and a line under it, as on A01, A02 and A06. */
@Composable
internal fun Headline(title: String, text: String? = null) {
    Text(title, style = Vault.type.title, color = Vault.colors.ink, textAlign = TextAlign.Center)
    if (text != null) Text(text, style = Vault.type.body, color = Vault.colors.inkSoft, textAlign = TextAlign.Center)
}

/** A whole screen with its content in the middle. It scrolls when the phone is held sideways. */
@Composable
internal fun Centred(top: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        // A screen with the number keys starts at the top, so that they do not move under the finger.
        verticalArrangement = Arrangement.spacedBy(14.dp, if (top) Alignment.Top else Alignment.CenterVertically),
        content = content,
    )
}

/** Four dots, filled as digits are typed. */
@Composable
internal fun PinDots(filled: Int) {
    val said = stringResource(R.string.lock_digits_typed, filled)
    Row(Modifier.semantics(mergeDescendants = true) { contentDescription = said }, Arrangement.spacedBy(16.dp)) {
        repeat(4) {
            val inner = if (it < filled) Modifier.background(Vault.colors.ink) else Modifier
            Box(Modifier.size(16.dp).clip(CircleShape).then(inner).border(2.dp, Vault.colors.ink, CircleShape))
        }
    }
}

/** The number keys. */
@Composable
internal fun Keypad(enabled: Boolean, onDigit: (Char) -> Unit, onDelete: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (row in listOf("123", "456", "789", " 0<")) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                for (key in row) {
                    if (key == ' ') {
                        Spacer(Modifier.size(76.dp))
                        continue
                    }
                    val back = key == '<'
                    val said = if (back) stringResource(R.string.lock_delete_digit) else key.toString()
                    GlassSurface(
                        CircleShape,
                        Modifier.size(76.dp)
                            .pressable(enabled, pressed = 1.08f) { if (back) onDelete() else onDigit(key) }
                            .semantics { contentDescription = said },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (back) "⌫" else key.toString(), style = Vault.type.headline, color = Vault.colors.ink)
                    }
                }
            }
        }
    }
}

/** A labelled box whose text is hidden. The value is never put in saved state. */
@Composable
internal fun SecretField(label: String, value: String, digits: Boolean = false, onValue: (String) -> Unit) {
    GlassSurface(RowShape, Modifier.fillMaxWidth()) {
        BasicTextField(
            value,
            onValue,
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
            singleLine = true,
            textStyle = Vault.type.body.copy(color = Vault.colors.ink),
            cursorBrush = SolidColor(Vault.colors.accent),
            visualTransformation = PasswordVisualTransformation(),
            // A password keyboard learns and suggests nothing.
            keyboardOptions = KeyboardOptions(keyboardType = if (digits) KeyboardType.NumberPassword else KeyboardType.Password),
            decorationBox = { field ->
                Column {
                    Text(label, style = Vault.type.caption, color = Vault.colors.inkSoft)
                    field()
                }
            },
        )
    }
}

/** A small dialog with its buttons one under the other. It is not drawn over the lock. */
@Composable
internal fun LockDialog(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val locked by LocalContext.current.services.lock.locked.collectAsState()
    if (locked) return
    Dialog(onDismissRequest = onDismiss) {
        GlassSurface(Panel, Modifier.fillMaxWidth(), fill = Vault.colors.frost) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, style = Vault.type.title, color = Vault.colors.ink)
                content()
            }
        }
    }
}

/** Like core-ui's VaultSheet, but opened in full, so that the button under the list is seen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LockSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val locked by LocalContext.current.services.lock.locked.collectAsState()
    if (locked) return
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Vault.colors.frost) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = Vault.type.title, color = Vault.colors.ink)
            content()
        }
    }
}

/** A whole screen in a window of its own, for an identity check from any screen or sheet. */
@Composable
internal fun FullDialog(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val locked by LocalContext.current.services.lock.locked.collectAsState()
    if (locked) return
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Wallpaper(Modifier.fillMaxSize()) { content() }
    }
}

/** "30 seconds", "2 minutes". */
@Composable
internal fun duration(millis: Long): String {
    val seconds = ((millis + 999) / 1000).toInt()
    val minutes = (seconds + 59) / 60
    return if (seconds < 120) pluralStringResource(R.plurals.lock_seconds, seconds, seconds)
    else pluralStringResource(R.plurals.lock_minutes, minutes, minutes)
}

/** What is left of a wait, counted down while shown. */
@Composable
internal fun waitLeft(tries: Limiter, changed: Any?): Long {
    var left by remember(tries, changed) { mutableLongStateOf(tries.waitLeft()) }
    LaunchedEffect(tries, changed) {
        while (left > 0) {
            delay(250)
            left = tries.waitLeft()
        }
    }
    return left
}

@Composable
internal fun Gap(height: Dp = 12.dp) = Spacer(Modifier.height(height))

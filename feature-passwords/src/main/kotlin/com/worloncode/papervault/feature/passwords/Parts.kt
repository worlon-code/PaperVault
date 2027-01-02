package com.worloncode.papervault.feature.passwords

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import com.worloncode.papervault.core.design.GlassSurface
import com.worloncode.papervault.core.design.Panel
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.pressable
import com.worloncode.papervault.core.ui.Lead
import com.worloncode.papervault.core.ui.LeadTile
import com.worloncode.papervault.core.ui.R as CoreR
import com.worloncode.papervault.core.ui.RowShape
import com.worloncode.papervault.core.ui.services
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** A scope that lasts as long as the screen's place in the back stack, for writes. */
internal class Writes : ViewModel()

/** "2 Mar". */
internal fun dayOf(millis: Long): String =
    DateTimeFormatter.ofPattern("d MMM").format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

/** A text box for a password: masked until the eye is tapped, and no word suggestions. */
@Composable
internal fun SecretField(label: String, value: String, onValue: (String) -> Unit, modifier: Modifier = Modifier) {
    var shown by remember { mutableStateOf(false) }
    GlassSurface(RowShape, modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value, onValue,
                textStyle = Vault.type.body.copy(color = Vault.colors.ink),
                singleLine = true,
                cursorBrush = SolidColor(Vault.colors.accent),
                visualTransformation = if (shown) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password),
                modifier = Modifier.weight(1f),
                decorationBox = { field ->
                    Column {
                        Text(label, style = Vault.type.caption, color = Vault.colors.inkSoft)
                        field()
                    }
                },
            )
            Icon(
                painterResource(R.drawable.passwords_eye),
                stringResource(if (shown) R.string.passwords_hide_typed else R.string.passwords_show_typed),
                Modifier.pressable { shown = !shown }.padding(12.dp).size(20.dp),
                tint = if (shown) Vault.colors.accent else Vault.colors.inkSoft,
            )
        }
    }
}

@Composable
internal fun ToggleRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    GlassSurface(RowShape, Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 6.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Text(text, Modifier.weight(1f), style = Vault.type.bodyStrong, color = Vault.colors.ink)
            Switch(checked, onChange)
        }
    }
}

/** A saved password, or an old version of one, with its own buttons at the far side. */
@Composable
internal fun ItemRow(title: String, detail: String, onClick: () -> Unit, end: @Composable RowScope.() -> Unit = {}) {
    GlassSurface(RowShape, Modifier.fillMaxWidth().pressable(onClick = onClick)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            LeadTile(Lead.Symbol(CoreR.drawable.ic_key))
            Column(Modifier.weight(1f)) {
                Text(title, style = Vault.type.bodyStrong, color = Vault.colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(detail, style = Vault.type.caption, color = Vault.colors.inkSoft)
            }
            end()
        }
    }
}

@Composable
internal fun RowButton(icon: Int, label: String, onClick: () -> Unit) {
    Icon(painterResource(icon), label, Modifier.pressable(onClick = onClick).padding(10.dp).size(20.dp), tint = Vault.colors.inkSoft)
}

@Composable
internal fun Section(text: String) {
    Text(text, Modifier.padding(top = 8.dp), style = Vault.type.label, color = Vault.colors.ink)
}

/** A small dialog with its buttons one under the other. Like a sheet, it is not drawn over the lock. */
@Composable
internal fun PasswordDialog(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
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

@Composable
internal fun DialogText(text: String) {
    Text(text, style = Vault.type.body, color = Vault.colors.inkSoft)
}

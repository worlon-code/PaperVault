package com.worloncode.papervault.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.worloncode.papervault.core.design.Candy
import com.worloncode.papervault.core.design.Panel
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.worloncode.papervault.core.design.Capsule
import com.worloncode.papervault.core.design.GlassSurface
import com.worloncode.papervault.core.design.PrimaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.pressable

/** Nothing there, or something went wrong: what it is, and one thing to do. */
@Composable
fun MessageState(title: String, detail: String? = null, action: String? = null, onAction: () -> Unit = {}) {
    Column(
        Modifier.fillMaxWidth().padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = Vault.type.title, color = Vault.colors.ink, textAlign = TextAlign.Center)
        if (detail != null) Text(detail, style = Vault.type.body, color = Vault.colors.inkSoft, textAlign = TextAlign.Center)
        if (action != null) PrimaryButton(action, onClick = onAction)
    }
}

@Composable
fun LoadingState(label: String, progress: Float? = null) {
    Column(Modifier.fillMaxWidth().padding(top = 48.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, style = Vault.type.label, color = Vault.colors.inkSoft)
        if (progress == null) LinearProgressIndicator(Modifier.fillMaxWidth())
        else LinearProgressIndicator({ progress }, Modifier.fillMaxWidth())
    }
}

/** Placeholder rows shaped like a list (screen M03). */
@Composable
fun LoadingRows(count: Int = 6) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) {
            GlassSurface(Panel, Modifier.fillMaxWidth().height(60.dp)) {}
        }
    }
}

/** A warning that stays on the screen (screen M07). */
@Composable
fun Warning(text: String) {
    Box(Modifier.fillMaxWidth().clip(Panel).background(Candy.Lemon.copy(alpha = 0.28f)).border(1.dp, Candy.Lemon, Panel)) {
        Text(text, Modifier.padding(14.dp), style = Vault.type.body, color = Vault.colors.ink)
    }
}

/** A short message, with one action such as Undo. The caller decides how long it stays. */
@Composable
fun Toast(text: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    GlassSurface(Capsule, modifier.fillMaxWidth(), fill = Vault.colors.frost) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, Modifier.weight(1f), style = Vault.type.body, color = Vault.colors.ink)
            if (action != null) Text(action, Modifier.pressable(onClick = onAction), style = Vault.type.bodyStrong, color = Vault.colors.accent)
        }
    }
}

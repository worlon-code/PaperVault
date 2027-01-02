package com.worloncode.papervault.feature.backup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.worloncode.papervault.core.design.*

@Composable
internal fun BackupRow(
    title: String,
    detail: String?,
    icon: Int,
    trailing: String = "›",
    onTrailingClick: (() -> Unit)? = null,
    selected: Boolean? = null,
    onClick: () -> Unit,
) {
    val spoken = if (selected == null) Modifier else Modifier.semantics { this.selected = selected }
    GlassSurface(Panel, Modifier.fillMaxWidth().then(spoken).pressable(onClick = onClick)) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(44.dp).background(Vault.colors.glass, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), null, Modifier.size(22.dp), tint = Vault.colors.ink)
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = Vault.type.bodyStrong, color = Vault.colors.ink)
                if (detail != null) Text(detail, style = Vault.type.caption, color = Vault.colors.inkSoft)
            }
            val trailingMod = if (onTrailingClick != null) Modifier.pressable(onClick = onTrailingClick).padding(horizontal = 4.dp, vertical = 2.dp) else Modifier
            Text(trailing, trailingMod, style = if (trailing == "›") Vault.type.body else Vault.type.caption, color = Vault.colors.inkSoft)
        }
    }
}

@Composable
internal fun StatusIcon(icon: Int) {
    Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
        GlassSurface(Capsule, Modifier.size(92.dp), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, Modifier.size(42.dp), tint = Vault.colors.ink)
        }
    }
}

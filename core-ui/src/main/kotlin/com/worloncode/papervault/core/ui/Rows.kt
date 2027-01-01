package com.worloncode.papervault.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.worloncode.papervault.core.design.Candy
import com.worloncode.papervault.core.design.Capsule
import com.worloncode.papervault.core.design.GlassSurface
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.pressable

val RowShape = RoundedCornerShape(22.dp)

/** What stands at the start of a row. */
sealed interface Lead {
    /** A file by its type, such as "PDF"; folders use [Folder]. No page previews. */
    data class Type(val extension: String) : Lead
    data object Folder : Lead
    data class Symbol(@DrawableRes val icon: Int) : Lead
}

private fun typeColor(extension: String) = when (extension.uppercase()) {
    "PDF" -> Candy.Tomato
    "DOC", "DOCX" -> Candy.Sky
    "XLS", "XLSX" -> Candy.Lime
    "CSV" -> Candy.Mint
    "PPT", "PPTX" -> Candy.Tangerine
    "JPG", "JPEG", "PNG" -> Candy.Bubblegum
    else -> Color(0xFF8A93A6)
}

@Composable
fun LeadTile(lead: Lead) {
    val fill = when (lead) {
        is Lead.Type -> typeColor(lead.extension)
        Lead.Folder -> Candy.Grape
        is Lead.Symbol -> Vault.colors.glass
    }
    Box(Modifier.size(44.dp, 48.dp).clip(RoundedCornerShape(12.dp)).background(fill), contentAlignment = Alignment.Center) {
        when (lead) {
            is Lead.Type -> Text(lead.extension.uppercase().take(4), style = Vault.type.caption, color = Color.White)
            Lead.Folder -> Icon(painterResource(R.drawable.ic_folder), null, Modifier.size(22.dp), tint = Color.White)
            is Lead.Symbol -> Icon(painterResource(lead.icon), null, Modifier.size(22.dp), tint = Vault.colors.ink)
        }
    }
}

/** A row of a file, folder or saved item. [end] is an icon at the far side, tappable when [onEnd] is given. */
@Composable
fun FileRow(
    lead: Lead,
    title: String,
    detail: String? = null,
    @DrawableRes end: Int? = null,
    endLabel: String? = null,
    onEnd: (() -> Unit)? = null,
    onClick: () -> Unit = {},
) {
    GlassSurface(RowShape, Modifier.fillMaxWidth().pressable(onClick = onClick)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            LeadTile(lead)
            Column(Modifier.weight(1f)) {
                Text(title, style = Vault.type.bodyStrong, color = Vault.colors.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (detail != null) Text(detail, style = Vault.type.caption, color = Vault.colors.inkSoft)
            }
            if (end != null) {
                val tap = if (onEnd != null) Modifier.pressable(onClick = onEnd) else Modifier
                Icon(painterResource(end), endLabel, tap.padding(8.dp).size(20.dp), tint = Vault.colors.inkSoft)
            }
        }
    }
}

@Composable
fun SearchField(query: String, onQuery: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    GlassSurface(Capsule, modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_search), null, Modifier.size(20.dp), tint = Vault.colors.inkSoft)
            BasicTextField(query, onQuery, textStyle = Vault.type.body.copy(color = Vault.colors.ink), singleLine = true, cursorBrush = SolidColor(Vault.colors.accent), modifier = Modifier.weight(1f),
                decorationBox = { field ->
                    Box {
                        if (query.isEmpty()) Text(hint, style = Vault.type.body, color = Vault.colors.inkSoft)
                        field()
                    }
                })
        }
    }
}

/** A labelled text box. */
@Composable
fun VaultField(label: String, value: String, onValue: (String) -> Unit, modifier: Modifier = Modifier) {
    GlassSurface(RowShape, modifier.fillMaxWidth()) {
        BasicTextField(value, onValue, textStyle = Vault.type.body.copy(color = Vault.colors.ink), singleLine = true, cursorBrush = SolidColor(Vault.colors.accent), modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
            decorationBox = { field ->
                Column {
                    Text(label, style = Vault.type.caption, color = Vault.colors.inkSoft)
                    field()
                }
            })
    }
}

/** Where a folder is, deepest last. */
@Composable
fun Crumbs(parts: List<String>, onPick: (Int) -> Unit = {}) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        parts.forEachIndexed { i, name ->
            if (i > 0) Text("›", style = Vault.type.label, color = Vault.colors.inkSoft)
            val last = i == parts.lastIndex
            Text(name, Modifier.pressable(enabled = !last) { onPick(i) }, style = Vault.type.label, color = if (last) Vault.colors.accent else Vault.colors.inkSoft, maxLines = 1)
        }
    }
}

@Composable
internal fun folderItems(count: Int): String =
    if (count == 1) stringResource(R.string.one_item) else stringResource(R.string.items, count)

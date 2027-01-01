package com.worloncode.papervault.core.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp

val Capsule = RoundedCornerShape(percent = 50)
val Panel = RoundedCornerShape(24.dp)

/** A round icon button. [label] is what a screen reader says. */
@Composable
fun GlassCircle(icon: Painter, label: String, modifier: Modifier = Modifier, tint: Color? = null, onClick: () -> Unit) {
    val feel = rememberFeel()
    GlassSurface(
        shape = CircleShape,
        fill = tint ?: Vault.colors.glass,
        contentAlignment = Alignment.Center,
        modifier = modifier.size(44.dp).pressable(pressed = 1.08f) { feel(Feel.Tap); onClick() },
    ) {
        Icon(icon, label, Modifier.size(20.dp), tint = if (tint == null) Vault.colors.ink else Color.White)
    }
}

/** The main action of a screen. */
@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, danger: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val feel = rememberFeel()
    val fill = if (danger) Candy.Tomato else Vault.colors.accent
    Box(
        modifier.fillMaxWidth().heightIn(min = 48.dp).pressable(enabled) { feel(Feel.Tap); onClick() }
            .clip(Capsule).background(if (enabled) fill else fill.copy(alpha = 0.4f)).padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = Vault.type.bodyStrong, color = Color.White)
    }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    GlassSurface(
        shape = Capsule,
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp).pressable(onClick = onClick),
    ) {
        Text(text, Modifier.padding(horizontal = 20.dp, vertical = 12.dp), style = Vault.type.bodyStrong, color = Vault.colors.ink)
    }
}

/** A filter or choice capsule. */
@Composable
fun Chip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val body: @Composable () -> Unit = {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.Center) {
            Text(text, style = Vault.type.label, color = if (selected) Color(0xFF222222) else Vault.colors.ink)
        }
    }
    if (selected) {
        Box(modifier.pressable(onClick = onClick).clip(Capsule).background(Candy.Chip)) { body() }
    } else {
        GlassSurface(Capsule, modifier.pressable(onClick = onClick)) { body() }
    }
}

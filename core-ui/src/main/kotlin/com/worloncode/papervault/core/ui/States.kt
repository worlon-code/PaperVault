package com.worloncode.papervault.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.worloncode.papervault.core.design.Candy
import com.worloncode.papervault.core.design.Capsule
import com.worloncode.papervault.core.design.GlassSurface
import com.worloncode.papervault.core.design.PrimaryButton
import com.worloncode.papervault.core.design.SecondaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.pressable

/** Nothing there, or something went wrong: what it is, and one thing to do. [quiet] makes the button a glass one. */
@Composable
fun MessageState(
    title: String,
    detail: String? = null,
    action: String? = null,
    @DrawableRes icon: Int? = null,
    quiet: Boolean = false,
    onAction: () -> Unit = {},
) {
    Column(
        Modifier.fillMaxWidth().padding(top = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (icon != null) {
            GlassSurface(CircleShape, Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Icon(painterResource(icon), null, Modifier.size(48.dp), tint = Vault.colors.ink)
            }
        }
        Text(title, style = Vault.type.title, color = Vault.colors.ink, textAlign = TextAlign.Center)
        if (detail != null) Text(detail, style = Vault.type.body, color = Vault.colors.inkSoft, textAlign = TextAlign.Center)
        if (action != null) {
            if (quiet) SecondaryButton(action, Modifier.padding(top = 12.dp), onClick = onAction)
            else PrimaryButton(action, Modifier.padding(top = 12.dp), onClick = onAction)
        }
    }
}

/** Long work with a known or unknown share done. */
@Composable
fun LoadingState(label: String, progress: Float? = null) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = Vault.type.label, color = Vault.colors.ink)
        val bar = Modifier.fillMaxWidth().height(8.dp)
        if (progress == null) LinearProgressIndicator(bar, Vault.colors.accent, Vault.colors.glass)
        else LinearProgressIndicator({ progress }, bar, Vault.colors.accent, Vault.colors.glass, gapSize = 0.dp, drawStopIndicator = {})
    }
}

/** Placeholder rows shaped like a list (screen M03). */
@Composable
fun LoadingRows(count: Int = 6) {
    val pulse by rememberInfiniteTransition(label = "loading").animateFloat(
        1f, 0.45f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "pulse",
    )
    val grey = Vault.colors.ink.copy(alpha = 0.14f)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) {
            GlassSurface(RowShape, Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp, 48.dp).graphicsLayer { alpha = pulse }.clip(RoundedCornerShape(12.dp)).background(grey))
                    Column(Modifier.weight(1f).graphicsLayer { alpha = pulse }, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.fillMaxWidth(0.7f).height(10.dp).clip(Capsule).background(grey))
                        Box(Modifier.fillMaxWidth(0.4f).height(10.dp).clip(Capsule).background(grey))
                    }
                }
            }
        }
    }
}

/** A warning that stays on the screen (screen M07). */
@Composable
fun Warning(text: String) {
    val shape = RowShape
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Candy.Lemon.copy(alpha = 0.28f)).border(1.dp, Candy.Lemon, shape).padding(14.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_warning), null, Modifier.size(22.dp), tint = Vault.colors.ink)
        Text(text, style = Vault.type.body, color = Vault.colors.ink)
    }
}

/** A short message, with one action such as Undo. The caller decides how long it stays. */
@Composable
fun Toast(text: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    val shape = RoundedCornerShape(30.dp)
    GlassSurface(shape, modifier.fillMaxWidth(), fill = Vault.colors.frost) {
        Row(Modifier.padding(horizontal = 22.dp, vertical = 18.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            Text(text, Modifier.weight(1f), style = Vault.type.body, color = Vault.colors.ink)
            if (action != null) Text(action, Modifier.pressable(onClick = onAction).padding(4.dp), style = Vault.type.bodyStrong, color = Vault.colors.accent)
        }
    }
}

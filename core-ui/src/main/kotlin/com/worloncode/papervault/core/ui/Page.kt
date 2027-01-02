package com.worloncode.papervault.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.worloncode.papervault.core.design.GlassCircle
import com.worloncode.papervault.core.design.Vault

/** A screen: back, title, actions, then the content. The wallpaper is drawn by the app. */
@Composable
fun Page(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    scroll: Boolean = true,
    /** In place of the back button, for a screen that is closed rather than left. */
    leading: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) leading()
            else if (onBack != null) GlassCircle(painterResource(R.drawable.ic_back), stringResource(R.string.back), onClick = onBack)
            Text(title, Modifier.weight(1f), style = Vault.type.title, color = Vault.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            actions()
        }
        val rest = Modifier.fillMaxWidth().weight(1f)
        Column(if (scroll) rest.verticalScroll(rememberScrollState()) else rest, verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

package com.worloncode.papervault.core.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class Message(val text: String, val action: String? = null, val onAction: () -> Unit = {})

/** A short message shown by the app, so that Undo survives the screen that raised it. */
object Messages {
    private val state = MutableStateFlow<Message?>(null)
    val current: StateFlow<Message?> = state
    fun show(text: String, action: String? = null, onAction: () -> Unit = {}) { state.value = Message(text, action, onAction) }
    fun clear(message: Message) { state.compareAndSet(message, null) }
}

@Composable
fun MessageHost(modifier: Modifier = Modifier) {
    val message by Messages.current.collectAsState()
    val shown = message ?: return
    LaunchedEffect(shown) {
        delay(if (shown.action == null) 2500 else 6000)
        Messages.clear(shown)
    }
    Toast(shown.text, modifier.padding(horizontal = 16.dp, vertical = 8.dp), shown.action) {
        Messages.clear(shown)
        shown.onAction()
    }
}

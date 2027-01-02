package com.worloncode.papervault.feature.lock

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.worloncode.papervault.core.model.AppLock
import com.worloncode.papervault.core.model.IdentityGate
import com.worloncode.papervault.core.model.LockProtection
import com.worloncode.papervault.core.model.SettingsStore
import com.worloncode.papervault.core.ui.Navigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object LockModule {
    /** Track 03: the real lock. Until then the app never locks. */
    @Suppress("UNUSED_PARAMETER")
    fun lock(context: Context, settings: SettingsStore): AppLock = object : AppLock {
        override val locked: StateFlow<Boolean> = MutableStateFlow(false)
        override val protection: StateFlow<LockProtection> = MutableStateFlow(LockProtection())
        override fun exemptNextPause() = Unit
        override fun lockNow() = Unit
        override fun unlocked() = Unit
        override fun paused() = Unit
        override fun resumed() = Unit
    }

    /** Track 03: fingerprint or PIN, then the security question. Until then everything is refused. */
    @Suppress("UNUSED_PARAMETER")
    fun identity(context: Context): IdentityGate = object : IdentityGate {
        override suspend fun confirm(reason: String, askSecurityQuestion: Boolean) = false
    }

    /** Track 03: always there, for the fingerprint prompt and the security question. */
    @Composable
    fun IdentityHost(identity: IdentityGate) = Unit

    /** Track 03: screen A01, over the app for a moment on a cold start. */
    @Composable
    fun Opening() = Unit

    /** Track 03: shows the first-start screens once. Not while something else [asked] to be opened. */
    @Suppress("UNUSED_PARAMETER")
    @Composable
    fun FirstStart(navigator: Navigator, asked: Boolean) = Unit

    /** Track 03: screen A10. Until it is drawn, Back leaves at once, as before. */
    @Suppress("UNUSED_PARAMETER")
    @Composable
    fun LeaveDialog(onStay: () -> Unit, onLeave: () -> Unit) {
        LaunchedEffect(Unit) { onLeave() }
    }

    /** Track 03: drawn over the whole app while it is locked. */
    @Composable
    fun LockOverlay(lock: AppLock) {
        lock.unlocked()
    }
}

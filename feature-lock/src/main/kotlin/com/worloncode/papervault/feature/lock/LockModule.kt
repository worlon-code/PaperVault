package com.worloncode.papervault.feature.lock

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.worloncode.papervault.core.data.KeystoreCipher
import com.worloncode.papervault.core.design.PrimaryButton
import com.worloncode.papervault.core.design.SecondaryButton
import com.worloncode.papervault.core.design.Vault
import com.worloncode.papervault.core.design.Wallpaper
import com.worloncode.papervault.core.model.AppLock
import com.worloncode.papervault.core.model.IdentityGate
import com.worloncode.papervault.core.model.SettingsStore
import com.worloncode.papervault.core.ui.Navigator
import com.worloncode.papervault.core.ui.Route
import kotlinx.coroutines.delay

private const val OPENING = 700L

object LockModule {
    private var shared: LockStore? = null
    internal var state: LockState? = null
        private set
    private var opened = false
    private var firstStartSkipped = false

    @Synchronized
    internal fun store(context: Context): LockStore = shared ?: run {
        val app = context.applicationContext
        LockStore(
            PrefsValues(app.getSharedPreferences("lock", Context.MODE_PRIVATE)),
            KeystoreCipher("papervault.lock"),
            Hasher(),
            SystemClock::elapsedRealtime,
        ) { Settings.Global.getInt(app.contentResolver, Settings.Global.BOOT_COUNT, 0) }.also { shared = it }
    }

    fun lock(context: Context, settings: SettingsStore): AppLock =
        LockState(store(context), { settings.settings.value.autoLockMinutes }, SystemClock::elapsedRealtime).also { state = it }

    /** Call after [lock]: a check is refused while the app is locked. */
    fun identity(context: Context): IdentityGate {
        val app = context.applicationContext
        return Identity(store(app), checkNotNull(state).locked) { phoneNow(app) }
    }

    /** Draws the identity check that is open: fingerprint or PIN, then the security question. */
    @Composable
    fun IdentityHost(identity: IdentityGate) {
        val gate = identity as? Identity ?: return
        val lock = state ?: return
        IdentityScreens(gate, requireNotNull(shared), lock::exemptScreenLockPage)
    }

    /** Screen A01, over the app for a moment on a cold start. */
    @Composable
    fun Opening() {
        val lock = state ?: return
        var visible by remember { mutableStateOf(!opened && !lock.locked.value) }
        LaunchedEffect(Unit) {
            opened = true
            delay(OPENING)
            visible = false
        }
        if (!visible) return
        Wallpaper(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null) {})
            Centred {
                Mark(R.drawable.lock_ic_lock)
                Headline(stringResource(R.string.lock_app_name), stringResource(R.string.lock_tagline))
            }
        }
    }

    /** Shows the first-start screen once. Not while something else [asked] to be opened. */
    @Composable
    fun FirstStart(navigator: Navigator, asked: Boolean) {
        val lock = state ?: return
        val store = shared ?: return
        val locked by lock.locked.collectAsState()
        SideEffect { if (asked) firstStartSkipped = true }
        LaunchedEffect(locked) {
            if (!locked && !asked && !firstStartSkipped && !store.firstStartSeen) navigator.go(Route.Welcome)
        }
    }

    /** Screen A10. */
    @Composable
    fun LeaveDialog(onStay: () -> Unit, onLeave: () -> Unit) {
        LockDialog(stringResource(R.string.lock_exit_title), onStay) {
            Text(stringResource(R.string.lock_exit_text), style = Vault.type.body, color = Vault.colors.inkSoft)
            SecondaryButton(stringResource(R.string.lock_cancel), onClick = onStay)
            PrimaryButton(stringResource(R.string.lock_leave), onClick = onLeave)
        }
    }

    /** Drawn over the whole app while it is locked. */
    @Composable
    fun LockOverlay(lock: AppLock) {
        val real = lock as? LockState ?: return
        LockScreen(requireNotNull(shared), real)
    }
}

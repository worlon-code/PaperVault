package com.worloncode.papervault.feature.lock

import android.os.Build
import com.worloncode.papervault.core.model.AppLock
import com.worloncode.papervault.core.model.LockProtection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private const val EXEMPTION_WINDOW = 30_000L
/** What an exempt trip away gets on top of the auto-lock time. */
private const val EXEMPT_EXTRA = 10 * 60_000L

/** Whether the app is locked. [clock] is the time since the phone started, sleep included. */
internal class LockState(
    private val store: LockStore,
    private val autoLockMinutes: () -> Int,
    private val clock: () -> Long,
) : AppLock {
    private class Away(val since: Long, val exempt: Boolean)

    private val guard = MutableStateFlow(read())
    private val closed = MutableStateFlow(guard.value.any)
    override val protection: StateFlow<LockProtection> = guard
    override val locked: StateFlow<Boolean> = closed

    private val allowed = MutableStateFlow<String?>(null)
    /** The screen J07 has let through after its check. Gone when the app locks or the process ends. */
    val permit: StateFlow<String?> = allowed

    private var exemptUntil: Long? = null
    private var away: Away? = null

    init {
        store.changed = ::refresh
    }

    private fun read() = LockProtection(fingerprint = store.fingerprint, pin = store.hasPin)

    /** Call after the PIN or the fingerprint switch has changed. */
    fun refresh() {
        guard.value = read()
        if (!guard.value.any) closed.value = false
    }

    override fun exemptNextPause() {
        exemptUntil = clock() + EXEMPTION_WINDOW
    }

    /**
     * Before a prompt that accepts the screen lock. Only before Android 11 does that open a page
     * outside the app; later an exemption would be left for the next real trip away to use.
     */
    fun exemptScreenLockPage() {
        if (Build.VERSION.SDK_INT < 30) exemptNextPause()
    }

    fun allow(screen: String?) {
        allowed.value = screen
    }

    override fun lockNow() {
        if (!guard.value.any) return
        closed.value = true
        allowed.value = null
    }

    override fun unlocked() {
        closed.value = false
    }

    // The activities' own calls are not used: with a second activity (Quick Preview) one starts
    // before the other stops, and their calls cross. [Visibility] watches them all instead.
    override fun paused() = Unit

    override fun resumed() = Unit

    /** No activity of the app is on screen any more. */
    fun hidden() {
        val now = clock()
        val exempt = exemptUntil?.let { now <= it } == true
        exemptUntil = null
        if (away == null) away = Away(now, exempt)
    }

    /** The app is on screen again. */
    fun shown() {
        val gone = away ?: return
        away = null
        val limit = autoLockMinutes() * 60_000L + if (gone.exempt) EXEMPT_EXTRA else 0
        if (clock() - gone.since >= limit) lockNow()
    }
}

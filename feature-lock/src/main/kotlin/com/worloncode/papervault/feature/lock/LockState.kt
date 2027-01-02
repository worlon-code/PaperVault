package com.worloncode.papervault.feature.lock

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

    private var exemptUntil: Long? = null
    private var away: Away? = null

    private fun read() = LockProtection(fingerprint = store.fingerprint, pin = store.hasPin)

    /** Call after the PIN or the fingerprint switch has changed. */
    fun refresh() {
        guard.value = read()
        if (!guard.value.any) closed.value = false
    }

    override fun exemptNextPause() {
        exemptUntil = clock() + EXEMPTION_WINDOW
    }

    override fun lockNow() {
        if (guard.value.any) closed.value = true
    }

    override fun unlocked() {
        closed.value = false
    }

    override fun paused() {
        val now = clock()
        val exempt = exemptUntil?.let { now <= it } == true
        exemptUntil = null
        if (away == null) away = Away(now, exempt)
    }

    override fun resumed() {
        val gone = away ?: return
        away = null
        val limit = autoLockMinutes() * 60_000L + if (gone.exempt) EXEMPT_EXTRA else 0
        if (clock() - gone.since >= limit) lockNow()
    }
}

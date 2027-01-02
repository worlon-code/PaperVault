package com.worloncode.papervault.core.model

import kotlinx.coroutines.flow.StateFlow

/** What guards the app: nothing, a fingerprint or face, an app PIN, or both. */
data class LockProtection(val fingerprint: Boolean = false, val pin: Boolean = false) {
    val any: Boolean get() = fingerprint || pin
}

/** The app lock (track 03). */
interface AppLock {
    val locked: StateFlow<Boolean>
    /** For Settings to show the real state. [locked] starts true when [LockProtection.any]. */
    val protection: StateFlow<LockProtection>
    /** Call before opening a file picker, print, share or a sign-in screen: one pause is forgiven for 30 seconds. */
    fun exemptNextPause()
    fun lockNow()
    fun unlocked()
    fun paused()
    fun resumed()
}

/** "Is it really you", before a saved password or the Drive backups are used (track 03). */
interface IdentityGate {
    suspend fun confirm(reason: String, askSecurityQuestion: Boolean = false): Boolean
}

/** Locks small secrets with a key that never leaves this phone. */
interface SecretCipher {
    fun encrypt(clear: String): String
    /** Null when this phone's key cannot read it. */
    fun decrypt(locked: String): String?
}

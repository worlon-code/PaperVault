package com.worloncode.papervault.engine

import com.worloncode.papervault.core.model.engine.NotAllowed
import com.worloncode.papervault.engine.core.MobileException
import com.worloncode.papervault.engine.core.MobileSession

/** What the engine's messages say when the file, not the engine, is the reason. */
private val REFUSALS =
    listOf("permission", "signed", "not allow", "don't allow", "does not allow", "can't be edited", "read-only")

/** Throws [NotAllowed] when [e] is the file refusing; otherwise returns. */
internal fun throwIfRefused(e: MobileException) {
    val message = e.message.orEmpty()
    if (REFUSALS.any { message.contains(it, ignoreCase = true) }) throw NotAllowed(message)
}

/** Whether the file at [path] opens without a password yet carries a lock, or needs one. */
internal fun MobileSession.hasLock(path: String, password: String? = null): Boolean {
    val info = open(path, password)
    close(info.id, true)
    return info.encrypted
}

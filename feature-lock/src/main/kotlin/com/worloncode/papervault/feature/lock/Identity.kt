package com.worloncode.papervault.feature.lock

import com.worloncode.papervault.core.model.IdentityGate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** What the phone can check. Only a confirmed [Biometric.None] counts as having none. */
internal enum class Biometric { Ready, None, Unavailable }

internal data class Phone(val biometric: Biometric, val screenLock: Boolean)

/** What must be passed before the security question is set or changed. */
internal enum class Guard { ScreenLock, Pin, Answer, Nothing }

internal fun questionGuard(screenLock: Boolean, hasPin: Boolean, hasQuestion: Boolean) = when {
    screenLock -> Guard.ScreenLock
    hasPin -> Guard.Pin
    hasQuestion -> Guard.Answer
    else -> Guard.Nothing
}

/** One screen of an identity check. */
internal sealed interface Step {
    /** C15. */
    data object Fingerprint : Step
    data object Pin : Step
    /** J33. */
    data class Before(val guard: Guard) : Step
    /** A09. */
    data object NewQuestion : Step
    /** C16. */
    data object Answer : Step
}

internal data class Pending(val reason: String, val step: Step)

/** "Is it really you". The screens are drawn from [pending] and report to [passed] and [cancel]. */
internal class Identity(
    private val store: LockStore,
    private val locked: StateFlow<Boolean>,
    private val phone: () -> Phone,
) : IdentityGate {
    private class Request(val askQuestion: Boolean) {
        val answer = CompletableDeferred<Boolean>()
    }

    private val shown = MutableStateFlow<Pending?>(null)
    val pending: StateFlow<Pending?> = shown
    private var request: Request? = null

    override suspend fun confirm(reason: String, askSecurityQuestion: Boolean): Boolean {
        val here = synchronized(this) {
            if (locked.value || request != null) return false
            // An unavailable sensor is still asked for, and refuses: it must not count as none.
            val first = when {
                phone().biometric != Biometric.None -> Step.Fingerprint
                store.hasPin -> Step.Pin
                else -> null
            }
            val next = Request(askQuestion = askSecurityQuestion || first == null)
            request = next
            shown.value = Pending(reason, first ?: question())
            next
        }
        return try {
            coroutineScope {
                val watch = launch {
                    locked.first { it }
                    here.answer.complete(false)
                }
                here.answer.await().also { watch.cancel() }
            }
        } finally {
            synchronized(this) {
                if (request === here) {
                    request = null
                    shown.value = null
                }
            }
        }
    }

    /** [step] was passed. A report for a step no longer shown is ignored. */
    @Synchronized
    fun passed(step: Step) {
        val now = shown.value ?: return
        val open = request ?: return
        if (now.step != step) return
        val next = when (step) {
            Step.Fingerprint, Step.Pin -> if (open.askQuestion) question() else null
            is Step.Before -> Step.NewQuestion
            Step.NewQuestion -> Step.Answer
            Step.Answer -> null
        }
        if (next == null) open.answer.complete(true) else shown.value = now.copy(step = next)
    }

    @Synchronized
    fun cancel() {
        request?.answer?.complete(false)
    }

    private fun question(): Step {
        if (store.hasQuestion) return Step.Answer
        val guard = questionGuard(phone().screenLock, store.hasPin, hasQuestion = false)
        return if (guard == Guard.Nothing) Step.NewQuestion else Step.Before(guard)
    }
}

/** What a change in J07 needs first. */
internal enum class Needs { Nothing, Pin, PinOrScan, PinThenScan, Scan, LockPrompt }

internal enum class Change { SetPin, ChangePin, RemovePin, FingerprintOn, FingerprintOff }

internal fun needs(change: Change, fingerprint: Boolean, pin: Boolean): Needs = when (change) {
    Change.SetPin -> if (fingerprint) Needs.LockPrompt else Needs.Nothing
    Change.ChangePin, Change.RemovePin -> if (fingerprint) Needs.PinOrScan else Needs.Pin
    Change.FingerprintOn -> if (pin) Needs.PinThenScan else Needs.Scan
    Change.FingerprintOff -> if (pin) Needs.PinOrScan else Needs.LockPrompt
}

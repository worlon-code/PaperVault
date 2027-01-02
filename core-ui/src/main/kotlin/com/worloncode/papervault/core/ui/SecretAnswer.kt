package com.worloncode.papervault.core.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import java.io.Serializable

/**
 * An answer that is a password. What is put in a [SavedStateHandle] can be written to the system's
 * saved state, so this stays in memory, in the asking screen's own ViewModel: a turned screen keeps
 * it, and it goes if Android ends the app.
 */
internal class SecretAnswer : ViewModel() {
    private var value: Serializable? = null

    fun keep(answer: Serializable?) {
        value = answer
    }

    fun take(): Serializable? = value.also { value = null }
}

/** Leaves [answer] for the asking screen. Of a password, [state] only learns that there is one. */
internal fun leaveAnswer(state: SavedStateHandle, secret: SecretAnswer?, answer: Serializable?) {
    // One answer at a time: an earlier one nobody collected must not be handed out in its place.
    if (secret == null) {
        state.remove<Boolean>(Navigator.SECRET)
        state[Navigator.RESULT] = answer
    } else {
        state.remove<Any>(Navigator.RESULT)
        secret.keep(answer)
        state[Navigator.SECRET] = answer != null
    }
}

/**
 * Hands the asking screen its answer, null for "backed out". A password that went with the app is not
 * "backed out": [onResult] is not called, and the screen, its file still locked, asks again.
 */
internal fun collectAnswer(state: SavedStateHandle, secret: SecretAnswer, onResult: (Any?) -> Unit) {
    val kept = secret.take()
    val plain = state.remove<Any>(Navigator.RESULT)
    if (state.remove<Boolean>(Navigator.SECRET) != true) onResult(plain)
    else if (kept != null) onResult(kept)
}

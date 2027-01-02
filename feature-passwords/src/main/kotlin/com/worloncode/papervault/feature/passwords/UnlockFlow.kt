package com.worloncode.papervault.feature.passwords

import com.worloncode.papervault.core.model.PasswordEntry
import com.worloncode.papervault.core.model.SaveResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

/** What trying a password on the file gave. */
internal enum class Opening { Opens, WrongPassword, Failed }

internal enum class UnlockPhase {
    /** E24 */ Trying,
    /** E16 */ Ask,
    /** C11 */ Saved,
    /** C12 and E26 */ Typing,
    /** The file cannot be opened with any password here. */ CannotOpen,
    Done,
}

internal enum class UnlockNote { WrongPassword, CannotRead, NameNeeded, NameTaken }

internal data class UnlockState(
    val phase: UnlockPhase = UnlockPhase.Trying,
    val trying: Int = 0,
    val total: Int = 0,
    /** Saved passwords this phone can read. */
    val saved: List<PasswordEntry> = emptyList(),
    /** True once every candidate was tried and none opened the file. */
    val allFailed: Boolean = false,
    val note: UnlockNote? = null,
    /** C13: the typed password is already saved under this name. */
    val alreadySaved: String? = null,
    /** A try is running. */
    val busy: Boolean = false,
    /** Set in [UnlockPhase.Done]: the password that opens the file. */
    val password: String? = null,
    /** Set in [UnlockPhase.Done] when the password used is a saved one. */
    val savedName: String? = null,
    /** "Save this password" was asked for and the phone key could not lock it. */
    val notSaved: Boolean = false,
) {
    override fun toString() = "UnlockState($phase, $trying of $total, note=$note)"
}

/**
 * The unlock screen without its drawing: which passwords are tried, what is saved and what is
 * answered. [opens] tries one password on the file.
 */
internal class UnlockFlow(
    private val file: String,
    private val vault: UnlockVault,
    private val opens: suspend (String) -> Opening,
) {
    private val mutable = MutableStateFlow(UnlockState())
    val state: StateFlow<UnlockState> = mutable

    /** The typed password that opened the file, while C13 waits for a choice. */
    private var waiting: String? = null

    /** Goes up when a screen is left or a try starts, so that a try left behind changes nothing. */
    private var turn = 0

    /** Null when the screen was left while this ran. */
    private suspend fun attempt(password: String): Opening? {
        val mine = turn
        val result = opens(password)
        return if (mine == turn) result else null
    }

    /** Tries every candidate, until it is done or [choose] is called. */
    suspend fun start() {
        val saved = vault.entries.first().filter { it.readable }
        val tries = vault.tries(file)
        mutable.update { it.copy(saved = saved, total = tries.size) }
        tries.forEachIndexed { i, candidate ->
            mutable.update { it.copy(trying = i + 1) }
            when (attempt(candidate.value) ?: return) {
                Opening.Opens -> return finish(candidate.value, candidate.name)
                Opening.WrongPassword -> Unit
                Opening.Failed -> return cannotOpen()
            }
        }
        mutable.update { it.copy(phase = UnlockPhase.Ask, allFailed = tries.isNotEmpty()) }
    }

    /** C11. */
    fun choose() = move(UnlockPhase.Saved)

    /** C12. */
    fun type() = move(UnlockPhase.Typing)

    private fun move(to: UnlockPhase) {
        turn++
        mutable.update {
            if (it.phase == UnlockPhase.Done || it.phase == UnlockPhase.CannotOpen) it
            else it.copy(phase = to, note = null, alreadySaved = null, busy = false)
        }
    }

    /** A row of C11. */
    suspend fun pick(entry: PasswordEntry) = once {
        val value = vault.useValue(entry.id)
        if (value == null) {
            mutable.update { it.copy(note = UnlockNote.CannotRead) }
            return@once
        }
        when (attempt(value) ?: return@once) {
            Opening.Opens -> finish(value, entry.name)
            Opening.WrongPassword -> mutable.update { it.copy(note = UnlockNote.WrongPassword) }
            Opening.Failed -> cannotOpen()
        }
    }

    /** "Open" on E16 and C12. The password is saved only after it opened the file. */
    suspend fun open(typed: String, save: Boolean, name: String) = once {
        if (typed.isEmpty()) return@once
        if (save && name.isBlank()) {
            mutable.update { it.copy(note = UnlockNote.NameNeeded) }
            return@once
        }
        // As typed first: spaces can be part of a password. Then trimmed, as the Flutter app did.
        var password = typed
        var result = attempt(password) ?: return@once
        val trimmed = typed.trim()
        if (result == Opening.WrongPassword && trimmed != typed && trimmed.isNotEmpty()) {
            password = trimmed
            result = attempt(password) ?: return@once
        }
        when (result) {
            Opening.WrongPassword -> mutable.update { it.copy(note = UnlockNote.WrongPassword) }
            Opening.Failed -> cannotOpen()
            Opening.Opens -> if (save) save(password, name.trim()) else finish(password, null)
        }
    }

    private suspend fun save(password: String, name: String) {
        when (val result = vault.add(name, password)) {
            is SaveResult.Saved -> finish(password, null)
            SaveResult.NameTaken -> mutable.update { it.copy(note = UnlockNote.NameTaken) }
            is SaveResult.AlreadySaved -> {
                waiting = password
                mutable.update { it.copy(note = null, alreadySaved = result.name) }
            }
            SaveResult.Unavailable -> finish(password, null, notSaved = true)
        }
    }

    /** C13, "Use ...". */
    suspend fun useSaved() = once {
        val password = waiting ?: return@once
        finish(password, mutable.value.alreadySaved)
    }

    /** C13, "Change what I typed". */
    fun changeTyped() {
        waiting = null
        mutable.update { it.copy(alreadySaved = null) }
    }

    private suspend fun finish(password: String, savedName: String?, notSaved: Boolean = false) {
        vault.remember(file, password)
        mutable.update {
            it.copy(phase = UnlockPhase.Done, password = password, savedName = savedName, notSaved = notSaved, alreadySaved = null, note = null)
        }
    }

    private fun cannotOpen() = mutable.update { it.copy(phase = UnlockPhase.CannotOpen, note = null, alreadySaved = null) }

    /** One try at a time: a second tap while one runs does nothing. */
    private suspend fun once(block: suspend () -> Unit) {
        if (mutable.value.busy || mutable.value.phase == UnlockPhase.Done) return
        val mine = ++turn
        mutable.update { it.copy(busy = true, note = null) }
        try {
            block()
        } finally {
            if (mine == turn) mutable.update { it.copy(busy = false) }
        }
    }
}

package com.worloncode.papervault.core.model

import kotlinx.coroutines.flow.Flow

data class PasswordEntry(
    val id: Long,
    val name: String,
    val favorite: Boolean = false,
    val tags: List<String> = emptyList(),
    val createdAt: Long = 0,
    /** False when this phone's key can no longer read the value. */
    val readable: Boolean = true,
)

data class OldPassword(val id: Long, val changedAt: Long)

sealed interface SaveResult {
    data class Saved(val id: Long) : SaveResult
    data object NameTaken : SaveResult
    data class AlreadySaved(val name: String) : SaveResult
    /** The phone key is unusable: nothing is written. */
    data object Unavailable : SaveResult
}

/** The saved passwords (track 04). Values leave it only through [reveal] and [candidatesFor]. */
interface PasswordVault {
    val entries: Flow<List<PasswordEntry>>
    suspend fun add(name: String, value: String, tags: List<String> = emptyList(), favorite: Boolean = false): SaveResult
    /** For restore: keeps the given name, date and favourite, and never overwrites. */
    suspend fun import(entry: PasswordEntry, value: String): SaveResult
    suspend fun rename(id: Long, name: String): SaveResult
    suspend fun change(id: Long, value: String): SaveResult
    suspend fun setFavorite(id: Long, favorite: Boolean)
    suspend fun delete(id: Long)
    suspend fun history(id: Long): List<OldPassword>
    suspend fun restoreOld(id: Long, oldId: Long)
    /** Callers must pass [IdentityGate] first. */
    suspend fun reveal(id: Long, oldId: Long? = null): String?
    /** What to try on a locked file, in order, before asking anyone. */
    suspend fun candidatesFor(file: String, given: String? = null): List<String>
    /** Call after [password] has opened [file]. */
    suspend fun remember(file: String, password: String)
}

/** This file's password, the one given, favourites, then every other one; each once. */
fun passwordOrder(forFile: String?, given: String?, favorites: List<String>, others: List<String>): List<String> =
    (listOfNotNull(forFile, given) + favorites + others).filter { it.isNotEmpty() }.distinct()

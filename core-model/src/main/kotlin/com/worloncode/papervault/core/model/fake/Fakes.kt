package com.worloncode.papervault.core.model.fake

import com.worloncode.papervault.core.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow

// Stand-ins for tests and for screens whose real store is not built yet. Nothing is kept.

class FakeVault : PasswordVault {
    private val state = MutableStateFlow<List<PasswordEntry>>(emptyList())
    private val values = mutableMapOf<Long, String>()
    private val remembered = mutableMapOf<String, String>()
    private val old = mutableMapOf<Long, List<Pair<OldPassword, String>>>()
    private var next = 0L
    override val entries: Flow<List<PasswordEntry>> = state

    override suspend fun add(name: String, value: String, tags: List<String>, favorite: Boolean): SaveResult {
        if (state.value.any { it.name == name }) return SaveResult.NameTaken
        holder(value)?.let { return SaveResult.AlreadySaved(it.name) }
        return store(PasswordEntry(0, name, favorite, tags), value)
    }

    override suspend fun import(entry: PasswordEntry, value: String): SaveResult {
        var name = entry.name
        var n = 2
        while (state.value.any { it.name == name }) name = "${entry.name} (${n++})"
        return store(entry.copy(name = name), value)
    }

    private fun holder(value: String) = state.value.firstOrNull { values[it.id] == value }

    private fun store(entry: PasswordEntry, value: String): SaveResult {
        val id = ++next
        values[id] = value
        state.value = state.value + entry.copy(id = id)
        return SaveResult.Saved(id)
    }

    override suspend fun rename(id: Long, name: String): SaveResult {
        if (state.value.any { it.name == name && it.id != id }) return SaveResult.NameTaken
        edit(id) { it.copy(name = name) }
        return SaveResult.Saved(id)
    }

    override suspend fun change(id: Long, value: String): SaveResult {
        val before = values[id] ?: return SaveResult.Unavailable
        if (before == value) return SaveResult.Saved(id)
        holder(value)?.let { return SaveResult.AlreadySaved(it.name) }
        replace(id, value)
        return SaveResult.Saved(id)
    }

    private fun replace(id: Long, value: String) {
        values[id]?.let { before -> old[id] = (listOf(OldPassword(++next, 0) to before) + old[id].orEmpty()).take(5) }
        values[id] = value
    }

    override suspend fun setFavorite(id: Long, favorite: Boolean) = edit(id) { it.copy(favorite = favorite) }
    override suspend fun delete(id: Long) {
        state.value = state.value.filter { it.id != id }
        val gone = listOfNotNull(values.remove(id)) + old.remove(id).orEmpty().map { it.second }
        val held = values.values + old.values.flatten().map { it.second }
        remembered.values.removeAll(gone.toSet() - held.toSet())
    }
    override suspend fun history(id: Long) = old[id].orEmpty().map { it.first }
    override suspend fun restoreOld(id: Long, oldId: Long) { old[id]?.firstOrNull { it.first.id == oldId }?.let { replace(id, it.second) } }
    override suspend fun reveal(id: Long, oldId: Long?) =
        if (oldId == null) values[id] else old[id]?.firstOrNull { it.first.id == oldId }?.second

    override suspend fun candidatesFor(file: String, given: String?): List<String> {
        val (favorites, others) = state.value.partition { it.favorite }
        return passwordOrder(remembered[file], given, favorites.mapNotNull { values[it.id] }, others.mapNotNull { values[it.id] })
    }

    override suspend fun remember(file: String, password: String) { remembered[file] = password }

    private fun edit(id: Long, to: (PasswordEntry) -> PasswordEntry) {
        state.value = state.value.map { if (it.id == id) to(it) else it }
    }
}

class FakeLibrary : LibraryStore {
    override val items = MutableStateFlow<List<LibraryItem>>(emptyList())
    override val recents = MutableStateFlow<List<RecentItem>>(emptyList())
    override suspend fun all() = items.value
    override suspend fun put(items: List<LibraryItem>) {
        val ids = items.map { it.id }.toSet()
        this.items.value = this.items.value.filter { it.id !in ids } + items
    }
    override suspend fun remove(ids: List<String>) { items.value = items.value.filter { it.id !in ids } }
    override suspend fun replaceAll(items: List<LibraryItem>) = this.items.value.also { this.items.value = items }
    override suspend fun opened(item: RecentItem) { recents.value = listOf(item) + recents.value.filter { it.path != item.path } }
    override suspend fun clearRecents() { recents.value = emptyList() }
}

/** A file store that holds nothing, until track 05 replaces it. */
class EmptyFiles : FileStore {
    private fun none(): Nothing = throw UnsupportedOperationException("The file store is not built yet")
    override suspend fun list(folder: String, showHidden: Boolean) = emptyList<FileEntry>()
    override suspend fun entry(path: String): FileEntry? = null
    override suspend fun createFolder(parent: String, name: String) = none()
    override suspend fun rename(path: String, newName: String) = none()
    override fun copy(paths: List<String>, into: String, conflict: suspend (String) -> Conflict): Flow<Progress> = flow { none() }
    override fun move(paths: List<String>, into: String, conflict: suspend (String) -> Conflict): Flow<Progress> = flow { none() }
    override fun delete(paths: List<String>, forGood: Boolean): Flow<Progress> = flow { none() }
    override suspend fun recycled() = emptyList<FileEntry>()
    override fun restore(paths: List<String>, conflict: suspend (String) -> Conflict): Flow<Progress> = flow { none() }
    override suspend fun openRead(path: String) = none()
    override suspend fun openWrite(path: String) = none()
}

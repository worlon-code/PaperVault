package com.worloncode.papervault.core.backup

import com.worloncode.papervault.core.model.*
import kotlinx.coroutines.flow.first
import java.util.UUID

class ImportFailure(val saved: Int) : Exception("Some passwords could not be restored")

/** What a password backup holds. [leftOut] saved passwords could not be read on this phone. */
class PasswordSnapshot(val rows: List<SavedPassword>, val leftOut: Int)

class PasswordPlan(private val vault: PasswordVault, val rows: List<SavedPassword>) {
    val conflicts = mutableMapOf<Int, String>()

    /** One unreadable password must not stop the backup of the others. */
    suspend fun snapshot(): PasswordSnapshot {
        val entries = vault.entries.first()
        val rows = entries.mapNotNull { entry -> vault.reveal(entry.id)?.let { SavedPassword(entry, it) } }
        return PasswordSnapshot(rows, entries.size - rows.size)
    }

    /** The vault as a restore sees it: an unreadable password holds its name with an unknown secret. */
    private suspend fun existing() = vault.entries.first().map { entry ->
        SavedPassword(entry, vault.reveal(entry.id) ?: "\u0000unreadable:${entry.id}")
    }

    suspend fun review(): PasswordPlan {
        val local = existing()
        conflicts.clear()
        val names = local.map { it.entry.name }.toSet()
        val bySecret = local.associateBy { it.secret }
        rows.forEachIndexed { index, row ->
            if (row.entry.name !in names) {
                bySecret[row.secret]?.let { conflicts[index] = it.entry.name }
            }
        }
        return this
    }

    suspend fun apply(choices: Map<Int, String> = emptyMap()): Int {
        val known = existing().associate { it.entry.name to it.secret }.toMutableMap()
        val originalSecrets = known.values.toSet()
        var count = 0
        for ((index, row) in rows.withIndex()) {
            val name = row.entry.name
            if (known[name] == row.secret) continue
            if (index in conflicts && index !in choices) continue
            if (name !in known && row.secret in originalSecrets && index !in choices) continue
            val wanted = choices[index] ?: name
            require(wanted.isNotBlank())
            var candidate = wanted
            var suffix = 2
            while (true) {
                if (known[candidate] == row.secret) break
                if (candidate !in known) {
                    val result = try {
                        vault.import(row.entry.copy(name = candidate), row.secret)
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        throw ImportFailure(count)
                    }
                    when (result) {
                        is SaveResult.Saved -> {
                            known[candidate] = row.secret
                            count++
                            break
                        }
                        SaveResult.NameTaken -> Unit
                        is SaveResult.AlreadySaved -> break
                        SaveResult.Unavailable -> throw ImportFailure(count)
                    }
                }
                candidate = "$wanted (${suffix++})"
            }
        }
        return count
    }
}

class LibraryUndo(private val before: List<LibraryItem>, private val after: List<LibraryItem>) {
    suspend fun restore(library: LibraryStore): Boolean {
        if (library.all() != after) return false
        library.replaceAll(before)
        return true
    }
}

class LibraryPlan(private val local: List<LibraryItem>, val data: DocumentBackup) {
    private val byId = data.items.associateBy { it.id }
    private val children = data.items.groupBy { it.parentId }
    private val parents = mutableMapOf<String, String>()
    private val matches = mutableMapOf<String, LibraryItem>()
    private val ordered = mutableListOf<LibraryItem>()
    val additions: List<LibraryItem>
    val removals: List<LibraryItem>

    init {
        val paths = local.filter { !it.sourcePath.isNullOrEmpty() }.associateBy { it.isFolder to it.sourcePath }
        val folders = local.filter { it.isFolder }.associateBy { it.parentId to it.name.lowercase() }
        val used = local.map { it.id }.toMutableSet()
        val queue = ArrayDeque(children[null].orEmpty())
        while (queue.isNotEmpty()) {
            val item = queue.removeFirst()
            ordered.add(item)
            val parent = parents[item.parentId]
            val same = paths[item.isFolder to item.sourcePath]
                ?: if (item.isFolder) folders[parent to item.name.lowercase()] else null
            if (same != null) matches[item.id] = same
            val id = same?.id ?: if (item.id in used) UUID.randomUUID().toString() else item.id
            used.add(id)
            parents[item.id] = id
            queue.addAll(children[item.id].orEmpty())
        }
        additions = ordered.filter { it.id !in matches }
        val matched = matches.values.map { it.id }.toSet()
        removals = local.filter { it.id !in matched }
    }

    fun select(selected: Set<String>, id: String, on: Boolean): Set<String> {
        val ids = selected.toMutableSet()
        var root = byId.getValue(id)
        var ancestor = byId[root.parentId]
        while (ancestor != null) {
            if (ancestor.synced && ancestor.id !in matches) root = ancestor
            if (on && ancestor.id !in matches) ids.add(ancestor.id)
            ancestor = byId[ancestor.parentId]
        }
        val queue = ArrayDeque(listOf(root))
        while (queue.isNotEmpty()) {
            val item = queue.removeFirst()
            if (on && item.id !in matches) ids.add(item.id) else ids.remove(item.id)
            queue.addAll(children[item.id].orEmpty())
        }
        return ids
    }

    fun result(selected: Set<String>? = null): List<LibraryItem> {
        val added = additions.filter { selected == null || it.id in selected }.map {
            it.copy(id = parents.getValue(it.id), parentId = parents[it.parentId])
        }
        val moves = if (selected == null) matches.mapNotNull { (id, item) ->
            val target = parents[byId.getValue(id).parentId]
            if (item.parentId == null && target != null && !item.isFolder) item.copy(parentId = target) else null
        }.associateBy { it.id } else emptyMap()
        return local.map { moves[it.id] ?: it } + added
    }

    suspend fun apply(library: LibraryStore, selected: Set<String>? = null, replace: Boolean = false): LibraryUndo {
        require(!replace || (!data.incomplete && data.items.isNotEmpty()))
        check(library.all() == local) { "Review the changed library again" }
        val next = if (replace) ordered.map { item ->
            val current = matches[item.id] ?: item
            current.copy(id = parents.getValue(item.id), name = item.name, parentId = parents[item.parentId])
        }.distinctBy { it.id } else result(selected)
        if (replace) return LibraryUndo(library.replaceAll(next), library.all())
        val changes = next.filter { it !in local }
        if (changes.isNotEmpty()) library.put(changes)
        return LibraryUndo(local, library.all())
    }
}

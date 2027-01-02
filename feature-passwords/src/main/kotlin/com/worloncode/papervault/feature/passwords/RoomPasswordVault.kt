package com.worloncode.papervault.feature.passwords

import com.worloncode.papervault.core.data.DocumentDao
import com.worloncode.papervault.core.data.FilePasswordRow
import com.worloncode.papervault.core.data.HistoryRow
import com.worloncode.papervault.core.data.PasswordDao
import com.worloncode.papervault.core.data.PasswordRow
import com.worloncode.papervault.core.model.OldPassword
import com.worloncode.papervault.core.model.PasswordEntry
import com.worloncode.papervault.core.model.PasswordVault
import com.worloncode.papervault.core.model.SaveResult
import com.worloncode.papervault.core.model.SecretCipher
import com.worloncode.papervault.core.model.passwordOrder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

private const val KEPT_OLD = 5

/** One password to try on a file, and the saved name that holds it. Not a data class with its value printed. */
internal data class Try(val value: String, val name: String?) {
    override fun toString() = "Try(name=$name)"
}

/**
 * What the unlock screen needs beyond [PasswordVault]: names and single values to use on a file.
 * Neither is shown or copied, so neither asks the identity check; [reveal] is the way to see one.
 */
internal interface UnlockVault : PasswordVault {
    suspend fun tries(file: String): List<Try>
    suspend fun useValue(id: Long): String?
    /** The old versions of [id] that this phone's key can no longer read. */
    suspend fun unreadableOld(id: Long): Set<Long>
}

internal class RoomPasswordVault(
    private val passwords: PasswordDao,
    private val documents: DocumentDao,
    private val cipher: SecretCipher,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val now: () -> Long = System::currentTimeMillis,
) : UnlockVault {
    private val writing = Mutex()

    override val entries: Flow<List<PasswordEntry>> =
        passwords.watch().map { rows -> rows.map(::entry) }.flowOn(io)

    override suspend fun add(name: String, value: String, tags: List<String>, favorite: Boolean): SaveResult = write {
        val holder = holder(value)
        when {
            passwords.byName(name) != null -> SaveResult.NameTaken
            holder != null -> SaveResult.AlreadySaved(holder.name)
            else -> insert(name, value, tags, favorite, now())
        }
    }

    override suspend fun import(entry: PasswordEntry, value: String): SaveResult = write {
        var name = entry.name
        var next = 2
        while (passwords.byName(name) != null) name = "${entry.name} (${next++})"
        insert(name, value, entry.tags, entry.favorite, entry.createdAt)
    }

    override suspend fun rename(id: Long, name: String): SaveResult = write {
        val row = passwords.byId(id)
        val other = passwords.byName(name)
        when {
            row == null -> SaveResult.Unavailable
            other != null && other.id != id -> SaveResult.NameTaken
            else -> {
                passwords.update(row.copy(name = name))
                SaveResult.Saved(id)
            }
        }
    }

    override suspend fun change(id: Long, value: String): SaveResult = write {
        val row = passwords.byId(id) ?: return@write SaveResult.Unavailable
        if (open(row.locked) == value) return@write SaveResult.Saved(id)
        holder(value)?.let { return@write SaveResult.AlreadySaved(it.name) }
        val locked = lock(value) ?: return@write SaveResult.Unavailable
        replace(row, locked)
        SaveResult.Saved(id)
    }

    override suspend fun setFavorite(id: Long, favorite: Boolean) = write {
        passwords.byId(id)?.let { passwords.update(it.copy(favorite = favorite)) }
        Unit
    }

    /**
     * Also forgets every file that remembered this password or one of its kept old ones, unless
     * another saved entry still holds that value, now or as a kept old one. A value the phone key
     * cannot read cannot be matched. Leaving the screen does not stop it part way.
     */
    override suspend fun delete(id: Long) = withContext(NonCancellable) {
        write {
            val row = passwords.byId(id) ?: return@write
            val held = passwords.all().filter { it.id != id }.flatMap { valuesOf(it) }.toSet()
            val gone = valuesOf(row) - held
            // The copies first: if Android ends the app here, the password is still there to delete.
            documents.filePasswords().filter { open(it.locked) in gone }.forEach { documents.forgetPassword(it.path) }
            passwords.delete(id)
        }
    }

    override suspend fun history(id: Long): List<OldPassword> =
        withContext(io) { passwords.history(id).map { OldPassword(it.id, it.changedAt) } }

    override suspend fun restoreOld(id: Long, oldId: Long) = write {
        val row = passwords.byId(id)
        val old = passwords.history(id).firstOrNull { it.id == oldId }
        if (row != null && old != null && open(old.locked) != null) replace(row, old.locked)
    }

    override suspend fun reveal(id: Long, oldId: Long?): String? = withContext(io) {
        val locked = if (oldId == null) passwords.byId(id)?.locked
        else passwords.history(id).firstOrNull { it.id == oldId }?.locked
        locked?.let(::open)
    }

    override suspend fun useValue(id: Long): String? = reveal(id)

    override suspend fun unreadableOld(id: Long): Set<Long> = withContext(io) {
        passwords.history(id).filter { open(it.locked) == null }.map { it.id }.toSet()
    }

    override suspend fun candidatesFor(file: String, given: String?): List<String> = withContext(io) {
        val (favorites, others) = passwords.all().partition { it.favorite }
        passwordOrder(
            forFile = rememberedFor(file),
            given = given,
            favorites = favorites.mapNotNull { open(it.locked) },
            others = others.mapNotNull { open(it.locked) },
        )
    }

    override suspend fun tries(file: String): List<Try> = withContext(io) {
        val names = passwords.all().mapNotNull { row -> open(row.locked)?.let { it to row.name } }.toMap()
        candidatesFor(file).map { Try(it, names[it]) }
    }

    override suspend fun remember(file: String, password: String) {
        if (password.isEmpty()) return
        withContext(io) {
            val locked = lock(password) ?: return@withContext
            // The file has already opened: failing to note its password must not undo that.
            try {
                documents.rememberPassword(FilePasswordRow(file, File(file).name, hashOf(file), locked))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // It is asked for again next time.
            }
        }
    }

    /** Path first, then the same content, then the same name. */
    private suspend fun rememberedFor(file: String): String? {
        val row = documents.passwordByPath(file)
            ?: hashOf(file)?.let { documents.passwordByHash(it) }
            ?: documents.passwordByName(File(file).name)
        return row?.let { open(it.locked) }
    }

    private suspend fun <T> write(block: suspend () -> T): T = withContext(io) { writing.withLock { block() } }

    /** The current value and the kept old ones, without those this phone's key cannot read. */
    private suspend fun valuesOf(row: PasswordRow): Set<String> =
        (listOf(row.locked) + passwords.history(row.id).map { it.locked }).mapNotNull(::open).toSet()

    private fun entry(row: PasswordRow) = PasswordEntry(
        id = row.id,
        name = row.name,
        favorite = row.favorite,
        tags = row.tags?.let(::open)?.split('\n')?.filter { it.isNotEmpty() }.orEmpty(),
        createdAt = row.createdAt,
        readable = open(row.locked) != null,
    )

    private fun open(locked: String): String? = cipher.decrypt(locked)

    /** Null when the phone key is unusable. */
    private fun lock(clear: String): String? = runCatching { cipher.encrypt(clear) }.getOrNull()

    private suspend fun holder(value: String): PasswordRow? = passwords.all().firstOrNull { open(it.locked) == value }

    private suspend fun insert(name: String, value: String, tags: List<String>, favorite: Boolean, createdAt: Long): SaveResult {
        val locked = lock(value) ?: return SaveResult.Unavailable
        val clean = cleanTags(tags)
        val lockedTags = if (clean.isEmpty()) null else lock(clean.joinToString("\n")) ?: return SaveResult.Unavailable
        val row = PasswordRow(name = name, locked = locked, favorite = favorite, tags = lockedTags, createdAt = createdAt)
        return SaveResult.Saved(passwords.insert(row))
    }

    /**
     * History first, then the row, then the trim: stopping between steps can leave an extra old
     * version, never lose one.
     */
    private suspend fun replace(row: PasswordRow, locked: String) {
        passwords.addHistory(HistoryRow(passwordId = row.id, locked = row.locked, changedAt = now()))
        passwords.update(row.copy(locked = locked))
        val beyond = passwords.history(row.id).drop(KEPT_OLD)
        if (beyond.isNotEmpty()) passwords.deleteHistory(beyond)
    }

    private fun hashOf(path: String): String? = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        File(path).inputStream().use { input ->
            val buffer = ByteArray(1 shl 16)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()
}

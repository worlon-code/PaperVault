package com.worloncode.papervault.feature.passwords

import com.worloncode.papervault.core.data.DocumentDao
import com.worloncode.papervault.core.data.FilePasswordRow
import com.worloncode.papervault.core.data.HistoryRow
import com.worloncode.papervault.core.data.PasswordDao
import com.worloncode.papervault.core.data.PasswordRow
import com.worloncode.papervault.core.data.PlaceRow
import com.worloncode.papervault.core.data.SignatureRow
import com.worloncode.papervault.core.model.SecretCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Made-up cipher: reverses the text and marks it. [broken] stands for an unusable phone key. */
class FakeCipher : SecretCipher {
    var broken = false
    var unreadable = mutableSetOf<String>()
    override fun encrypt(clear: String): String {
        check(!broken) { "no key" }
        return "locked:" + clear.reversed()
    }
    override fun decrypt(locked: String): String? =
        if (locked in unreadable || !locked.startsWith("locked:")) null else locked.removePrefix("locked:").reversed()
}

class FakePasswordDao : PasswordDao {
    val rows = MutableStateFlow<List<PasswordRow>>(emptyList())
    val old = mutableListOf<HistoryRow>()
    private var next = 0L
    override fun watch(): Flow<List<PasswordRow>> = rows.map { list -> list.sortedBy { it.name.lowercase() } }
    override suspend fun all() = rows.value.sortedBy { it.name.lowercase() }
    override suspend fun byId(id: Long) = rows.value.firstOrNull { it.id == id }
    override suspend fun byName(name: String) = rows.value.firstOrNull { it.name == name }
    override suspend fun insert(row: PasswordRow): Long {
        check(rows.value.none { it.name == row.name })
        val id = ++next
        rows.value = rows.value + row.copy(id = id)
        return id
    }
    override suspend fun update(row: PasswordRow) { rows.value = rows.value.map { if (it.id == row.id) row else it } }
    override suspend fun delete(id: Long) {
        rows.value = rows.value.filter { it.id != id }
        old.removeAll { it.passwordId == id }
    }
    override suspend fun addHistory(row: HistoryRow) { old += row.copy(id = ++next) }
    override suspend fun history(id: Long) =
        old.filter { it.passwordId == id }.sortedWith(compareByDescending<HistoryRow> { it.changedAt }.thenByDescending { it.id })
    override suspend fun deleteHistory(rows: List<HistoryRow>) { old.removeAll(rows.toSet()) }
}

class FakeDocumentDao : DocumentDao {
    val remembered = linkedMapOf<String, FilePasswordRow>()
    var failing = false
    private val signatures = linkedMapOf<String, SignatureRow>()
    private val places = mutableMapOf<String, PlaceRow>()
    override suspend fun signatures() = signatures.values.toList()
    override suspend fun putSignature(row: SignatureRow) { signatures[row.id] = row }
    override suspend fun deleteSignature(id: String) { signatures.remove(id) }
    override suspend fun rememberPassword(row: FilePasswordRow) {
        check(!failing) { "disk full" }
        remembered[row.path] = row
    }
    override suspend fun filePasswords() = remembered.values.toList()
    override suspend fun forgetPassword(path: String) { remembered.remove(path) }
    override suspend fun passwordByPath(path: String) = remembered[path]
    override suspend fun passwordByHash(hash: String) = remembered.values.firstOrNull { it.hash == hash }
    override suspend fun passwordByName(name: String) = remembered.values.firstOrNull { it.name == name }
    override suspend fun place(path: String) = places[path]
    override suspend fun putPlace(row: PlaceRow) { places[row.path] = row }
}

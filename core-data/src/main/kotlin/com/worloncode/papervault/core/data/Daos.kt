package com.worloncode.papervault.core.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PasswordDao {
    @Query("SELECT * FROM passwords ORDER BY name COLLATE NOCASE") fun watch(): Flow<List<PasswordRow>>
    @Query("SELECT * FROM passwords ORDER BY name COLLATE NOCASE") suspend fun all(): List<PasswordRow>
    @Query("SELECT * FROM passwords WHERE id = :id") suspend fun byId(id: Long): PasswordRow?
    @Query("SELECT * FROM passwords WHERE name = :name") suspend fun byName(name: String): PasswordRow?
    /** Fails on a taken name rather than replacing it. */
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insert(row: PasswordRow): Long
    @Update suspend fun update(row: PasswordRow)
    @Query("DELETE FROM passwords WHERE id = :id") suspend fun delete(id: Long)
    @Insert suspend fun addHistory(row: HistoryRow)
    @Query("SELECT * FROM password_history WHERE passwordId = :id ORDER BY changedAt DESC, id DESC") suspend fun history(id: Long): List<HistoryRow>
    @Delete suspend fun deleteHistory(rows: List<HistoryRow>)
}

@Dao
interface LibraryDao {
    @Query("SELECT * FROM library") fun watch(): Flow<List<LibraryRow>>
    @Query("SELECT * FROM library") suspend fun all(): List<LibraryRow>
    @Upsert suspend fun put(rows: List<LibraryRow>)
    @Query("DELETE FROM library WHERE id IN (:ids)") suspend fun remove(ids: List<String>)
    @Query("DELETE FROM library") suspend fun clear()
    @Query("SELECT * FROM recents ORDER BY openedAt DESC") fun watchRecents(): Flow<List<RecentRow>>
    @Upsert suspend fun opened(row: RecentRow)
    @Query("DELETE FROM recents") suspend fun clearRecents()
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM signatures ORDER BY createdAt") suspend fun signatures(): List<SignatureRow>
    @Upsert suspend fun putSignature(row: SignatureRow)
    @Query("DELETE FROM signatures WHERE id = :id") suspend fun deleteSignature(id: String)
    @Upsert suspend fun rememberPassword(row: FilePasswordRow)
    @Query("SELECT * FROM file_passwords WHERE path = :path") suspend fun passwordByPath(path: String): FilePasswordRow?
    @Query("SELECT * FROM file_passwords WHERE hash = :hash LIMIT 1") suspend fun passwordByHash(hash: String): FilePasswordRow?
    @Query("SELECT * FROM file_passwords WHERE name = :name LIMIT 1") suspend fun passwordByName(name: String): FilePasswordRow?
    /** Every remembered password: each is locked, so finding one value means reading them all. */
    @Query("SELECT * FROM file_passwords") suspend fun filePasswords(): List<FilePasswordRow>
    @Query("DELETE FROM file_passwords WHERE path = :path") suspend fun forgetPassword(path: String)
    @Query("SELECT * FROM reading_places WHERE path = :path") suspend fun place(path: String): PlaceRow?
    @Upsert suspend fun putPlace(row: PlaceRow)
}

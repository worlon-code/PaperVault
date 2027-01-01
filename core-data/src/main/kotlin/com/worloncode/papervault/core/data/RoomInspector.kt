package com.worloncode.papervault.core.data

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.worloncode.papervault.core.model.DatabaseInspector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads and edits tables for the developer tools. Table and column names are checked first. */
class RoomInspector(private val database: AppDatabase) : DatabaseInspector {
    private suspend fun <T> io(work: () -> T) = withContext(Dispatchers.IO) { work() }
    private val db get() = database.openHelper.writableDatabase

    private fun names(): List<String> = db.query(
        "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' AND name NOT IN ('room_master_table', 'android_metadata')",
    ).use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }

    private fun columns(table: String): List<String> = db.query("SELECT * FROM `$table` LIMIT 0").use { it.columnNames.toList() }

    private fun checked(table: String) = table.also { require(it in names()) { "No such table" } }

    override suspend fun tables() = io { names() }

    override suspend fun rows(table: String, limit: Int, offset: Int) = io {
        db.query("SELECT rowid AS rowid_, * FROM `${checked(table)}` LIMIT $limit OFFSET $offset").use { c ->
            buildList {
                while (c.moveToNext()) add(c.columnNames.indices.associate { c.getColumnName(it) to c.getString(it) })
            }
        }
    }

    override suspend fun update(table: String, rowId: Long, column: String, value: String?) = io {
        require(column in columns(checked(table))) { "No such column" }
        db.update(table, SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply { put(column, value) }, "rowid = ?", arrayOf(rowId))
        Unit
    }

    override suspend fun delete(table: String, rowId: Long) = io {
        db.delete(checked(table), "rowid = ?", arrayOf(rowId))
        Unit
    }
}

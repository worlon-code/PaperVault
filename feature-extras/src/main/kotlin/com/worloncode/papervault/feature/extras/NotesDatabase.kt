package com.worloncode.papervault.feature.extras

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "note_folders")
data class NoteFolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val folderId: Long? = null,
    val title: String,
    val body: String = "",
    val kind: String = KIND_NOTE,
    val tone: String = "Paper",
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val updatedAt: Long,
) {
    companion object {
        const val KIND_NOTE = "note"
        const val KIND_TODO = "todo"
    }
}

@Entity(tableName = "todo_items")
data class TodoItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listId: Long,
    val text: String,
    val checked: Boolean = false,
    val sortOrder: Int = 0,
)

@Dao
interface NotesDao {
    @Query("SELECT * FROM note_folders ORDER BY name COLLATE NOCASE ASC")
    fun observeFolders(): Flow<List<NoteFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: NoteFolderEntity): Long

    @Query("SELECT * FROM notes WHERE archived = 0 ORDER BY pinned DESC, updatedAt DESC")
    fun observeActiveNotes(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    fun observeNote(id: Long): Flow<NoteEntity?>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getNote(id: Long): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Query("UPDATE notes SET title = :title, body = :body, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateNoteContent(id: Long, title: String, body: String, updatedAt: Long)

    @Query("UPDATE notes SET pinned = :pinned, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean, updatedAt: Long)

    @Query("UPDATE notes SET archived = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun archiveNote(id: Long, updatedAt: Long)

    @Query("UPDATE notes SET folderId = :folderId, updatedAt = :updatedAt WHERE id = :id")
    suspend fun moveNoteToFolder(id: Long, folderId: Long?, updatedAt: Long)

    @Query("SELECT * FROM todo_items ORDER BY sortOrder ASC, id ASC")
    fun observeAllTodoItems(): Flow<List<TodoItemEntity>>

    @Query("SELECT * FROM todo_items WHERE listId = :listId ORDER BY sortOrder ASC, id ASC")
    fun observeTodoItems(listId: Long): Flow<List<TodoItemEntity>>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM todo_items WHERE listId = :listId")
    suspend fun maxTodoOrder(listId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTodoItem(item: TodoItemEntity): Long

    @Query("UPDATE todo_items SET checked = :checked WHERE id = :id")
    suspend fun setTodoChecked(id: Long, checked: Boolean)

    @Query("DELETE FROM todo_items WHERE listId = :listId AND checked = 1")
    suspend fun deleteCheckedItems(listId: Long)
}

@Database(
    entities = [NoteFolderEntity::class, NoteEntity::class, TodoItemEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class NotesDatabase : RoomDatabase() {
    abstract fun dao(): NotesDao

    companion object {
        @Volatile
        private var instance: NotesDatabase? = null

        fun get(context: Context): NotesDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                NotesDatabase::class.java,
                "papervault_extras_notes.db",
            ).build().also { instance = it }
        }
    }
}

class NotesRepository(
    private val dao: NotesDao,
    private val now: () -> Long = System::currentTimeMillis,
) {
    val folders: Flow<List<NoteFolderEntity>> = dao.observeFolders()
    val activeNotes: Flow<List<NoteEntity>> = dao.observeActiveNotes()
    val allTodoItems: Flow<List<TodoItemEntity>> = dao.observeAllTodoItems()

    fun observeNote(id: Long): Flow<NoteEntity?> = dao.observeNote(id)
    fun observeTodoItems(listId: Long): Flow<List<TodoItemEntity>> = dao.observeTodoItems(listId)

    suspend fun createFolder(name: String): Long {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Folder name cannot be blank" }
        return dao.insertFolder(NoteFolderEntity(name = trimmed, createdAt = now()))
    }

    suspend fun createNote(
        title: String = "",
        body: String = "",
        kind: String = NoteEntity.KIND_NOTE,
        tone: String = if (kind == NoteEntity.KIND_TODO) "Sage" else "Paper",
        folderId: Long? = null,
    ): Long = dao.insertNote(
        NoteEntity(
            folderId = folderId,
            title = title,
            body = body,
            kind = kind,
            tone = tone,
            pinned = false,
            archived = false,
            updatedAt = now(),
        ),
    )

    suspend fun saveNote(id: Long, title: String, body: String) {
        dao.updateNoteContent(id, title, body, now())
    }

    suspend fun setPinned(id: Long, pinned: Boolean) {
        dao.setPinned(id, pinned, now())
    }

    suspend fun archiveNote(id: Long) {
        dao.archiveNote(id, now())
    }

    suspend fun moveNoteToFolder(id: Long, folderId: Long?) {
        dao.moveNoteToFolder(id, folderId, now())
    }

    suspend fun addTodoItem(listId: Long, text: String): Long? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val nextOrder = dao.maxTodoOrder(listId) + 1
        return dao.insertTodoItem(TodoItemEntity(listId = listId, text = trimmed, checked = false, sortOrder = nextOrder))
    }

    suspend fun toggleTodoItem(id: Long, checked: Boolean) {
        dao.setTodoChecked(id, checked)
    }

    suspend fun clearTicked(listId: Long) {
        dao.deleteCheckedItems(listId)
    }
}


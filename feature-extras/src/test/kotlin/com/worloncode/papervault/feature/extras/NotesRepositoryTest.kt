package com.worloncode.papervault.feature.extras

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeNotesDao : NotesDao {
    private val foldersState = MutableStateFlow<List<NoteFolderEntity>>(emptyList())
    private val notesState = MutableStateFlow<List<NoteEntity>>(emptyList())
    private val todosState = MutableStateFlow<List<TodoItemEntity>>(emptyList())
    private var nextFolderId = 1L
    private var nextNoteId = 1L
    private var nextTodoId = 1L

    override fun observeFolders(): Flow<List<NoteFolderEntity>> =
        foldersState.map { list -> list.sortedBy { it.name.lowercase() } }

    override suspend fun insertFolder(folder: NoteFolderEntity): Long {
        val id = if (folder.id == 0L) nextFolderId++ else folder.id
        val saved = folder.copy(id = id)
        foldersState.value = foldersState.value.filterNot { it.id == id } + saved
        return id
    }

    override fun observeActiveNotes(): Flow<List<NoteEntity>> =
        notesState.map { list ->
            list.filter { !it.archived }
                .sortedWith(compareByDescending<NoteEntity> { it.pinned }.thenByDescending { it.updatedAt })
        }

    override fun observeNote(id: Long): Flow<NoteEntity?> =
        notesState.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun getNote(id: Long): NoteEntity? =
        notesState.value.firstOrNull { it.id == id }

    override suspend fun insertNote(note: NoteEntity): Long {
        val id = if (note.id == 0L) nextNoteId++ else note.id
        val saved = note.copy(id = id)
        notesState.value = notesState.value.filterNot { it.id == id } + saved
        return id
    }

    override suspend fun updateNoteContent(id: Long, title: String, body: String, updatedAt: Long) {
        notesState.value = notesState.value.map {
            if (it.id == id) it.copy(title = title, body = body, updatedAt = updatedAt) else it
        }
    }

    override suspend fun setPinned(id: Long, pinned: Boolean, updatedAt: Long) {
        notesState.value = notesState.value.map {
            if (it.id == id) it.copy(pinned = pinned, updatedAt = updatedAt) else it
        }
    }

    override suspend fun archiveNote(id: Long, updatedAt: Long) {
        notesState.value = notesState.value.map {
            if (it.id == id) it.copy(archived = true, updatedAt = updatedAt) else it
        }
    }

    override suspend fun moveNoteToFolder(id: Long, folderId: Long?, updatedAt: Long) {
        notesState.value = notesState.value.map {
            if (it.id == id) it.copy(folderId = folderId, updatedAt = updatedAt) else it
        }
    }

    override fun observeAllTodoItems(): Flow<List<TodoItemEntity>> =
        todosState.map { list -> list.sortedWith(compareBy<TodoItemEntity> { it.sortOrder }.thenBy { it.id }) }

    override fun observeTodoItems(listId: Long): Flow<List<TodoItemEntity>> =
        todosState.map { list ->
            list.filter { it.listId == listId }.sortedWith(compareBy<TodoItemEntity> { it.sortOrder }.thenBy { it.id })
        }

    override suspend fun maxTodoOrder(listId: Long): Int =
        todosState.value.filter { it.listId == listId }.maxOfOrNull { it.sortOrder } ?: -1

    override suspend fun insertTodoItem(item: TodoItemEntity): Long {
        val id = if (item.id == 0L) nextTodoId++ else item.id
        val saved = item.copy(id = id)
        todosState.value = todosState.value.filterNot { it.id == id } + saved
        return id
    }

    override suspend fun setTodoChecked(id: Long, checked: Boolean) {
        todosState.value = todosState.value.map { if (it.id == id) it.copy(checked = checked) else it }
    }

    override suspend fun deleteCheckedItems(listId: Long) {
        todosState.value = todosState.value.filterNot { it.listId == listId && it.checked }
    }
}

class NotesRepositoryTest {
    @Test
    fun createsFoldersNotesAndPersistsUpdates() = runTest {
        var clock = 100L
        val repo = NotesRepository(FakeNotesDao()) { ++clock }

        val folderId = repo.createFolder("Work notes")
        val noteId = repo.createNote("Meeting", "Agenda", folderId = folderId)
        repo.saveNote(noteId, "Meeting", "Agenda\n- Item 1")
        repo.setPinned(noteId, true)

        val folders = repo.folders.first()
        assertEquals(1, folders.size)
        assertEquals("Work notes", folders.first().name)

        val note = repo.observeNote(noteId).first()!!
        assertEquals("Meeting", note.title)
        assertEquals("Agenda\n- Item 1", note.body)
        assertTrue(note.pinned)
        assertEquals(folderId, note.folderId)
    }

    @Test
    fun managesTodoItemsClearTickedAndArchive() = runTest {
        val repo = NotesRepository(FakeNotesDao())
        val listId = repo.createNote("Shopping", kind = NoteEntity.KIND_TODO)

        assertNull(repo.addTodoItem(listId, "   "))
        val vegId = repo.addTodoItem(listId, "Vegetables")!!
        val milkId = repo.addTodoItem(listId, "Milk")!!
        repo.toggleTodoItem(vegId, true)

        var items = repo.observeTodoItems(listId).first()
        assertEquals(2, items.size)
        assertTrue(items.first { it.id == vegId }.checked)

        repo.clearTicked(listId)
        items = repo.observeTodoItems(listId).first()
        assertEquals(listOf(milkId), items.map { it.id })

        repo.archiveNote(listId)
        assertTrue(repo.activeNotes.first().isEmpty())
    }
}


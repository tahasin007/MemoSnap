package com.android.memosnap.core.database

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import com.android.memosnap.DatabaseTest
import com.android.memosnap.feature.note.domain.model.ChecklistItem
import com.android.memosnap.feature.note.domain.model.NoteTag
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AppDatabaseTest : DatabaseTest() {

    private val defaultCategories = listOf("Work", "Personal", "Home", "Birthday", "Other")

    private fun categoryNames() = runBlocking {
        categoryRepository.getAllCategories().first().map { it.name }
    }

    private fun tagsOf(noteId: Int) = runBlocking {
        noteRepository.getTagsByNoteId(noteId).first()
    }

    @Test
    fun `a new database has the default categories`() {
        assertEquals(defaultCategories, categoryNames())
    }

    @Test
    fun `a pre-release database is recreated instead of crashing`() {
        AppDatabase.PRE_RELEASE_VERSIONS.forEach { oldVersion ->
            db.close()
            app.deleteDatabase(AppDatabase.DATABASE_NAME)
            app.openOrCreateDatabase(AppDatabase.DATABASE_NAME, Context.MODE_PRIVATE, null).use {
                it.execSQL("CREATE TABLE task (id INTEGER PRIMARY KEY)")
                it.version = oldVersion
            }
            openDatabase()

            val names = runBlocking { db.categoryDao.getAllCategories().first().map { it.name } }
            assertEquals("from version $oldVersion", defaultCategories, names)
        }
    }

    @Test
    fun `a new note does not inherit the tags of a deleted note`() {
        val tag = insertTag("private")
        val deletedId = insertNote(note("Old"), tagIds = listOf(tag.id!!))
        runBlocking { noteRepository.deleteNote(deletedId) }

        val newId = insertNote(note("New"))

        assertEquals("SQLite reuses the id, which is what exposed the bug", deletedId, newId)
        assertEquals(emptyList<NoteTag>(), tagsOf(newId))
    }

    @Test
    fun `deleting a tag removes it from its notes`() {
        val tag = insertTag("work")
        val id = insertNote(note("Note"), tagIds = listOf(tag.id!!))

        runBlocking { tagRepository.deleteNoteTag(tag) }

        assertEquals(emptyList<NoteTag>(), tagsOf(id))
    }

    @Test
    fun `a save that fails half way changes nothing`() {
        val id = insertNote(note("Original"))

        assertThrows(SQLiteConstraintException::class.java) {
            val duplicateIds = List(2) { ChecklistItem(noteId = id, text = "Item", id = 7) }
            insertNote(note("Changed", id = id), duplicateIds)
        }

        assertEquals("Original", runBlocking { noteRepository.getNoteById(id) }?.title)
    }
}

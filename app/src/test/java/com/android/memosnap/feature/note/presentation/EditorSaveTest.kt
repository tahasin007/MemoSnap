package com.android.memosnap.feature.note.presentation

import com.android.memosnap.DatabaseTest
import com.android.memosnap.feature.note.domain.model.ChecklistItem
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.presentation.addeditnote.AddEditNoteEvent
import com.android.memosnap.feature.note.presentation.addeditnote.AddEditNoteViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class EditorSaveTest : DatabaseTest() {

    private fun AddEditNoteViewModel.save() {
        onEvent(AddEditNoteEvent.SaveNote)
        awaitUntil("the note is saved") { uiState.value.shouldCloseScreen }
    }

    private fun itemsOf(noteId: Int) = runBlocking {
        noteRepository.getChecklistItemsByNoteId(noteId).first()
    }

    private fun tagsOf(noteId: Int) = runBlocking {
        noteRepository.getTagsByNoteId(noteId).first()
    }

    /** Items used to be lost only when a database update raced the save, hence the repetition. */
    @Test
    fun `editing a checklist keeps all its items`() {
        val items = List(5) { ChecklistItem(noteId = 0, text = "Item $it") }
        repeat(20) {
            val id = insertNote(note("Groceries", "Body", NoteType.CHECKLIST), items)
            val editor = editorViewModel(id)
            editor.onEvent(AddEditNoteEvent.EnteredTitle("Edited"))
            editor.save()

            assertEquals(items.map { it.text }, itemsOf(id).map { it.text })
        }
    }

    @Test
    fun `reordering checklist items is saved`() {
        val items = listOf("A", "B", "C").map { ChecklistItem(noteId = 0, text = it) }
        val id = insertNote(note("List", noteType = NoteType.CHECKLIST), items)
        val editor = editorViewModel(id)
        editor.onEvent(AddEditNoteEvent.MoveChecklistItem(fromIndex = 2, toIndex = 0))
        editor.save()

        assertEquals(listOf("C", "A", "B"), itemsOf(id).map { it.text })
    }

    @Test
    fun `added and removed tags are saved`() {
        val old = insertTag("old")
        val new = insertTag("new")
        val id = insertNote(note("Note"), tagIds = listOf(old.id!!))
        val editor = editorViewModel(id)
        editor.onEvent(AddEditNoteEvent.AddTagToNote(listOf(new)))
        editor.save()

        assertEquals(listOf(new), tagsOf(id))
    }

    @Test
    fun `saving a new checklist stores the note, its items and its tags`() {
        val tag = insertTag("shopping")
        val editor = editorViewModel()
        editor.onEvent(AddEditNoteEvent.EnteredTitle("Groceries"))
        editor.onEvent(AddEditNoteEvent.ConvertNoteType(NoteType.CHECKLIST))
        editor.onEvent(AddEditNoteEvent.AddChecklistItem("Milk"))
        editor.onEvent(AddEditNoteEvent.AddTagToNote(listOf(tag)))
        editor.save()

        val saved = runBlocking { noteRepository.getNotes().first() }.single()
        assertEquals("Groceries", saved.title)
        assertEquals(listOf("Milk"), itemsOf(saved.id!!).map { it.text })
        assertEquals(listOf(tag), tagsOf(saved.id!!))
    }
}

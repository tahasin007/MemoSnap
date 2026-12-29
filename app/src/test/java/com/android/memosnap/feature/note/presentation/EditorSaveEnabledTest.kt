package com.android.memosnap.feature.note.presentation

import com.android.memosnap.DatabaseTest
import com.android.memosnap.feature.note.domain.model.ChecklistItem
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.presentation.addeditnote.AddEditNoteEvent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorSaveEnabledTest : DatabaseTest() {

    @Test
    fun `an empty new note cannot be saved`() {
        assertFalse(editorViewModel().canSave())
    }

    @Test
    fun `a new note needs only a title`() {
        val editor = editorViewModel()
        editor.onEvent(AddEditNoteEvent.EnteredTitle("Call the dentist"))
        assertTrue(editor.canSave())
    }

    @Test
    fun `a new note needs only a body`() {
        val editor = editorViewModel()
        editor.onEvent(AddEditNoteEvent.EnteredBody("Call the dentist"))
        assertTrue(editor.canSave())
    }

    @Test
    fun `a new note needs only an image`() {
        val editor = editorViewModel()
        editor.onEvent(AddEditNoteEvent.SelectImage(byteArrayOf(1)))
        assertTrue(editor.canSave())
    }

    @Test
    fun `a new checklist needs only an item with text`() {
        val editor = editorViewModel()
        editor.onEvent(AddEditNoteEvent.ConvertNoteType(NoteType.CHECKLIST))
        editor.onEvent(AddEditNoteEvent.AddChecklistItem())
        assertFalse(editor.canSave())

        editor.onEvent(AddEditNoteEvent.AddChecklistItem("Milk"))
        assertTrue(editor.canSave())
    }

    @Test
    fun `an unchanged note cannot be saved`() {
        val id = insertNote(note("Title", "Body"))
        assertFalse(editorViewModel(id).canSave())
    }

    @Test
    fun `converting an existing note to a checklist can be saved`() {
        val id = insertNote(note("Title", "Milk\nEggs"))
        val editor = editorViewModel(id)
        editor.onEvent(AddEditNoteEvent.ConvertNoteType(NoteType.CHECKLIST))
        assertTrue(editor.canSave())
    }

    @Test
    fun `ticking an item of an existing checklist can be saved`() {
        val id = insertNote(
            note("Groceries", noteType = NoteType.CHECKLIST),
            listOf(ChecklistItem(noteId = 0, text = "Milk"))
        )
        val editor = editorViewModel(id)
        val item = editor.noteState.value.checklistItems.single()
        editor.onEvent(AddEditNoteEvent.EditChecklistItem(0, item.copy(isCompleted = true)))
        assertTrue(editor.canSave())
    }
}

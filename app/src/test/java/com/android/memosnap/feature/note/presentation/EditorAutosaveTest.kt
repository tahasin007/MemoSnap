package com.android.memosnap.feature.note.presentation

import android.net.Uri
import com.android.memosnap.DatabaseTest
import com.android.memosnap.R
import com.android.memosnap.core.image.ImageStore
import com.android.memosnap.feature.note.domain.model.ChecklistItem
import com.android.memosnap.feature.note.domain.model.Note
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.presentation.addeditnote.AddEditNoteEvent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class EditorAutosaveTest : DatabaseTest() {

    private fun savedNotes(): List<Note> = runBlocking { noteRepository.getNotes().first() }

    private fun itemsOf(noteId: Int) = runBlocking {
        noteRepository.getChecklistItemsByNoteId(noteId).first()
    }

    @Test
    fun `edits are saved after a pause in typing`() {
        val editor = editorViewModel()
        editor.onEvent(AddEditNoteEvent.EnteredTitle("Call"))
        advanceTime(300)
        editor.onEvent(AddEditNoteEvent.EnteredTitle("Call the dentist"))
        advanceTime(300)
        assertEquals(emptyList<Note>(), savedNotes())

        advanceTime(300)
        assertEquals(listOf("Call the dentist"), savedNotes().map { it.title })
    }

    @Test
    fun `a new note is created once and then updated`() {
        val editor = editorViewModel()
        listOf("A", "AB", "ABC").forEach {
            editor.onEvent(AddEditNoteEvent.EnteredTitle(it))
            editor.saveNow()
        }
        awaitSaves()

        assertEquals(listOf("ABC"), savedNotes().map { it.title })
    }

    @Test
    fun `edits made just before leaving are saved`() {
        val editor = editorViewModel()
        editor.onEvent(AddEditNoteEvent.EnteredBody("Do not lose me"))
        close(editor)

        assertEquals(listOf("Do not lose me"), savedNotes().map { it.content })
    }

    @Test
    fun `an untouched note is not created`() {
        close(editorViewModel())
        assertEquals(emptyList<Note>(), savedNotes())
    }

    @Test
    fun `opening a note without editing keeps its last edited time`() {
        insertNote(note("Old").copy(updatedAt = 42))
        close(editorViewModel(savedNotes().single().id!!))
        assertEquals(42, savedNotes().single().updatedAt)
    }

    @Test
    fun `an image alone is enough to save`() {
        val editor = editorViewModel()
        editor.onEvent(AddEditNoteEvent.AddImage(photo()))
        close(editor)

        val fileName = savedNotes().single().imageFile
        assertTrue(ImageStore.file(app, fileName!!).exists())
    }

    @Test
    fun `an image that cannot be read is reported and changes nothing`() {
        val editor = editorViewModel()
        val notAnImage = File.createTempFile("broken", ".jpg", app.cacheDir)
        editor.onEvent(AddEditNoteEvent.AddImage(Uri.fromFile(notAnImage)))
        awaitSaves()
        assertEquals(R.string.add_image_failed, editor.uiState.value.userMessage)
        close(editor)
        assertEquals(emptyList<Note>(), savedNotes())
    }

    @Test
    fun `removing an image is saved`() {
        val id = insertNote(note("With image").copy(imageFile = "image.jpg"))
        val editor = editorViewModel(id)
        editor.onEvent(AddEditNoteEvent.RemoveImage)
        close(editor)
        assertNull(savedNotes().single().imageFile)
    }

    @Test
    fun `a checklist without title or body is saved, minus its blank items`() {
        val editor = editorViewModel()
        editor.onEvent(AddEditNoteEvent.ConvertNoteType(NoteType.CHECKLIST))
        editor.onEvent(AddEditNoteEvent.AddChecklistItem("Milk"))
        editor.onEvent(AddEditNoteEvent.AddChecklistItem())
        close(editor)

        assertEquals(listOf("Milk"), itemsOf(savedNotes().single().id!!).map { it.text })
    }

    @Test
    fun `ticking an item of an existing checklist is saved`() {
        val id = insertNote(
            note("Groceries", noteType = NoteType.CHECKLIST),
            listOf(ChecklistItem(noteId = 0, text = "Milk"))
        )
        val editor = editorViewModel(id)
        val item = editor.noteState.value.checklistItems.single()
        editor.onEvent(AddEditNoteEvent.EditChecklistItem(0, item.copy(isCompleted = true)))
        close(editor)

        assertEquals(listOf(true), itemsOf(id).map { it.isCompleted })
    }

    @Test
    fun `clearing a note and leaving deletes it, and undo brings the text back`() {
        val editor = editorViewModel(insertNote(note("Title", "Body")))
        editor.onEvent(AddEditNoteEvent.EnteredTitle(""))
        editor.onEvent(AddEditNoteEvent.EnteredBody(""))
        editor.saveNow()
        awaitSaves()
        assertEquals("kept while the editor is open", 1, savedNotes().size)

        close(editor)
        assertEquals(emptyList<Note>(), savedNotes())

        runBlocking { noteDeletion.undo() }
        assertEquals("Body", savedNotes().single().content)
    }

    @Test
    fun `a deleted note is not saved again when leaving`() {
        val editor = editorViewModel(insertNote(note("Title")))
        editor.onEvent(AddEditNoteEvent.EnteredTitle("Edited"))
        editor.onEvent(AddEditNoteEvent.DeleteNote)
        close(editor)

        assertEquals(emptyList<Note>(), savedNotes())
        assertNotNull(noteDeletion.undoable.value)
    }

    @Test
    fun `a new note can be deleted while it is being created`() {
        val editor = editorViewModel()
        editor.onEvent(AddEditNoteEvent.EnteredTitle("Oops"))
        editor.saveNow()
        editor.onEvent(AddEditNoteEvent.DeleteNote)
        close(editor)

        assertEquals(emptyList<Note>(), savedNotes())
    }

    @Test
    fun `discarding an empty new note offers no undo`() {
        close(editorViewModel())
        assertNull(noteDeletion.undoable.value)
    }
}

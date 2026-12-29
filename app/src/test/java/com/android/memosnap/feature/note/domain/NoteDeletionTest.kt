package com.android.memosnap.feature.note.domain

import com.android.memosnap.DatabaseTest
import com.android.memosnap.feature.note.domain.model.ChecklistItem
import com.android.memosnap.feature.note.domain.model.NoteType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoteDeletionTest : DatabaseTest() {

    private fun titles() = runBlocking { noteRepository.getNotes().first().map { it.title } }

    @Test
    fun `undo restores the note with its items and tags`() = runBlocking {
        val tag = insertTag("shopping")
        val original = note("Groceries", noteType = NoteType.CHECKLIST)
            .copy(updatedAt = 42, imageFile = "image.jpg")
        val id = insertNote(
            original,
            listOf(ChecklistItem(noteId = 0, text = "Milk", isCompleted = true)),
            listOf(tag.id!!)
        )

        noteDeletion.delete(id)
        assertEquals(emptyList<String>(), titles())
        noteDeletion.undo()

        val restored = noteRepository.getNotes().first().single()
        assertEquals(original.copy(id = restored.id), restored)
        val item = noteRepository.getChecklistItemsByNoteId(restored.id!!).first().single()
        assertEquals("Milk" to true, item.text to item.isCompleted)
        assertEquals(listOf(tag), noteRepository.getTagsByNoteId(restored.id!!).first())
    }

    @Test
    fun `undo does not overwrite a note created in the meantime`() = runBlocking {
        noteDeletion.delete(insertNote(note("Deleted")))
        insertNote(note("New"))

        noteDeletion.undo()

        assertEquals(setOf("Deleted", "New"), titles().toSet())
    }

    @Test
    fun `undo works when a tag was deleted in the meantime`() = runBlocking {
        val tag = insertTag("temporary")
        noteDeletion.delete(insertNote(note("Deleted"), tagIds = listOf(tag.id!!)))
        tagRepository.deleteNoteTag(tag)

        noteDeletion.undo()

        assertEquals(listOf("Deleted"), titles())
    }

    @Test
    fun `a dismissed deletion cannot be undone`() = runBlocking {
        noteDeletion.delete(insertNote(note("Deleted")))
        noteDeletion.dismissUndo(noteDeletion.undoable.value!!)

        noteDeletion.undo()

        assertNull(noteDeletion.undoable.value)
        assertEquals(emptyList<String>(), titles())
    }
}

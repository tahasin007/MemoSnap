package com.android.memosnap.feature.note.presentation

import com.android.memosnap.DatabaseTest
import com.android.memosnap.feature.note.presentation.addeditnote.AddEditNoteEvent
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class EditorDraftTest : DatabaseTest() {

    @Test
    fun `creating a tag keeps the unsaved tag selection`() {
        val work = insertTag("work")
        val editor = editorViewModel(insertNote(note("Note")))
        editor.onEvent(AddEditNoteEvent.AddTagToNote(listOf(work)))

        editor.onEvent(AddEditNoteEvent.CreateTag("home"))
        awaitUntil("the tag is created") { editor.tagsState.value.tags.size == 2 }
        settle()

        assertEquals(listOf(work), editor.tagsByNoteId.value.tags)
    }

    @Test
    fun `deleting a tag removes it from the draft without marking the note as edited`() {
        val work = insertTag("work")
        val id = insertNote(note("Note").copy(updatedAt = 42), tagIds = listOf(work.id!!))
        val editor = editorViewModel(id)
        assertEquals(listOf(work), editor.tagsByNoteId.value.tags)

        editor.onEvent(AddEditNoteEvent.DeleteTag(work))
        awaitUntil("the tag is deleted") { editor.tagsByNoteId.value.tags.isEmpty() }

        close(editor)
        assertEquals(42L, runBlocking { noteRepository.getNoteById(id) }?.updatedAt)
    }
}

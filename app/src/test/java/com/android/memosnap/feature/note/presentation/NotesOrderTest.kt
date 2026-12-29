package com.android.memosnap.feature.note.presentation

import com.android.memosnap.DatabaseTest
import com.android.memosnap.core.di.AppModule
import kotlinx.coroutines.runBlocking
import org.junit.Test

class NotesOrderTest : DatabaseTest() {

    @Test
    fun `notes are ordered by pinned, then last edited`() {
        insertNote(note("Edited last").copy(updatedAt = 3))
        insertNote(note("Pinned").copy(updatedAt = 1, isPinned = true))
        insertNote(note("Edited first").copy(updatedAt = 2))

        val notes = notesViewModel()
        awaitEquals(listOf("Pinned", "Edited last", "Edited first")) {
            notes.state.value.notes.map { it.title }
        }
    }

    @Test
    fun `saving a note moves it to the top`() {
        val old = note("Old").copy(updatedAt = 1)
        val id = insertNote(old)
        insertNote(note("Recent").copy(updatedAt = 2))

        runBlocking {
            AppModule.provideNoteUseCases(noteRepository)
                .saveNote(old.copy(id = id), emptyList(), emptyList())
        }

        val notes = notesViewModel()
        awaitEquals(listOf("Old", "Recent")) { notes.state.value.notes.map { it.title } }
    }
}

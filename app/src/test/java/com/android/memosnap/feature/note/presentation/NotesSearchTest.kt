package com.android.memosnap.feature.note.presentation

import com.android.memosnap.DatabaseTest
import com.android.memosnap.feature.note.domain.model.ChecklistItem
import com.android.memosnap.feature.note.domain.model.ChecklistProgress
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.presentation.notes.NotesEvent
import com.android.memosnap.feature.note.presentation.notes.NotesViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

class NotesSearchTest : DatabaseTest() {

    private fun NotesViewModel.search(query: String): List<String> {
        onEvent(NotesEvent.SetSearchQuery(query))
        settle(50)
        return state.value.notes.map { it.title }
    }

    @Test
    fun `tag search recovers after a query without results`() {
        val work = insertTag("work")
        insertNote(note("Report"), tagIds = listOf(work.id!!))
        val notes = notesViewModel()

        assertEquals(listOf("Report"), notes.search("#wo"))
        assertEquals(emptyList<String>(), notes.search("#wox"))
        assertEquals(listOf("Report"), notes.search("#wo"))
    }

    @Test
    fun `tag search is not limited to the previous results`() {
        val work = insertTag("work")
        val home = insertTag("home")
        insertNote(note("Report"), tagIds = listOf(work.id!!))
        insertNote(note("Laundry"), tagIds = listOf(home.id!!))
        val notes = notesViewModel()

        assertEquals(listOf("Report"), notes.search("#work"))
        assertEquals(listOf("Laundry"), notes.search("#home"))
    }

    @Test
    fun `an active tag search follows tag changes`() {
        val work = insertTag("work")
        val report = note("Report")
        val id = insertNote(report)
        val notes = notesViewModel()
        assertEquals(emptyList<String>(), notes.search("#work"))

        insertNote(report.copy(id = id), tagIds = listOf(work.id!!))

        awaitUntil("the tagged note appears") { notes.state.value.notes.size == 1 }
    }

    @Test
    fun `checklist progress is loaded for the cards`() {
        val id = insertNote(
            note("Groceries", noteType = NoteType.CHECKLIST),
            listOf(
                ChecklistItem(noteId = 0, text = "Milk", isCompleted = true),
                ChecklistItem(noteId = 0, text = "Eggs")
            )
        )

        assertEquals(
            mapOf(id to ChecklistProgress(noteId = id, total = 2, completed = 1)),
            notesViewModel().state.value.checklistProgressByNoteId
        )
    }
}

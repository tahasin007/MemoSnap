package com.android.memosnap.feature.note.presentation

import com.android.memosnap.DatabaseTest
import com.android.memosnap.feature.note.domain.model.ChecklistItem
import com.android.memosnap.feature.note.domain.model.ChecklistProgress
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.presentation.notes.NotesEvent
import com.android.memosnap.feature.note.presentation.notes.NotesViewModel
import org.junit.Test

class NotesSearchTest : DatabaseTest() {

    private fun NotesViewModel.assertSearch(query: String, vararg titles: String) {
        onEvent(NotesEvent.SetSearchQuery(query))
        awaitEquals(titles.toList()) { state.value.notes.map { it.title } }
    }

    @Test
    fun `tag search recovers after a query without results`() {
        val work = insertTag("work")
        insertNote(note("Report"), tagIds = listOf(work.id!!))
        val notes = notesViewModel()

        notes.assertSearch("#wo", "Report")
        notes.assertSearch("#wox")
        notes.assertSearch("#wo", "Report")
    }

    @Test
    fun `tag search is not limited to the previous results`() {
        val work = insertTag("work")
        val home = insertTag("home")
        insertNote(note("Report"), tagIds = listOf(work.id!!))
        insertNote(note("Laundry"), tagIds = listOf(home.id!!))
        val notes = notesViewModel()

        notes.assertSearch("#work", "Report")
        notes.assertSearch("#home", "Laundry")
    }

    @Test
    fun `an active tag search follows tag changes`() {
        val work = insertTag("work")
        val report = note("Report")
        val id = insertNote(report)
        val notes = notesViewModel()
        notes.assertSearch("#work")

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

        val notes = notesViewModel()
        awaitEquals(
            mapOf(id to ChecklistProgress(noteId = id, total = 2, completed = 1))
        ) { notes.state.value.checklistProgressByNoteId }
    }

    @Test
    fun `text is found across its formatting`() {
        insertNote(note("Trip", content = "Pack the **big** tent"))

        notesViewModel().assertSearch("the big tent", "Trip")
    }
}

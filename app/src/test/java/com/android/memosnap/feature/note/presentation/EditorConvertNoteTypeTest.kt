package com.android.memosnap.feature.note.presentation

import com.android.memosnap.DatabaseTest
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.presentation.addeditnote.AddEditNoteEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class EditorConvertNoteTypeTest : DatabaseTest() {

    @Test
    fun `converting a checklist to a note keeps the body and the items`() {
        val editor = editorViewModel()
        editor.onEvent(AddEditNoteEvent.ConvertNoteType(NoteType.CHECKLIST))
        editor.onEvent(AddEditNoteEvent.EnteredBody("For Saturday"))
        editor.onEvent(AddEditNoteEvent.AddChecklistItem("Milk"))
        editor.onEvent(AddEditNoteEvent.AddChecklistItem("Eggs"))

        editor.onEvent(AddEditNoteEvent.ConvertNoteType(NoteType.REGULAR))

        assertEquals("For Saturday\nMilk\nEggs", editor.noteState.value.content)
    }

    @Test
    fun `converting to a checklist and back restores the text`() {
        val editor = editorViewModel()
        editor.onEvent(AddEditNoteEvent.EnteredBody("Milk\nEggs"))

        editor.onEvent(AddEditNoteEvent.ConvertNoteType(NoteType.CHECKLIST))
        editor.onEvent(AddEditNoteEvent.ConvertNoteType(NoteType.REGULAR))

        assertEquals("Milk\nEggs", editor.noteState.value.content)
    }

    @Test
    fun `converting a list to a checklist drops the bullets but keeps other formatting`() {
        val editor = editorViewModel()
        editor.onEvent(AddEditNoteEvent.EnteredBody("- Milk\n2. **Eggs**\nBread"))

        editor.onEvent(AddEditNoteEvent.ConvertNoteType(NoteType.CHECKLIST))

        assertEquals(
            listOf("Milk", "**Eggs**", "Bread"),
            editor.noteState.value.checklistItems.map { it.text }
        )
    }
}

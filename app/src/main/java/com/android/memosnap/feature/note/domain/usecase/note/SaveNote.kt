package com.android.memosnap.feature.note.domain.usecase.note

import com.android.memosnap.feature.note.domain.model.ChecklistItem
import com.android.memosnap.feature.note.domain.model.Note
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.domain.repository.NoteRepository
import javax.inject.Inject

class SaveNote @Inject constructor(
    private val repository: NoteRepository
) {
    /** Saves the note together with its checklist items and tags, and returns the note id. */
    suspend operator fun invoke(
        note: Note,
        checklistItems: List<ChecklistItem>,
        tagIds: List<Int>
    ): Int {
        val items = if (note.noteType == NoteType.CHECKLIST) {
            checklistItems.filter { it.text.isNotBlank() }
        } else {
            emptyList()
        }
        return repository.saveNote(
            note.copy(updatedAt = System.currentTimeMillis()),
            items,
            tagIds
        )
    }
}

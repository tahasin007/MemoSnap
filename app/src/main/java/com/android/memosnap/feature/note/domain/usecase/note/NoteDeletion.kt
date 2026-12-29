package com.android.memosnap.feature.note.domain.usecase.note

import com.android.memosnap.feature.note.domain.model.DeletedNote
import com.android.memosnap.feature.note.domain.repository.NoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import javax.inject.Inject
import javax.inject.Singleton

/** Deletes notes and keeps the last one in memory, so that the user can undo it. */
@Singleton
class NoteDeletion @Inject constructor(
    private val repository: NoteRepository
) {
    private val _undoable = MutableStateFlow<DeletedNote?>(null)
    val undoable: StateFlow<DeletedNote?> = _undoable.asStateFlow()

    suspend fun delete(noteId: Int) {
        _undoable.value = repository.deleteNote(noteId) ?: return
    }

    suspend fun undo() {
        val deleted = _undoable.getAndUpdate { null } ?: return
        // SQLite may already have given the old id to another note, so it must not be reused.
        repository.saveNote(
            note = deleted.note.copy(id = null),
            checklistItems = deleted.checklistItems.map { it.copy(id = 0) },
            tagIds = deleted.tagIds
        )
    }

    fun dismissUndo(deleted: DeletedNote) {
        _undoable.compareAndSet(deleted, null)
    }
}

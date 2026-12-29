package com.android.memosnap.feature.note.domain.repository

import com.android.memosnap.feature.note.domain.model.ChecklistItem
import com.android.memosnap.feature.note.domain.model.ChecklistProgress
import com.android.memosnap.feature.note.domain.model.DeletedNote
import com.android.memosnap.feature.note.domain.model.Note
import com.android.memosnap.feature.note.domain.model.NotePriority
import com.android.memosnap.feature.note.domain.model.NoteTag
import com.android.memosnap.feature.note.domain.model.NoteTagLink
import com.android.memosnap.feature.note.domain.model.NoteType
import kotlinx.coroutines.flow.Flow

interface NoteRepository {

    fun getNotes(): Flow<List<Note>>

    fun getFilteredNotes(
        categoryId: Int?,
        noteType: NoteType?,
        isCompleted: Boolean?,
        tagId: Int?,
        pinnedOnly: Boolean
    ): Flow<List<Note>>

    fun getTagLinks(): Flow<List<NoteTagLink>>

    fun getChecklistProgress(): Flow<List<ChecklistProgress>>

    fun getNotesByCategory(categoryId: Int): Flow<List<Note>>

    suspend fun getNoteById(noteId: Int): Note?

    /** The names of all image files that notes use. */
    suspend fun getImageFiles(): List<String>

    suspend fun saveNote(note: Note, checklistItems: List<ChecklistItem>, tagIds: List<Int>): Int

    /** Returns what was deleted, or null if there is no such note. */
    suspend fun deleteNote(noteId: Int): DeletedNote?

    fun getTagsByNoteId(noteId: Int): Flow<List<NoteTag>>



    fun getChecklistItemsByNoteId(noteId: Int): Flow<List<ChecklistItem>>



    suspend fun toggleNoteCompletion(noteId: Int, isCompleted: Boolean, completedAt: Long?)

    suspend fun setNoteCategory(noteId: Int, categoryId: Int?)

    suspend fun updateNotePriority(noteId: Int, priority: NotePriority)

    suspend fun setNoteDueDate(noteId: Int, dueAt: Long?)

    suspend fun setNoteType(noteId: Int, noteType: NoteType)
}
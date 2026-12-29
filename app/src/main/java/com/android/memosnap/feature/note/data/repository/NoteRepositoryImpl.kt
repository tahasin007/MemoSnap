package com.android.memosnap.feature.note.data.repository

import androidx.room.withTransaction
import com.android.memosnap.core.database.AppDatabase
import com.android.memosnap.feature.note.data.model.toDomain
import com.android.memosnap.feature.note.data.model.toEntity
import com.android.memosnap.feature.note.domain.model.ChecklistItem
import com.android.memosnap.feature.note.domain.model.ChecklistProgress
import com.android.memosnap.feature.note.domain.model.DeletedNote
import com.android.memosnap.feature.note.domain.model.Note
import com.android.memosnap.feature.note.domain.model.NotePriority
import com.android.memosnap.feature.note.domain.model.NoteTag
import com.android.memosnap.feature.note.domain.model.NoteTagLink
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.domain.repository.NoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NoteRepositoryImpl(
    private val db: AppDatabase
) : NoteRepository {

    private val dao = db.noteDao
    private val checklistItemDao = db.checklistItemDao

    override fun getNotes(): Flow<List<Note>> = dao.getNotes().map { list ->
        list.map { it.toDomain() }
    }

    override fun getFilteredNotes(
        categoryId: Int?,
        noteType: NoteType?,
        isCompleted: Boolean?,
        tagId: Int?,
        pinnedOnly: Boolean
    ): Flow<List<Note>> = dao.getFilteredNotes(
        categoryId = categoryId,
        noteType = noteType?.name,
        isCompleted = isCompleted,
        tagId = tagId,
        pinnedOnly = pinnedOnly
    ).map { list -> list.map { it.toDomain() } }

    override fun getTagLinks(): Flow<List<NoteTagLink>> =
        dao.getTagLinks()

    override fun getChecklistProgress(): Flow<List<ChecklistProgress>> =
        dao.getChecklistProgress()

    override fun getNotesByCategory(categoryId: Int): Flow<List<Note>> =
        dao.getNotesByCategory(categoryId).map { list -> list.map { it.toDomain() } }

    override suspend fun getNoteById(noteId: Int): Note? = dao.getNoteById(noteId)?.toDomain()

    override suspend fun getImageFiles(): List<String> = dao.getImageFiles()

    override suspend fun saveNote(
        note: Note,
        checklistItems: List<ChecklistItem>,
        tagIds: List<Int>
    ): Int = db.withTransaction {
        val insertedId = dao.upsertNote(note.toEntity())
        val noteId = note.id ?: insertedId.toInt()

        checklistItemDao.deleteItemsByNoteId(noteId)
        checklistItemDao.insertItems(
            checklistItems.mapIndexed { index, item ->
                item.copy(noteId = noteId, sortOrder = index).toEntity()
            }
        )

        dao.deleteTagLinksByNoteId(noteId)
        dao.insertTagLinks(noteId, tagIds)

        noteId
    }

    override suspend fun deleteNote(noteId: Int): DeletedNote? = db.withTransaction {
        val note = dao.getNoteById(noteId) ?: return@withTransaction null
        val deleted = DeletedNote(
            note = note.toDomain(),
            checklistItems = checklistItemDao.getItems(noteId).map { it.toDomain() },
            tagIds = dao.getTagIds(noteId)
        )
        dao.deleteNoteById(noteId)
        deleted
    }

    override fun getTagsByNoteId(noteId: Int): Flow<List<NoteTag>> =
        dao.getTagsByNoteId(noteId).map { list -> list.map { it.toDomain() } }

    override fun getChecklistItemsByNoteId(noteId: Int): Flow<List<ChecklistItem>> =
        checklistItemDao.getItemsByNoteId(noteId).map { list -> list.map { it.toDomain() } }

    override suspend fun toggleNoteCompletion(
        noteId: Int,
        isCompleted: Boolean,
        completedAt: Long?
    ) {
        dao.updateNoteCompletion(noteId, isCompleted, completedAt)
    }

    override suspend fun setNoteCategory(noteId: Int, categoryId: Int?) {
        dao.updateNoteCategory(noteId, categoryId)
    }

    override suspend fun updateNotePriority(noteId: Int, priority: NotePriority) {
        dao.updateNotePriority(noteId, priority)
    }

    override suspend fun setNoteDueDate(noteId: Int, dueAt: Long?) {
        dao.updateNoteDueDate(noteId, dueAt)
    }

    override suspend fun setNoteType(noteId: Int, noteType: NoteType) {
        dao.updateNoteType(noteId, noteType)
    }
}
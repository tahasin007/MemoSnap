package com.android.memosnap.feature.note.domain.model

data class Note(
    val title: String,
    val content: String,
    val dateCreated: String,
    val color: Int,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val imageFile: String? = null,
    val categoryId: Int? = null,
    val priority: NotePriority = NotePriority.NONE,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val dueAt: Long? = null,
    val reminderAt: Long? = null,
    val noteType: NoteType = NoteType.REGULAR,
    val updatedAt: Long = 0,
    val id: Int? = null
)

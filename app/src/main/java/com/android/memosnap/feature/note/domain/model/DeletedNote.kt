package com.android.memosnap.feature.note.domain.model

/** Everything needed to bring a deleted note back. */
data class DeletedNote(
    val note: Note,
    val checklistItems: List<ChecklistItem>,
    val tagIds: List<Int>
)

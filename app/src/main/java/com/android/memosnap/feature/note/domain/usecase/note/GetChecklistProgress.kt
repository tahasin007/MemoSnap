package com.android.memosnap.feature.note.domain.usecase.note

import com.android.memosnap.feature.note.domain.repository.NoteRepository

class GetChecklistProgress(
    private val repository: NoteRepository
) {
    operator fun invoke() = repository.getChecklistProgress()
}

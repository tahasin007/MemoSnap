package com.android.memosnap.feature.note.domain.usecase.note

import com.android.memosnap.feature.note.domain.repository.NoteRepository

class GetTagLinks(
    private val repository: NoteRepository
) {
    operator fun invoke() = repository.getTagLinks()
}

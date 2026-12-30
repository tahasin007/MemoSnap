package com.android.memosnap.feature.note.presentation.archivednotes

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.memosnap.feature.note.domain.model.Note
import com.android.memosnap.feature.note.domain.model.NoteTag
import com.android.memosnap.feature.note.domain.repository.NoteRepository
import com.android.memosnap.feature.note.domain.usecase.note.ToggleNoteCompletion
import com.android.memosnap.feature.note.presentation.shared.state.NotesState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ArchivedNotesViewModel @Inject constructor(
    noteRepository: NoteRepository,
    private val toggleNoteCompletion: ToggleNoteCompletion
) : ViewModel() {
    private val _state = mutableStateOf(NotesState())
    val state: State<NotesState> = _state

    init {
        combine(
            noteRepository.getNotes(),
            noteRepository.getTagLinks(),
            noteRepository.getChecklistProgress()
        ) { notes, tagLinks, progress ->
            NotesState(
                notes = notes.filter { it.isArchived },
                tagsByNoteId = tagLinks.groupBy(
                    keySelector = { it.noteId },
                    valueTransform = { NoteTag(name = it.tagName, id = it.tagId) }
                ),
                checklistProgressByNoteId = progress.associateBy { it.noteId }
            )
        }.onEach { _state.value = it }.launchIn(viewModelScope)
    }

    fun setCompleted(note: Note, isCompleted: Boolean) {
        val noteId = note.id ?: return
        viewModelScope.launch { toggleNoteCompletion(noteId, isCompleted) }
    }
}

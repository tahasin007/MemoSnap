package com.android.memosnap.feature.note.presentation.notes

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.memosnap.feature.note.domain.model.NoteTag
import com.android.memosnap.feature.note.domain.repository.CategoryRepository
import com.android.memosnap.feature.note.domain.repository.NoteRepository
import com.android.memosnap.feature.note.domain.repository.NoteTagRepository
import com.android.memosnap.feature.note.domain.usecase.note.ToggleNoteCompletion
import com.android.memosnap.feature.note.presentation.shared.state.NotesState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotesViewModel @Inject constructor(
    private val noteRepository: NoteRepository,
    private val categoryRepository: CategoryRepository,
    private val noteTagRepository: NoteTagRepository,
    private val toggleNoteCompletion: ToggleNoteCompletion
) : ViewModel() {

    private val _state = mutableStateOf(NotesState())
    val state: State<NotesState> = _state

    private var getNotesJob: Job? = null
    private var getCategoriesJob: Job? = null
    private var getTagsJob: Job? = null
    private var sourceNotes: List<com.android.memosnap.feature.note.domain.model.Note> = emptyList()

    init {
        getCategories()
        getTags()
        getNotes()
        observeCardMetadata()
    }

    fun onEvent(event: NotesEvent) {
        when (event) {
            is NotesEvent.SetSearchQuery -> {
                _state.value = _state.value.copy(searchQuery = event.query)
                updateVisibleNotes()
            }

            is NotesEvent.SetCategoryFilter -> {
                _state.value = _state.value.copy(categoryFilter = event.categoryId)
                getNotes()
            }

            is NotesEvent.SetTagFilter -> {
                _state.value = _state.value.copy(tagFilter = event.tag)
                getNotes()
            }

            is NotesEvent.SetTypeFilter -> {
                _state.value = _state.value.copy(typeFilter = event.type)
                getNotes()
            }

            is NotesEvent.SetCompletionFilter -> {
                _state.value = _state.value.copy(completionFilter = event.isCompleted)
                getNotes()
            }

            is NotesEvent.SetPinnedOnly -> {
                _state.value = _state.value.copy(pinnedOnly = event.pinnedOnly)
                getNotes()
            }

            is NotesEvent.SetSmartSectionsEnabled -> {
                _state.value = _state.value.copy(smartSectionsEnabled = event.enabled)
            }

            is NotesEvent.ToggleCompletion -> {
                viewModelScope.launch {
                    toggleNoteCompletion(event.noteId, event.isCompleted)
                }
            }

            NotesEvent.ClearFilters -> {
                _state.value = _state.value.copy(
                    categoryFilter = null,
                    tagFilter = null,
                    typeFilter = null,
                    completionFilter = null,
                    pinnedOnly = false,
                    smartSectionsEnabled = false,
                    searchQuery = ""
                )
                getNotes()
            }
        }
    }

    private fun getNotes() {
        getNotesJob?.cancel()

        getNotesJob = noteRepository.getFilteredNotes(
            categoryId = _state.value.categoryFilter,
            noteType = _state.value.typeFilter,
            isCompleted = _state.value.completionFilter,
            tagId = _state.value.tagFilter?.id,
            pinnedOnly = _state.value.pinnedOnly
        ).onEach { notes ->
            sourceNotes = notes
            updateVisibleNotes()
        }.launchIn(viewModelScope)
    }

    private fun updateVisibleNotes() {
        val query = _state.value.searchQuery.trim()
        val visibleNotes = if (query.isBlank()) {
            sourceNotes
        } else if (query.startsWith("#")) {
            val tagQuery = query.removePrefix("#").trim()
            if (tagQuery.isBlank()) {
                sourceNotes
            } else {
                sourceNotes.filter { note ->
                    val noteId = note.id ?: return@filter false
                    _state.value.tagsByNoteId[noteId]
                        ?.any { tag -> tag.name.contains(tagQuery, ignoreCase = true) } == true
                }
            }
        } else {
            sourceNotes.filter { note ->
                note.title.contains(query, ignoreCase = true) ||
                        note.content.contains(query, ignoreCase = true)
            }
        }

        _state.value = _state.value.copy(notes = visibleNotes)
    }

    // Covers every note, not just the visible ones: tag search filters on this data.
    private fun observeCardMetadata() {
        noteRepository.getTagLinks().onEach { links ->
            val tagsByNoteId = links.groupBy(
                keySelector = { it.noteId },
                valueTransform = { NoteTag(name = it.tagName, id = it.tagId) }
            )
            _state.value = _state.value.copy(tagsByNoteId = tagsByNoteId)
            updateVisibleNotes()
        }.launchIn(viewModelScope)

        noteRepository.getChecklistProgress().onEach { progressList ->
            _state.value = _state.value.copy(
                checklistProgressByNoteId = progressList.associateBy { it.noteId }
            )
        }.launchIn(viewModelScope)
    }

    private fun getCategories() {
        getCategoriesJob?.cancel()
        getCategoriesJob = categoryRepository.getAllCategories().onEach { categories ->
            _state.value = _state.value.copy(categories = categories)
            val filter = _state.value.categoryFilter
            if (filter != null && categories.none { it.id == filter }) {
                _state.value = _state.value.copy(categoryFilter = null)
                getNotes()
            }
        }.launchIn(viewModelScope)
    }

    private fun getTags() {
        getTagsJob?.cancel()
        getTagsJob = noteTagRepository.getNoteTags().onEach { tags ->
            _state.value = _state.value.copy(tags = tags)
        }.launchIn(viewModelScope)
    }
}
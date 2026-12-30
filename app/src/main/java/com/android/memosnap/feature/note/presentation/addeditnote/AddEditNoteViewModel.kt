package com.android.memosnap.feature.note.presentation.addeditnote

import android.net.Uri
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.memosnap.R
import com.android.memosnap.core.di.ApplicationScope
import com.android.memosnap.core.image.ImageStore
import com.android.memosnap.feature.note.domain.model.Category
import com.android.memosnap.feature.note.domain.model.ChecklistItem
import com.android.memosnap.feature.note.domain.model.NotePriority
import com.android.memosnap.feature.note.domain.model.NoteTag
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.domain.repository.CategoryRepository
import com.android.memosnap.feature.note.domain.usecase.note.NoteDeletion
import com.android.memosnap.feature.note.domain.usecase.note.SaveNote
import com.android.memosnap.feature.note.domain.repository.NoteRepository
import com.android.memosnap.feature.note.domain.repository.NoteTagRepository
import com.android.memosnap.feature.note.presentation.shared.state.NoteTagsState
import com.android.memosnap.feature.note.util.Markdown
import com.android.memosnap.feature.note.util.NoteUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

@HiltViewModel
class AddEditNoteViewModel @Inject constructor(
    private val noteRepository: NoteRepository,
    private val categoryRepository: CategoryRepository,
    private val noteTagRepository: NoteTagRepository,
    private val saveNote: SaveNote,
    private val noteDeletion: NoteDeletion,
    private val imageStore: ImageStore,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _noteState = mutableStateOf(AddEditNoteState())
    val noteState: State<AddEditNoteState> = _noteState

    private val _tagsState = mutableStateOf(NoteTagsState())
    val tagsState: State<NoteTagsState> = _tagsState

    private val _tagsByNoteId = mutableStateOf(NoteTagsState())
    val tagsByNoteId: State<NoteTagsState> = _tagsByNoteId

    private val _uiState = mutableStateOf(AddEditNoteUIState())
    val uiState: State<AddEditNoteUIState> = _uiState

    private val _categories = mutableStateOf<List<Category>>(emptyList())
    val categories: State<List<Category>> = _categories

    /** What the database holds. The draft needs saving whenever it differs from this. */
    private var savedDraft = Draft()
    private val saveMutex = Mutex()
    private var autosaveJob: Job? = null
    private var isDeleted = false

    private var getNoteTagsJob: Job? = null
    private var getCategoriesJob: Job? = null

    init {
        val noteId = savedStateHandle.get<Int>(NOTE_ID) ?: -1
        val noteTypeArg = savedStateHandle.get<String>("noteType") ?: NoteType.REGULAR.name
        val createModeArg = savedStateHandle.get<String>("createMode") ?: "NOTE"
        setNoteState(noteId)

        if (noteId == -1) {
            val parsedType = when (createModeArg.uppercase()) {
                "CHECKLIST" -> NoteType.CHECKLIST
                else -> runCatching { NoteType.valueOf(noteTypeArg) }.getOrDefault(NoteType.REGULAR)
            }
            _noteState.value = _noteState.value.copy(noteType = parsedType)

            if (createModeArg.equals("PHOTO", ignoreCase = true)) {
                _uiState.value = _uiState.value.copy(openImagePickerOnStart = true)
            } else {
                _uiState.value = _uiState.value.copy(focusTitleOnStart = true)
            }
        }
        savedDraft = currentDraft()

        getNoteTags()
        getCategories()
    }

    fun consumeOpenImagePickerRequest() {
        if (_uiState.value.openImagePickerOnStart) {
            _uiState.value = _uiState.value.copy(openImagePickerOnStart = false)
        }
    }

    fun consumeFocusTitleRequest() {
        _uiState.value = _uiState.value.copy(focusTitleOnStart = false)
    }

    fun consumeUserMessage() {
        if (_uiState.value.userMessage != null) {
            _uiState.value = _uiState.value.copy(userMessage = null)
        }
    }

    fun onEvent(event: AddEditNoteEvent) {
        when (event) {
            is AddEditNoteEvent.ChangeColor -> changeColor(event.color)
            is AddEditNoteEvent.EnteredBody -> enterBody(event.body)
            is AddEditNoteEvent.EnteredTitle -> enterTitle(event.title)
            is AddEditNoteEvent.ChangeColorPickerVisibility -> changeColorPickerVisibility(event.isVisible)
            is AddEditNoteEvent.ChangePinnedStatus -> changePinnedStatus(event.isPinned)
            is AddEditNoteEvent.ChangeArchiveStatus -> changeArchiveStatus(event.isArchived)
            is AddEditNoteEvent.AddImage -> addImage(event.uri)
            is AddEditNoteEvent.RemoveImage -> removeImage()
            is AddEditNoteEvent.DeleteNote -> deleteNote()
            is AddEditNoteEvent.AddTagToNote -> addTagToNote(event.tags)
            is AddEditNoteEvent.CreateTag -> createTag(event.name)
            is AddEditNoteEvent.DeleteTag -> deleteTag(event.tag)
            is AddEditNoteEvent.AddChecklistItem -> addChecklistItem(event.text)
            is AddEditNoteEvent.EditChecklistItem -> editChecklistItem(event.index, event.item)
            is AddEditNoteEvent.RemoveChecklistItem -> removeChecklistItem(event.index)
            is AddEditNoteEvent.MoveChecklistItem -> moveChecklistItem(
                event.fromIndex,
                event.toIndex
            )

            is AddEditNoteEvent.SetCategory -> setCategory(event.categoryId)
            is AddEditNoteEvent.SetPriority -> setPriority(event.priority)
            is AddEditNoteEvent.SetDueDate -> setDueDate(event.dueAt)
            is AddEditNoteEvent.SetReminder -> setReminder(event.reminderAt)
            is AddEditNoteEvent.ConvertNoteType -> convertNoteType(event.noteType)
        }
        scheduleAutosave()
    }

    /** Saves pending edits now, without waiting for the autosave delay. */
    fun saveNow() {
        autosaveJob?.cancel()
        // Not viewModelScope: the save has to finish even when the screen is already gone.
        applicationScope.launch {
            saveMutex.withLock { saveDraft() }
        }
    }

    override fun onCleared() {
        applicationScope.launch {
            saveMutex.withLock {
                val note = _noteState.value
                if (note.id != null && !note.hasContent() && !isDeleted) {
                    noteDeletion.delete(note.id)
                } else {
                    saveDraft()
                }
            }
        }
    }

    private fun scheduleAutosave() {
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(AUTOSAVE_DELAY_MILLIS)
            saveNow()
        }
    }

    private suspend fun saveDraft() {
        val draft = currentDraft()
        if (isDeleted || draft == savedDraft || !draft.note.hasContent()) return
        try {
            val noteId = saveNote(
                note = draft.note.toNote(),
                checklistItems = draft.note.checklistItems,
                tagIds = draft.tags.mapNotNull { it.id }
            )
            savedDraft = draft.copy(note = draft.note.copy(id = noteId))
            if (_noteState.value.id == null) {
                _noteState.value = _noteState.value.copy(id = noteId)
                // Reopens this note, not a blank one, if the system kills the app.
                savedStateHandle[NOTE_ID] = noteId
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _uiState.value = _uiState.value.copy(
                userMessage = R.string.save_failed
            )
        }
    }

    private fun currentDraft() = Draft(_noteState.value, _tagsByNoteId.value.tags)

    private fun addTagToNote(tags: List<NoteTag>) {
        _tagsByNoteId.value = _tagsByNoteId.value.copy(tags = tags)
    }

    private fun createTag(name: String) {
        val normalized = name.trim()
        if (normalized.isBlank()) return

        val exists = _tagsState.value.tags.any { it.name.equals(normalized, ignoreCase = true) }
        if (exists) return

        viewModelScope.launch {
            noteTagRepository.insertNoteTag(NoteTag(name = normalized))
        }
    }

    private fun deleteTag(tag: NoteTag) {
        viewModelScope.launch {
            noteTagRepository.deleteNoteTag(tag)
            _tagsByNoteId.value = _tagsByNoteId.value.copy(
                tags = _tagsByNoteId.value.tags.filterNot { selected -> selected.id == tag.id }
            )
            savedDraft = savedDraft.copy(tags = savedDraft.tags.filterNot { it.id == tag.id })
        }
    }

    private fun changeColor(color: Int) {
        if (color != _noteState.value.color) {
            _noteState.value = _noteState.value.copy(color = color)
        }
    }

    private fun changeColorPickerVisibility(isVisible: Boolean) {
        if (isVisible != _uiState.value.isColorPickerOpen) {
            _uiState.value = _uiState.value.copy(isColorPickerOpen = isVisible)
        }
    }

    private fun addImage(uri: Uri) {
        applicationScope.launch {
            // Holding the lock makes the last save wait for the image if the user leaves right away.
            saveMutex.withLock {
                val fileName = imageStore.import(uri)
                if (fileName != null) {
                    _noteState.value = _noteState.value.copy(imageFile = fileName)
                } else {
                    _uiState.value = _uiState.value.copy(userMessage = R.string.add_image_failed)
                }
            }
            saveNow()
        }
    }

    private fun removeImage() {
        _noteState.value = _noteState.value.copy(imageFile = null)
    }

    private fun enterTitle(title: String) {
        if (title != _noteState.value.title) {
            _noteState.value = _noteState.value.copy(title = title)
        }
    }

    private fun enterBody(content: String) {
        if (content != _noteState.value.content) {
            _noteState.value = _noteState.value.copy(content = content)
        }
    }

    private fun changePinnedStatus(isPinned: Boolean) {
        if (isPinned != _noteState.value.isPinned) {
            _noteState.value = _noteState.value.copy(isPinned = isPinned)
        }
    }

    private fun changeArchiveStatus(isArchived: Boolean) {
        if (isArchived != _noteState.value.isArchived) {
            _noteState.value = _noteState.value.copy(isArchived = isArchived)
        }
    }

    private fun addChecklistItem(text: String) {
        val items = _noteState.value.checklistItems.toMutableList()
        items.add(
            ChecklistItem(
                noteId = _noteState.value.id ?: 0,
                text = text,
                sortOrder = items.size
            )
        )
        _noteState.value = _noteState.value.copy(checklistItems = normalizeChecklistItems(items))
    }

    private fun editChecklistItem(index: Int, item: ChecklistItem) {
        val items = _noteState.value.checklistItems.toMutableList()
        if (index in items.indices) {
            items[index] = item
            _noteState.value =
                _noteState.value.copy(checklistItems = normalizeChecklistItems(items))
        }
    }

    private fun removeChecklistItem(index: Int) {
        val items = _noteState.value.checklistItems.toMutableList()
        if (index in items.indices) {
            items.removeAt(index)
            _noteState.value =
                _noteState.value.copy(checklistItems = normalizeChecklistItems(items))
        }
    }

    private fun moveChecklistItem(fromIndex: Int, toIndex: Int) {
        val items = _noteState.value.checklistItems.toMutableList()
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) {
            return
        }
        val moved = items.removeAt(fromIndex)
        items.add(toIndex, moved)
        _noteState.value = _noteState.value.copy(checklistItems = normalizeChecklistItems(items))
    }

    private fun setCategory(categoryId: Int?) {
        if (_noteState.value.categoryId != categoryId) {
            _noteState.value = _noteState.value.copy(categoryId = categoryId)
        }
    }

    private fun setPriority(priority: NotePriority) {
        if (_noteState.value.priority != priority) {
            _noteState.value = _noteState.value.copy(priority = priority)
        }
    }

    private fun setDueDate(dueAt: Long?) {
        if (_noteState.value.dueAt != dueAt) {
            _noteState.value = _noteState.value.copy(dueAt = dueAt)
        }
    }

    private fun setReminder(reminderAt: Long?) {
        if (_noteState.value.reminderAt != reminderAt) {
            _noteState.value = _noteState.value.copy(reminderAt = reminderAt)
        }
    }

    private fun convertNoteType(noteType: NoteType) {
        if (_noteState.value.noteType != noteType) {
            when (noteType) {
                NoteType.CHECKLIST -> {
                    val lines = _noteState.value.content
                        .lineSequence()
                        // Items of a list become items of the checklist, without their bullets.
                        .map { it.removePrefix(Markdown.prefixOf(it)?.text.orEmpty()).trim() }
                        .filter { it.isNotEmpty() }
                        .toList()

                    val checklistItems = lines.mapIndexed { index, line ->
                        ChecklistItem(
                            noteId = _noteState.value.id ?: 0,
                            text = line,
                            sortOrder = index
                        )
                    }

                    _noteState.value = _noteState.value.copy(
                        noteType = NoteType.CHECKLIST,
                        content = "",
                        checklistItems = normalizeChecklistItems(checklistItems)
                    )
                }

                NoteType.REGULAR -> {
                    val itemsText = _noteState.value.checklistItems
                        .joinToString(separator = "\n") { it.text.trim() }
                        .trimEnd()
                    val mergedContent = listOf(_noteState.value.content, itemsText)
                        .filter { it.isNotBlank() }
                        .joinToString(separator = "\n")

                    _noteState.value = _noteState.value.copy(
                        noteType = NoteType.REGULAR,
                        content = mergedContent,
                        checklistItems = emptyList()
                    )
                }
            }
        }
    }

    private fun normalizeChecklistItems(items: List<ChecklistItem>): List<ChecklistItem> {
        return items.mapIndexed { index, checklistItem ->
            checklistItem.copy(sortOrder = index)
        }
    }

    private fun deleteNote() {
        isDeleted = true
        applicationScope.launch {
            // Waits for a running save, which may be the one that gives the note its id.
            saveMutex.withLock {
                _noteState.value.id?.let { noteDeletion.delete(it) }
            }
        }
    }

    private fun setNoteState(noteId: Int?) {
        if (noteId != null && noteId != -1) {
            viewModelScope.launch {
                noteRepository.getNoteById(noteId)?.also { note ->
                    // Read once: observing these would overwrite unsaved edits on any table change.
                    val noteTags = noteRepository.getTagsByNoteId(noteId).first()
                    val checklistItems =
                        normalizeChecklistItems(noteRepository.getChecklistItemsByNoteId(noteId).first())

                    _tagsByNoteId.value = _tagsByNoteId.value.copy(tags = noteTags)
                    _noteState.value = _noteState.value.copy(
                        title = note.title,
                        content = note.content,
                        dateCreated = note.dateCreated,
                        color = note.color,
                        isPinned = note.isPinned,
                        isArchived = note.isArchived,
                        imageFile = note.imageFile,
                        categoryId = note.categoryId,
                        priority = note.priority,
                        isCompleted = note.isCompleted,
                        completedAt = note.completedAt,
                        dueAt = note.dueAt,
                        reminderAt = note.reminderAt,
                        noteType = note.noteType,
                        checklistItems = checklistItems,
                        id = noteId
                    )
                    savedDraft = currentDraft()
                }
            }
        }

        if (_noteState.value.dateCreated.isEmpty()) {
            _noteState.value = _noteState.value.copy(
                dateCreated = NoteUtils.getCurrentFormattedDate()
            )
        }
    }

    private fun getNoteTags() {
        getNoteTagsJob?.cancel()
        getNoteTagsJob = noteTagRepository.getNoteTags().onEach { noteTags ->
            _tagsState.value = _tagsState.value.copy(tags = noteTags)
        }.launchIn(viewModelScope)
    }

    private fun getCategories() {
        getCategoriesJob?.cancel()
        getCategoriesJob = categoryRepository.getAllCategories().onEach { loaded ->
            _categories.value = loaded
        }.launchIn(viewModelScope)
    }

    private data class Draft(
        val note: AddEditNoteState = AddEditNoteState(),
        val tags: List<NoteTag> = emptyList()
    )

    private companion object {
        const val NOTE_ID = "noteId"
        const val AUTOSAVE_DELAY_MILLIS = 500L
    }
}

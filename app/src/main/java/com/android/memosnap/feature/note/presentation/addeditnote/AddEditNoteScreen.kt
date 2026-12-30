package com.android.memosnap.feature.note.presentation.addeditnote

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavController
import com.android.memosnap.R
import com.android.memosnap.core.component.LocalSnackbarHostState
import com.android.memosnap.core.theme.NoteColor
import com.android.memosnap.feature.note.domain.model.NoteTag
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.presentation.addeditnote.components.AddEditNoteAppBar
import com.android.memosnap.feature.note.presentation.addeditnote.components.ChecklistEditorSection
import com.android.memosnap.feature.note.presentation.addeditnote.components.ColorPickerSheet
import com.android.memosnap.feature.note.presentation.addeditnote.components.DueDatePicker
import com.android.memosnap.feature.note.presentation.addeditnote.components.DueDateRow
import com.android.memosnap.feature.note.presentation.addeditnote.components.FormattingBar
import com.android.memosnap.feature.note.presentation.addeditnote.components.NoteMetadataRow
import com.android.memosnap.feature.note.presentation.addeditnote.components.NoteTextField
import com.android.memosnap.feature.note.presentation.addeditnote.components.SelectedImagePreview
import com.android.memosnap.feature.note.presentation.addeditnote.components.TagListPopup
import com.android.memosnap.feature.note.presentation.addeditnote.components.TagListView
import com.android.memosnap.feature.note.util.Markdown
import com.android.memosnap.feature.note.util.NoteUtils

@Composable
fun AddEditNoteScreen(
    navController: NavController,
    viewModel: AddEditNoteViewModel = hiltViewModel()
) {
    val note = viewModel.noteState.value
    val noteTags = viewModel.tagsByNoteId.value.tags
    val uiState = viewModel.uiState.value
    val context = LocalContext.current

    var isDatePickerOpen by rememberSaveable { mutableStateOf(false) }
    var isTagPopupOpen by rememberSaveable { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.onEvent(AddEditNoteEvent.AddImage(it)) }
    }
    val pickImage = {
        imagePickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    LaunchedEffect(uiState.openImagePickerOnStart) {
        if (uiState.openImagePickerOnStart) {
            pickImage()
            viewModel.consumeOpenImagePickerRequest()
        }
    }

    // Runs when leaving the editor as well as when the app goes to the background.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.saveNow() }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.consumeUserMessage()
        }
    }

    var body by remember { mutableStateOf(TextFieldValue(note.content)) }
    if (body.text != note.content) body = body.copy(text = note.content)
    var isBodyFocused by remember { mutableStateOf(false) }
    val changeBody = { value: TextFieldValue ->
        val isEdited = value.text != body.text
        body = value
        if (isEdited) viewModel.onEvent(AddEditNoteEvent.EnteredBody(value.text))
    }

    val noteColor by animateColorAsState(NoteColor.of(note.color).themed, label = "noteColor")

    Scaffold(
        topBar = {
            AddEditNoteAppBar(
                note = note,
                categories = viewModel.categories.value,
                onEvent = viewModel::onEvent,
                onBackClick = { navController.popBackStack() },
                onImageClick = pickImage,
                onDueDateClick = { isDatePickerOpen = true },
                onTagsClick = { isTagPopupOpen = true },
                onDeleteClick = {
                    viewModel.onEvent(AddEditNoteEvent.DeleteNote)
                    navController.popBackStack()
                }
            )
        },
        bottomBar = {
            if (isBodyFocused) {
                FormattingBar(
                    value = body,
                    onValueChange = changeBody,
                    modifier = Modifier
                        .imePadding()
                        .navigationBarsPadding()
                )
            }
        },
        snackbarHost = {
            // The bottom bar already keeps the message above the keyboard.
            val modifier = if (isBodyFocused) Modifier else Modifier.imePadding()
            SnackbarHost(LocalSnackbarHostState.current, modifier)
        },
        containerColor = noteColor,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) { padding ->
        val titleFocusRequester = remember { FocusRequester() }
        LaunchedEffect(uiState.focusTitleOnStart) {
            if (uiState.focusTitleOnStart) {
                titleFocusRequester.requestFocus()
                viewModel.consumeFocusTitleRequest()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NoteTextField(
                text = note.title,
                hint = stringResource(R.string.title_hint),
                onValueChange = { viewModel.onEvent(AddEditNoteEvent.EnteredTitle(it)) },
                textStyle = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                modifier = Modifier.focusRequester(titleFocusRequester)
            )

            NoteMetadataRow(
                dateCreated = note.dateCreated,
                contentLength = NoteUtils.getTotalCharacters(Markdown.plainText(note.content))
            )

            HorizontalDivider(color = LocalContentColor.current.copy(alpha = 0.3f))

            note.dueAt?.let { dueAt ->
                DueDateRow(
                    dueAt = dueAt,
                    onEditClick = { isDatePickerOpen = true },
                    onRemoveClick = { viewModel.onEvent(AddEditNoteEvent.SetDueDate(null)) }
                )
            }

            note.imageFile?.let { imageFile ->
                SelectedImagePreview(
                    imageFile = imageFile,
                    onRemoveClick = { viewModel.onEvent(AddEditNoteEvent.RemoveImage) }
                )
            }

            NoteTextField(
                value = body,
                hint = stringResource(R.string.body_hint),
                onValueChange = { changeBody(it.continueListAfter(body)) },
                hasMarkdown = true,
                modifier = Modifier.onFocusChanged { isBodyFocused = it.isFocused }
            )

            if (note.noteType == NoteType.CHECKLIST) {
                ChecklistEditorSection(
                    checklistItems = note.checklistItems,
                    noteColor = noteColor,
                    onAddItem = { viewModel.onEvent(AddEditNoteEvent.AddChecklistItem()) },
                    onEditItem = { index, item ->
                        viewModel.onEvent(AddEditNoteEvent.EditChecklistItem(index, item))
                    },
                    onMoveItem = { fromIndex, toIndex ->
                        viewModel.onEvent(AddEditNoteEvent.MoveChecklistItem(fromIndex, toIndex))
                    },
                    onRemoveItem = { viewModel.onEvent(AddEditNoteEvent.RemoveChecklistItem(it)) }
                )
            }

            TagListView(
                tags = noteTags,
                onRemoveTag = { tag ->
                    viewModel.onEvent(
                        AddEditNoteEvent.AddTagToNote(noteTags.filterNot { it.isSameAs(tag) })
                    )
                }
            )
        }
    }

    if (uiState.isColorPickerOpen) {
        val closeColorPicker = {
            viewModel.onEvent(AddEditNoteEvent.ChangeColorPickerVisibility(false))
        }
        ColorPickerSheet(
            selectedColor = note.color,
            onColorSelected = {
                closeColorPicker()
                viewModel.onEvent(AddEditNoteEvent.ChangeColor(it))
            },
            onDismiss = closeColorPicker
        )
    }

    if (isDatePickerOpen) {
        DueDatePicker(
            dueAt = note.dueAt,
            onDateSelected = { viewModel.onEvent(AddEditNoteEvent.SetDueDate(it)) },
            onDismiss = { isDatePickerOpen = false }
        )
    }

    if (isTagPopupOpen) {
        TagListPopup(
            tagList = viewModel.tagsState.value.tags,
            initiallySelectedTags = noteTags,
            onCreateTag = { viewModel.onEvent(AddEditNoteEvent.CreateTag(it)) },
            onDeleteTag = { viewModel.onEvent(AddEditNoteEvent.DeleteTag(it)) },
            onConfirm = { viewModel.onEvent(AddEditNoteEvent.AddTagToNote(it)) },
            onDismiss = { isTagPopupOpen = false }
        )
    }
}

private fun NoteTag.isSameAs(other: NoteTag) =
    if (id != null && other.id != null) id == other.id else name.equals(other.name, true)

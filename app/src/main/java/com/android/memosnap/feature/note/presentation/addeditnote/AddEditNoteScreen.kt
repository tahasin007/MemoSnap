package com.android.memosnap.feature.note.presentation.addeditnote

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.scale
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavHostController
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.presentation.addeditnote.components.AddEditNoteAppBar
import com.android.memosnap.feature.note.presentation.addeditnote.components.BottomSheetContainer
import com.android.memosnap.feature.note.presentation.addeditnote.components.ChecklistEditorSection
import com.android.memosnap.feature.note.presentation.addeditnote.components.DueDateRow
import com.android.memosnap.feature.note.presentation.addeditnote.components.EditeNoteTextField
import com.android.memosnap.feature.note.presentation.addeditnote.components.NoteMetadataRow
import com.android.memosnap.feature.note.presentation.addeditnote.components.SelectedImagePreview
import com.android.memosnap.feature.note.presentation.addeditnote.components.TagListView
import com.android.memosnap.feature.note.util.NoteUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

@Composable
fun AddEditNoteScreen(
    navController: NavHostController,
    viewModel: AddEditNoteViewModel = hiltViewModel()
) {
    val note = viewModel.noteState.value
    val categories = viewModel.categories.value
    val tags = viewModel.tagsState.value
    val tagsByNoteId = viewModel.tagsByNoteId.value
    val uiState = viewModel.uiState.value
    val isExistingNote = note.id != null

    val backgroundColor by animateColorAsState(
        targetValue = Color(note.color),
        animationSpec = tween(durationMillis = 500), label = ""
    )

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            coroutineScope.launch {
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(it)?.use { stream ->
                        val originalBitmap = android.graphics.BitmapFactory.decodeStream(stream)
                        originalBitmap?.let { bitmap ->
                            val maxDimension = 1024
                            val scaledBitmap =
                                if (bitmap.width > maxDimension || bitmap.height > maxDimension) {
                                    val scale =
                                        (maxDimension.toFloat() / maxOf(bitmap.width, bitmap.height))
                                    bitmap.scale(
                                        (bitmap.width * scale).toInt(),
                                        (bitmap.height * scale).toInt()
                                    )
                                } else {
                                    bitmap
                                }

                            java.io.ByteArrayOutputStream().use { outputStream ->
                                scaledBitmap.compress(
                                    android.graphics.Bitmap.CompressFormat.JPEG,
                                    80,
                                    outputStream
                                )
                                outputStream.toByteArray()
                            }
                        }
                    }
                }
                bytes?.let { image -> viewModel.onEvent(AddEditNoteEvent.SelectImage(image)) }
            }
        }
    }

    LaunchedEffect(uiState.openImagePickerOnStart) {
        if (uiState.openImagePickerOnStart) {
            imagePickerLauncher.launch("image/*")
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

    val pickDueDate = {
        showDatePicker(context = context, initialDate = note.dueAt) {
            viewModel.onEvent(AddEditNoteEvent.SetDueDate(it))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .navigationBarsPadding()
            .imePadding()
    ) {
        AddEditNoteAppBar(
            onBackClick = { navController.popBackStack() },
            onPaletteClick = {
                viewModel.onEvent(
                    AddEditNoteEvent.ChangeBottomSheetVisibility(
                        uiState.isBottomSheetOpen.not()
                    )
                )
            },
            onImageClick = {
                imagePickerLauncher.launch("image/*")
            },
            onDueDateClick = pickDueDate,
            onAddChecklistClick = {
                if (note.noteType == NoteType.CHECKLIST) {
                    viewModel.onEvent(AddEditNoteEvent.ConvertNoteType(NoteType.REGULAR))
                } else {
                    viewModel.onEvent(AddEditNoteEvent.ConvertNoteType(NoteType.CHECKLIST))
                }
            },
            onPinNoteClick = {
                viewModel.onEvent(AddEditNoteEvent.ChangePinnedStatus(note.isPinned.not()))
            },
            onArchiveClick = {
                viewModel.onEvent(AddEditNoteEvent.ChangeArchiveStatus(note.isArchived.not()))
            },
            onDeleteNoteClick = {
                viewModel.onEvent(AddEditNoteEvent.DeleteNote)
                navController.popBackStack()
            },
            onCreateTag = { name ->
                viewModel.onEvent(AddEditNoteEvent.CreateTag(name))
            },
            onDeleteTag = { tag ->
                viewModel.onEvent(AddEditNoteEvent.DeleteTag(tag))
            },
            onClickAddTag = {
                viewModel.onEvent(AddEditNoteEvent.AddTagToNote(it))
            },
            backgroundColor = backgroundColor,
            isPinned = note.isPinned,
            isArchived = note.isArchived,
            showAddChecklistAction = true,
            showArchiveDeleteActions = isExistingNote,
            priority = note.priority,
            categories = categories,
            selectedCategoryId = note.categoryId,
            onCategorySelected = {
                viewModel.onEvent(AddEditNoteEvent.SetCategory(it))
            },
            onPrioritySelected = {
                viewModel.onEvent(AddEditNoteEvent.SetPriority(it))
            },
            tagList = tags.tags,
            initiallySelectedTags = tagsByNoteId.tags
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            EditeNoteTextField(
                text = note.title,
                hint = "Title",
                onValueChange = {
                    viewModel.onEvent(AddEditNoteEvent.EnteredTitle(it))
                },
                maxLines = 2,
                textSize = 24.sp
            )

            Spacer(modifier = Modifier.height(5.dp))

            NoteMetadataRow(
                dateCreated = note.dateCreated,
                contentLength = NoteUtils.getTotalCharacters(note.content)
            )

            Spacer(modifier = Modifier.height(5.dp))

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 1.dp),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
            )

            note.dueAt?.let { dueAt ->
                DueDateRow(
                    dueAt = dueAt,
                    onEditClick = pickDueDate,
                    onRemoveClick = { viewModel.onEvent(AddEditNoteEvent.SetDueDate(null)) }
                )
            }

            note.imageData?.let { bytes ->
                SelectedImagePreview(
                    imageData = bytes,
                    onRemoveClick = { viewModel.onEvent(AddEditNoteEvent.SelectImage(null)) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            EditeNoteTextField(
                text = note.content,
                hint = "Add Note",
                onValueChange = {
                    viewModel.onEvent(AddEditNoteEvent.EnteredBody(it))
                },
                modifier = Modifier.fillMaxWidth(),
                textSize = 16.sp
            )

            if (note.noteType == NoteType.CHECKLIST) {
                Spacer(modifier = Modifier.height(8.dp))
                ChecklistEditorSection(
                    checklistItems = note.checklistItems,
                    onAddItem = { viewModel.onEvent(AddEditNoteEvent.AddChecklistItem()) },
                    onEditItem = { index, item ->
                        viewModel.onEvent(AddEditNoteEvent.EditChecklistItem(index, item))
                    },
                    onMoveItemUp = { index ->
                        viewModel.onEvent(
                            AddEditNoteEvent.MoveChecklistItem(
                                fromIndex = index,
                                toIndex = index - 1
                            )
                        )
                    },
                    onMoveItemDown = { index ->
                        viewModel.onEvent(
                            AddEditNoteEvent.MoveChecklistItem(
                                fromIndex = index,
                                toIndex = index + 1
                            )
                        )
                    },
                    onRemoveItem = { index ->
                        viewModel.onEvent(AddEditNoteEvent.RemoveChecklistItem(index))
                    }
                )
            }

            TagListView(
                tags = tagsByNoteId.tags,
                onRemoveTag = { tag ->
                    val updatedTags = tagsByNoteId.tags.filterNot { selected ->
                        selected.id?.let { selectedId -> selectedId == tag.id }
                            ?: (selected.name == tag.name)
                    }
                    viewModel.onEvent(AddEditNoteEvent.AddTagToNote(updatedTags))
                }
            )
        }

        BottomSheetContainer(
            isBottomSheetOpen = uiState.isBottomSheetOpen,
            noteColor = backgroundColor,
            onDismiss = {
                viewModel.onEvent(AddEditNoteEvent.ChangeBottomSheetVisibility(it))
            },
            onColorChange = {
                viewModel.onEvent(AddEditNoteEvent.ChangeColor(it))
            }
        )
    }
}

private fun showDatePicker(
    context: android.content.Context,
    initialDate: Long?,
    onDateSelected: (Long) -> Unit
) {
    val initial = Calendar.getInstance().apply { initialDate?.let { timeInMillis = it } }
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val selected = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, dayOfMonth)
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }
            onDateSelected(selected.timeInMillis)
        },
        initial.get(Calendar.YEAR),
        initial.get(Calendar.MONTH),
        initial.get(Calendar.DAY_OF_MONTH)
    ).show()
}

package com.android.memosnap.feature.note.presentation.addeditnote.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed
import com.android.memosnap.R
import com.android.memosnap.core.component.MenuChoice
import com.android.memosnap.core.component.MenuItem
import com.android.memosnap.feature.note.domain.model.Category
import com.android.memosnap.feature.note.domain.model.NotePriority
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.presentation.addeditnote.AddEditNoteEvent
import com.android.memosnap.feature.note.presentation.addeditnote.AddEditNoteState
import com.android.memosnap.feature.note.presentation.components.flagColor
import com.android.memosnap.feature.note.presentation.components.label

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditNoteAppBar(
    note: AddEditNoteState,
    categories: List<Category>,
    onEvent: (AddEditNoteEvent) -> Unit,
    onBackClick: () -> Unit,
    onImageClick: () -> Unit,
    onDueDateClick: () -> Unit,
    onTagsClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    TopAppBar(
        title = {},
        navigationIcon = {
            // A second tap during the transition would close the previous screen as well.
            IconButton(onClick = dropUnlessResumed(block = onBackClick)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
            }
        },
        actions = {
            CategoryMenu(
                categories = categories,
                selectedId = note.categoryId,
                onSelect = { onEvent(AddEditNoteEvent.SetCategory(it)) }
            )
            PriorityMenu(
                selected = note.priority,
                onSelect = { onEvent(AddEditNoteEvent.SetPriority(it)) }
            )
            MoreOptionsMenu(
                note = note,
                onEvent = onEvent,
                onImageClick = onImageClick,
                onDueDateClick = onDueDateClick,
                onTagsClick = onTagsClick,
                onDeleteClick = onDeleteClick
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
            navigationIconContentColor = LocalContentColor.current,
            actionIconContentColor = LocalContentColor.current
        )
    )
}

@Composable
private fun CategoryMenu(
    categories: List<Category>,
    selectedId: Int?,
    onSelect: (Int?) -> Unit
) {
    MenuButton(
        icon = if (selectedId == null) Icons.Outlined.Folder else Icons.Filled.Folder,
        description = stringResource(R.string.category)
    ) { close ->
        MenuChoice(
            text = stringResource(R.string.no_category),
            isSelected = selectedId == null,
            onClick = {
                close()
                onSelect(null)
            }
        )
        categories.forEach { category ->
            MenuChoice(
                text = category.name,
                isSelected = category.id == selectedId,
                onClick = {
                    close()
                    onSelect(category.id)
                }
            )
        }
    }
}

@Composable
private fun PriorityMenu(selected: NotePriority, onSelect: (NotePriority) -> Unit) {
    MenuButton(
        icon = selected.flag,
        description = stringResource(R.string.priority_value, stringResource(selected.label))
    ) { close ->
        NotePriority.entries.forEach { priority ->
            MenuChoice(
                text = stringResource(priority.label),
                isSelected = priority == selected,
                icon = priority.flag,
                iconTint = priority.flagColor(),
                onClick = {
                    close()
                    onSelect(priority)
                }
            )
        }
    }
}

private val NotePriority.flag: ImageVector
    get() = if (this == NotePriority.NONE) Icons.Outlined.Flag else Icons.Filled.Flag

@Composable
private fun MoreOptionsMenu(
    note: AddEditNoteState,
    onEvent: (AddEditNoteEvent) -> Unit,
    onImageClick: () -> Unit,
    onDueDateClick: () -> Unit,
    onTagsClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    MenuButton(
        icon = Icons.Filled.MoreVert,
        description = stringResource(R.string.more_options)
    ) { close ->
        MenuItem(
            icon = Icons.Outlined.Palette,
            text = stringResource(R.string.change_color),
            onClick = {
                close()
                onEvent(AddEditNoteEvent.ChangeColorPickerVisibility(true))
            }
        )
        MenuItem(
            icon = Icons.Outlined.Image,
            text = stringResource(R.string.add_image),
            onClick = {
                close()
                onImageClick()
            }
        )
        MenuItem(
            icon = Icons.Outlined.Event,
            text = stringResource(R.string.due_date),
            onClick = {
                close()
                onDueDateClick()
            }
        )
        val isChecklist = note.noteType == NoteType.CHECKLIST
        MenuItem(
            icon = Icons.Filled.Checklist,
            text = stringResource(
                if (isChecklist) R.string.convert_to_note else R.string.convert_to_checklist
            ),
            onClick = {
                close()
                onEvent(
                    AddEditNoteEvent.ConvertNoteType(
                        if (isChecklist) NoteType.REGULAR else NoteType.CHECKLIST
                    )
                )
            }
        )
        MenuItem(
            icon = Icons.Outlined.Tag,
            text = stringResource(R.string.tags),
            onClick = {
                close()
                onTagsClick()
            }
        )
        MenuItem(
            icon = if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
            text = stringResource(if (note.isPinned) R.string.unpin else R.string.pin),
            onClick = {
                close()
                onEvent(AddEditNoteEvent.ChangePinnedStatus(!note.isPinned))
            }
        )
        // Only a saved note can be archived or deleted.
        if (note.id != null) {
            MenuItem(
                icon = if (note.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                text = stringResource(
                    if (note.isArchived) R.string.unarchive else R.string.archive
                ),
                onClick = {
                    close()
                    onEvent(AddEditNoteEvent.ChangeArchiveStatus(!note.isArchived))
                }
            )
            MenuItem(
                icon = Icons.Outlined.Delete,
                text = stringResource(R.string.delete),
                onClick = {
                    close()
                    onDeleteClick()
                }
            )
        }
    }
}

@Composable
private fun MenuButton(
    icon: ImageVector,
    description: String,
    items: @Composable (close: () -> Unit) -> Unit
) {
    var isOpen by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { isOpen = true }) {
            Icon(imageVector = icon, contentDescription = description)
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            items { isOpen = false }
        }
    }
}

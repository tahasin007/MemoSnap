package com.android.memosnap.feature.note.presentation.addeditnote.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import com.android.memosnap.R
import com.android.memosnap.feature.note.domain.model.ChecklistItem

@Composable
fun ChecklistEditorSection(
    checklistItems: List<ChecklistItem>,
    noteColor: Color,
    onAddItem: () -> Unit,
    onEditItem: (index: Int, item: ChecklistItem) -> Unit,
    onMoveItem: (fromIndex: Int, toIndex: Int) -> Unit,
    onRemoveItem: (index: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(
                R.string.checklist_progress,
                checklistItems.count { it.isCompleted },
                checklistItems.size
            ),
            style = MaterialTheme.typography.labelLarge
        )

        checklistItems.forEachIndexed { index, item ->
            ChecklistItemRow(
                item = item,
                noteColor = noteColor,
                onEdit = { onEditItem(index, it) },
                onMoveUp = { onMoveItem(index, index - 1) }.takeIf { index > 0 },
                onMoveDown = { onMoveItem(index, index + 1) }
                    .takeIf { index < checklistItems.lastIndex },
                onRemove = { onRemoveItem(index) }
            )
        }

        TextButton(
            onClick = onAddItem,
            colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current)
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize)
            )
            Text(
                text = stringResource(R.string.add_item),
                modifier = Modifier.padding(start = ButtonDefaults.IconSpacing)
            )
        }
    }
}

@Composable
private fun ChecklistItemRow(
    item: ChecklistItem,
    noteColor: Color,
    onEdit: (ChecklistItem) -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    onRemove: () -> Unit
) {
    val contentColor = LocalContentColor.current
    // Screen readers would otherwise read the same labels for every item.
    val name = item.text.ifBlank { stringResource(R.string.unnamed_item) }

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked = item.isCompleted,
            onCheckedChange = { onEdit(item.copy(isCompleted = it)) },
            colors = CheckboxDefaults.colors(
                checkedColor = contentColor,
                uncheckedColor = contentColor,
                checkmarkColor = noteColor
            ),
            modifier = Modifier.semantics { contentDescription = name }
        )

        NoteTextField(
            text = item.text,
            hint = "",
            onValueChange = { onEdit(item.copy(text = it)) },
            hasMarkdown = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                textDecoration = if (item.isCompleted) TextDecoration.LineThrough else null
            ),
            modifier = Modifier.weight(1f)
        )

        IconButton(onClick = { onMoveUp?.invoke() }, enabled = onMoveUp != null) {
            Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.move_item_up, name))
        }
        IconButton(onClick = { onMoveDown?.invoke() }, enabled = onMoveDown != null) {
            Icon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.move_item_down, name))
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Filled.Close, stringResource(R.string.remove_item, name))
        }
    }
}

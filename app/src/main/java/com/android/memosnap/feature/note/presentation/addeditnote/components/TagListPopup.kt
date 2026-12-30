package com.android.memosnap.feature.note.presentation.addeditnote.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.android.memosnap.R
import com.android.memosnap.feature.note.domain.model.NoteTag

@Composable
fun TagListPopup(
    tagList: List<NoteTag>,
    initiallySelectedTags: List<NoteTag>,
    onCreateTag: (String) -> Unit,
    onDeleteTag: (NoteTag) -> Unit,
    onConfirm: (List<NoteTag>) -> Unit,
    onDismiss: () -> Unit
) {
    val selectedIds = remember {
        mutableStateListOf<Int>().apply { addAll(initiallySelectedTags.mapNotNull { it.id }) }
    }
    var tagToDelete by remember { mutableStateOf<NoteTag?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tags)) },
        text = {
            Column {
                Text(stringResource(R.string.tags_description))
                NewTagField(tagList = tagList, onCreateTag = onCreateTag)

                if (tagList.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_tags_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    Text(stringResource(R.string.no_tags_description))
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(tagList, key = { it.id ?: it.name }) { tag ->
                            TagRow(
                                tag = tag,
                                isSelected = tag.id in selectedIds,
                                onSelectedChange = { isSelected ->
                                    tag.id?.let {
                                        if (isSelected) selectedIds.add(it) else selectedIds.remove(it)
                                    }
                                },
                                onDeleteClick = { tagToDelete = tag }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onConfirm(tagList.filter { it.id in selectedIds })
                }
            ) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )

    tagToDelete?.let { tag ->
        AlertDialog(
            onDismissRequest = { tagToDelete = null },
            title = { Text(stringResource(R.string.delete_tag)) },
            text = { Text(stringResource(R.string.delete_tag_question, tag.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTag(tag)
                        selectedIds.remove(tag.id)
                        tagToDelete = null
                    }
                ) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { tagToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun NewTagField(tagList: List<NoteTag>, onCreateTag: (String) -> Unit) {
    var input by remember { mutableStateOf("") }
    val name = input.trim()
    val isTaken = tagList.any { it.name.equals(name, ignoreCase = true) }

    OutlinedTextField(
        value = input,
        onValueChange = { input = it },
        label = { Text(stringResource(R.string.new_tag)) },
        singleLine = true,
        isError = isTaken,
        supportingText = if (isTaken) {
            { Text(stringResource(R.string.tag_exists)) }
        } else {
            null
        },
        trailingIcon = {
            IconButton(
                onClick = {
                    onCreateTag(name)
                    input = ""
                },
                enabled = name.isNotEmpty() && !isTaken
            ) {
                Icon(Icons.Filled.Add, stringResource(R.string.create_tag))
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    )
}

@Composable
private fun TagRow(
    tag: NoteTag,
    isSelected: Boolean,
    onSelectedChange: (Boolean) -> Unit,
    onDeleteClick: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // The whole row is the checkbox, which makes it easier to hit and gives it a name.
        Row(
            modifier = Modifier
                .weight(1f)
                .toggleable(isSelected, role = Role.Checkbox, onValueChange = onSelectedChange)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = isSelected, onCheckedChange = null)
            Text(
                text = tag.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
        IconButton(onClick = onDeleteClick) {
            Icon(Icons.Outlined.Delete, stringResource(R.string.delete_named_tag, tag.name))
        }
    }
}

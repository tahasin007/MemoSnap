package com.android.memosnap.feature.note.presentation.addeditnote.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.android.memosnap.R
import com.android.memosnap.core.theme.labelBackground
import com.android.memosnap.feature.note.util.NoteUtils

@Composable
fun DueDateRow(
    dueAt: Long,
    onEditClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        AssistChip(
            onClick = onEditClick,
            label = { Text(stringResource(R.string.due_date_value, NoteUtils.formatDay(dueAt))) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Event,
                    contentDescription = null,
                    modifier = Modifier.size(AssistChipDefaults.IconSize)
                )
            },
            colors = AssistChipDefaults.assistChipColors(
                containerColor = labelBackground,
                labelColor = MaterialTheme.colorScheme.onSurface,
                leadingIconContentColor = MaterialTheme.colorScheme.onSurface
            ),
            border = null
        )
        IconButton(onClick = onRemoveClick) {
            Icon(Icons.Filled.Close, stringResource(R.string.remove_due_date))
        }
    }
}

package com.android.memosnap.feature.note.presentation.notes.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.android.memosnap.R
import com.android.memosnap.core.component.NoteImage
import com.android.memosnap.core.theme.NoteColor
import com.android.memosnap.core.theme.labelBackground
import com.android.memosnap.feature.note.domain.model.ChecklistProgress
import com.android.memosnap.feature.note.domain.model.Note
import com.android.memosnap.feature.note.domain.model.NotePriority
import com.android.memosnap.feature.note.domain.model.NoteTag
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.presentation.components.PriorityBadge
import com.android.memosnap.feature.note.presentation.components.markdownPreview
import com.android.memosnap.feature.note.util.NoteUtils

private const val MAX_TAGS = 2

@Composable
fun NoteCard(
    note: Note,
    tags: List<NoteTag>,
    checklistProgress: ChecklistProgress?,
    onClick: () -> Unit,
    onCompletionChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val noteColor = NoteColor.of(note.color).themed

    Card(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = noteColor,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (note.title.isNotBlank() || note.isPinned) {
                TitleRow(title = note.title, isPinned = note.isPinned)
            }

            if (tags.isNotEmpty()) TagLabels(tags)

            note.imageFile?.let { imageFile ->
                NoteImage(
                    fileName = imageFile,
                    contentDescription = stringResource(R.string.note_image),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(108.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
            }

            if (note.content.isNotBlank()) {
                Text(
                    text = remember(note.content) { markdownPreview(note.content) },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (note.noteType == NoteType.CHECKLIST && checklistProgress != null) {
                ChecklistProgressRow(
                    progress = checklistProgress,
                    isCompleted = note.isCompleted,
                    onCompletionChange = onCompletionChange,
                    noteColor = noteColor
                )
            }

            if (note.priority != NotePriority.NONE) PriorityBadge(note.priority)

            note.dueAt?.let { dueAt ->
                Text(
                    text = stringResource(R.string.due_date_value, NoteUtils.formatDay(dueAt)),
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Text(text = note.dateCreated, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun TitleRow(title: String, isPinned: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (isPinned) {
            Icon(
                imageVector = Icons.Filled.PushPin,
                contentDescription = stringResource(R.string.pinned),
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(18.dp)
            )
        }
    }
}

@Composable
private fun TagLabels(tags: List<NoteTag>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        tags.take(MAX_TAGS).forEach { TagLabel(stringResource(R.string.tag_name, it.name)) }
        if (tags.size > MAX_TAGS) {
            TagLabel(stringResource(R.string.more_tags, tags.size - MAX_TAGS))
        }
    }
}

@Composable
private fun TagLabel(text: String) {
    Surface(
        shape = CircleShape,
        color = labelBackground,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun ChecklistProgressRow(
    progress: ChecklistProgress,
    isCompleted: Boolean,
    onCompletionChange: (Boolean) -> Unit,
    noteColor: Color
) {
    val contentColor = LocalContentColor.current
    val markAsDone = stringResource(R.string.mark_as_done)

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(
                    R.string.checklist_progress,
                    progress.completed,
                    progress.total
                ),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.weight(1f)
            )
            Checkbox(
                checked = isCompleted,
                onCheckedChange = onCompletionChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = contentColor,
                    uncheckedColor = contentColor,
                    checkmarkColor = noteColor
                ),
                modifier = Modifier.semantics { contentDescription = markAsDone }
            )
        }
        LinearProgressIndicator(
            progress = { progress.completed.toFloat() / progress.total },
            color = contentColor,
            trackColor = contentColor.copy(alpha = 0.24f),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

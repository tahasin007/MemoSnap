package com.android.memosnap.feature.note.presentation.notes.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.android.memosnap.feature.note.domain.model.Note
import com.android.memosnap.feature.note.presentation.shared.state.NotesState

@Composable
fun NotesStaggeredGrid(
    state: NotesState,
    onNoteClick: (Note) -> Unit,
    onCompletionChange: (Note, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 0.dp
) {
    LazyVerticalStaggeredGrid(
        // Two columns on a phone, more on wider screens.
        columns = StaggeredGridCells.Adaptive(minSize = 140.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 8.dp,
            end = 16.dp,
            bottom = 8.dp + bottomPadding
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalItemSpacing = 8.dp
    ) {
        items(state.notes, key = { it.id ?: it.hashCode() }) { note ->
            NoteCard(
                note = note,
                tags = state.tagsByNoteId[note.id].orEmpty(),
                checklistProgress = state.checklistProgressByNoteId[note.id],
                onClick = { onNoteClick(note) },
                onCompletionChange = { onCompletionChange(note, it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
            )
        }
    }
}

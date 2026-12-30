package com.android.memosnap.feature.note.presentation.archivednotes

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.android.memosnap.R
import com.android.memosnap.core.component.EmptyNoteView
import com.android.memosnap.core.component.LocalSnackbarHostState
import com.android.memosnap.core.screens.openEditor
import com.android.memosnap.feature.note.presentation.components.BackTitleAppBar
import com.android.memosnap.feature.note.presentation.notes.components.NotesStaggeredGrid

@Composable
fun ArchivedNotesScreen(
    navController: NavController,
    viewModel: ArchivedNotesViewModel = hiltViewModel()
) {
    val state = viewModel.state.value

    Scaffold(
        topBar = {
            BackTitleAppBar(
                title = stringResource(R.string.archived_notes),
                onBackClick = { navController.popBackStack() }
            )
        },
        snackbarHost = { SnackbarHost(LocalSnackbarHostState.current) }
    ) { padding ->
        if (state.notes.isEmpty()) {
            EmptyNoteView(
                title = stringResource(R.string.no_archived_notes_title),
                description = stringResource(R.string.no_archived_notes_description),
                modifier = Modifier.padding(padding)
            )
        } else {
            NotesStaggeredGrid(
                state = state,
                onNoteClick = { navController.openEditor(it.id) },
                onCompletionChange = viewModel::setCompleted,
                modifier = Modifier.padding(top = padding.calculateTopPadding()),
                bottomPadding = padding.calculateBottomPadding()
            )
        }
    }
}

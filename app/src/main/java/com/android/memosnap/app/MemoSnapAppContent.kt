package com.android.memosnap.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.android.memosnap.R
import com.android.memosnap.core.component.LocalSnackbarHostState
import com.android.memosnap.core.navigation.MyAppNavHost

@Composable
fun MemoSnapAppContent(
    undoDeleteViewModel: UndoDeleteViewModel = hiltViewModel()
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val deletedNote by undoDeleteViewModel.undoable.collectAsStateWithLifecycle()
    val noteDeleted = stringResource(R.string.note_deleted)
    val undo = stringResource(R.string.undo)

    LaunchedEffect(deletedNote) {
        val deleted = deletedNote ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = noteDeleted,
            actionLabel = undo,
            withDismissAction = true,
            duration = SnackbarDuration.Long
        )
        when (result) {
            SnackbarResult.ActionPerformed -> undoDeleteViewModel.undo()
            SnackbarResult.Dismissed -> undoDeleteViewModel.dismiss(deleted)
        }
    }

    CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
        // Visible between two screens during a transition.
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface
        ) {
            MyAppNavHost(navController = rememberNavController())
        }
    }
}

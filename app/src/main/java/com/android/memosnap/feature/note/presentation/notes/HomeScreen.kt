package com.android.memosnap.feature.note.presentation.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.android.memosnap.R
import com.android.memosnap.core.component.EmptyNoteView
import com.android.memosnap.core.component.LocalSnackbarHostState
import com.android.memosnap.core.screens.Screen
import com.android.memosnap.core.screens.openEditor
import com.android.memosnap.feature.note.domain.model.Category
import com.android.memosnap.feature.note.presentation.notes.components.HomeScreenAppBar
import com.android.memosnap.feature.note.presentation.notes.components.NotesStaggeredGrid

/** The height of the button and its margin, so that the last note can be scrolled above it. */
private val FloatingButtonSpace = 88.dp

@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: NotesViewModel = hiltViewModel()
) {
    val state = viewModel.state.value
    val isFiltered = state.categoryFilter != null || state.searchQuery.isNotBlank()

    Scaffold(
        topBar = {
            HomeScreenAppBar(
                onCategoriesClick = { navController.navigate(Screen.Categories.route) },
                onArchiveClick = { navController.navigate(Screen.ArchivedNotes.route) }
            )
        },
        snackbarHost = { SnackbarHost(LocalSnackbarHostState.current) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text(stringResource(R.string.create_note)) },
                // The button hides its text from screen readers, so the icon has to name it.
                icon = { Icon(Icons.Filled.Add, stringResource(R.string.create_note)) },
                onClick = { navController.openEditor() },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        // The bottom padding goes to the list, which scrolls behind the navigation bar.
        Column(modifier = Modifier.padding(top = padding.calculateTopPadding())) {
            SearchNotesField(
                query = state.searchQuery,
                onQueryChange = { viewModel.onEvent(NotesEvent.SetSearchQuery(it)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )

            CategoryFilters(
                categories = state.categories,
                selectedId = state.categoryFilter,
                isAllSelected = !isFiltered,
                onAllClick = { viewModel.onEvent(NotesEvent.ClearFilters) },
                onCategoryClick = { viewModel.onEvent(NotesEvent.SetCategoryFilter(it)) }
            )

            if (state.notes.isEmpty()) {
                EmptyNoteView(
                    title = stringResource(
                        if (isFiltered) R.string.no_matches_title else R.string.no_notes_title
                    ),
                    description = stringResource(
                        if (isFiltered) {
                            R.string.no_matches_description
                        } else {
                            R.string.no_notes_description
                        }
                    ),
                    modifier = Modifier.imePadding()
                )
            } else {
                NotesStaggeredGrid(
                    state = state,
                    onNoteClick = { navController.openEditor(it.id) },
                    onCompletionChange = { note, isCompleted ->
                        note.id?.let {
                            viewModel.onEvent(NotesEvent.ToggleCompletion(it, isCompleted))
                        }
                    },
                    bottomPadding = padding.calculateBottomPadding() + FloatingButtonSpace
                )
            }
        }
    }
}

@Composable
private fun CategoryFilters(
    categories: List<Category>,
    selectedId: Int?,
    isAllSelected: Boolean,
    onAllClick: () -> Unit,
    onCategoryClick: (Int?) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                selected = isAllSelected,
                onClick = onAllClick,
                label = { Text(stringResource(R.string.filter_all)) }
            )
        }
        items(categories, key = { it.id ?: it.name }) { category ->
            val isSelected = category.id == selectedId
            FilterChip(
                selected = isSelected,
                onClick = { onCategoryClick(if (isSelected) null else category.id) },
                label = { Text(category.name) }
            )
        }
    }
}

@Composable
private fun SearchNotesField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        singleLine = true,
        placeholder = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = if (query.isEmpty()) {
            null
        } else {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Close, stringResource(R.string.clear_search))
                }
            }
        },
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        )
    )
}

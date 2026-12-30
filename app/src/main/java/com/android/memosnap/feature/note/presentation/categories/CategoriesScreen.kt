package com.android.memosnap.feature.note.presentation.categories

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.android.memosnap.R
import com.android.memosnap.core.component.EmptyNoteView
import com.android.memosnap.core.component.LocalSnackbarHostState
import com.android.memosnap.feature.note.domain.model.Category
import com.android.memosnap.feature.note.presentation.components.BackTitleAppBar

@Composable
fun CategoriesScreen(
    navController: NavController,
    viewModel: CategoriesViewModel = hiltViewModel()
) {
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    var editedCategory by remember { mutableStateOf<Category?>(null) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }

    Scaffold(
        topBar = {
            BackTitleAppBar(
                title = stringResource(R.string.categories),
                onBackClick = { navController.popBackStack() }
            )
        },
        snackbarHost = { SnackbarHost(LocalSnackbarHostState.current) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text(stringResource(R.string.new_category)) },
                // The button hides its text from screen readers, so the icon has to name it.
                icon = { Icon(Icons.Filled.Add, stringResource(R.string.new_category)) },
                onClick = { editedCategory = Category(name = "") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        if (categories?.isEmpty() == true) {
            EmptyNoteView(
                title = stringResource(R.string.no_categories_title),
                description = stringResource(R.string.no_categories_description),
                modifier = Modifier.padding(padding)
            )
        }
        LazyColumn(
            modifier = Modifier.padding(padding),
            // Keeps the last row reachable above the button.
            contentPadding = PaddingValues(bottom = 88.dp)
        ) {
            items(categories.orEmpty(), key = { it.id ?: it.name }) { category ->
                CategoryRow(
                    category = category,
                    onRenameClick = { editedCategory = category },
                    onDeleteClick = { categoryToDelete = category }
                )
            }
        }
    }

    editedCategory?.let { category ->
        CategoryNameDialog(
            category = category,
            isNameTaken = { viewModel.isNameTaken(it, except = category) },
            onConfirm = {
                viewModel.save(category.copy(name = it))
                editedCategory = null
            },
            onDismiss = { editedCategory = null }
        )
    }

    categoryToDelete?.let { category ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = { Text(stringResource(R.string.delete_category)) },
            text = { Text(stringResource(R.string.delete_category_question, category.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(category)
                        categoryToDelete = null
                    }
                ) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun CategoryRow(
    category: Category,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(category.name) },
        trailingContent = {
            Row {
                IconButton(onClick = onRenameClick) {
                    Icon(Icons.Outlined.Edit, stringResource(R.string.rename_named_category, category.name))
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(Icons.Outlined.Delete, stringResource(R.string.delete_named_category, category.name))
                }
            }
        }
    )
}

@Composable
private fun CategoryNameDialog(
    category: Category,
    isNameTaken: (String) -> Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(category.name) }
    val taken = isNameTaken(name)
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text(
                stringResource(
                    if (category.id == null) R.string.new_category else R.string.rename_category
                )
            )
         },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.category_name)) },
                singleLine = true,
                isError = taken,
                supportingText = if (taken) {
                    { Text(stringResource(R.string.category_exists)) }
                } else {
                    null
                },
                modifier = Modifier.focusRequester(focusRequester)
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank() && !taken) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

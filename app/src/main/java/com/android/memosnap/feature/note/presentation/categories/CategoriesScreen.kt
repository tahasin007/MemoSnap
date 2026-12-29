package com.android.memosnap.feature.note.presentation.categories

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.android.memosnap.core.component.EmptyNoteView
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
            BackTitleAppBar(title = "Categories", onBackClick = { navController.popBackStack() })
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text("New category") },
                // The button hides its text from screen readers, so the icon has to name it.
                icon = { Icon(Icons.Filled.Add, contentDescription = "New category") },
                onClick = { editedCategory = Category(name = "") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { padding ->
        if (categories?.isEmpty() == true) {
            EmptyNoteView(
                title = "No categories",
                description = "Create one to group your notes.",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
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
            title = { Text("Delete category") },
            text = { Text("Delete \"${category.name}\"? Its notes are kept, without a category.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.delete(category)
                        categoryToDelete = null
                    }
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) { Text("Cancel") }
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
                    Icon(Icons.Outlined.Edit, contentDescription = "Rename ${category.name}")
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(Icons.Outlined.Delete, contentDescription = "Delete ${category.name}")
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface)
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
        title = { Text(if (category.id == null) "New category" else "Rename category") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true,
                isError = taken,
                supportingText = if (taken) {
                    { Text("Category already exists") }
                } else {
                    null
                },
                modifier = Modifier.focusRequester(focusRequester)
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank() && !taken) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

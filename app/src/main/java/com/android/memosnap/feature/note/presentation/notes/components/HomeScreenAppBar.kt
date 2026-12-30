package com.android.memosnap.feature.note.presentation.notes.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.android.memosnap.R
import com.android.memosnap.core.component.MenuItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreenAppBar(
    onCategoriesClick: () -> Unit,
    onArchiveClick: () -> Unit
) {
    var isMenuOpen by remember { mutableStateOf(false) }

    TopAppBar(
        title = {
            Text(
                text = stringResource(R.string.app_name),
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        },
        actions = {
            Box {
                IconButton(onClick = { isMenuOpen = true }) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(R.string.more_options)
                    )
                }
                DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
                    MenuItem(
                        icon = Icons.Outlined.Folder,
                        text = stringResource(R.string.categories),
                        onClick = {
                            isMenuOpen = false
                            onCategoriesClick()
                        }
                    )
                    MenuItem(
                        icon = Icons.Outlined.Archive,
                        text = stringResource(R.string.archived_notes),
                        onClick = {
                            isMenuOpen = false
                            onArchiveClick()
                        }
                    )
                }
            }
        }
    )
}

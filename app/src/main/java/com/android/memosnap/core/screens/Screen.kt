package com.android.memosnap.core.screens

sealed class Screen(val route: String) {
    data object AddEditNote : Screen("note_editor")
    data object ArchivedNotes : Screen("archived_notes")
    data object Categories : Screen("categories")
    data object Home : Screen("home")
}

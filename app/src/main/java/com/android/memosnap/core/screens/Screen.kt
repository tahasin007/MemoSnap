package com.android.memosnap.core.screens

import androidx.navigation.NavController

sealed class Screen(val route: String) {
    data object AddEditNote : Screen("note_editor")
    data object ArchivedNotes : Screen("archived_notes")
    data object Categories : Screen("categories")
    data object Home : Screen("home")
}

/** Opens the note in the editor, or a new one without an id. */
fun NavController.openEditor(noteId: Int? = null) {
    val arguments = noteId?.let { "?noteId=$it" }.orEmpty()
    // Single top: tapping twice must not open two editors that both save the note.
    navigate(Screen.AddEditNote.route + arguments) { launchSingleTop = true }
}

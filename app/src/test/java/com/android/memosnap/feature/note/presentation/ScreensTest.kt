package com.android.memosnap.feature.note.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.rememberNavController
import com.android.memosnap.DatabaseTest
import com.android.memosnap.core.component.LocalSnackbarHostState
import com.android.memosnap.core.theme.MemoSnapTheme
import com.android.memosnap.feature.note.domain.model.ChecklistItem
import com.android.memosnap.feature.note.domain.model.NotePriority
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.domain.usecase.note.ToggleNoteCompletion
import com.android.memosnap.feature.note.presentation.addeditnote.AddEditNoteScreen
import com.android.memosnap.feature.note.presentation.archivednotes.ArchivedNotesScreen
import com.android.memosnap.feature.note.presentation.archivednotes.ArchivedNotesViewModel
import com.android.memosnap.feature.note.presentation.categories.CategoriesScreen
import com.android.memosnap.feature.note.presentation.categories.CategoriesViewModel
import com.android.memosnap.feature.note.presentation.notes.HomeScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ScreensTest : DatabaseTest() {

    @get:Rule
    val compose = createComposeRule()

    private fun show(screen: @Composable () -> Unit) =
        compose.setContent { MemoSnapTheme(content = screen) }

    private fun insertChecklist(isArchived: Boolean = false) = insertNote(
        note("Groceries", noteType = NoteType.CHECKLIST).copy(
            isArchived = isArchived,
            isPinned = true,
            priority = NotePriority.HIGH,
            dueAt = 0,
            imageFile = "image.jpg"
        ),
        listOf(
            ChecklistItem(noteId = 0, text = "Milk", isCompleted = true),
            ChecklistItem(noteId = 0, text = "Eggs")
        ),
        listOf(insertTag("shopping").id!!)
    )

    /** Screen readers announce a control by its text or description, so it needs one of them. */
    private fun assertControlsHaveNames() {
        val controls = compose.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)
        ).fetchSemanticsNodes()
        assertTrue("There are no controls", controls.isNotEmpty())

        val unnamed = controls.filter { node ->
            val text = node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }
            val descriptions =
                node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
            // A text field is announced as such.
            !node.config.contains(SemanticsActions.SetText) &&
                    (text + descriptions).all { it.isBlank() }
        }
        assertEquals("Controls without a name", emptyList<Any>(), unnamed.map { it.boundsInRoot })
    }

    @Test
    fun `a new note is ready to be typed`() {
        val editor = editorViewModel()
        show { AddEditNoteScreen(rememberNavController(), editor) }

        compose.onNodeWithText("Title").assertIsFocused()
    }

    @Test
    fun `opening a note does not bring up the keyboard`() {
        val editor = editorViewModel(insertNote(note("Report", content = "Body")))
        show { AddEditNoteScreen(rememberNavController(), editor) }

        compose.onNode(hasSetTextAction() and hasText("Report"))
            .assertIsNotFocused()
    }

    @Test
    fun `the formatting bar appears while editing the text`() {
        val editor = editorViewModel(insertNote(note("Report", content = "**Done**")))
        show { AddEditNoteScreen(rememberNavController(), editor) }

        compose.onNodeWithContentDescription("Bold").assertDoesNotExist()
        compose.onNode(hasSetTextAction() and hasText("Done")).performClick()
        compose.onNodeWithContentDescription("Heading").performClick()

        assertEquals("# **Done**", editor.noteState.value.content)
        assertControlsHaveNames()
    }

    @Test
    fun `the undo message does not cover the create button`() {
        val home = notesViewModel()
        show {
            val snackbars = SnackbarHostState()
            LaunchedEffect(Unit) { snackbars.showSnackbar("Note deleted", "Undo") }
            CompositionLocalProvider(LocalSnackbarHostState provides snackbars) {
                HomeScreen(rememberNavController(), home)
            }
        }

        val button = compose.onNodeWithContentDescription("Create note").getBoundsInRoot()
        val message = compose.onNodeWithText("Note deleted").getBoundsInRoot()
        assertTrue("$message overlaps $button", message.bottom <= button.top)
    }

    @Test
    fun `an archived checklist shows its progress`() {
        insertChecklist(isArchived = true)
        val archive = ArchivedNotesViewModel(noteRepository, ToggleNoteCompletion(noteRepository))
        register(archive)
        show { ArchivedNotesScreen(rememberNavController(), archive) }

        awaitUntil("the progress is shown") {
            compose.onAllNodesWithText("1/2 done", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `controls of the home screen have names`() {
        insertChecklist()
        val home = notesViewModel()
        awaitUntil("the note is loaded") { home.state.value.notes.isNotEmpty() }
        show { HomeScreen(rememberNavController(), home) }

        assertControlsHaveNames()
        compose.onNodeWithContentDescription("More options").performClick()
        assertControlsHaveNames()
    }

    @Test
    fun `controls of the editor have names`() {
        val editor = editorViewModel(insertChecklist())
        show { AddEditNoteScreen(rememberNavController(), editor) }

        assertControlsHaveNames()
        compose.onNodeWithContentDescription("More options").performClick()
        assertControlsHaveNames()
        compose.onNodeWithText("Tags").performClick()
        assertControlsHaveNames()
    }

    @Test
    fun `controls of the categories screen have names`() {
        val categories = CategoriesViewModel(categoryRepository)
        register(categories)
        show { CategoriesScreen(rememberNavController(), categories) }
        awaitUntil("the categories are loaded") {
            compose.onAllNodesWithText("Work").fetchSemanticsNodes().isNotEmpty()
        }

        assertControlsHaveNames()
    }
}

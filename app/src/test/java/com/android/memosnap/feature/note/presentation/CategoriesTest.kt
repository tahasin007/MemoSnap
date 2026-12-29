package com.android.memosnap.feature.note.presentation

import com.android.memosnap.DatabaseTest
import com.android.memosnap.core.di.AppModule
import com.android.memosnap.feature.note.domain.model.Category
import com.android.memosnap.feature.note.presentation.categories.CategoriesViewModel
import com.android.memosnap.feature.note.presentation.notes.NotesEvent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class CategoriesTest : DatabaseTest() {

    private val screenScope = CoroutineScope(Dispatchers.Main.immediate)
    private lateinit var viewModel: CategoriesViewModel

    @Before
    fun openScreen() {
        viewModel = CategoriesViewModel(AppModule.provideCategoryUseCases(categoryRepository))
        register(viewModel)
        viewModel.categories.launchIn(screenScope)
        awaitUntil("the categories are loaded") { viewModel.categories.value != null }
    }

    @After
    fun closeScreen() = screenScope.cancel()

    private fun names() = viewModel.categories.value.orEmpty().map { it.name }
    private fun category(name: String) = viewModel.categories.value!!.single { it.name == name }

    @Test
    fun `a category can be created, with its name trimmed`() {
        viewModel.save(Category(name = "  Travel "))
        settle()
        assertEquals("Travel", names().last())
    }

    @Test
    fun `duplicate and blank names are rejected`() {
        val before = names()
        viewModel.save(Category(name = "work"))
        viewModel.save(Category(name = " "))
        viewModel.save(category("Home").copy(name = "WORK"))
        settle()
        assertEquals(before, names())
    }

    @Test
    fun `renaming keeps the notes in the category`() {
        val work = category("Work")
        val id = insertNote(note("Report").copy(categoryId = work.id))

        viewModel.save(work.copy(name = "Office"))
        settle()

        val categoryId = runBlocking { noteRepository.getNoteById(id) }?.categoryId
        assertEquals("Office", viewModel.categories.value!!.single { it.id == categoryId }.name)
    }

    @Test
    fun `deleting a category keeps its notes and clears an active filter`() {
        val work = category("Work")
        insertNote(note("Report").copy(categoryId = work.id))
        insertNote(note("Other"))
        val home = notesViewModel()
        home.onEvent(NotesEvent.SetCategoryFilter(work.id))
        settle()
        assertEquals(listOf("Report"), home.state.value.notes.map { it.title })

        viewModel.delete(work)
        settle()

        assertNull(home.state.value.categoryFilter)
        assertEquals(setOf("Report", "Other"), home.state.value.notes.map { it.title }.toSet())
        assertEquals(
            listOf(null, null),
            runBlocking { noteRepository.getNotes().first() }.map { it.categoryId }
        )
    }
}

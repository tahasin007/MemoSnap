package com.android.memosnap

import android.app.Application
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import com.android.memosnap.core.database.AppDatabase
import com.android.memosnap.core.di.AppModule
import com.android.memosnap.feature.note.domain.model.ChecklistItem
import com.android.memosnap.feature.note.domain.model.Note
import com.android.memosnap.feature.note.domain.model.NoteTag
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.presentation.addeditnote.AddEditNoteViewModel
import com.android.memosnap.feature.note.presentation.notes.NotesViewModel
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.fail
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** Runs real ViewModels and repositories against the production Room configuration. */
@RunWith(RobolectricTestRunner::class)
abstract class DatabaseTest {

    protected val app: Application = ApplicationProvider.getApplicationContext()
    protected lateinit var db: AppDatabase

    protected val noteRepository by lazy { AppModule.provideNoteRepository(db) }
    protected val tagRepository by lazy { AppModule.provideNoteTagRepository(db) }
    protected val categoryRepository by lazy { AppModule.provideCategoryRepository(db) }
    protected val noteDeletion by lazy { AppModule.provideNoteDeletion(noteRepository) }

    private val viewModels = mutableListOf<ViewModel>()

    @Before
    fun openDatabase() {
        db = AppModule.provideNoteDatabase(app)
    }

    @After
    fun closeDatabase() {
        viewModels.forEach { it.viewModelScope.cancel() }
        db.close()
    }

    protected fun editorViewModel(noteId: Int = -1) = AddEditNoteViewModel(
        AppModule.provideNoteUseCases(noteRepository),
        AppModule.provideCategoryUseCases(categoryRepository),
        AppModule.provideNoteTagUseCases(tagRepository),
        noteDeletion,
        SavedStateHandle(mapOf("noteId" to noteId))
    ).also {
        viewModels += it
        settle()
    }

    protected fun notesViewModel() = NotesViewModel(
        AppModule.provideNoteUseCases(noteRepository),
        AppModule.provideCategoryUseCases(categoryRepository),
        AppModule.provideNoteTagUseCases(tagRepository)
    ).also {
        viewModels += it
        settle()
    }

    protected fun note(
        title: String,
        content: String = "",
        noteType: NoteType = NoteType.REGULAR,
        id: Int? = null
    ) = Note(
        title = title,
        content = content,
        dateCreated = "",
        color = 0,
        isPinned = false,
        isArchived = false,
        noteType = noteType,
        id = id
    )

    protected fun insertNote(
        note: Note,
        checklistItems: List<ChecklistItem> = emptyList(),
        tagIds: List<Int> = emptyList()
    ): Int = runBlocking { noteRepository.saveNote(note, checklistItems, tagIds) }

    protected fun insertTag(name: String): NoteTag = runBlocking {
        tagRepository.insertNoteTag(NoteTag(name))
        tagRepository.getNoteTags().first().single { it.name == name }
    }

    protected fun awaitUntil(description: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 3_000
        while (!condition()) {
            if (System.currentTimeMillis() > deadline) fail("Timed out waiting until $description")
            idleMainThread()
        }
    }

    /** Gives Room's background observers time to deliver to the main thread. */
    protected fun settle(millis: Long = 150) {
        val end = System.currentTimeMillis() + millis
        while (System.currentTimeMillis() < end) idleMainThread()
    }

    private fun idleMainThread() {
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(1)
    }
}

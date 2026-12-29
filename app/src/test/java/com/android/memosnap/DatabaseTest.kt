package com.android.memosnap

import android.app.Application
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.core.app.ApplicationProvider
import com.android.memosnap.core.database.AppDatabase
import com.android.memosnap.core.di.AppModule
import com.android.memosnap.feature.note.domain.model.ChecklistItem
import com.android.memosnap.feature.note.domain.model.Note
import com.android.memosnap.feature.note.domain.model.NoteTag
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.presentation.addeditnote.AddEditNoteViewModel
import com.android.memosnap.feature.note.presentation.notes.NotesViewModel
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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

    private val savesInProgress = SupervisorJob()
    private val applicationScope = CoroutineScope(savesInProgress + Dispatchers.Main.immediate)
    private val viewModels = mutableMapOf<ViewModel, ViewModelStore>()

    @Before
    fun openDatabase() {
        db = AppModule.provideNoteDatabase(app)
    }

    @After
    fun closeDatabase() {
        viewModels.values.forEach { it.clear() }
        awaitSaves()
        db.close()
    }

    protected fun editorViewModel(noteId: Int = -1) = AddEditNoteViewModel(
        AppModule.provideNoteUseCases(noteRepository),
        AppModule.provideCategoryUseCases(categoryRepository),
        AppModule.provideNoteTagUseCases(tagRepository),
        noteDeletion,
        applicationScope,
        SavedStateHandle(mapOf("noteId" to noteId))
    ).also(::register)

    protected fun notesViewModel() = NotesViewModel(
        AppModule.provideNoteUseCases(noteRepository),
        AppModule.provideCategoryUseCases(categoryRepository),
        AppModule.provideNoteTagUseCases(tagRepository)
    ).also(::register)

    protected fun register(viewModel: ViewModel) {
        val factory = viewModelFactory { initializer { viewModel } }
        val store = ViewModelStore()
        ViewModelProvider.create(store, factory)[ViewModel::class]
        viewModels[viewModel] = store
        settle()
    }

    /** Does what leaving the screen does: clears the ViewModel and lets its last save finish. */
    protected fun close(viewModel: ViewModel) {
        viewModels.remove(viewModel)?.clear()
        awaitSaves()
    }

    protected fun awaitSaves() =
        awaitUntil("all saves are finished") { savesInProgress.children.none() }

    /** Robolectric freezes the clock, so delays only pass when a test asks for it. */
    protected fun advanceTime(millis: Long) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))
        awaitSaves()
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

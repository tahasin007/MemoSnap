package com.android.memosnap

import android.app.Application
import android.graphics.Bitmap
import android.media.ExifInterface
import android.net.Uri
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
import com.android.memosnap.core.image.ImageStore
import com.android.memosnap.feature.note.domain.model.ChecklistItem
import com.android.memosnap.feature.note.domain.model.Note
import com.android.memosnap.feature.note.domain.model.NoteTag
import com.android.memosnap.feature.note.domain.model.NoteType
import com.android.memosnap.feature.note.domain.usecase.note.NoteDeletion
import com.android.memosnap.feature.note.domain.usecase.note.SaveNote
import com.android.memosnap.feature.note.domain.usecase.note.ToggleNoteCompletion
import com.android.memosnap.feature.note.presentation.addeditnote.AddEditNoteViewModel
import com.android.memosnap.feature.note.presentation.notes.NotesViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.time.Duration

/** Runs real ViewModels and repositories against the production Room configuration. */
@RunWith(RobolectricTestRunner::class)
abstract class DatabaseTest {

    protected val app: Application = ApplicationProvider.getApplicationContext()
    protected lateinit var db: AppDatabase
    protected val imageStore = ImageStore(app)

    protected val noteRepository by lazy { AppModule.provideNoteRepository(db) }
    protected val tagRepository by lazy { AppModule.provideNoteTagRepository(db) }
    protected val categoryRepository by lazy { AppModule.provideCategoryRepository(db) }
    protected val noteDeletion by lazy { NoteDeletion(noteRepository) }

    private val savesInProgress = SupervisorJob()
    private val applicationScope = CoroutineScope(savesInProgress + Dispatchers.Main.immediate)
    private val viewModels = mutableMapOf<ViewModel, ViewModelStore>()

    @Before
    fun openDatabase() {
        db = AppModule.provideNoteDatabase(app, imageStore)
    }

    @After
    fun closeDatabase() {
        viewModels.values.forEach { it.clear() }
        awaitSaves()
        db.close()
    }

    protected fun editorViewModel(noteId: Int = -1) = AddEditNoteViewModel(
        noteRepository,
        categoryRepository,
        tagRepository,
        SaveNote(noteRepository),
        noteDeletion,
        imageStore,
        applicationScope,
        SavedStateHandle(mapOf("noteId" to noteId))
    ).also { editor ->
        register(editor)
        if (noteId != -1) awaitUntil("the note is loaded") { editor.noteState.value.id == noteId }
    }

    protected fun notesViewModel() = NotesViewModel(
        noteRepository,
        categoryRepository,
        tagRepository,
        ToggleNoteCompletion(noteRepository)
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

    /** A real JPEG, as the photo picker would return it. */
    protected fun photo(width: Int = 40, height: Int = 20, exifOrientation: Int? = null): Uri {
        val file = File.createTempFile("photo", ".jpg", app.cacheDir)
        file.outputStream().use {
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                .compress(Bitmap.CompressFormat.JPEG, 90, it)
        }
        exifOrientation?.let {
            ExifInterface(file.path).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, it.toString())
                saveAttributes()
            }
        }
        return Uri.fromFile(file)
    }

    protected fun insertTag(name: String): NoteTag = runBlocking {
        tagRepository.insertNoteTag(NoteTag(name))
        tagRepository.getNoteTags().first().single { it.name == name }
    }

    protected fun awaitUntil(description: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 10_000
        while (!condition()) {
            if (System.currentTimeMillis() > deadline) fail("Timed out waiting until $description")
            idleMainThread()
        }
    }

    /** For values that arrive from the database. Unlike [settle], it does not depend on speed. */
    protected fun <T> awaitEquals(expected: T, actual: () -> T) {
        val deadline = System.currentTimeMillis() + 10_000
        while (actual() != expected && System.currentTimeMillis() < deadline) idleMainThread()
        assertEquals(expected, actual())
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

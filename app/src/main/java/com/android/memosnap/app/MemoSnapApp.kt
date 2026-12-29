package com.android.memosnap.app

import android.app.Application
import com.android.memosnap.core.di.ApplicationScope
import com.android.memosnap.core.image.ImageStore
import com.android.memosnap.feature.note.domain.repository.NoteRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class MemoSnapApp : Application() {

    @Inject
    lateinit var imageStore: ImageStore

    @Inject
    lateinit var noteRepository: NoteRepository

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        // Only at startup: until then, undoing a deletion may still need the image.
        applicationScope.launch {
            imageStore.deleteUnused(noteRepository.getImageFiles().toSet())
        }
    }
}

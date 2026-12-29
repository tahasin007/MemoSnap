package com.android.memosnap.core.di

import android.app.Application
import androidx.room.Room
import com.android.memosnap.core.database.AppDatabase
import com.android.memosnap.core.database.MoveImagesToFiles
import com.android.memosnap.core.image.ImageStore
import com.android.memosnap.feature.note.data.repository.CategoryRepositoryImpl
import com.android.memosnap.feature.note.data.repository.NoteRepositoryImpl
import com.android.memosnap.feature.note.data.repository.NoteTagRepositoryImpl
import com.android.memosnap.feature.note.data.source.ChecklistItemDao
import com.android.memosnap.feature.note.domain.repository.CategoryRepository
import com.android.memosnap.feature.note.domain.repository.NoteRepository
import com.android.memosnap.feature.note.domain.repository.NoteTagRepository
import com.android.memosnap.feature.note.domain.usecase.category.CategoryUseCases
import com.android.memosnap.feature.note.domain.usecase.category.DeleteCategoryUseCase
import com.android.memosnap.feature.note.domain.usecase.category.GetCategoriesUseCase
import com.android.memosnap.feature.note.domain.usecase.category.GetCategoryByIdUseCase
import com.android.memosnap.feature.note.domain.usecase.category.GetCategoryByNameUseCase
import com.android.memosnap.feature.note.domain.usecase.category.InsertCategoryUseCase
import com.android.memosnap.feature.note.domain.usecase.note.ConvertNoteType
import com.android.memosnap.feature.note.domain.usecase.note.NoteDeletion
import com.android.memosnap.feature.note.domain.usecase.note.GetChecklistItems
import com.android.memosnap.feature.note.domain.usecase.note.GetChecklistProgress
import com.android.memosnap.feature.note.domain.usecase.note.GetFilteredNotes
import com.android.memosnap.feature.note.domain.usecase.note.GetNote
import com.android.memosnap.feature.note.domain.usecase.note.GetNotes
import com.android.memosnap.feature.note.domain.usecase.note.GetNotesByCategory
import com.android.memosnap.feature.note.domain.usecase.note.GetTagLinks
import com.android.memosnap.feature.note.domain.usecase.note.GetTagsByNoteId
import com.android.memosnap.feature.note.domain.usecase.note.NoteUseCases
import com.android.memosnap.feature.note.domain.usecase.note.SaveNote
import com.android.memosnap.feature.note.domain.usecase.note.SetNoteCategory
import com.android.memosnap.feature.note.domain.usecase.note.SetNoteDueDate
import com.android.memosnap.feature.note.domain.usecase.note.ToggleNoteCompletion
import com.android.memosnap.feature.note.domain.usecase.note.UpdateNotePriority
import com.android.memosnap.feature.note.domain.usecase.notetag.AddNoteTag
import com.android.memosnap.feature.note.domain.usecase.notetag.DeleteNoteTag
import com.android.memosnap.feature.note.domain.usecase.notetag.GetNoteTag
import com.android.memosnap.feature.note.domain.usecase.notetag.GetNoteTags
import com.android.memosnap.feature.note.domain.usecase.notetag.GetNotesByTagId
import com.android.memosnap.feature.note.domain.usecase.notetag.NoteTagUseCases
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Provides
    @Singleton
    fun provideNoteDatabase(app: Application, imageStore: ImageStore): AppDatabase {
        return Room.databaseBuilder(
            app,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        )
            .addMigrations(MoveImagesToFiles(imageStore))
            .addCallback(AppDatabase.SeedCategoriesCallback())
            .fallbackToDestructiveMigrationFrom(
                dropAllTables = true,
                *AppDatabase.PRE_RELEASE_VERSIONS
            )
            .build()
    }


    @Provides
    @Singleton
    fun provideNoteRepository(db: AppDatabase): NoteRepository {
        return NoteRepositoryImpl(db)
    }

    @Provides
    @Singleton
    fun provideChecklistItemDao(db: AppDatabase): ChecklistItemDao {
        return db.checklistItemDao
    }

    @Provides
    @Singleton
    fun provideNoteUseCases(repository: NoteRepository): NoteUseCases {
        return NoteUseCases(
            getNotes = GetNotes(repository),
            getFilteredNotes = GetFilteredNotes(repository),
            getTagLinks = GetTagLinks(repository),
            getChecklistProgress = GetChecklistProgress(repository),
            saveNote = SaveNote(repository),
            getNote = GetNote(repository),
            getNotesByCategory = GetNotesByCategory(repository),
            getTagsByNoteId = GetTagsByNoteId(repository),
            getChecklistItems = GetChecklistItems(repository),
            toggleNoteCompletion = ToggleNoteCompletion(repository),
            updateNotePriority = UpdateNotePriority(repository),
            setNoteDueDate = SetNoteDueDate(repository),
            setNoteCategory = SetNoteCategory(repository),
            convertNoteType = ConvertNoteType(repository)
        )
    }

    @Provides
    @Singleton
    fun provideNoteDeletion(repository: NoteRepository): NoteDeletion = NoteDeletion(repository)

    @Provides
    @Singleton
    fun provideNoteTagRepository(db: AppDatabase): NoteTagRepository {
        return NoteTagRepositoryImpl(db.noteTagDao)
    }

    @Provides
    @Singleton
    fun provideNoteTagUseCases(repository: NoteTagRepository): NoteTagUseCases {
        return NoteTagUseCases(
            getNoteTags = GetNoteTags(repository),
            deleteNoteTag = DeleteNoteTag(repository),
            addNoteTag = AddNoteTag(repository),
            getNotesByTag = GetNotesByTagId(repository),
            getTagById = GetNoteTag(repository)
        )
    }


    @Provides
    @Singleton
    fun provideCategoryRepository(db: AppDatabase): CategoryRepository {
        return CategoryRepositoryImpl(db)
    }

    @Provides
    @Singleton
    fun provideCategoryUseCases(repository: CategoryRepository): CategoryUseCases {
        return CategoryUseCases(
            getAllCategories = GetCategoriesUseCase(repository),
            insertCategory = InsertCategoryUseCase(repository),
            deleteCategory = DeleteCategoryUseCase(repository),
            getCategoryByName = GetCategoryByNameUseCase(repository),
            getCategoryById = GetCategoryByIdUseCase(repository)
        )
    }
}

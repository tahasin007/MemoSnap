package com.android.memosnap.feature.note.data.repository

import androidx.room.withTransaction
import com.android.memosnap.core.database.AppDatabase
import com.android.memosnap.feature.note.data.model.toDomain
import com.android.memosnap.feature.note.data.model.toEntity
import com.android.memosnap.feature.note.domain.model.Category
import com.android.memosnap.feature.note.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CategoryRepositoryImpl(
    private val db: AppDatabase
) : CategoryRepository {

    private val categoryDao = db.categoryDao
    private val noteDao = db.noteDao

    override suspend fun insertCategory(category: Category): Long =
        categoryDao.insertCategory(category.toEntity())

    override suspend fun deleteCategory(categoryId: Int?) {
        categoryId?.let {
            // Nullify categoryId on affected notes so note content is never deleted.
            db.withTransaction {
                noteDao.nullifyCategoryOnNotes(it)
                categoryDao.deleteCategoryById(it)
            }
        }
    }

    override fun getAllCategories(): Flow<List<Category>> =
        categoryDao.getAllCategories().map { list -> list.map { it.toDomain() } }

    override suspend fun getCategoryByName(categoryName: String): Category? =
        categoryDao.getCategoryByName(categoryName)?.toDomain()

    override suspend fun getCategoryById(categoryId: Int): Category? =
        categoryDao.getCategoryById(categoryId)?.toDomain()
}


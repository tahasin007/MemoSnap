package com.android.memosnap.feature.note.data.source

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.android.memosnap.feature.note.data.model.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    @Query("SELECT * FROM category")
    fun getAllCategories(): Flow<List<CategoryEntity>>

    @Upsert
    suspend fun insertCategory(category: CategoryEntity): Long

    @Query("DELETE FROM category WHERE id = :categoryId")
    suspend fun deleteCategoryById(categoryId: Int)
}


package com.android.memosnap.feature.note.data.source

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.android.memosnap.feature.note.data.model.ChecklistItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChecklistItemDao {

    @Query("SELECT * FROM checklist_item WHERE noteId = :noteId ORDER BY sortOrder ASC")
    fun getItemsByNoteId(noteId: Int): Flow<List<ChecklistItemEntity>>

    @Query("SELECT * FROM checklist_item WHERE noteId = :noteId ORDER BY sortOrder ASC")
    suspend fun getItems(noteId: Int): List<ChecklistItemEntity>

    @Insert
    suspend fun insertItems(items: List<ChecklistItemEntity>)

    @Query("DELETE FROM checklist_item WHERE noteId = :noteId")
    suspend fun deleteItemsByNoteId(noteId: Int)
}


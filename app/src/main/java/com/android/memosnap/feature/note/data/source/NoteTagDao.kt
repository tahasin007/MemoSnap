package com.android.memosnap.feature.note.data.source

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.android.memosnap.feature.note.data.model.NoteTagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteTagDao {
    @Query("SELECT * FROM notetag")
    fun getNoteTags(): Flow<List<NoteTagEntity>>

    @Insert
    suspend fun insertNoteTag(noteTag: NoteTagEntity)

    @Query("DELETE FROM notetag WHERE id = :tagId")
    suspend fun deleteTagById(tagId: Int)
}

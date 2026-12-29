package com.android.memosnap.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.android.memosnap.feature.note.data.NoteConverters
import com.android.memosnap.feature.note.data.model.CategoryEntity
import com.android.memosnap.feature.note.data.model.ChecklistItemEntity
import com.android.memosnap.feature.note.data.model.NoteEntity
import com.android.memosnap.feature.note.data.model.NoteTagCrossRef
import com.android.memosnap.feature.note.data.model.NoteTagEntity
import com.android.memosnap.feature.note.data.source.CategoryDao
import com.android.memosnap.feature.note.data.source.ChecklistItemDao
import com.android.memosnap.feature.note.data.source.NoteDao
import com.android.memosnap.feature.note.data.source.NoteTagDao

@Database(
    entities = [
        NoteEntity::class,
        NoteTagEntity::class,
        NoteTagCrossRef::class,
        CategoryEntity::class,
        ChecklistItemEntity::class
    ],
    version = 6,
    autoMigrations = [AutoMigration(from = 5, to = 6)]
)
@TypeConverters(NoteConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract val noteDao: NoteDao
    abstract val noteTagDao: NoteTagDao
    abstract val categoryDao: CategoryDao
    abstract val checklistItemDao: ChecklistItemDao

    companion object {
        const val DATABASE_NAME = "notes_db"

        /** Versions used before the first release, whose data is not kept. */
        val PRE_RELEASE_VERSIONS = intArrayOf(1, 2, 3, 4)
    }

    /** Adds the default categories to every newly created database. */
    class SeedCategoriesCallback : Callback() {
        private var recreated = false

        override fun onCreate(db: SupportSQLiteDatabase) = seed(db)

        // Room does not call onCreate after a destructive migration, and the tables do not exist
        // yet at this point, so the seeding has to wait for onOpen.
        override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
            recreated = true
        }

        override fun onOpen(db: SupportSQLiteDatabase) {
            if (recreated) seed(db)
            recreated = false
        }

        private fun seed(db: SupportSQLiteDatabase) {
            listOf("Work", "Personal", "Home", "Birthday", "Other").forEach { category ->
                db.execSQL("INSERT INTO `Category` (`name`) VALUES (?)", arrayOf(category))
            }
        }
    }
}

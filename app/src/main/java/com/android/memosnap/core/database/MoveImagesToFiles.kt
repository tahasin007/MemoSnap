package com.android.memosnap.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.android.memosnap.core.image.ImageStore

/** Replaces the image bytes in the note table by the name of a file that holds them. */
class MoveImagesToFiles(private val imageStore: ImageStore) : Migration(6, 7) {

    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE note ADD COLUMN imageFile TEXT")
        db.query("SELECT id, imageData FROM note WHERE imageData IS NOT NULL").use { notes ->
            while (notes.moveToNext()) {
                val fileName = imageStore.save(notes.getBlob(1))
                db.execSQL(
                    "UPDATE note SET imageFile = ? WHERE id = ?",
                    arrayOf<Any>(fileName, notes.getInt(0))
                )
            }
        }

        // SQLite only supports DROP COLUMN from Android 14 on, so the table has to be rebuilt.
        db.execSQL(
            """
            CREATE TABLE note_new (
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                dateCreated TEXT NOT NULL,
                color INTEGER NOT NULL,
                isPinned INTEGER NOT NULL,
                isArchived INTEGER NOT NULL,
                imageFile TEXT,
                categoryId INTEGER,
                priority TEXT NOT NULL DEFAULT 'NONE',
                isCompleted INTEGER NOT NULL DEFAULT 0,
                completedAt INTEGER,
                dueAt INTEGER,
                reminderAt INTEGER,
                noteType TEXT NOT NULL DEFAULT 'REGULAR',
                updatedAt INTEGER NOT NULL DEFAULT 0,
                id INTEGER,
                PRIMARY KEY(id)
            )
            """
        )
        val columns = "title, content, dateCreated, color, isPinned, isArchived, imageFile, " +
                "categoryId, priority, isCompleted, completedAt, dueAt, reminderAt, noteType, " +
                "updatedAt, id"
        db.execSQL("INSERT INTO note_new ($columns) SELECT $columns FROM note")
        db.execSQL("DROP TABLE note")
        db.execSQL("ALTER TABLE note_new RENAME TO note")
    }
}

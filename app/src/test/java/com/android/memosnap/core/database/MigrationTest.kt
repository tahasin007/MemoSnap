package com.android.memosnap.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.android.memosnap.DatabaseTest
import com.android.memosnap.core.image.ImageStore
import com.android.memosnap.feature.note.domain.model.Note
import com.android.memosnap.feature.note.domain.model.NotePriority
import com.android.memosnap.feature.note.domain.model.NoteType
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MigrationTest : DatabaseTest() {

    /** Creates the database file exactly as an install of the given version would have it. */
    private fun createDatabase(version: Int, fill: SQLiteDatabase.() -> Unit) {
        val json = File("schemas/${AppDatabase::class.java.name}/$version.json").readText()
        val schema = JSONObject(json).getJSONObject("database")
        app.openOrCreateDatabase(AppDatabase.DATABASE_NAME, Context.MODE_PRIVATE, null).use { db ->
            schema.getJSONArray("entities").objects().forEach { entity ->
                val table = entity.getString("tableName")
                val statements = listOf(entity) +
                        (entity.optJSONArray("indices")?.objects() ?: emptyList())
                statements.forEach {
                    db.execSQL(it.getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            repeat(setup.length()) { db.execSQL(setup.getString(it)) }
            db.fill()
            db.version = version
        }
    }

    private fun JSONArray.objects() = List(length()) { getJSONObject(it) }

    @Test
    fun `upgrading from version 5 keeps notes, items and tags`() {
        createDatabase(version = 5) {
            execSQL(
                "INSERT INTO note (id, title, content, dateCreated, color, isPinned, isArchived) " +
                        "VALUES (1, 'Groceries', 'Body', 'd', 0, 0, 0)"
            )
            execSQL(
                "INSERT INTO checklist_item (noteId, text, isCompleted, sortOrder) " +
                        "VALUES (1, 'Milk', 1, 0)"
            )
            execSQL("INSERT INTO notetag (id, name) VALUES (1, 'shopping')")
            execSQL("INSERT INTO NoteTagCrossRef (noteId, tagId) VALUES (1, 1)")
        }

        runBlocking {
            assertEquals("Groceries", noteRepository.getNoteById(1)?.title)
            assertEquals(
                listOf("Milk"),
                noteRepository.getChecklistItemsByNoteId(1).first().map { it.text }
            )
            assertEquals(
                listOf("shopping"),
                noteRepository.getTagsByNoteId(1).first().map { it.name }
            )
        }
    }

    @Test
    fun `upgrading from version 6 moves images to files and keeps everything else`() {
        val image = byteArrayOf(1, 2, 3)
        createDatabase(version = 6) {
            execSQL(
                "INSERT INTO note (id, title, content, dateCreated, color, isPinned, isArchived, " +
                        "imageData, categoryId, priority, isCompleted, completedAt, dueAt, " +
                        "reminderAt, noteType, updatedAt) " +
                        "VALUES (3, 'Trip', 'Body', 'd', 5, 1, 1, ?, 2, 'HIGH', 1, 10, 20, 30, " +
                        "'CHECKLIST', 40)",
                arrayOf(image)
            )
            execSQL(
                "INSERT INTO note (id, title, content, dateCreated, color, isPinned, isArchived) " +
                        "VALUES (4, 'Plain', '', 'd', 0, 0, 0)"
            )
            execSQL(
                "INSERT INTO checklist_item (noteId, text, isCompleted, sortOrder) " +
                        "VALUES (3, 'Passport', 0, 0)"
            )
            execSQL("INSERT INTO notetag (id, name) VALUES (1, 'travel')")
            execSQL("INSERT INTO NoteTagCrossRef (noteId, tagId) VALUES (3, 1)")
        }

        runBlocking {
            val trip = noteRepository.getNoteById(3)!!
            assertArrayEquals(image, ImageStore.file(app, trip.imageFile!!).readBytes())
            assertEquals(
                Note(
                    title = "Trip",
                    content = "Body",
                    dateCreated = "d",
                    color = 5,
                    isPinned = true,
                    isArchived = true,
                    imageFile = trip.imageFile,
                    categoryId = 2,
                    priority = NotePriority.HIGH,
                    isCompleted = true,
                    completedAt = 10,
                    dueAt = 20,
                    reminderAt = 30,
                    noteType = NoteType.CHECKLIST,
                    updatedAt = 40,
                    id = 3
                ),
                trip
            )
            assertNull(noteRepository.getNoteById(4)!!.imageFile)
            assertEquals(
                listOf("Passport"),
                noteRepository.getChecklistItemsByNoteId(3).first().map { it.text }
            )
            assertEquals(
                listOf("travel"),
                noteRepository.getTagsByNoteId(3).first().map { it.name }
            )
        }
    }
}

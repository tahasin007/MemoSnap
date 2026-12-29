package com.android.memosnap.core.image

import android.graphics.BitmapFactory
import android.media.ExifInterface
import com.android.memosnap.DatabaseTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class ImageStoreTest : DatabaseTest() {

    private fun file(fileName: String) = ImageStore.file(app, fileName)

    private fun sizeOf(fileName: String?): Pair<Int, Int> {
        val bitmap = BitmapFactory.decodeFile(file(fileName!!).path)
        return bitmap.width to bitmap.height
    }

    private fun storedFiles() = File(app.filesDir, "note_images").list().orEmpty().toSet()

    @Test
    fun `a large photo is scaled down`() {
        val fileName = runBlocking { imageStore.import(photo(width = 4096, height = 1024)) }
        assertEquals(2048 to 512, sizeOf(fileName))
    }

    @Test
    fun `a small photo keeps its size`() {
        val fileName = runBlocking { imageStore.import(photo(width = 40, height = 20)) }
        assertEquals(40 to 20, sizeOf(fileName))
    }

    @Test
    fun `a photo taken in portrait is stored upright`() {
        val photo = photo(
            width = 40,
            height = 20,
            exifOrientation = ExifInterface.ORIENTATION_ROTATE_90
        )
        val fileName = runBlocking { imageStore.import(photo) }
        assertEquals(20 to 40, sizeOf(fileName))
    }

    @Test
    fun `only old images without a note are deleted`() {
        val used = imageStore.save(byteArrayOf(1))
        val unused = imageStore.save(byteArrayOf(2))
        val recent = imageStore.save(byteArrayOf(3))
        val twoDaysAgo = System.currentTimeMillis() - 2 * 24 * 60 * 60 * 1000L
        listOf(used, unused).forEach { file(it).setLastModified(twoDaysAgo) }
        insertNote(note("Note").copy(imageFile = used))

        runBlocking { imageStore.deleteUnused(noteRepository.getImageFiles().toSet()) }

        assertEquals(setOf(used, recent), storedFiles())
    }
}

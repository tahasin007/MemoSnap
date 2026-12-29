package com.android.memosnap.core.image

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.toBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps note images as files, so that loading notes does not load their images too.
 *
 * Notes refer to an image by file name: the full path can change when a backup is restored.
 */
@Singleton
class ImageStore @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    /** Copies the image, upright and scaled down, and returns its file name or null on failure. */
    suspend fun import(uri: Uri): String? = withContext(Dispatchers.IO) {
        val request = ImageRequest.Builder(context)
            .data(uri)
            .size(MAX_DIMENSION)
            // Without this, small images would be scaled up.
            .precision(Precision.INEXACT)
            .allowHardware(false)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
        val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult
            ?: return@withContext null
        try {
            write { output ->
                if (!result.image.toBitmap().compress(JPEG, JPEG_QUALITY, output)) {
                    throw IOException("Could not compress $uri")
                }
            }
        } catch (_: IOException) {
            null
        }
    }

    /** Stores an image as it is and returns its file name. */
    fun save(bytes: ByteArray): String = write { it.write(bytes) }

    /**
     * Deletes images that no note uses. Recent ones are kept, because a note that was just edited
     * may not be saved yet.
     */
    suspend fun deleteUnused(usedFileNames: Set<String>) = withContext(Dispatchers.IO) {
        val cutoff = System.currentTimeMillis() - UNUSED_IMAGE_LIFETIME_MILLIS
        directory(context).listFiles().orEmpty()
            .filter { it.name !in usedFileNames && it.lastModified() < cutoff }
            .forEach { it.delete() }
    }

    private fun write(block: (OutputStream) -> Unit): String {
        val fileName = "${UUID.randomUUID()}.jpg"
        val file = file(context, fileName)
        file.parentFile?.mkdirs()
        try {
            file.outputStream().use(block)
        } catch (e: IOException) {
            file.delete()
            throw e
        }
        return fileName
    }

    companion object {
        private val JPEG = Bitmap.CompressFormat.JPEG
        private const val JPEG_QUALITY = 85
        private const val MAX_DIMENSION = 2048
        private const val UNUSED_IMAGE_LIFETIME_MILLIS = 24 * 60 * 60 * 1000L

        fun file(context: Context, fileName: String) = File(directory(context), fileName)

        private fun directory(context: Context) = File(context.filesDir, "note_images")
    }
}
